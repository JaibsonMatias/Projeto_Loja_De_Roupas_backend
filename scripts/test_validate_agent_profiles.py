import unittest
from pathlib import Path

from validate_agent_profiles import parse_front_matter, validate_profiles


class AgentProfileValidationTests(unittest.TestCase):
    def test_parses_required_metadata(self):
        name, description = parse_front_matter(
            "---\nname: Test Agent\ndescription: Checks the project.\n---\n\nInstructions.",
            Path("sample.agent.md"),
        )
        self.assertEqual(name, "Test Agent")
        self.assertEqual(description, "Checks the project.")

    def test_rejects_missing_description(self):
        with self.assertRaisesRegex(ValueError, "description"):
            parse_front_matter("---\nname: Test Agent\n---\nInstructions", Path("sample.agent.md"))

    def test_rejects_missing_closing_delimiter(self):
        with self.assertRaisesRegex(ValueError, "closing"):
            parse_front_matter("---\nname: Test Agent\ndescription: Checks.", Path("sample.agent.md"))

    def test_repository_inventory_has_all_profiles(self):
        names = validate_profiles(Path(__file__).resolve().parents[1])
        self.assertEqual(len(names), 12)
        self.assertEqual(len(set(names)), 12)


if __name__ == "__main__":
    unittest.main()
