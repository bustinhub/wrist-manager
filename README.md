# Quest Wrist Manager

Rootless Android launcher and local wrist-menu preview for Quest. This prototype launches a user-selected game package using normal Android intents. It does not inject code, render inside another game, or request privileged permissions. The separate Unity source requires integration into an authorized Unity project.

## Build
Open Actions, select Build Quest launcher APK, and run the workflow. Download the QuestWristManager artifact and extract the APK. The APK is debug-signed and not tested on Quest hardware.

## Install
Use a supported Quest sideloading method with Developer Mode enabled. Enter the package name of your authorized offline build in the launcher.
