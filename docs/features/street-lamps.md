# Street lamps

The five-block Peppermint Boulevard Lamp sets the height and crook shape for new full-size lamp posts. Its foot occupies one paving block. Four more cells rise above the foot, and the crook and hanging lantern occupy two cells beside the two highest sections. The three blocks below the lantern are clear for passing pedestrians. The shorter Peppermint Lane Lamp keeps its original proportions.

## Placing and using the posts

The Victorian Gas Lamp Post has a fluted iron standard, brass edging and an amber lantern in a tapered cage. The Victorian Opal Lamp Post has a pale globe, verdigris bands and brass trim. Both have the boulevard crook. An empty-hand use switches the whole post, with light level 15 at the glass when lit. Each recipe uses two iron ingots, three copper ingots, a lantern and either a glass pane for the gas lantern or white stained glass for the opal globe. Acquiring a lantern unlocks both recipes.

New Witchlight Lamp-Posts come from the familiar item and recipe. Purple, lime, orange, light-blue or red dye changes the lantern. A player approaching within six blocks of the old street-level watch point wakes it. Redstone at any part also wakes it. Its light rises from 3 to 14 with the original chime and floating wisp. It stays awake for ten seconds after the last player or signal leaves.

To raise an existing two-block Witchlight, crouch and use either half with both hands empty. Its foot and crook direction stay in place, and the raised lamp keeps its dyed glass and awake state. It needs a sturdy footing and a clear, loaded and editable footprint. A blocked conversion leaves the old lamp usable. Breaking either size returns the same Witchlight item.

## Geometry and checks

Reuse `StreetLampBlock.Boulevard` for new standards and the frame in `tools/peppermint_lamps.py` for their models. Run `python tools/street_lamps.py` to regenerate the two Victorian standards and raised Witchlight. The mesh is split into seven models so each occupied cell has a local selection and collision shape.

The iron samples the owner's Lightworks metal texture. The brass and verdigris use Jugcraft's Deepstead hammered brass and patina, and the Witchlight glass samples the original five painted lantern windows. The Victorian amber and opal panes are authored in the lamp generator.

`PeppermintLampGameTests` checks placement, pedestrian clearance, light, switches, permissions and removal. `LaboratoryLarderDiningGameTests` exercises raising an existing dyed Witchlight, rejecting a blocked upgrade, and the proximity, dye and redstone behavior.

OpenAI Codex implemented and tested this revision locally.
