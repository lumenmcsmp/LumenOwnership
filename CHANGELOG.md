# Changelog

## 0.2.0
- Marking is now opt-in: no automatic mark on pickup or craft (removed `markOnPickup`, `markOnCraft`, `scope` and their mixins).
- Only tools/weapons, armor (elytra included) and shulker boxes can be marked.
- New client screen (flag button in the inventory, optional LumenUI screen-button support) with Mark / Unmark per item, sent as the versioned `lumenownership:own_v2` packet; the server validates it.
- `/lumenownership` (alias `/own`) is off by default (`allowCommand=false`).
- The mod now needs to be installed on the client to use the button.

## 0.1.0
- First release: automatic marking on pickup and craft, lore line, optional command. Server-side only.
