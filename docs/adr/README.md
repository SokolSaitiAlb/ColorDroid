# Architecture Decision Records

Store material architecture decisions in this directory.

Use sequential filenames such as `0001-android-host-architecture.md`. Each record should include:
- Status: proposed, accepted, superseded or rejected.
- Context and problem.
- Decision.
- Alternatives considered.
- Consequences and risks.
- Evidence and references.
- Date and decision owner.

Do not record an unreviewed proposal as an accepted decision.

## Accepted decisions

- [ADR-0001: Product Direction - No-Root APK First, Deeper Platform Research Later](0001-product-direction-no-root-first.md) - establishes the approved delivery sequence: ship and validate the no-root Android experience before deeper platform-integration research.
- [ADR-0002: Application Identity - com.albkestrel.Coloros applicationId, unchanged namespace](0002-application-identity-coloros.md) - records the owner-specified published identity with the ARCH-25 impact analysis and the deliberate namespace/applicationId split.

## Referenced-but-nonexistent decision numbers

Early phase reports referenced "ADR-003" (widget hosting) which was never written; widget hosting is documented as a deferred follow-up in the program register (`docs/audit/MASTER_BLOCKERS_REGISTER.md`), not as an ADR. Do not cite ADR-003.
