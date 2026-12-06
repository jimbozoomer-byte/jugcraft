# Harbor Tideworks

The moon sets the daily power budget. A player can build the first station in an inland pond, then build a more productive harbor on the coast. Ordinary water blocks stay where the player put them. The forecast, gauges and generator all read the same Overworld clock.

## First station

1. Fill a three by three basin with source water. Make the center two sources deep. Keep the ten intake spaces clear. A roof over the station is fine.
2. Craft a Tidal Generator with a machine casing, copper cable, two prismarine shards, redstone, a gold ingot and a copper ingot. Aim at the top of the middle water source to float it. A channel buoy can float the same way.
3. Run a cable from any face to a load. The rotor turns when generating. A comparator reads stored charge. The internal buffer holds 24,000 JE and the station pushes up to 128 JE per tick. Redstone pauses generation at the next sample. Stored charge remains available.
4. Use the machine empty-handed to see intake problems, stored energy at opening and the live eight-day almanac. Hover either curve for a reading. Days start at 06:00. A +1 beside the next turn means after the next dawn.

A missing water tile, an obstruction, an unloaded adjacent intake chunk or leaving the Overworld prevents generation. There is no offline catch-up. Breaking the block loses the buffer. Place instruments in the Overworld. No observatory unlock or particular night is required.

## Plan production

| Moon | Inland peak JE/t | Beach or ocean peak JE/t |
| --- | ---: | ---: |
| Full or new | 48 | 72 |
| Crescent or gibbous | 32 | 48 |
| Quarter | 20 | 30 |

There are seven high tides per four Minecraft days. The turns drift later each day. The strongest production comes midway between high and low water. At the turn a station still supplies about a quarter of that day's peak. The biome at the machine determines the coastal bonus. The gold trace shows potential output, so compare sites even before building a basin. The blue steps show tide height on the same 0–15 scale as a comparator.

- A Harbor Tide Gauge drives a comparator with height. Crouch and use it empty-handed to switch to current strength. The gold mode normalizes output to the best spring tide, so a threshold works at both inland and coastal sites.
- The High Water Bell rings once on entering the top band. The light and strength 15 redstone signal stay on throughout high water. Try it with a pier lamp. A clock jump samples the new state once.
- The instruments update once per second. A throttle or a broken intake can take that long to stop a rotor. A full buffer without demand also stops it.

## Furnish the harbor

The Handbook chapter **Harbor Tideworks** lists all 44 craftable pieces. Build with four colors of weathered pier boards. Hang six signal flags. Mark the approach with red port and green starboard lights, leading lights, striped posts and lit buoys. Mix rope-bound piles, cleats, a capstan, floats, rope, a crab pot and the day's catch. Put the gull, pelican, whale, sloop and miniature lighthouse around the chart room. The padded stool is a seat. Chart furniture, navigation models, books, catch and ship fittings are decorative.

## Maintenance

Original model geometry, pixel art, interface, implementation and tests by OpenAI Codex (GPT-6), December 4, 2026. Edit `tools/tideworks.py` and regenerate with the material generator. The module writes one catalog, item and block models, texture strips, recipes, unlocks, mining tags and drops. Keep the registration IDs and saved energy key stable.

`Tides` owns the clock math. `Tideworks` samples ten loaded cells once a second per station, uses the existing claim-aware cable network and stores only the charge. Each gauge and bell has a scheduled tick and no block entity. The generator uses a baked rotating texture and two block states. Only opening a forecast sends a custom packet. Its plot is cached by day and screen size.

`TideworksGameTests` exercises phase boundaries, submerged sources, surface placement, redstone pause, reload, extraction limits, copper delivery to a crusher and gauge modes. `TideworksClientTests` builds a working pier, checks the bell across a clock change, opens the almanac and renders the models. Check balance with players before release.
