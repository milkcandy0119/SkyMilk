# Better Inventory

English | [繁體中文](README.md)

A client-side Fabric mod for Minecraft: Java Edition 26.3 with customizable inventory shortcuts, slot locking, and quick swaps.

## Screenshots

**Inventory shortcuts**

![Shortcut buttons beside the inventory](docs/screenshots/inventory.png)

**Edit mode and available slots**

![Inventory shortcut edit mode](docs/screenshots/edit-mode.png)

**Shortcut editor**

![Shortcut name, icon, and command editor](docs/screenshots/shortcut-editor.png)

**Command suggestions**

![Command completion suggestions](docs/screenshots/command-suggestions.png)

**SkyBlock item search**

![Searching SkyBlock items by name](docs/screenshots/item-search.png)

## Download and installation

1. Download the latest `better-inventory-<version>.jar` from [Releases](https://github.com/milkcandy0119/inventory-button/releases). Do not use the `-sources.jar` file.
2. Install Minecraft: Java Edition 26.3, Fabric Loader 0.20.1 or newer, and [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3.
3. Place the mod JAR and Fabric API in the launcher's instance `mods` folder. In Prism Launcher, you can add them under **Edit → Mods**.
4. Launch the Fabric 26.3 profile. When updating, remove the old mod JAR first.

## Usage

- Open your inventory and click **Edit** at the lower left to reveal 32 shortcut slots in two columns on each side.
- Left-click an empty slot to add a shortcut or an existing shortcut to edit it. Right-click to delete a shortcut after confirmation. Drag shortcuts to move or swap them; the icon follows the cursor as a preview.
- Enter a name, item ID, and command beginning with `/`, then click **Save & Done**. Press Esc to discard unsaved changes.
- The command and item fields show suggestions that can be selected using the arrow keys, Tab, Enter, or the mouse. Available command suggestions depend on the server.
- Use the tooltip mode button above the left-hand shortcut slots to show the name, command, or both. Settings are saved in the instance's `config/skyblock-shortcuts.json`.

Icons support Minecraft item IDs and SkyBlock item IDs found in your inventory. If another SkyBlock mod provides `skyblock-repo-cache/items.min.json` in the instance, you can also search that local catalog by SkyBlock item name or ID. Without it, searches are limited to registered Minecraft items and items in your inventory.

You can also enter `username:Notch` in the icon field to use that player's head. Minecraft loads the skin; a default head may appear while it loads or if the profile cannot be retrieved. Invalid username formats show a barrier icon.

### Slot locking and binding

Hover an occupied player-inventory slot and tap `L` to lock or unlock it; a locked slot shows a small red pixel padlock in its upper-right corner. Change the key under **Controls → Better Inventory**. Locking, unlocking, and unlinking play feedback sounds.

Locking, blocking movement and dropping, and unlocking have been tested in an isolated single-player world. Slot binding and swapping have not yet been tested end to end, and Hypixel and other-mod compatibility have not been verified.

Hold `L` and move from one slot to another, then release to bind them. One slot must be in the hotbar; the other may be in the main inventory or a vanilla armor slot. Each linked pair has its own outline color. Shift-left-click either linked slot to send a single vanilla hotbar swap action. A slot can be locked or linked, not both: unlock slots before linking them, or tap `L` on either linked slot to unlink it. The cursor must be empty and the armor slot must accept the item before swapping.

This locks **slots, not item UUIDs**. Locks and bindings are scoped to the player and server, not individual SkyBlock profiles. While any slot is locked, ordinary shift-click quick moves and double-click collection are conservatively blocked to prevent indirect movement. Unlocked bound swaps still work. Client-side protection cannot prevent server- or other mod-driven changes and may not cover every custom menu or disconnection. Test with low-value items in a single-player world first.

Hypixel does not guarantee third-party mods are safe or compliant and prohibits automated gameplay. Using one vanilla swap action does not guarantee this feature is allowed; see [Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications).

## Version history

- **1.6.0** — Renamed the project to Better Inventory and added slot locking, colored slot bindings, quick swaps, and sound feedback.
- **1.5.0** — Added `username:PlayerName` icons for player heads.
- **1.4.1** — Moved the tooltip mode button above the left-hand slots and shortened `Command` to `Comm`.
- **1.4.0** — Added separate edit and tooltip mode buttons; the tooltip can show the name, command, or both and remembers the selection.
- **1.3.0** — Added keyboard- and mouse-selectable suggestion lists and local SkyBlock item name and icon search.
- **1.2.0** — Added drag previews, moving and swapping shortcuts, and Tab completion for commands and item IDs.
- **1.1.0** — Expanded the layout to 32 slots and added in-inventory editing, deletion confirmation, and stable slot positions.
- **1.0.2** — Fixed a crash caused by applying the settings screen background blur twice.
- **1.0.1** — Fixed a startup crash caused by the inventory screen mixin.
- **1.0.0** — Initial release with inventory shortcuts, command settings, and an in-game editor.

Versions 1.0.0 and 1.0.1 have known crash issues; use the latest version. The version commits were reconstructed from saved source JARs, so their commit dates do not represent the original development dates.

## Development and build

Use JDK 25 and run `./gradlew.bat build` from the project directory. The built JAR is placed in `build/libs/`. The project uses Fabric Loom and requires dependency downloads on the first build.

This project is not an official Minecraft, Mojang, Hypixel, or Fabric product.
