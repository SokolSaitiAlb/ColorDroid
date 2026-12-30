# Initial device target: Google Pixel 8a

## Known target profile

The project owner has identified the Google Pixel 8a as the initial physical test device.

| Property | Reference value | Verification |
|---|---|---|
| SoC | Google Tensor G3 | Confirm on device |
| GPU | Arm Mali-G715 | Confirm renderer/driver string |
| RAM | 8 GB | Product specification |
| Storage | 128 GB | Product configuration |
| CPU ABI | ARM64 | Confirm via Android build properties |
| Android | Android 17 reported by owner | Capture exact build fingerprint and security patch |
| Kernel | Unknown | Capture `uname -a` and available kernel metadata |
| GPU driver | Unknown | Capture Vulkan/OpenGL driver information |

## Required baseline capture

Before graphics or runtime claims, record:
- Android version, build ID and security patch level.
- Kernel release and available config/interface information.
- Supported ABIs.
- GPU renderer and driver version.
- Vulkan version, extensions, limits and memory heaps.
- OpenGL ES version and extensions.
- Available storage and memory pressure.
- Bootloader/root state only if relevant and explicitly provided by the device owner.

Redact serial numbers, Android ID, account names, Wi-Fi identifiers, exact location and other personal identifiers before sharing logs.

## GPU compatibility warning

Pixel 8a uses an Arm Mali GPU, not Qualcomm Adreno. Mesa Turnip is not the expected backend. PanVK is a research candidate, but GPU family alone does not prove compatibility. The precise kernel driver, userspace ABI, memory management, synchronization and required Vulkan features must match.

## Test record template

- Date:
- Device:
- Android build:
- Kernel:
- GPU renderer:
- GPU driver:
- Vulkan version/extensions:
- App commit:
- Test command/build:
- Result:
- Logs (redacted):
- Known limitations:
