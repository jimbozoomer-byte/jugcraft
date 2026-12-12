# Christmas fireside and tree costume

The [first two reference sets](../plans/furniture-and-costumes-dec06/README.md#christmas-fireside) add ten craftable decorations and two wearable pieces. Search their names in the recipe book or creative inventory.

## Furnish the hearth

Leave three blocks across and three high for the Winterberry Fireplace. Use the fire with an empty hand to light or extinguish it. Fit a Winterberry Mantel Spray to dress the whole mantel, then touch the greenery with an empty hand to take it down. The spray also stands alone.

The Brass Rail Firewood Stand holds sixteen logs. Mix woods freely. An empty hand takes the last log back. A comparator reads the fill level. The stand and the fireplace work independently.

Sit in the Cranberry Slatted Armchair or place the Tartan Sled Lounger from its foot, leaving a second block behind it. Use the pillow to sit. The Walnut Serving Tray fits the foot or a side table. Add the Fireside Cocoa Mug, Cranberry Parcel and Holly Green Parcel in any order. Touch a piece with an empty hand to pick it up, then lift off the empty tray. All three decorations stand independently. The steaming cocoa is a display piece. Set the Cranberry Carry Lantern down and use it to switch the light.

## Wear the tree

Equip the Starlight Tree Hood on the head and the Starlight Tree Dress on the chest. Each works independently. Together they form a continuous tree with a star, garlands, ornaments and an open face. The lower boughs adjust for crouching and sitting.

## Painting the set

OpenAI Codex (GPT-6) revised these models on December 7 after comparison with the [owner’s reference](../plans/furniture-and-costumes-dec06/README.md). Use the sled as the example for later furniture. Its five full-length boards lean together. The red bolster has a painted pinch and the blanket hangs over a separate fringe. The chair has open slats, splayed feet and one upholstered seat. Look for continuous grain, a readable red cushion at room distance and the same board showing above and below each cell boundary.

In `tools/fireside_paint.py`, paint details at the scale of the face. Use edges, grain clusters and shadow colors to describe the material. In `tools/christmas_fireside.py`, use `piece_box` for the painted set. The plain `box` helper is shared with other generators. Assign UVs before slicing the model into blocks. Keep cutout foliage on both sides of each card. The lit firebox has its own warm lining. Extinguishing it should remove the glow.

Run `python tools/test_fireside_art.py` after regenerating. Compare the dusk room and tray to the previous captures. Inspect the chair, mantel, daylight lounger and cold fireplace separately. Verify that the seat, tray and spray still work.

## Model and test notes

OpenAI Codex (GPT-6) built these original Jugcraft models from the owner's references. Regenerate with `tools/christmas_fireside.py` and `tools/starlight_tree_costume.py`. Keep the decorative mug distinct from drinkable cocoa when extending recipes. Run `FiresideReview` for placement, handling and removal, and `TreeCostumeReview` for both player builds, first person and crouching.

## Winter pageant

Mix and match the costume pieces in their normal equipment slots. Each has a crafting recipe. The pieces are cosmetic. The hood openings show the player’s skin.

- **Rednose** has a branching, light-strung hood, a knitted red jumper with a gold bow and trousers with red shoes.
- **Frosty** has a carrot-nosed hood with a Santa cap and twig tips. Wear the two-tier buttoned suit and carry the Ice Bow Candy Cane. The lower section shortens while seated.
- **Wrapped Present** pairs a ribboned box with a separate bow hat.
- **Workshop** pairs a folded Santa cap with a green shirt, bib and blue overall legs.
- **Parade** combines the Jingle Bell Crown with a strapped red drum. The drum is a costume piece.

Stand Pocket Santa Sleigh, Little Elf Gift Bearer and Gold Ribbon Parcel on a shelf. The elf’s open parcel lights its surroundings. These are placeable miniatures.

## Snowy shop signs

Click a solid wall where the lower hinge should attach. Leave a three-block projection and two blocks of height free. Each sign reads correctly from both sides. Choose the pet shop, blacksmith, cosmetics, general store or furniture design. The projecting bracket and snow trim are part of the sign. Removing the support takes down the sign as a unit.

Regenerate the outfits and signs with `tools/festive_wardrobe.py` and `tools/snowy_shop_signs.py`. The matching private reviews are `FestiveWardrobeReview` and `SnowyShopReview`. See the [illustrated checklist](../plans/furniture-and-costumes-dec06/README.md) for the original references.

## December 7 signs and costume revision

The shop boards have painted plank faces, snow overhangs, a sloped kennel roof, a folded cap and individually tilted parcels. Each inscription has a raised, cutout face on either side. Its strokes, edges and shadows share one painting. Check the full word from both directions whenever a glyph changes.

The wearable fir has shaded sprays and broken needle tips on the hood and skirt. The pageant wardrobe and tabletop miniatures share their painted surfaces with the inventory previews. The existing poses, costume slots and recipes remain intact. The private client reviewed both sides of all five signs, the tree in first and third person, the outfit lineup and the three tabletop pieces.

See also the [woodland art revision](woodland-camp.md#december-7-art-revision). OpenAI Codex (GPT-6) prepared this pass.

![The snowy general store sign](../images/rooms/shop-sign.jpg)

![Tree costume with painted foliage](../images/rooms/costume.jpg)

![Festive miniatures](../images/rooms/miniatures.jpg)
