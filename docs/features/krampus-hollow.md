# Krampus Hollow

An optional winter expedition by OpenAI Codex (GPT-6), December 4, 2026. The Hollow has its own terrain, creatures and loot. No season change or city rebuild is needed to visit.

## Getting in and out

Combine a bell with red wool above it, packed ice below it and a gold ingot on either side. Stand on the ground in the Overworld, dismount, and use the **Krampus Crossing Bell** while looking into the air. Keep it. It works for repeated trips.

* In the Hollow, sneak and ring or use `/krampus trail` for a nearby landmark. The hint gives a bearing, distance and coordinates. Use `/krampus trail post`, `/krampus trail mill` or `/krampus trail belfry` to find a particular destination.
* Ring normally to return. If you lose the bell, **`/krampus home`** also works. Each visitor has a separate return position. The game looks nearby if the old spot is obstructed, then tries the Overworld spawn.
* Beds cannot set a spawn here. The entrance has a cleared radius for natural elf spawning. Roaming enemies can still walk in. Stay together and bring light.

## Where to look

Follow the striped candy hooks and look above the crooked firs for a roofline. Hooks are scattered landscape decorations and do not indicate a particular direction. The three buildings have different silhouettes, interiors and guaranteed supplies. Each cache also includes one souvenir from its own set. Some can be picked up from the furnishings too.

| Landmark | Look for | Cache highlights | Souvenir pool |
| --- | --- | --- | --- |
| Misfit Post | A chimney, scarlet siding and a letter over the door | Dead Letter Tiles, provisions and valuables | Dead Letter Box, Naughty List and Quill, Midnight Mail Raven |
| Ribbon Mill | A large wheel beside an ice channel | Extra ribbons, parcel blocks and a chance of diamonds or gold | Cursed Ribbon Spools, Misfit Elf Doll, Crooked Fir Lamp |
| Silent Belfry | Twin spires and an open tower with a copper bell | A seal, diamonds and one of ancient debris, a totem or an enchanted golden apple | Silent Belfry Night Light, Long Night Chime, Mulled Wax Candelabrum |

Cinder Elves drop one Stolen Ribbon. Bell Thieves drop two. Either can leave a Sack of Naughty Coal. Ribbons also appear in all three caches. Search for **Krampus Hollow** in Creative, or look up the prizes in JEI for their sources.

## The third toll

Krampus only appears when invited. In the Hollow on a non-Peaceful difficulty, use a **Seal of the Long Night** on Gilt Bellstone. The belfry has one on its central dais. You can also make your own arena. Leave room nearby. The seal is spent only when the encounter starts. A living Krampus within the nearby encounter area prevents a second summon.

To make a seal, put honeycomb in the center, gold above and three ribbons to the left, right and below. The Silent Belfry cache offers another way to start.

Krampus has 180 health. Watch for a circle of snowflakes. Two bells warn you to leave the six-block circle or get behind cover before the third toll chills you. The encounter leaves terrain intact.

The reward includes a Rimeheart, four diamonds, twelve ribbons, two Gilt Bellstone blocks and one of three trophies. Collect the Krampus Mantel Figure, Cloven Horn Wreath and Midnight Parcel Sleigh across repeat visits.

Put the Rimeheart in the middle of a crafting grid with diamonds on its four sides and gold ingots in the corners. Hold the resulting **Midnight Star** in your off hand for renewable night vision and Haste.

## Development

* Runtime registration, travel, grove generation and encounters live under the Java `krampus` package. `VisitorLanding` is shared with Meridian. The bell stores a persistent position on the player and takes no inventory from them.
* `tools/krampus_land.py` defines the fixed winter biome, noise terrain, sky and structure placement. `tools/krampus_sites.py` authors the three rotating templates. Minecraft 26.3 requires a positive jigsaw depth to emit even the first piece.
* `tools/krampus_data.py` ties together the original block art, creature models, treasure and recipes. `tools/hollow_keepsakes.py` builds the thirteen souvenir models. Lamps toggle with an empty hand. The hanging bell uses the holiday chime interaction.
* The new dimension needs matching mod versions and a world with structure generation enabled for its landmarks. Existing saves need their normal backup before a mod upgrade. Keep the mod installed while any players or builds use this dimension.
* `HollowClientTests` travels from a survival world, checks trees, natural spawn eligibility, all three real structure starts and loot, duplicate summon handling, the boss drop, emergency return and the star effects. Natural spawn eligibility alone does not measure encounter frequency in a busy multiplayer world.
