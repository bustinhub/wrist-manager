# Quest Wrist Manager v0.1.4 — experimental LemonLoader setup

This rootless Android launcher opens a user-selected authorized offline game and provides a handoff to the upstream LemonLoader installer. It exports a separate, experimental blank-menu MelonMod DLL. It does not patch, inject into, or uninstall games automatically.

## Use
1. Back up the offline game's saves and any OBBs. LemonLoader's on-device installation can remove all app data. Do not patch any game without permission or bypass platform protection.
2. Select your offline build in the launcher. Check compatibility.
3. Open/install the official LemonLoader 0.6.5.1 installer using the launcher button, and follow upstream instructions for an authorized compatible game: https://github.com/LemonLoader/MelonLoader/wiki/Installation
4. After the loader initializes successfully, export BlankWristMenu.dll to the loader's Mods directory for that game, using the file picker or a file manager. Alternatively download the DLL from this repository's release.
5. Launch the prepared game. Press the left primary controller button (X) to show or hide the blank panel. The experimental mod uses generic Unity XR APIs through the loader; missing XR methods, incompatible runtimes, or tracking origins can prevent it from working. No game-specific hooks or gameplay modifications.

Upstream loader releases: https://github.com/LemonLoader/MelonLoader/releases/tag/0.6.5.1
The mod is compiled against the upstream net8 loader DLL. The loader itself is not embedded or redistributed. The launcher is debug-signed, uses a distinct Android package ID from previous builds, and does not request privileged permissions. Hardware testing and compatibility with any particular game remain unverified.

## Build
GitHub Actions builds the mod DLL and the Android launcher, embeds the mod as an exportable asset, checks the APK signature, and publishes the APK and DLL separately.
