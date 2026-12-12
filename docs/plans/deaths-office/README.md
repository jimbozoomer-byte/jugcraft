# Death’s Office

Requested December 6, 2026. The owner supplied both references below. OpenAI Codex (GPT-6) recorded this plan.

[Implemented December 7](../../features/deaths-office.md). The original design brief follows.

## Visit the office

Give the server owner a way to place, link and relocate the entrance manually. A player steps through into a dedicated, quiet dimension and can return through an exit to their own entrance. Remember the return point per player and provide a safe fallback if the entrance disappears.

Use the Old School RuneScape office as inspiration. Frame a towering hooded Grim Reaper behind a desk laden with ledgers and unrolling parchment. Lead the player to him along a skull rug. Use vaulted stone arches, cool violet light, candles and a warm fireplace. Leave enough headroom to see the full figure from the doorway. Give him a slow idle motion and a gesture toward the ledger when someone approaches.

Office layout, lighting, desk and fee confirmation reference (local file `office.png`)

Grim Reaper silhouette, long robes and skeletal face (local file `grim-reaper.png`)

## Buy back a death inventory

1. Talk to the Reaper to open a personal ledger. List **every** outstanding grave belonging to this player across all dimensions, including pre-existing saves. Keep older entries available after subsequent deaths. Show the dimension, coordinates, remaining item count and a few recognizable icons. Distinguish repeated deaths at the same location by record ID. Show the date only when known.
2. Select any one death. Show the remaining stacks with quantities and tooltips, the exact recovery fee and the player’s balance. Offer **Pay and reclaim** and **Cancel**. Explain that paying removes this tombstone. Keep the option to walk back and collect the items normally.
3. Return only what remains in that grave. Preserve item data, durability, names, enchantments and container contents. Never overwrite current equipment or inventory. A partially looted grave offers only the unclaimed remainder. Fully reclaimed entries disappear.
4. On success, close that claim, remove only its associated marker and refresh the ledger. If no claims remain, say so. The first implementation uses 5 Jugs per remaining stack, capped at 100, with free recovery for unmarked records. The amount shown in the reference is illustrative.

## Keep recovery safe

- Reuse the [existing death grave system](../../features/owner-graves-aircraft-furniture.md#death-graves). Read the owner’s records from `GraveStore.owned`. Preserve normal death exclusions and the existing free recovery rules for graves without a marker. Only offer items actually saved at death.
- Use one server-side claim operation for the Reaper, world markers and the existing command. Keep remote paid access specific to the office. Validate the owner, selected grave ID, current contents, fee and funds again at confirmation. Refresh a stale quote without charging. Never trust item stacks or prices supplied by the client.
- Suggested first version for a full inventory: show how much space is missing and let the player retry. Charge nothing and leave the grave intact until the entire remainder fits. Make payment, delivery and claim closure recoverable together across disconnects and restarts. Repeated clicks must never charge or deliver twice.
- Remove the matching tombstone immediately if loaded. Otherwise persist a cleanup record with the dimension, position and grave identity. Invalidate the claim immediately, then clean up when the chunk loads. Verify marker ownership before removal, including after a replacement grave appears at the same coordinates. Preserve unrelated blocks. A missing marker must never cause lost items.

## Acceptance checks

- [x] Place two entrances manually, visit with two players and verify each exits safely at the correct entrance.
- [x] Die several times across dimensions. Buy back the oldest grave first. Verify its items, a single charge and removal of just that tombstone. Revisit the other graves normally.
- [x] Partially recover a grave in person, then buy the remainder. Try a stale menu after another recovery, a different player’s ID, repeated clicks, cancellation, insufficient funds and a full inventory.
- [x] Buy back an old grave in an unloaded chunk, restart and revisit it. Confirm cleanup survives the restart and protects any replacement block or newer grave.
