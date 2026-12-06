# Winter County Fair

Build a show ring anywhere. Two neighboring towns can run different competitions. Each judging desk remembers its own winners. The fair runs year round.

## Enter an animal

1. Craft a County Fair Judging Desk from a book and quill, spruce planks, a gold nugget, a bell and blue wool. The Handbook has a Winter County Fair chapter.
2. Bring one adult with a [star-bred line](star-bred-lines.md) within five blocks, in sight of the desk. In a crowd, hold the lead of just one eligible animal. Keepers retain control of their animals. Wild and unowned adults can enter.
3. Look at the desk and use it empty-handed. Inspect all four grades, select a colored class to read its local top three, then enter all four. Crouch and use the desk empty-handed for quick entry.
4. Each class keeps your best result. A tie favors the earlier score. The animal keeps its traits and stays with you. The board records names as they were at entry. Moving or breaking the desk clears its standings.
5. A grade of **6/10** earns that class's display rosette. **8/10 in all four on the same animal** earns a grand champion cup. Awards are personal and persist across desks and death. Use one gold ingot on any desk to replace a set of earned awards. There is no fee to compete.

The four classes use the full Yield, Vigour, Fertility and Hardiness grades shown by the Astrawand. Neither the local leaderboard nor the submission packet can set an animal's grades. The server checks distance, sight, permissions and the actual entrant again on submission.

## Raise a line and furnish the farm

A further 16 kinds now use the same family system. Look for a **showing** gift on an adult. Crouch and brush it once per game day for one to three bundles, depending on Yield. The stable's Silk Down continues to give string.

| Material | Animals | Textile motif |
| --- | --- | --- |
| Winter Velvet | Reindeer, moose, wildlife and fauna deer | Teal hart |
| Hearth Fleece | Highland yak, bison, boar, hedgehog, ferret, otter | Cranberry hedgehog |
| Sunny Down | Duck, ostrich, wildlife and fauna turkeys | Midnight duck |
| Pearl Flake | Wildlife tortoise and snail | Lavender snail |

The original farm turkey retains Double Yolk. Family eggs laid by ostriches, tortoises and snails remember the parents' contribution until hatching. The sky **at hatching** determines the sign. Both parents must share a keeper for the clutch to inherit ownership. Family eggs stay separate from loose eggs. Existing egg collection rules still apply. Use Silk Touch when relocating eggs that require it. A portable animal keeps its line and brushing timestamp.

Each family supplies a toy, wall textile, working seat, lamp, folded throws, hamper, woven building block and connecting rug. Align adjacent rug pieces for the same motif direction. Matching rugs drop shared borders. Place the bundles themselves as supplies or use them in recipes.

## Dress the ring

The 60 pieces include 19 showground furnishings, five awards, four material bundles and 32 matching furnishings. Build a striped canopy across rows of candy poles. The roof joins the poles automatically. Add gold finials, queue ropes, bunting, lanterns, a judging bell and three graduated podiums. Use a score card to advance a digit, or crouch to turn it back. Stand several together for larger numbers.

The tripod camera, loom, scales, supplies, sheep and other display props are scenery. Standings and rewards come from the desk. Exhibitors can arrange their own schedule and decorations.

## Development

- Original models, stitch charts, interface, gameplay and tests by OpenAI Codex (GPT-6), December 4, 2026. The charts and generated assets are Jugcraft originals.
- Edit `tools/winter_fair.py` for the catalog, art, recipes, handbook and model bounds. Edit `tools/lineage.py`, Gift and the entity tag together when changing animals. Regenerate through the repository material generator. Keep existing block IDs, class order and award bit positions stable.
- WinterFair stores up to 12 scores per desk in a non-ticking block entity. The player attachment tracks the five awards. StableCare shares the existing daily timer. FamilyClutch stores one family on an eligible egg and transfers it through normal block loot. Ordinary and pre-existing loose eggs have no lineage record. Back up saves before removing content.
- WinterFairGameTests covers eligibility, reload, repeat prizes, ownership, grooming, direct birth, capture, egg relocation, rugs and score cards. WinterFairClientTests opens the real screen, submits an entry over the network and renders a sample show and all four textile sets. Owner review, balance and a populated multiplayer fair remain open.
