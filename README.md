# Tab Completion for Wurst Client

[![Release](https://img.shields.io/github/v/release/stack1245/Tab-Completion-for-Wurst-Client)](https://github.com/stack1245/Tab-Completion-for-Wurst-Client/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.4%20%7C%2026.4.1-62B47A)](https://github.com/stack1245/Tab-Completion-for-Wurst-Client/releases/latest)
[![Loader](https://img.shields.io/badge/Loader-Fabric-DBD0B4)](https://fabricmc.net/)
[![Wurst](https://img.shields.io/badge/Wurst%20Client-v7.58-orange)](https://github.com/Wurst-Imperium/Wurst7)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue)](https://www.gnu.org/licenses/gpl-3.0.txt)

Client-side Fabric addon for **Wurst Client** (`v7.58`, Minecraft `26.4` / `26.4.1`) that adds native Minecraft chat **tab completion**, argument autocomplete, tooltips, and inline syntax hints for Wurst `.` commands.

## Features

- **Native Minecraft Chat UX**: Hooks into `CommandSuggestions` so `Tab`, `Up`/`Down`, `Enter`, mouse scroll/click, and inline ghost completion behave just like vanilla `/` commands.
- **Full Coverage for All 52 Wurst v7.58 Commands (+ Future/Addon Commands)**:
  - Command names (`.` -> all registered Wurst commands with description tooltips)
  - Hacks & Features (`.t`, `.toomanyhax`)
  - Settings & Values (`.setcheckbox`, `.setmode`, `.setslider`, `.setblock`, `.setcolor`, `.blocklist`, `.itemlist`, `.xray`) with automatic space-to-underscore (`_`) formatting
  - Keybinds with `;`-chained completion (`.bind`, `.unbind`, `.binds`)
  - Profiles (`.binds`, `.enabledhax`, `.settings`, `.toomanyhax`)
  - Online Players, Nearby Entities, Friends & Coordinates (`.addalt`, `.annoy`, `.copyitem`, `.friends`, `.follow`, `.goto`, `.invsee`, `.path`, `.protect`, `.rv`, `.tp`, `.excavate`)
  - Namespace-aware Minecraft Registry IDs (`.give`, `.potion`, `.modify`, `.viewcomp`, `.setblock`, `.blocklist`, `.itemlist`, `.xray`)
  - Inline syntax hints for freeform/numeric commands (`.damage`, `.rename`, `.author`, `.say`, etc.)

## Installation

1. Install **Fabric Loader** (`>=0.18.3`), **Fabric API** (`>=0.169.1`), and **Wurst Client v7.58** for Minecraft `26.4` or `26.4.1` (Java `25`).
2. Download `tab-completion-for-wurst-client-1.0.0-fabric-mc26.4-26.4.1.jar` from [Releases](https://github.com/stack1245/Tab-Completion-for-Wurst-Client/releases/latest).
3. Place the JAR into your `.minecraft/mods` folder alongside Wurst Client.

## Build & Test

```powershell
# Run tests and build release JAR (default: MC 26.4.1)
.\gradlew.bat test releaseJar

# Verify against MC 26.4 as well
.\gradlew.bat '-PtargetMinecraft=26.4' test jar
```

Built release JARs are output to `releases/tab-completion-for-wurst-client-1.0.0-fabric-mc26.4-26.4.1.jar`.
