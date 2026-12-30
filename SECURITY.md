# Security policy

## Supported versions

ColorDroid is pre-alpha. There are currently no stable releases and no security-support guarantees. Security reports are still welcome.

## Reporting a vulnerability

Please do not publish exploitable details in public GitHub issues or discussions.

Use GitHub's **Report a vulnerability** / private vulnerability reporting feature for this repository if available. If private reporting is unavailable, contact the repository owner through a verified contact method listed on the GitHub profile and request a private channel. Do not attach secrets, personal data or production credentials.

Include:
- A concise description and impact.
- Affected commit, version, device and Android build.
- Reproduction steps or a minimal proof of concept.
- Logs with tokens, identifiers and personal data removed.
- Any known mitigations.

We will acknowledge reports when practical, investigate, and coordinate disclosure with the reporter. Do not test against devices or accounts you do not own or have permission to assess.

## Security-sensitive areas

The project considers the following high-risk:
- Binder and Shizuku service boundaries.
- Native library loading and ELF parsing.
- Process execution and filesystem isolation.
- User-supplied archives, images and firmware metadata.
- ADB authorization and permission state.
- Graphics drivers and native code.
- Logs, crash reports and diagnostic exports.

## Security design principles

- Least privilege and explicit user consent.
- No root requirement and no privilege escalation.
- No bypass of SELinux or Android application sandbox.
- Validate untrusted input and archive paths.
- Avoid shell command construction from untrusted strings.
- Keep secrets and signing material out of source control.
- Fail closed when authorization or capability checks fail.
- Document threat assumptions and residual risks.
