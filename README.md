LumenOwnership
==============

![LumenOwnership](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenOwnership/issues

Items remember who they belong to, so your pickaxe does not get lost in the wrong chest. When you pick up or craft an item it gets your name on it, shown in the tooltip as "Owner: <name>" ("Dueño: <name>" in Spanish).

- **Server-side only.** Vanilla clients work; players install nothing. The name is a lore line, written in the language of the player who got the mark (any `es_*` is Spanish).
- The owner is stored in the item's custom data, so it survives chests, shulker boxes, backpacks, drops and restarts. Identical items with the same owner still stack; items with different owners (or an owner and none) do not.
- **Nothing is locked.** Anyone can use or take a marked item. It is only a visible mark.
- Marking is automatic on pickup from the ground and on taking a craft result (click or shift-click). An existing owner is never overridden, so taking a friend's item from a chest does not make it yours.
- By default only "valuable" items are marked: anything that does not stack (tools, armor, ...) and shulker boxes. `scope: "all"` marks everything (stacks of cobblestone then only merge with your own cobblestone).
- Optional command: hold an item and run `/lumenownership mark` (alias `/own mark`) to claim it, or `/own clear` to remove the mark (only the owner or an op).

## Config
`config/lumenownership.json`, read when the server starts:

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch for automatic marking |
| `markOnPickup` | `true` | Mark items picked up from the ground |
| `markOnCraft` | `true` | Mark crafting results |
| `scope` | `"valuable"` | `"valuable"` (non-stackable items and shulker boxes) or `"all"` |
| `addLore` | `true` | Add the "Owner: name" lore line (without it the owner is stored but not shown) |
| `allowCommand` | `true` | Allow `/lumenownership mark|clear` |

## Notes
- The lore line is real item data, so it is also visible in anvils and to other mods; clearing removes it.
- Items already in the world are not marked retroactively; use the command or pick them up again from the ground.

## Build
`./gradlew build`. Headless test with a real tick loop: `./gradlew runServerTest`.

License: MIT.
