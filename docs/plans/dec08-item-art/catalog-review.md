# The December gun references against the Jugcraft collection

December 11, 2026 · OpenAI Codex (GPT-6)

All 111 registered items were drawn by the game's inventory renderer on seven pages. The silver Goshawk stays legible against gray. The dark Sentry nearly loses its upper edge at inventory size. The Drover's wood stock and open loop remain distinct at the same scale. These observations informed the donor choices below.

![All 111 Jugcraft guns with their in-game names](existing-collection.jpg)

The six photos contain ten requested appearances. Treat the four field rifles in photo 4 as one gameplay family with four finishes. Give the scoped rifle in photo 3 its own outline and the two revolvers in photo 6 separate silhouettes. The labels in this table describe the art.

| Photo | Closest existing art | Reuse for the game item | New work before visual approval |
| --- | --- | --- | --- |
| 1 · Burgundy and gold pistol | Warden Pistol for the profile, Sentry Pistol for dark metal | Warden one-hand transforms, animation timing, sound family and pistol controls | Draw the long charcoal upper, red-brown checkered panels, bright circular grip emblem and a small gold flourish. Model the open underside so it reads in silhouette. |
| 2 · Silver target revolver | Goshawk Revolver | One-hand display, matching revolver animation family and existing audio | Give the raised upper rib a broken skyline. Paint the honey wood, cool satin silver, scrolls and recess shadows on distinct UV islands. |
| 3 · Scoped graphite rifle | Longhorn Rifle for the loop, Highball Repeater for the long read | Two-hand pose, existing long-gun sound family, shared optics rendering where the new outline permits it | Draw a narrow silver upper, broad charcoal fore-end, angular open loop and brown sling with clearance in the hand pose. |
| 4a · Matte black field rifle | Drover Rifle | One shared two-hand rig, family animation, palette-independent pivots and sound | Shape the long loop and dark sling. Separate charcoal materials with reflected edge light. |
| 4b · Silver and smoky gray | Drover Rifle | Same field-rifle rig and play profile | Paint flowing graphite-colored grain on gray laminate and separate the silver edge from the stock. |
| 4c · Dark metal and warm striped wood | Drover Rifle | Same field-rifle rig and play profile | Give the walnut surfaces a warm, curved grain with readable end grain. |
| 4d · Silver and charcoal | Drover Rifle | Same field-rifle rig and play profile | Use the smooth dark stock, silver body and lighter nose shown at the right of the reference. |
| 5 · Sand and midnight shotgun | Impetus Shotgun and Breacher | Impetus two-hand stance and action clip family, shotgun audio and inventory transforms | Model the stepped sporting stock and long vented upper. Paint sand-colored panels, broad midnight insets and the two dark cheek fasteners. |
| 6a · Bright silver and black revolver | Goshawk Revolver and Sapper Revolver | Existing one-handed revolver poses and sound set | Carry the long rectangular top section past the black grip. Use a narrow bright specular band and dark recesses to distinguish it from photo 2. |
| 6b · Soft silver and figured wood revolver | Marshal Revolver and Parley Revolver | Marshal one-hand action family and ordinary inventory scale | Shape the curved reddish wood grip and the simpler, slimmer upper. Keep the grain broad enough to see at 16 pixels. |

## Where the working assets live

The catalog maps each item to an owner-library source. The relevant source folders include `defender_pistol`, `mak_mkii`, `ultra_knight_hawk`, `longarm`, `pax`, `marlin`, `winnie`, `saketini_ironport`, `inertial`, `combat_shotgun` and `trenchur`. Each mapping leads to the donor's part models, mapped faces, atlas, display transforms and animation sidecar. Verify a donor's animated bone names against the new mesh before reusing its authored clip. The sound tables select the existing in-game audio. [Catalog and generator](../../../tools/guns.py) · [Owner source library](../../../art/owner-library/originals/Blocks/Guns)

Each distinct item needs an ID, translated name and tooltip, survival acquisition, creative listing, packed textures, a GeckoLib item definition and its associated rig. Finish changes should preserve the player's loaded stack and fitted game accessories. Exercise first person, third person, dropped and inventory views in ordinary light. Check that a completed or interrupted animation returns to idle. [Feature record](../../features/guns.md) · [Native inventory review](../../../src/gametest/java/io/github/jimbozoomer/jugcraft/test/GunArtReview.java) · [Original references](README.md#requested-looks)

## Playable finishes

The four field rifles use the Drover rig. The other six use the donor listed in the [recipe table](../../features/guns.md#december-field-finishes). Each has a distinct item, painted atlas, inventory view and held model. Refinishing is a crafting-grid operation that carries the original stack's loaded ammunition, fitted attachments and personal name onto the result.

![Midnight, Smoke Ash, Striped Walnut and Silver Charcoal field rifles](field-rifles.jpg)

![Burgundy Brigadier, Silvercrest, Graphite Survey, Duneshade, Mirrorback and Satinwood editions](frontier-editions.jpg)

![Three of the ten finishes viewed in hand, on the player, and dropped on grass](equipment-views.jpg)
