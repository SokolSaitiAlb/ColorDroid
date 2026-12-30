# Third-party software, data and assets

This file is a **provenance register**, not a blanket permission to copy or redistribute listed projects. ColorDroid is currently in its documentation/foundation stage. No third-party source code, firmware, APK, binary driver, font, icon set or proprietary asset is intentionally vendored by this initial commit.

Before importing, building, linking, modifying or distributing any external component, contributors MUST record the exact upstream URL, revision, files, copyright notices, license text, modifications, build-time retrieval method and redistribution obligations. A repository-level license does not override component licenses.

## Research references

| Project / source | Upstream | Intended research relevance | Current status |
|---|---|---|---|
| Droidmony | https://github.com/NarYuki/Droidmony | Runtime architecture, Android integration, graphics and third-party notice practices | Reference only; no code copied |
| Droidmony v0.2.0 | https://github.com/NarYuki/Droidmony/releases/tag/v0.2.0 | Versioned implementation reference | Reference only |
| Droidmony notices | https://github.com/NarYuki/Droidmony/blob/main/THIRD_PARTY.md | Component-level provenance and license audit example | Read before any reuse |
| Mesa | https://gitlab.freedesktop.org/mesa/mesa | Vulkan/OpenGL userspace graphics stack; PanVK and Zink research | Reference only; exact component licenses vary |
| panvk-kbase-android | https://github.com/zenithblue-oss/panvk-kbase-android | PanVK / Arm kernel-driver integration research | Compatibility and license scope require audit |
| OpenHarmony | https://gitee.com/openharmony | Selected audio, HUKS/PIN and related implementation references | No code copied; identify exact repository and file license before reuse |
| Shizuku API | https://github.com/RikkaApps/Shizuku-API | Optional Android privileged API bridge | Reference only; verify current version and license before dependency adoption |
| Shizuku fork | https://github.com/HSSkyBoy/Shizuku | Additional fork supplied as a research reference | Fork delta, upstream lineage and license require review |

## Important license distinctions

- Droidmony's own repository declares AGPL-3.0. Its own `THIRD_PARTY.md` separately identifies components and their respective licenses. Do not assume all Droidmony files share one license.
- Mesa is a collection of components with differing license notices. Inspect the exact source files and bundled license material for the selected revision.
- PanVK, kernel-driver declarations, patches and helper code may have different copyright and license terms. Inspect exact files, not only the repository's top-level license.
- OpenHarmony contains multiple repositories and components. Do not infer the license of a file from the umbrella project's name.
- Shizuku's API/library license is distinct from the license of any fork or app. Verify the exact artifact and version being used.
- Android platform/API usage does not grant rights to proprietary OPPO ColorOS code or assets.

## Import checklist

For every dependency or copied file, add a row with:

1. Component and purpose.
2. Canonical upstream URL.
3. Exact commit SHA, release tag and download date.
4. File paths included and whether source or binary is distributed.
5. Copyright holder(s).
6. SPDX identifier and full license text path under `licenses/`.
7. Required NOTICE/attribution and modification notices.
8. Source-offer, corresponding-source, patent, trademark and redistribution obligations, if applicable.
9. Local modifications and patch location.
10. Reviewer and review date.

Do not merge third-party code until this checklist is complete and the project maintainer has reviewed compatibility with ColorDroid's distribution model.

## Firmware and proprietary material policy

The `firmware/` directory is for documentation, hashes, compatibility metadata and user-facing import policy only. Do not commit OPPO/OnePlus firmware images, proprietary APKs, vendor blobs, private keys, certificates, credentials or extracted system partitions. A user being able to download firmware does not automatically grant redistribution rights.

Any future firmware-import feature requires a separate legal, security and technical design review. ColorDroid must not download proprietary firmware from unofficial mirrors or silently extract a user's device image.

## License files

Only add license texts that correspond to components actually included or distributed. Do not populate `licenses/` with guessed or generic notices. Keep upstream license text unmodified except where the license permits explanatory annotations; store project-specific notes separately.
