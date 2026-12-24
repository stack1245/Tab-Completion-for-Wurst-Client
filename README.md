# Wurst Client Tab Completion

Fabric client addon for **Wurst Client v7.58** (Minecraft `26.4` / `26.4.1`) that adds native Minecraft chat tab completion, argument suggestions, tooltips, and inline syntax usage hints for Wurst `.` commands.

## Features

- **Native Chat Integration**: Hooks directly into `CommandSuggestions` so `Tab`, `Up`/`Down`, `Enter`, mouse scroll/click, and inline ghost completion work just like vanilla `/` commands.
- **Full Command Coverage (All 52 Wurst v7.58 Commands + Dynamic Addon Discovery)**:
  - Command names (`.` -> all registered Wurst commands with description tooltips)
  - Hacks & Features (`.t`, `.toomanyhax`)
  - Settings & Values (`.setcheckbox`, `.setmode`, `.setslider`, `.setblock`, `.setcolor`, `.blocklist`, `.itemlist`, `.xray`) with automatic space-to-underscore (`_`) formatting
  - Keybinds with `;`-chained completion (`.bind`, `.unbind`, `.binds`)
  - Profiles (`.binds`, `.enabledhax`, `.settings`, `.toomanyhax`)
  - Online Players, Nearby Entities, Friends & Coordinates (`.addalt`, `.annoy`, `.copyitem`, `.friends`, `.follow`, `.goto`, `.invsee`, `.path`, `.protect`, `.rv`, `.tp`, `.excavate`)
  - Registry IDs with namespace-aware matching (`.give`, `.potion`, `.modify`, `.viewcomp`, `.setblock`, `.blocklist`, `.itemlist`, `.xray`)
  - Inline syntax hints for freeform/numeric commands (`.damage`, `.rename`, `.author`, `.say`, etc.)

## Requirements

- Minecraft `26.4` or `26.4.1`
- Fabric Loader `>=0.18.3`
- Fabric API `>=0.169.1`
- Java `25`
- Wurst Client `v7.58` (`Wurst-Client-v7.58-MC26.4.jar` or `Wurst-Client-v7.58-MC26.4.1.jar`)

## Build & Test

```powershell
# Run tests and build release JAR (default: MC 26.4.1)
.\gradlew.bat test releaseJar

# Verify against MC 26.4 as well
.\gradlew.bat -PtargetMinecraft=26.4 test jar
```

Built release JARs are output to `releases/wurst-tab-completion-1.0.0-fabric-mc26.4-26.4.1.jar`.
