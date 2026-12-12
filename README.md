# Curios API — Minecraft 26.4 (NeoForge)

> **Version:** `18.0.0+26.4` · **Minecraft:** `26.4` · **NeoForge:** `26.4.0.16-beta+` · **Java:** `25`

## Overview

**Curios API** is a flexible, data-driven accessory and equipment slot framework for Minecraft and NeoForge. It provides mod developers with a unified API and inventory UI for adding custom wearable slots (rings, necklaces, charms, belts, capes, and more), while giving players and modpack authors full control over slot counts, layouts, cosmetics, and visibility.

This repository contains the **Minecraft 26.4 / NeoForge 26.4** port updated directly from the original Curios source by **C4** (`TheIllusiveC4`), fully migrated to Java 25, NeoForge 26.4 APIs, and Minecraft 26.4 UI/registry/pack changes.

---

## Requirements

| Dependency | Version |
| :--- | :--- |
| **Minecraft** | `26.4` |
| **NeoForge** | `26.4.0.16-beta` or newer (`[26.4.0.16-beta,27)`) |
| **Java** | JDK `25` (required by Minecraft 26.4 & Gradle 9.6.1) |
| **Gradle** | `9.6.1` (included via wrapper) |

---

## Features

- **Unified Accessory & Equipment System:** Mods share common slot identifiers (`ring`, `necklace`, `charm`, etc.) so items from different mods work seamlessly together without duplicate GUIs.
- **Data-Driven Slots & Entities:** Slots and entity assignments are configured via datapacks (`data/curios/curios/slots/` and `data/curios/curios/entities/`).
- **Vanilla Tag Integration:** Assign any item to one or more Curios slot types using standard Minecraft item tags (`data/curios/tags/item/<slot>.json`).
- **Built-In Curios Inventory GUI:** Accessible from the Survival Inventory, Creative Survival Inventory tab, or directly via keybind (`G` by default). Includes cosmetic slot layers, per-slot render visibility toggles, and multi-page pagination when many slots are active.
- **Right-Click Quick-Equip:** Items implementing `ICurioItem#canEquipFromUse` can be equipped straight into an open Curios slot by right-clicking.
- **Full Vanilla Mechanics Integration:** Supports Mending, Curses (Binding/Vanishing), Fortune, Looting, attribute modifiers, and entity equipment rendering layers.
- **Built-In Admin Commands:** Full `/curios` command suite for inspecting and modifying slots on players and entities.

### Built-In Slot Types

Curios ships with 11 standard slot definitions ready to be enabled by mods or datapacks:

`back` · `belt` · `body` · `bracelet` · `charm` · `curio` · `feet` · `hands` · `head` · `necklace` · `ring`

---

## Controls & Usage

- **Open Curios GUI (In-Game):** Press **`G`** (configurable under *Options → Controls → Key Binds → Curios*).
- **Open Curios GUI (From Inventory):** Click the **Curios star button** on the player portrait inside the Survival Inventory or the Creative Survival Inventory tab, or press **`G`** while the Survival/Creative Inventory tab is open.
- **Toggle Cosmetics:** Click the cosmetic tab button above the Curios panel (when cosmetic slots are enabled).
- **Toggle Item Rendering:** Click the small eye toggle in the top-right corner of any Curio slot.
- **Switch Pages:** Use the page arrows or scroll with the mouse wheel over the Curios panel when slots span multiple pages.

---

## Commands

Requires operator permissions (`PermissionProviderCheck` / NeoForge 26.4 command permissions):

| Command | Description |
| :--- | :--- |
| `/curios list` | Lists all registered Curios slot types |
| `/curios add <slot> <player> [amount]` | Adds extra slots of a given type to a player |
| `/curios remove <slot> <player> [amount]` | Removes slots of a given type from a player |
| `/curios set <slot> <player> [amount]` | Sets the exact slot count of a given type |
| `/curios replace <slot> <index> <player> with <item> [count]` | Replaces the item in a specific Curio slot |
| `/curios clear <player> [slot]` | Clears equipped Curios items for a player |
| `/curios drop <player> [slot]` | Drops equipped Curios items for a player |
| `/curios reset <player>` | Resets a player's Curios inventory to defaults |

