# Contributing to ColorDroid

Thank you for considering a contribution. ColorDroid is an early-stage research project; correctness, reproducibility, security and license compliance are more important than adding features quickly.

## Before starting

1. Read [README.md](README.md), [ROADMAP.md](ROADMAP.md), [AGENTS.md](AGENTS.md), [AI_AGENTS.md](AI_AGENTS.md) and [THIRD_PARTY.md](THIRD_PARTY.md).
2. Search existing issues and pull requests.
3. For substantial work, open an issue describing the problem, proposed approach, affected modules and validation plan.
4. Wait for maintainer agreement before beginning large or cross-cutting changes.

## Contribution areas

- Research reports with reproducible evidence.
- Android application and original UI work.
- Runtime and compatibility experiments.
- Graphics/driver feasibility analysis.
- Security and isolation reviews.
- Device testing and benchmark reports.
- Documentation, accessibility and build tooling.

## Pull request requirements

A pull request should:

- Have one clear purpose and a descriptive title.
- Explain what changed, why it changed and what did not change.
- Link the related issue or roadmap item.
- Include tests or explain why tests are not applicable.
- Include Pixel 8a test details when device-specific behavior changes.
- Update documentation and changelog where appropriate.
- Preserve upstream copyright and license notices.
- Identify copied, generated, downloaded or modified third-party material.
- Include screenshots or logs only when safe and useful; redact personal data.
- Avoid unrelated formatting or generated-file churn.

## Code and documentation standards

- Prefer small, reviewable changes.
- Use Kotlin for Android application code and C/C++ only where native code is justified.
- Keep module boundaries explicit.
- Handle missing permissions, unavailable APIs and unsupported hardware gracefully.
- Do not assume Shizuku is installed or running.
- Do not use hidden APIs or privileged operations without documenting the exact requirement and fallback.
- Do not log secrets, tokens, personal data or sensitive device identifiers.
- Document tested Android build, device model, kernel and GPU driver for compatibility claims.
- Never describe an untested capability as supported.

## Third-party code and assets

Do not submit code, binaries, firmware, proprietary APKs, fonts, icons, screenshots or other assets unless their provenance and redistribution rights are clear. Every imported component must be reviewed and documented in [THIRD_PARTY.md](THIRD_PARTY.md), with the required license text under `licenses/`.

Do not copy ColorOS firmware or proprietary OPPO assets into this repository. A visual feature should use original assets or assets with documented permission and compatible licenses.

## Security-sensitive changes

Changes involving Binder, Shizuku, process execution, filesystem access, native loading, permissions, firmware or device bridges require a security rationale and tests. Do not weaken Android sandboxing or SELinux policy. Do not add code that bypasses user consent.

Report vulnerabilities privately as described in [SECURITY.md](SECURITY.md).

## Commit and review

Use concise, imperative commit messages, for example:

- `docs: clarify Pixel 8a feasibility requirements`
- `app: add device capability diagnostics`
- `runtime: add ELF parser tests`

Maintainers may request revisions, additional evidence or changes to scope. A pull request is merged only after review and required checks pass.

## Contributor recognition

Accepted contributions are credited through GitHub's contribution history and, where appropriate, release notes or acknowledgements. Add your preferred public name/handle in the pull request if you want explicit credit. Do not include private contact details.

## License of contributions

Unless a pull request explicitly states otherwise and the maintainer agrees, contributions to original ColorDroid work are submitted under Apache License 2.0, consistent with the repository's [LICENSE](LICENSE). Third-party code remains under its original license; this policy does not relicense it.
