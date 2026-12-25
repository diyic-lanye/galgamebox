# Text-fix compatibility launcher (Winlator)

These sources build the two binaries shipped under `app/src/main/assets/textfix/`:

- `gb_launcher.exe` — reads `wlcfg.txt` (UTF-8) next to itself, starts the target game exe
  suspended, injects `shim.dll` with `LoadLibraryW`, then resumes and waits. Original game
  files are never modified.
- `shim.dll` — rewrites the ntdll import slots of `kernelbase.dll` to the translation-patch
  trampolines so the patch's ntdll hooks take effect under Box64, where ntdll syscall stubs
  may already be translated by the dynarec.

## Build

Both binaries are built with Zig (tested with zig 0.13.0) in the repository root:

```sh
zig cc -target x86-windows-gnu -O2 -s -Wl,--subsystem,windows tools/textfix/gb_launcher.c -o app/src/main/assets/textfix/gb_launcher.exe
zig cc -target x86-windows-gnu -O2 -s -shared tools/textfix/shim.c -o app/src/main/assets/textfix/shim.dll
```

The PE timestamp makes byte-for-byte reproducibility dependent on the toolchain; verify the
checked-in assets against the hashes below.

## Checked-in assets (2026-12-23)

| File | Size | SHA-256 |
| --- | --- | --- |
| `app/src/main/assets/textfix/gb_launcher.exe` | 52736 | `41D7B7EBA86A07664B213A0C4E79EBC4DAEE91C9726468C5A7439724AB93D382` |
| `app/src/main/assets/textfix/shim.dll` | 197632 | `5FF99B74D5E951E5CC60C5D31F107CB886A26C342B190D9620E2616FD725298D` |

These files are first-party code written for this repository and are distributed under the
repository's GPL-2.0 license. They are not part of the game and contain no third-party game
assets. The shim is generic (it only resolves names present in the running process) but was
validated against `樱之诗` (`BGI.chs.exe`) under Winlator Wine 9.20 / Box64.

## Verification

Device evidence (Mi Pad 7S Pro, Android 15, Winlator container 4, Wine 9.20): after
`ExternalLaunchActivity` starts `gb_launcher.exe`, `shim_out.txt` reaches `total=16`, the
warning page advances to the Chinese title menu (`开始/读档/设置/退出`), and the story shows
`映入眼帘的尽是飞散的樱花。` with the Chinese toolbar.
