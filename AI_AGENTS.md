# AI agent orchestration

This document defines the proposed multi-agent workflow for ColorDroid. It does not authorize agents to modify the repository, create worktrees, or perform Git operations by itself. The user's task-specific authorization always takes precedence.

## Coordinator

The Lead Coordinator is responsible for:
- Converting the approved task into bounded work packages.
- Identifying dependencies and shared-file conflicts.
- Assigning exact file ownership.
- Ensuring research tasks are read-only.
- Collecting worker reports and reconciling findings.
- Reviewing the integrated diff, tests, security and licensing.
- Producing one evidence-based completion report.

The coordinator must not silently expand scope.

## Specialist roles

| Agent | Responsibility | Default access |
|---|---|---|
| Research Agent | Droidmony, iDroid, Android and ColorOS feasibility research | Read-only |
| Android Agent | Kotlin, Compose, Android APIs and host app | Scoped write only when authorized |
| Runtime Agent | ARM64, ELF, syscall and process-isolation research | Read-only until feasibility gate |
| Graphics Agent | Mesa, PanVK, Zink, Mali and Vulkan analysis | Read-only until device evidence |
| Security Agent | Threat model, sandbox, Binder and permission review | Read-only review |
| License Agent | Provenance, SPDX, notices and redistribution review | Read-only review |
| Documentation Agent | README, roadmap, architecture and contributor docs | Scoped write when authorized |
| QA Agent | Test design, Pixel 8a validation and benchmarks | Test-only/scoped write when authorized |

## Parallelization rules

Parallelize only independent work. Before dispatch:
1. Define the objective and acceptance criteria.
2. List allowed and forbidden paths.
3. Assign one owner per writable file.
4. Mark dependencies and required evidence.
5. Specify whether the task is read-only or write-authorized.
6. Define the report format.

Do not have multiple agents edit the same file concurrently. Shared files are owned by the coordinator unless explicitly delegated.

## Worktree and branch policy

Use isolated worktrees only when the user explicitly authorizes their creation and the execution environment supports them. Never create, delete or modify worktrees or branches by default. No agent may stage, commit, push, merge, rebase, cherry-pick, tag or release without explicit authorization.

## Mandatory gates

- **Gate A — Research:** source links, versions, hardware evidence and uncertainty documented.
- **Gate B — Feasibility:** kernel/API/permission/licensing constraints understood before implementation.
- **Gate C — Design:** interfaces, ownership, threat model and tests approved.
- **Gate D — Implementation:** bounded changes with tests and review.
- **Gate E — Release:** provenance, license texts, security review, device test evidence and release notes complete.

Runtime, firmware and driver work must not skip Gates A–C.

## Worker completion report

Each worker returns:
- Assigned objective and paths
- Findings or changes
- Source links and exact revisions
- Commands/tests and outcomes
- License/security implications
- Known limitations and unanswered questions
- Confirmation of no out-of-scope modifications or Git operations

## Coordinator synthesis

The coordinator must distinguish:
- Verified facts
- Results observed on Pixel 8a
- Results observed only in emulators or other hardware
- Inferences
- Untested hypotheses
- Blockers

Conflicting results must be reported, not silently averaged or resolved by guesswork.
