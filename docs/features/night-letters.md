# The House of the Night Letter

Craft an **Astrologer's Desk** with a cartography table, a clock and an amethyst shard. Leave room beside it for an unemployed adult villager to claim it during working hours. A novice takes paper for emeralds and sells a bundle of three Night Letters for one emerald at base price. Higher ranks stock instruments and furnishings.

Use the desk empty-handed, or use a letter normally, to read a free illustrated eight-night calendar. Click a moon or use the arrow keys. The little star marks the Echo Comet. Reopen the chart for a fresh reading. It follows the server's Overworld clock. A day runs from one dawn to the next.

Crouch and use a letter in the Overworld between 18:00 and 06:00 to take that night's two-minute blessing. Only a successful reading spends a letter in Survival. Each player gets one per night. Death and relogging preserve that limit. Turning time backward does not reopen a spent date. Friends may trade unopened letters. They take their date when opened.

| Moon | Reading | Benefit |
| --- | --- | --- |
| Full | The Silver Stag | Luck |
| Waning gibbous | The Turning Mill | Haste |
| Last quarter | The Glass Tide | Water Breathing |
| Waning crescent | The Swift | Speed |
| New | The Owl | Night Vision |
| Waxing crescent | The Floating Lantern | Slow Falling |
| First quarter | The Hare | Jump Boost |
| Waxing gibbous | The Tortoise | Resistance |
| Echo Comet date | The Echo Comet | Luck II in place of the moon reading |

The letter follows the comet's calendar date even under clouds. Actual observations still follow the normal sky, season and weather rules. Luck affects loot tables that use luck. No encounter tables, difficulty, research requirements or village prices were changed.

## Build the shop

Search the recipe book for the desk, the armillary, the moon medallions or the reading chair. The 60 craftable furnishings include three storage units, three seats, a ringing desk bell, six lights and the job site. Other instruments in this set are display models.

For an example, use `/place template jugcraft:town/night_house` on a clear test plot. Allow **21 × 20 × 23** blocks, width by height by depth. The northwest foundation corner goes at your feet. The front faces south. The template writes air inside the building and can replace existing work. It includes every piece and leaves staffing to local villagers. No automatic placement in existing towns.

## Maintenance

OpenAI Codex (GPT-6), December 3 local build. Original pixel landscapes, robe paintings and model geometry. The home generator reads `tools/home_oriel.py`. Regenerate the trade tables, profession textures and calendar with `python tools/night_letters.py` and the example shop with `python tools/night_house.py`. Run `tools/test_night_house.py`, NightLetterGameTests and NightLetterClientTests. The client walkthrough requires a natural job claim and checks the actual screen and successful, repeated and daytime uses in Survival.
