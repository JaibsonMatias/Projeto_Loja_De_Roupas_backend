import unittest
from unittest.mock import Mock

from github_repository_monitor import GitHubClient, load_state, monitor


class MonitorTests(unittest.TestCase):
    def setUp(self):
        self.client = Mock()
        self.client.list_repositories.return_value = [
            {
                "full_name": "owner/project",
                "pushed_at": "2026-12-07T12:00:00Z",
                "default_branch": "main",
                "archived": False,
            }
        ]

    def test_first_run_only_creates_baseline(self):
        updated, count = monitor(self.client, "owner", {})
        self.assertEqual(updated["owner/project"], "2026-12-07T12:00:00Z")
        self.assertEqual(count, 0)
        self.client.list_workflows.assert_not_called()

    def test_unchanged_repository_is_ignored(self):
        state = {"owner/project": "2026-12-07T12:00:00Z"}
        updated, count = monitor(self.client, "owner", state)
        self.assertEqual(updated, state)
        self.assertEqual(count, 0)
        self.client.list_workflows.assert_not_called()

    def test_changed_repository_dispatches_matching_manual_workflow(self):
        self.client.list_workflows.return_value = [
            {"id": 42, "name": "Quality", "path": ".github/workflows/quality.yml", "state": "active"},
            {"id": 43, "name": "Deploy", "path": ".github/workflows/deploy.yml", "state": "active"},
        ]
        self.client.workflow_supports_dispatch.side_effect = [True]
        state = {"owner/project": "2026-12-06T12:00:00Z"}
        updated, count = monitor(self.client, "owner", state)
        self.assertEqual(count, 1)
        self.client.dispatch.assert_called_once_with("owner/project", 42, "main")
        self.assertEqual(updated["owner/project"], "2026-12-07T12:00:00Z")

    def test_new_repository_after_baseline_dispatches_workflows(self):
        self.client.list_workflows.return_value = [
            {"id": 42, "name": "Quality", "path": ".github/workflows/quality.yml", "state": "active"}
        ]
        self.client.workflow_supports_dispatch.return_value = True
        state = {"owner/older": "2026-12-06T12:00:00Z"}
        updated, count = monitor(self.client, "owner", state)
        self.assertEqual(count, 1)
        self.client.dispatch.assert_called_once_with("owner/project", 42, "main")
        self.assertIn("owner/project", updated)

    def test_archived_repositories_are_ignored(self):
        self.client.list_repositories.return_value[0]["archived"] = True
        updated, count = monitor(self.client, "owner", {})
        self.assertEqual(updated, {})
        self.assertEqual(count, 0)

    def test_list_workflows_fetches_all_pages(self):
        client = GitHubClient("token")
        first_page = [{"id": item} for item in range(100)]
        second_page = [{"id": 100}, {"id": 101}]
        client.request = Mock(
            side_effect=[
                {"workflows": first_page},
                {"workflows": second_page},
            ]
        )

        workflows = client.list_workflows("owner/project")

        self.assertEqual(len(workflows), 102)
        self.assertEqual(workflows[-1]["id"], 101)
        self.assertEqual(client.request.call_count, 2)
        self.assertIn("page=1", client.request.call_args_list[0].args[1])
        self.assertIn("page=2", client.request.call_args_list[1].args[1])

    def test_list_workflows_stops_after_short_page(self):
        client = GitHubClient("token")
        client.request = Mock(return_value={"workflows": [{"id": 1}]})

        workflows = client.list_workflows("owner/project")

        self.assertEqual(workflows, [{"id": 1}])
        client.request.assert_called_once()

    def test_load_state_rejects_non_object_json(self):
        from pathlib import Path
        from tempfile import TemporaryDirectory

        with TemporaryDirectory() as directory:
            state_file = Path(directory) / "state.json"
            state_file.write_text("[]", encoding="utf-8")
            with self.assertRaises(ValueError):
                load_state(state_file)


if __name__ == "__main__":
    unittest.main()
