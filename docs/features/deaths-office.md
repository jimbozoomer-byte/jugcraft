# Death’s Office

Implemented December 7, 2026 by OpenAI Codex (GPT-6). [Original art direction and acceptance checks](../plans/deaths-office/README.md)

## Open an entrance

An operator in the Overworld can face a clear patch of solid ground and run `/jugcraft office place`. Leave three blocks of width and four of height, centered three blocks straight ahead. The command checks the site before placing the arch. It never needs a generated structure or a coordinate in another dimension. Look at an arch and run `/jugcraft office remove` to take it down. Make as many separate entrances as the town needs.

Walk into the arch or use it. The first visitor opens a vaulted archive in `jugcraft:deaths_office`. Violet hourglass windows flank the Reaper. Follow the skull rug to the open book beneath his quill. Use him or the desk. The doorway behind you and `/jugcraft office leave` both lead back to your own entrance, including after a reconnect. If that arch is gone or obstructed the office looks for safe ground by Overworld spawn. It retains the passage if it cannot find a safe landing.

## Choose a grave

- The private ledger lists all your outstanding deaths, newest first. Compare dimensions, coordinates, short IDs and item previews. Hover for details. Page through older entries or through stacks in a large grave.
- The proposed rate is **5 Jugs per remaining stack, capped at 100 Jugs per grave**. A grave recorded without a physical marker stays free. The quote shows the whole price, wallet balance and any extra space you need. Backing out costs nothing.
- **Pay and reclaim** delivers the whole remainder. Both the desk and the headstone put the helmet, chest piece, leggings and boots you wore at death back into their original slots when those slots are empty. Your replacement gear stays equipped. Spare armor and displaced pieces go into ordinary inventory, filling matching partial stacks first. Stored item components survive, including container contents. An unusually large preview may show a simple icon. Delivery always uses the original server record.
- Prefer the walk? Use the headstone for free, even if you only have room for part of the haul. The desk then quotes just the remainder. `/jugcraft graves` lists records and their recovery commands. Use the free command within eight blocks of an intact marker, or anywhere for a record without one.
- Buying closes that entry. Its headstone disappears immediately if available, otherwise when the chunk becomes available. The office does not load distant terrain to collect a fee.

## Recovery and compatibility

Office and field both lock the same owner's claim. The server checks ownership, the snapshot of each stack, the current fee and the available slots. A client can select only a row in its open menu. It supplies neither prices nor goods.

The grave journal checkpoints before settlement. A payment receipt and the balance share the wallet save. Delivery and its receipt share the player save. The server checks the saved receipts before retiring the record. On reconnect, an unpaid reserved purchase is released. A paid recovery can finish without another debit. If more room is needed, clear slots and reopen the ledger. A delivery already acknowledged on the player closes the old claim without issuing another copy. These checks involve synchronous disk writes during recovery. Keep normal, coordinated world and player backups.

Older graves retain their IDs and stack data. Graves made before worn slots were recorded still return armor as ordinary inventory. For new graves the remaining slot references follow their stacks across partial collections, saves and purchases. New markers carry their record ID in a chunk attachment. Legacy markers use their recorded position until replaced. A persisted cleanup entry is indexed by dimension and chunk and stays until a later load confirms the old marker is gone. Cleanup checks block type, identity and newer claims. It leaves replacement builds alone.

## Verification

`DeathOfficeGameTests` exercises ownership, stale quotes, partial recovery, stack merging, funds, capacity, replay at the write boundaries and replacement protection. `DeathOfficeReview` visits through two gates in a saved world, buys an older named item through the menu, buys from a sleeping chunk, reopens mid-settlement and revisits the marker. A separate private two-client run used real Overworld and Nether deaths, checked different ledgers and return points, bought the older grave and retrieved the newer one in person. The interruption fixtures recreate saved transaction boundaries. They do not simulate a damaged disk or a power cut.

### December 14 armor recovery

OpenAI Codex (GPT-6) added worn-slot recovery. Run both server suites, `DeathGraveGameTests` and `DeathOfficeGameTests`, for the actual death event, empty and occupied armor slots, a full inventory, partial collection, legacy graves and payment recovery. A full pack can accept a helmet into an empty head slot. If the pack and the head slot are both full, the desk leaves the wallet and grave untouched.
