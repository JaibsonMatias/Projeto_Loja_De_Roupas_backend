#!/usr/bin/env python3
"""Dispatch eligible repository workflows for a verified GitHub webhook event."""

from __future__ import annotations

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
ELIGIBLE = re.compile(r"(quality|ci|test|security|agent|orchestrat|build|devops|audit)", re.I)
SKIP_PATHS = {".github/workflows/github-webhook-event.yml"}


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


def supports_dispatch(full_name: str, path: str, ref: str) -> bool:
    encoded = urllib.parse.quote(path, safe="/")
    query = urllib.parse.urlencode({"ref": ref})
    result = request("GET", f"/repos/{full_name}/contents/{encoded}?{query}")
    import base64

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
