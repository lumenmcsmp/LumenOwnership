# Changelog

## 0.6.0
- Commands: everything the mod offers now hangs from the single `/lumen` root (see the table in LumenMC `docs/COMANDOS.md`). The old `/lumen*` roots are gone, with no aliases.

## 0.5.0
- `/lumenownership` opens a chest menu (works without the client mod) with every markable item in your inventory: click one to mark it as yours, click again to remove the mark. Same switches as the command (`allowCommand`).

## 0.4.0
- Every command now starts with `/lumen` (see the README); the old short names and aliases were removed.

## 0.3.1
- The Owner button joins LumenUI 0.4.0's button column, so it no longer sits on top of other buttons.

## 0.3.0
- Repairing by combining is blocked while any input has an owner mark (crafting table, 2x2 grid, crafter and grindstone), because the repair erased the mark, also somebody else's. Nothing is consumed. Disenchanting a single marked item on the grindstone still works.

## 0.2.1
- Fix: a marked shulker box that was placed and broken dropped an unmarked box (vanilla's loot table only copies name, contents and lock); the mark and its lore line are now kept.
- Fix: the owner is recognised by UUID when marking, so a player who changed their account name no longer gets "already belongs to <old name>" on their own item.
- Fix: a broken `lumenownership.json` is no longer overwritten with defaults (it is left as is and a warning is logged); a 0.1.0 config with the removed keys is copied to `lumenownership.json.bak` first.
- Requests from a player who already disconnected are ignored.

## 0.2.0
- Marking is now opt-in: no automatic mark on pickup or craft (removed `markOnPickup`, `markOnCraft`, `scope` and their mixins).
- Only tools/weapons, armor (elytra included) and shulker boxes can be marked.
- New client screen (flag button in the inventory, optional LumenUI screen-button support) with Mark / Unmark per item, sent as the versioned `lumenownership:own_v2` packet; the server validates it.
- `/lumenownership` (alias `/own`) is off by default (`allowCommand=false`).
- The mod now needs to be installed on the client to use the button.

## 0.1.0
- First release: automatic marking on pickup and craft, lore line, optional command. Server-side only.
