#!/usr/bin/env python3
"""Monitor repositories and dispatch eligible GitHub Actions workflows."""

from __future__ import annotations

import argparse
import base64
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

API_URL = os.environ.get("GITHUB_API_URL", "https://api.github.com").rstrip("/")
OWNER = os.environ.get("GITHUB_OWNER", "")
TOKEN = os.environ.get("GH_MONITOR_TOKEN", "")
ELIGIBLE_WORKFLOW = re.compile(
    r"(quality|ci|test|security|agent|orchestrat|build|devops)", re.IGNORECASE
)


class GitHubAPIError(RuntimeError):
    pass


class GitHubClient:
    def __init__(self, token: str, api_url: str = API_URL) -> None:
        self.token = token
        self.api_url = api_url.rstrip("/")

    def request(self, method: str, path: str, payload: dict[str, Any] | None = None) -> Any:
        data = json.dumps(payload).encode("utf-8") if payload is not None else None
        request = urllib.request.Request(
            self.api_url + path,
            data=data,
            method=method,
            headers={
                "Accept": "application/vnd.github+json",
                "Authorization": f"Bearer {self.token}",
                "X-GitHub-Api-Version": "2022-11-28",
                "Content-Type": "application/json",
            },
        )
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                body = response.read()
                return json.loads(body) if body else None
        except urllib.error.HTTPError as exc:
            details = exc.read().decode("utf-8", errors="replace")
            raise GitHubAPIError(f"{method} {path}: HTTP {exc.code}: {details}") from exc
        except urllib.error.URLError as exc:
            raise GitHubAPIError(f"{method} {path}: {exc.reason}") from exc

    def list_repositories(self, owner: str) -> list[dict[str, Any]]:
        repositories: list[dict[str, Any]] = []
        page = 1
        while True:
            query = urllib.parse.urlencode(
                {
                    "visibility": "all",
                    "affiliation": "owner",
                    "per_page": 100,
                    "page": page,
                    "sort": "pushed",
                }
            )
            result = self.request("GET", f"/user/repos?{query}")
            batch = result if isinstance(result, list) else []
            if not batch:
                break
            repositories.extend(batch)
            if len(batch) < 100:
                break
            page += 1
        return repositories

    def list_workflows(self, full_name: str) -> list[dict[str, Any]]:
        workflows: list[dict[str, Any]] = []
        page = 1
        while True:
            query = urllib.parse.urlencode({"per_page": 100, "page": page})
            result = self.request(
                "GET", f"/repos/{full_name}/actions/workflows?{query}"
            )
            batch = result.get("workflows", []) if isinstance(result, dict) else []
            if not batch:
                break
            workflows.extend(batch)
            if len(batch) < 100:
                break
            page += 1
        return workflows

    def workflow_supports_dispatch(self, full_name: str, path: str, ref: str) -> bool:
        encoded_path = urllib.parse.quote(path, safe="/")
        query = urllib.parse.urlencode({"ref": ref})
        try:
            result = self.request(
                "GET", f"/repos/{full_name}/contents/{encoded_path}?{query}"
            )
        except GitHubAPIError as exc:
            if "HTTP 404" in str(exc):
                return False
            raise
        if result.get("encoding") != "base64":
            return False
        try:
            content = base64.b64decode(result.get("content", "")).decode("utf-8")
        except (ValueError, UnicodeDecodeError):
            return False
        return bool(re.search(r"(?m)^\s*workflow_dispatch\s*:", content))

    def dispatch(self, full_name: str, workflow_id: int, ref: str) -> None:
        self.request(
            "POST",
            f"/repos/{full_name}/actions/workflows/{workflow_id}/dispatches",
            {"ref": ref},
        )


def load_state(path: Path) -> dict[str, str]:
    if not path.exists():
        return {}
    try:
        value = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise ValueError(f"Invalid monitor state file: {path}") from exc
    if not isinstance(value, dict):
        raise ValueError("Monitor state must be a JSON object")
    return {str(key): str(item) for key, item in value.items()}


def monitor(client: GitHubClient, owner: str, state: dict[str, str]) -> tuple[dict[str, str], int]:
    repositories = client.list_repositories(owner)
    updated = dict(state)
    dispatch_count = 0

    initial_scan = not state
    for repository in repositories:
        if repository.get("owner", {}).get("login", owner).lower() != owner.lower():
            continue
        if repository.get("archived") or repository.get("disabled"):
            continue
        full_name = repository.get("full_name")
        pushed_at = repository.get("pushed_at")
        default_branch = repository.get("default_branch")
        if not full_name or not pushed_at or not default_branch:
            continue

        previous_push = state.get(full_name)
        if previous_push == pushed_at:
            continue
        if previous_push is None and initial_scan:
            print(f"Baseline registered: {full_name}")
            updated[full_name] = pushed_at
            continue

        change_kind = "New repository" if previous_push is None else "Change detected"
        print(f"{change_kind}: {full_name} ({previous_push or 'not previously seen'} -> {pushed_at})")
        for workflow in client.list_workflows(full_name):
            if workflow.get("state") != "active":
                continue
            workflow_name = str(workflow.get("name", ""))
            workflow_path = str(workflow.get("path", ""))
            if not ELIGIBLE_WORKFLOW.search(workflow_name + " " + workflow_path):
                continue
            if not client.workflow_supports_dispatch(
                full_name, workflow_path, default_branch
            ):
                continue
            client.dispatch(full_name, int(workflow["id"]), default_branch)
            dispatch_count += 1
            print(f"Dispatched: {full_name} / {workflow_name}")

        updated[full_name] = pushed_at

    return updated, dispatch_count


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--state-file", default=".github-monitor/state.json")
    args = parser.parse_args()

    if not OWNER or not TOKEN:
        print("GITHUB_OWNER and GH_MONITOR_TOKEN are required.", file=sys.stderr)
        return 2

    state_path = Path(args.state_file)
    state = load_state(state_path)
    client = GitHubClient(TOKEN)
    updated, dispatch_count = monitor(client, OWNER, state)
    state_path.parent.mkdir(parents=True, exist_ok=True)
    state_path.write_text(
        json.dumps(updated, indent=2, sort_keys=True) + "\n", encoding="utf-8"
    )
    print(f"Monitoring complete: {len(updated)} repositories, {dispatch_count} workflows dispatched.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
