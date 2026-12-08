# GitHub repository monitor

This repository includes a scheduled monitor that checks repositories owned by the account every 15 minutes. It records each repository's last observed push timestamp and dispatches selected existing GitHub Actions workflows when a later change is detected.

## What it does

- Lists repositories visible to the authenticated GitHub account, including private repositories allowed by the token, using paginated API requests.
- Ignores repositories owned by other accounts, archived repositories, and disabled repositories.
- Establishes a baseline on its first run; it does not trigger every workflow on every repository during initial setup.
- Detects new repositories and later pushes to existing repositories.
- Lists workflows across all API pages, then dispatches active workflows whose name or path indicates quality, CI, tests, security, agents, orchestration, build, or DevOps, but only when the workflow declares `workflow_dispatch`.
- Persists monitoring state in GitHub Actions cache.
- Runs unit tests for the monitoring logic, including multi-page workflow discovery.

## Required Personal Access Token

Use a **fine-grained Personal Access Token** owned by the GitHub account whose repositories should be monitored. No GitHub App, App ID, or private key is required.

Create it at https://github.com/settings/personal-access-tokens/new with:

- Resource owner: the account that owns the repositories.
- Repository access: **All repositories** (so repositories added later can also be included).
- Repository permissions:
  - Metadata: read-only.
  - Contents: read-only.
  - Actions: read and write.

Do not grant Administration, Contents write, Secrets, or Pull requests write. The token is used only to list repositories, read workflow files, and dispatch workflows.

Add one repository Actions secret to the central repository:

- `GH_MONITOR_TOKEN`: the fine-grained token value.

Never commit the token or paste it into source files, issues, or chat. If it is exposed, revoke it and create a replacement.

## Activation

1. Create the fine-grained token with the permissions above.
2. Add it as the `GH_MONITOR_TOKEN` Actions secret in this repository.
3. Confirm the token's resource owner and repository access cover the repositories to monitor.
4. Run **Actions → GitHub repository monitor → Run workflow** once to establish the baseline.
5. Subsequent scheduled runs check for repository additions and pushes.

A workflow can be dispatched only if it is active, matches the monitor's workflow-name/path filter, and declares `workflow_dispatch`. Add that trigger to a repository's quality/test/security/agent workflow when it should be callable by the monitor.

## Agent execution boundary

Files in `.github/agents/` are agent instructions, not executable GitHub Actions by themselves. This monitor invokes matching Actions workflows; it does not claim to start a Copilot or other LLM agent session. To execute an AI coding agent, configure a separate approved agent runtime/workflow and expose it through a narrowly scoped `workflow_dispatch` workflow. Keep code changes in branches and pull requests, require checks and human review, and never allow the monitor to merge or deploy unreviewed code.

## Operational notes

- The first run establishes a baseline and intentionally does not fan out workflows.
- New repositories are recorded when first observed. Their workflows are dispatched on a later push, after the token can access them and they have eligible workflows.
- The cache is used as lightweight state storage. If it expires or is cleared, the monitor establishes a new baseline.
- GitHub Actions schedules can be delayed during high load. The monitor is periodic, not a real-time webhook receiver.

## AI agent review

The repository also includes `.github/workflows/ai-agent-review.yml`. The repository monitor can dispatch it after detecting a push because its name matches the agent workflow filter and it declares `workflow_dispatch`. It runs GitHub Copilot CLI with the built-in `GITHUB_TOKEN` and the `copilot-requests: write` permission, then publishes a read-only review in the Actions run summary. It does not edit code, create branches, open or merge pull requests, or deploy. Copilot CLI availability and any organization policy restrictions still apply. See the [GitHub documentation](https://docs.github.com/en/copilot/how-tos/copilot-cli/use-copilot-cli-in-actions).
