import unittest

from github_webhook_event_router import ELIGIBLE


class WorkflowEligibilityTests(unittest.TestCase):
    def test_performance_monitor_is_eligible_for_dispatch(self):
        self.assertRegex("Performance monitor", ELIGIBLE)

    def test_existing_quality_workflows_remain_eligible(self):
        self.assertRegex("Quality", ELIGIBLE)
        self.assertRegex(".github/workflows/security-scan.yml", ELIGIBLE)

    def test_unrelated_workflows_are_not_eligible(self):
        self.assertIsNone(ELIGIBLE.search("Deploy website"))


if __name__ == "__main__":
    unittest.main()
