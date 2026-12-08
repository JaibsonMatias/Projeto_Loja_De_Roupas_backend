# GitHub repository monitor

This repository includes a scheduled monitor that checks repositories owned by the account every 15 minutes. It records each repository's last observed push timestamp and dispatches selected existing GitHub Actions workflows when a later change is detected.

## What it does

- Enumerates repositories accessible to the GitHub App installation for the owner.
- Ignores archived and disabled repositories.
- Establishes a baseline on its first run; it does not trigger every workflow on every repository during initial setup.
- Detects new repositories and later pushes to existing repositories.
- Dispatches active workflows whose name or path indicates quality, CI, tests, security, agents, orchestration, build, or DevOps, but only when the workflow declares `workflow_dispatch`.
- Persists monitoring state in GitHub Actions cache.
- Runs unit tests for the monitoring logic.

## Required GitHub App configuration

Create a GitHub App dedicated to this monitor and install it on the repositories that should be monitored. For account-wide monitoring, install it for all current repositories and configure the installation to include future repositories.

Grant only these repository permissions:

- Metadata: read (required by GitHub).
- Contents: read.
- Actions: write.

Do not grant Contents write, Administration, Secrets, or Pull requests write for this monitoring workflow. It only reads repository metadata and dispatches workflows. The target workflows retain their own permissions and approval rules.

Add these repository Actions secrets to the central repository:

- `MONITOR_APP_ID`: the GitHub App ID.
- `MONITOR_APP_PRIVATE_KEY`: the private key generated for that App.

The workflow creates short-lived installation tokens. Do not commit the private key or a personal access token.

## Activation

1. Create and install the GitHub App with the permissions above.
2. Add the two Actions secrets to this repository.
3. Confirm the App installation includes all repositories to monitor and future repositories.
4. Run **Actions → GitHub repository monitor → Run workflow** once to establish the baseline.
5. Subsequent scheduled runs check for repository additions and pushes.

A workflow can be dispatched only if it is active, matches the monitor's workflow-name/path filter, and declares `workflow_dispatch`. Add that trigger to a repository's quality/test/security/agent workflow when it should be callable by the monitor.

## Agent execution boundary

Files in `.github/agents/` are agent instructions, not executable GitHub Actions by themselves. This monitor invokes matching Actions workflows; it does not claim to start a Copilot or other LLM agent session. To execute an AI coding agent, configure a separate approved agent runtime/workflow and expose it through a narrowly scoped `workflow_dispatch` workflow. Keep code changes in branches and pull requests, require checks and human review, and never allow the monitor to merge or deploy unreviewed code.

## Operational notes

- The first run establishes a baseline and intentionally does not fan out workflows.
- New repositories are recorded when first observed. Their workflows are dispatched on a later push, after they have been added to the App installation and have eligible workflows.
- The cache is used as lightweight state storage. If it expires or is cleared, the monitor establishes a new baseline.
- GitHub Actions schedules can be delayed during high load. The monitor is periodic, not a real-time webhook receiver.