---

## Configuration

Curios registers three NeoForge 26.4 configuration files:

1. **Client Config (`curios-client.toml` — `ModConfig.Type.CLIENT`):**
   - `renderCurios`: Toggle rendering of equipped Curios on entities.
   - `enableButton`: Show/hide the Curios GUI button in the inventory screen.
   - `buttonCorner`, `buttonXOffset`, `buttonYOffset`, `creativeButtonXOffset`, `creativeButtonYOffset`: Customize button placement.
2. **Local Config (`curios-local.toml` — `ModConfig.Type.LOCAL`):**
   - `slots`: Optional list of slot override declarations (e.g., `id=ring;size=2`).
3. **Synced Server Config (`curios-synced.toml` — `ModConfig.Type.SYNCED`):**
   - `keepCurios`: Controls drop behavior on death (`DEFAULT`, `ON`, `OFF`).
   - `minimumColumns`, `maxSlotsPerPage`: Controls Curios GUI grid layout and pagination.

---

## Adding Curios to Your Mod Project

### Using Maven Local (for this 26.4 Build)

First publish Curios to your local Maven repository (`~/.m2/repository`):

```bash
# Windows (PowerShell / CMD)
.\gradlew.bat build publishToMavenLocal

# Linux / macOS
./gradlew build publishToMavenLocal
```

Then declare `mavenLocal()` and the Curios dependency in your mod's `build.gradle`:

```groovy
repositories {
    mavenLocal()
    maven {
        name = "Curios"
        url = uri("https://maven.theillusivec4.top/")
    }
}

dependencies {
    implementation "top.theillusivec4.curios:curios-neoforge:18.0.0+26.4"
}
```

### Assigning an Item to a Slot via Tag

Create `src/main/resources/data/curios/tags/item/ring.json`:

```json
{
  "replace": false,
  "values": [
    "yourmod:your_ring_item"
  ]
}
```

### Official Documentation

- [Latest Curios Documentation](https://docs.illusivesoulworks.com/category/curios)
- [Original Repository (TheIllusiveC4/Curios)](https://github.com/TheIllusiveC4/Curios)

---

## Building from Source

Ensure **JDK 25** is installed and active (`java -version`).

```bash
# Windows
.\gradlew.bat build publishToMavenLocal

# Linux / macOS
./gradlew build publishToMavenLocal
```

The compiled mod JAR is generated in:

```text
build/libs/curios-neoforge-18.0.0+26.4.jar
```

Copy this JAR into your Minecraft `26.4` NeoForge instance's `mods/` folder.

---

## Minecraft 26.4 / NeoForge 26.4 Migration Highlights

- Updated Gradle wrapper to **Gradle 9.6.1**, ModDevGradle `2.0.150`, Java `25`, and NeoForge `26.4.0.16-beta`.
- Migrated command permissions in `CuriosCommand` to Minecraft 26.4's `PermissionProviderCheck` (fixing `UnsupportedOperationException` in `CommandBox`).
- Updated menu screen registration to `DependentDeferredRegister.createMenuScreens(...)` and `GuiGraphicsExtractor` / `GuiPipeline` rendering APIs.
- Added `ScreenEvent.MouseButtonPressed.Pre` dispatch in `CuriosScreenEvents` so Minecraft 26.4's `SlotGroup(EQUIPMENT)` bounding box no longer intercepts clicks on `CuriosButton`, `RenderButton`, `CosmeticButton`, or `PageButton`.
- Made `slotsTooltip` in `CuriosClientEvents` mutable (`ArrayList`) so addons modifying slot tooltips cannot trigger `UnsupportedOperationException`.
- Replaced all deprecated `ModConfigSpec.defineList(...)` and Gradle APIs; updated `pack.mcmeta` to MC 26.4 `min_format: 104` / `max_format: 129`; added `--enable-native-access=ALL-UNNAMED` to `gradle.properties`, `gradlew`, and `gradlew.bat`.

---

## License

Curios API is licensed under the **GNU Lesser General Public License v3.0 or later (`LGPL-3.0-or-later`)**. Original author: **C4 (TheIllusiveC4)**.
