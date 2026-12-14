# YouLauncher

Native Windows Minecraft launcher prototype with a purple glass-inspired interface.

## Current foundation
- Minecraft version and local profile selectors
- Mods and shader folder selection
- Account manager foundation (offline profile)
- Settings for game directory and RAM
- Persistent settings
- GitHub Actions Windows build

## Build locally
Install the stable Rust toolchain, then run:

```powershell
cargo build --release
```

The executable is created at `target/release/youlauncher.exe`.

## Development roadmap
- Minecraft version manifest download and profile installation
- Fabric / Forge / NeoForge installation
- Modrinth mod and shader-pack catalog
- Microsoft account authentication using an approved OAuth application
- Per-account game directories and profile isolation
- Windows installer, desktop shortcut, and Programs and Features uninstaller

This project does not distribute Minecraft game files. Users must provide a valid Minecraft account and game entitlement for supported online play.
