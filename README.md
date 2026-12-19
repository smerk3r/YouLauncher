# YouLauncher

Windows Minecraft launcher application written in **Java 21 + JavaFX**. Minecraft itself is not bundled or rewritten: the launcher is a separate application.

## Features
- JavaFX desktop interface with Minecraft, Packs, Mods, Shaders, Accounts and Settings sections
- Saved game version, local profile and folder settings
- **Default** Fabric optimization pack installer powered by the Modrinth API
- Default pack installs compatible releases of Sodium, Lithium, FerriteCore, ImmediatelyFast, EntityCulling and Fabric API for the selected Minecraft version
- Pack downloads are staged before being copied into the mods folder; files not managed by YouLauncher are not overwritten
- Windows installer workflow creates `YouLauncher-Setup.exe`

## Current limitations
- The Default pack installs JAR files into the selected `mods` folder. Fabric Loader must already be installed separately.
- Minecraft download/launch, Fabric Loader installation and Ely.by OAuth are not connected yet.
- **SU35CLIENT is intentionally omitted from the first Default pack release**, as requested. It is planned for later pack updates once its official downloadable JAR is published and its supported Minecraft versions are confirmed.
- The current launcher version does not claim a guaranteed FPS increase; results depend on the PC, game settings and world.

## Build
Install JDK 21 and Maven, then run:

```powershell
mvn -B clean javafx:jlink
```

The self-contained Java runtime image is generated under `target/YouLauncher`.
