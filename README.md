LumenOwnership
==============

![LumenOwnership](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenOwnership/issues

Mark your tools, armor and shulker boxes as yours so they do not get lost in the wrong chest. The marked item shows "Owner: <name>" ("Dueño: <name>" in Spanish) in its tooltip.

- **Opt-in.** Nothing is marked automatically. Open the inventory, press the flag button on the left of the window, and in the small screen press Mark or Unmark next to the item. The button can be hidden or moved with LumenUI (Mod Menu, LumenUI, "Screen buttons").
- **Which items:** tools and weapons (pickaxe, shovel, axe, hoe, sword, spear, trident, mace, bow, crossbow, fishing rod, shears, shield, flint and steel, and anything with the tool/weapon/blocks-attacks component), armor (the head, chest, leg and foot armor tags, plus the elytra, which sits in the chestplate slot) and shulker boxes. Horse/wolf armor, heads and pumpkins are not included. The rule is `Eligibility` (a pure function with unit tests).
- **Nothing is locked.** Anyone can use or take a marked item; it is a visible mark only.
- **Rules (checked by the server):** the item must be eligible and in your inventory (main, armor or offhand slot), an existing owner is never overridden, and only the owner or an op (permission level 2) can remove a mark.
- The owner is stored in the item's custom data plus a lore line, so it survives chests, shulker boxes (also when a marked box is placed and broken), backpacks, drops and restarts. Repairing by combining would erase the mark, so it is blocked while any input is marked: crafting table, 2x2 grid and crafter offer no result, and the grindstone does not combine two items (disenchanting a single marked item still works and keeps the mark). Nothing is consumed; unmark first if you want to combine. Anvil repairs are not blocked and keep the first item's mark (the second item is consumed, mark included). Identical items with the same owner still stack; different owners do not.
- The lore line is written in the language of the player who marked it (any `es_*` is Spanish). Feedback messages follow each player's own language.
- **Client + server.** The server needs the mod; players need it on the client to use the button (the packet channel is `lumenownership:own_v2`, so old versions stay inert). A server without the mod just shows a notice. LumenUI is optional.
- **Command (off by default):** set `allowCommand` to `true` and `/lumen ownership` opens a chest menu with your markable items (click to mark or unmark), and `/lumen ownership mark` or `/lumen ownership clear` act on the item in your main hand. This also works for players without the mod.

## Config
`config/lumenownership.json` on the server, read at start:

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch (when false nobody can mark or unmark) |
| `addLore` | `true` | Add the "Owner: name" lore line (without it the owner is stored but not shown) |
| `allowCommand` | `false` | Enable `/lumen ownership` (alias `/lumen ownership`) |

## Build
`./gradlew build` (put `lumenui-0.4.0+26.3.jar` in `libs/` first; it is not committed). Headless test with a real tick loop: `./gradlew runServerTest`.

License: MIT.
