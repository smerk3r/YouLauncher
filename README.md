# YouLauncher

Windows Minecraft launcher application written in **Java 21 + JavaFX**. Minecraft itself is not rewritten or bundled: the launcher is a separate application.

## Current UI foundation
- JavaFX desktop interface with Minecraft, Mods, Shaders, Accounts and Settings sections
- Version and local profile selectors
- Persistent settings and selected account
- Folder selection for game, mods and shader packs
- Ely.by button opens the official site; OAuth is not yet implemented
- Windows installer workflow creates `YouLauncher-Setup.exe`

## Build
Install JDK 21 and Maven, then run:

```powershell
mvn clean javafx:jlink
```

The self-contained Java runtime image is generated under `target/YouLauncher`.

## Important
The current version is the launcher UI foundation. Minecraft downloading/launching, Fabric/Forge installation, Modrinth integration and Ely.by OAuth still need implementation. The app does not contain Minecraft game files or replace its engine.
