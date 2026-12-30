# Agent instructions for ColorDroid

These instructions apply to human contributors and automated coding agents working in this repository. Follow the most restrictive applicable instruction.

## Project truth

- ColorDroid is at the documentation/foundation and feasibility stage.
- No working ColorOS port, runtime, container, GPU driver integration or installable APK is implied by the repository structure.
- Keep the ColorOS-inspired application track separate from the experimental userspace-runtime track.
- Never claim full ColorOS, OPPO framework, firmware or hardware compatibility without reproducible evidence.
- The initial reference device is Google Pixel 8a (Tensor G3, Mali-G715, 8 GB RAM, 128 GB storage); verify actual device/build properties rather than assuming them.

## Mandatory workflow

1. Inspect the repository, current branch, working tree and relevant files before proposing changes.
2. Start with a read-only audit when requirements or implementation state are unclear.
3. State assumptions, affected paths, risks, dependencies and validation plan.
4. Make the smallest scoped change.
5. Run relevant tests and report exact commands/results. Never claim tests passed if they were not run.
6. Review the final diff for unrelated edits, secrets, generated artifacts and license issues.
7. Report changed files, behavior, limitations, test evidence and unresolved risks.

## Git safety

Unless the user explicitly authorizes the exact operation:

- Do not commit, push, merge, rebase, cherry-pick, tag or release.
- Do not create, delete or switch branches.
- Do not create, modify or delete Git worktrees.
- Do not stage files.
- Do not run destructive commands such as `reset --hard`, `clean`, forced checkout or force-push.
- Do not alter remotes, repository settings, branch protection or secrets.

## Scope and ownership

- Respect task-specific file ownership and module boundaries.
- Do not modify unrelated modules to make a task appear complete.
- Do not introduce placeholder implementations that return success without doing work.
- Empty directories may contain `.gitkeep`; do not treat that as an implementation.
- Ask for clarification if a requested change conflicts with these rules or has unclear authorization.

## Android and security constraints

- No root requirement and no traditional VM are project goals, not guaranteed technical capabilities.
- Shizuku provides only the operations allowed by its service identity and Android version. It is optional and must fail safely when unavailable.
- Never bypass permission prompts, SELinux, Android sandboxing, signature checks or access controls.
- Do not execute untrusted firmware, binaries or scripts.
- Treat external archives, firmware and user-provided images as untrusted input.
- Avoid hidden APIs unless separately justified, documented and reviewed.
- Do not store credentials, signing keys, tokens or personal data in the repository.

## Graphics and drivers

- Turnip is for Qualcomm Adreno; do not present it as the Pixel 8a GPU driver.
- Pixel 8a uses Arm Mali-G715. PanVK feasibility depends on the exact kernel driver, UAPI, memory-sharing and Vulkan requirements.
- Do not assume panvk-kbase-android works on Tensor G3.
- Do not patch or replace the host kernel as part of a no-root application task.

## Licensing and provenance

- Read [THIRD_PARTY.md](THIRD_PARTY.md) before adding external code or assets.
- Record exact upstream commit/tag, file paths, copyright, SPDX identifier, license text and modifications.
- Never infer the license of a file from the repository's top-level license alone.
- Do not bundle proprietary OPPO firmware, APKs, keys, certificates or assets without explicit redistribution rights.
- Do not remove or rewrite upstream notices.

## Documentation language

Repository documentation, code comments and technical reports should be written in clear English. Distinguish verified facts, hypotheses, experiments and future plans.

## Completion report

Every agent task report must include:
- Summary
- Files changed
- Evidence and commands run
- Tests passed/failed/not run
- Security and license impact
- Remaining risks
- Explicit statement that no unauthorized Git operations were performed
