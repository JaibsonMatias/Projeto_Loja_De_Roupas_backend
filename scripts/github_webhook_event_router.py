#!/usr/bin/env python3
"""Dispatch eligible workflows for verified GitHub webhook events."""

from __future__ import annotations

import base64
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from typing import Any

API = os.environ.get("GITHUB_API_URL", "https://api.github.com").rstrip("/")
OWNER = os.environ.get("GITHUB_OWNER", "JaibsonMatias")
TOKEN = os.environ.get("GH_MONITOR_TOKEN", "")
ELIGIBLE = re.compile(r"(quality|ci|test|security|agent|orchestrat|build|devops|audit|performance)", re.I)
SKIP_PATHS = {".github/workflows/github-webhook-event.yml"}
BOOTSTRAP_PATH = ".github/workflows/repository-audit.yml"
BOOTSTRAP_WORKFLOW = """name: Repository audit

on:
  push:
  pull_request:

permissions:
  contents: read

jobs:
  audit:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - name: Checkout
        uses: actions/checkout@v7
        with:
          fetch-depth: 0

      - name: Check patch formatting
        run: git diff-tree --check --root --no-commit-id -r HEAD

      - name: Record repository files
        run: |
          mkdir -p audit
          git ls-files | tee audit/tracked-files.txt

      - name: Upload audit evidence
        uses: actions/upload-artifact@v7
        with:
          name: repository-audit-${{ github.run_id }}
          path: audit/tracked-files.txt
          retention-days: 14
"""


class GitHubError(RuntimeError):
    pass


def request(method: str, path: str, payload: dict[str, Any] | None = None) -> Any:
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(
        API + path,
        data=data,
        method=method,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": f"Bearer {TOKEN}",
            "X-GitHub-Api-Version": "2022-11-28",
            "Content-Type": "application/json",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            body = response.read()
            return json.loads(body) if body else None
    except urllib.error.HTTPError as exc:
        details = exc.read().decode("utf-8", errors="replace")
        raise GitHubError(f"GitHub API {method} {path}: HTTP {exc.code}: {details}") from exc


def branch_exists(full_name: str, ref: str) -> bool:
    encoded_ref = urllib.parse.quote(ref, safe="")
    try:
        request("GET", f"/repos/{full_name}/branches/{encoded_ref}")
        return True
    except GitHubError as exc:
        if "HTTP 404" in str(exc):
            return False
        raise


def bootstrap_repository(full_name: str, repository: dict[str, Any]) -> bool:
    default_branch = str(repository.get("default_branch") or "")
    has_branch = bool(default_branch and branch_exists(full_name, default_branch))
    query = urllib.parse.urlencode({"ref": default_branch}) if has_branch else ""
    encoded_path = urllib.parse.quote(BOOTSTRAP_PATH, safe="/")
    contents_path = f"/repos/{full_name}/contents/{encoded_path}"
    if query:
        contents_path += f"?{query}"

    try:
        request("GET", contents_path)
        print(f"Inicialização ignorada: {BOOTSTRAP_PATH} já existe em {full_name}.")
        return False
    except GitHubError as exc:
        if "HTTP 404" not in str(exc):
            raise

    payload: dict[str, Any] = {
        "message": "ci: add default repository audit workflow",
        "content": base64.b64encode(BOOTSTRAP_WORKFLOW.encode("utf-8")).decode("ascii"),
    }
    if has_branch:
        payload["branch"] = default_branch

    request("PUT", contents_path.split("?", 1)[0], payload)
    print(
        f"Repositório inicializado: {full_name}; workflow={BOOTSTRAP_PATH}; "
        f"branch={default_branch or 'primeiro commit'}."
    )
    return True


def supports_dispatch(full_name: str, path: str, ref: str) -> bool:
    encoded = urllib.parse.quote(path, safe="/")
    query = urllib.parse.urlencode({"ref": ref})
    result = request("GET", f"/repos/{full_name}/contents/{encoded}?{query}")
    if not isinstance(result, dict) or result.get("encoding") != "base64":
        return False
    try:
        content = base64.b64decode(result.get("content", "")).decode("utf-8")
    except (ValueError, UnicodeDecodeError):
        return False
    return bool(re.search(r"(?m)^\s*workflow_dispatch\s*:", content))


def main() -> int:
    if not TOKEN:
        print("GH_MONITOR_TOKEN não configurado.", file=sys.stderr)
        return 2

    full_name = os.environ["EVENT_REPOSITORY"].strip()
    event = os.environ.get("EVENT_NAME", "unknown").strip()
    action = os.environ.get("EVENT_ACTION", "").strip()
    ref = os.environ.get("EVENT_REF", "").strip()
    delivery = os.environ.get("EVENT_DELIVERY", "").strip()

    if full_name.count("/") != 1:
        print("Nome de repositório inválido.", file=sys.stderr)
        return 2

    owner, _ = full_name.split("/", 1)
    if owner.casefold() != OWNER.casefold():
        print(f"Repositório fora do proprietário permitido: {full_name}", file=sys.stderr)
        return 2

    repository = request("GET", f"/repos/{full_name}")
    if repository.get("archived") or repository.get("disabled"):
        print(f"Repositório arquivado ou desativado: {full_name}")
        return 0

    if event == "repository" and action == "created":
        if bootstrap_repository(full_name, repository):
            print(
                f"Evento processado: event={event}, action={action}, "
                f"delivery={delivery or 'n/a'}, repository={full_name}, "
                "bootstrap=created; o push do primeiro commit iniciará a auditoria."
            )
            return 0

    target_ref = ref
    if not target_ref:
        target_ref = repository.get("default_branch") or ""
    if target_ref.startswith("refs/heads/"):
        target_ref = target_ref.removeprefix("refs/heads/")
    if not target_ref:
        print(f"Sem branch de destino para {full_name}; nenhum workflow acionado.")
        return 0

    if not branch_exists(full_name, target_ref):
        default_branch = repository.get("default_branch") or ""
        if not default_branch or default_branch == target_ref:
            print(f"A branch '{target_ref}' não existe e não há branch padrão válida; nenhum workflow acionado.")
            return 0
        print(f"A branch '{target_ref}' não existe mais; usando a branch padrão '{default_branch}'.")
        target_ref = default_branch

    page = 1
    dispatched = 0
    while True:
        result = request(
            "GET",
            f"/repos/{full_name}/actions/workflows?{urllib.parse.urlencode({'per_page': 100, 'page': page})}",
        )
        workflows = result.get("workflows", []) if isinstance(result, dict) else []
        if not workflows:
            break

        for workflow in workflows:
            name = str(workflow.get("name", ""))
            path = str(workflow.get("path", ""))
            if workflow.get("state") != "active" or path in SKIP_PATHS:
                continue
            if not ELIGIBLE.search(name + " " + path):
                continue
            if not supports_dispatch(full_name, path, target_ref):
                continue
            workflow_id = int(workflow["id"])
            request(
                "POST",
                f"/repos/{full_name}/actions/workflows/{workflow_id}/dispatches",
                {"ref": target_ref},
            )
            dispatched += 1
            print(f"Acionado: {full_name} / {name} ({workflow_id})")

        if len(workflows) < 100:
            break
        page += 1

    print(
        f"Evento processado: event={event}, action={action or 'n/a'}, "
        f"delivery={delivery or 'n/a'}, repository={full_name}, "
        f"ref={target_ref}, workflows_dispatched={dispatched}"
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (GitHubError, KeyError, ValueError) as exc:
        print(str(exc), file=sys.stderr)
        raise SystemExit(1)
