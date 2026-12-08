#!/usr/bin/env python3
"""Validate the repository's GitHub Copilot agent profile inventory and metadata."""
from pathlib import Path
import re
import sys

EXPECTED_PROFILES = {
    "cicd.agent.md", "developer.agent.md", "devops.agent.md",
    "error-correction.agent.md", "error.agent.md", "github.agent.md",
    "infrastructure.agent.md", "metrics.agent.md", "observability.agent.md",
    "platform-engineering.agent.md", "security.agent.md", "tester.agent.md",
}


def parse_front_matter(content: str, path: Path) -> tuple[str, str]:
    lines = content.splitlines()
    if not lines or lines[0].strip() != "---":
        raise ValueError(f"{path}: front matter must start with ---")
    try:
        end = next(i for i in range(1, len(lines)) if lines[i].strip() == "---")
    except StopIteration as error:
        raise ValueError(f"{path}: front matter closing --- not found") from error
    metadata = {}
    for line in lines[1:end]:
        if not line.strip():
            continue
        if ":" not in line:
            raise ValueError(f"{path}: invalid metadata line: {line}")
        key, value = line.split(":", 1)
        key, value = key.strip(), value.strip()
        if key in metadata:
            raise ValueError(f"{path}: duplicated metadata key: {key}")
        metadata[key] = value
    name, description = metadata.get("name", "").strip(), metadata.get("description", "").strip()
    if not name:
        raise ValueError(f"{path}: metadata 'name' is required")
    if not description:
        raise ValueError(f"{path}: metadata 'description' is required")
    if len(description) > 250:
        raise ValueError(f"{path}: description exceeds 250 characters")
    if not re.fullmatch(r"[A-Za-zÀ-ÿ0-9][A-Za-zÀ-ÿ0-9 /&(),.+'-]*", name):
        raise ValueError(f"{path}: invalid agent name: {name}")
    return name, description


def validate_profiles(root: Path) -> list[str]:
    directory = root / ".github" / "agents"
    if not directory.is_dir():
        raise ValueError(f"Agent directory not found: {directory}")
    files = {path.name for path in directory.glob("*.agent.md")}
    missing, unexpected = sorted(EXPECTED_PROFILES - files), sorted(files - EXPECTED_PROFILES)
    if missing or unexpected:
        details = []
        if missing:
            details.append("missing: " + ", ".join(missing))
        if unexpected:
            details.append("unexpected: " + ", ".join(unexpected))
        raise ValueError("Agent profile inventory mismatch (" + "; ".join(details) + ")")
    names = {}
    for filename in sorted(EXPECTED_PROFILES):
        path = directory / filename
        content = path.read_text(encoding="utf-8")
        if not content.strip():
            raise ValueError(f"{path}: file is empty")
        if "\r" in content:
            raise ValueError(f"{path}: use LF line endings")
        name, _ = parse_front_matter(content, path)
        if name in names:
            raise ValueError(f"duplicate agent name '{name}': {names[name]} and {filename}")
        names[name] = filename
        if not content.split("---", 2)[-1].strip():
            raise ValueError(f"{path}: instructions after front matter are required")
    guide = root / "AI_AGENTS.md"
    if not guide.is_file() or not guide.read_text(encoding="utf-8").strip():
        raise ValueError("AI_AGENTS.md is missing or empty")
    return sorted(names)


def main() -> int:
    root = Path(__file__).resolve().parents[1]
    try:
        names = validate_profiles(root)
    except (OSError, UnicodeError, ValueError) as error:
        print(f"Agent profile validation failed: {error}", file=sys.stderr)
        return 1
    print(f"Validated {len(names)} agent profiles and AI_AGENTS.md:")
    for name in names:
        print(f"- {name}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
