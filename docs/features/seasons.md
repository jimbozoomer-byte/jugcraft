# Seasons: colours, events and winter snow

For current snow behavior and the setting on existing servers, see the [December 7 winter checks](winter-dec07-verification.md). The original seasonal system was developed in PR #80 on `claude/seasons`. Its CI results are recorded below.
Proposal issue: none.
- On 1 October 2026 the owner asked for seasonal biomes that change colour with the real date, and chose "Seasonal colours first" on a new branch.
- On 2 October they chose:
  - one season clock with a Thanksgiving Harvest Feast;
  - winter ground cover, enabled by default on new installs,
  - seasons in every biome that has four seasons;
  - this upgrade before the Alpine Spawn biome.

Owner: @jimbozoomer-byte
Target milestone and tier: none; world atmosphere and events for every tier.
Primary specialty and supported player role: exploration and building (looks), seasonal events

## Winter storms

December 7 local change by OpenAI Codex (GPT-6).

From November 25 through March 10 inclusive, natural Overworld precipitation lasts **30–50 minutes**, with **7½–17½ minutes** of clear weather between spells at 20 ticks per second. Thunder follows its own clock. Its active periods last 10–20 minutes, separated by 35–80 minutes. Lightning still requires suitable weather. Sleep and commands can cut a spell short.

Run `/jugcraft season` to see the timing in effect. The server uses its configured calendar zone in either hemisphere. A date preview overrides fixed modes. Fixed winter keeps this schedule, while other fixed seasons and disabled seasons use ordinary timing. The snow cover toggle is independent. Global winter precipitation and cover still follow December 1 through March 14. Water uses the existing freezing rules.

The change applies only when Minecraft rolls the next natural interval. A saved clear spell can therefore finish after November 25, and a storm can cross March 11. Explicit durations, weather locks, sleeping and the weather cycle game rule still work. Other dimensions use their own weather. There is no per-player timer or terrain scan.

`WinterWeatherGameTests` checks every day in a leap year and an ordinary year, both hemispheres, fixed modes, paused weather, command timers, the actual four natural rolls and the March return to vanilla timing.

The December 7 packaged server passed `WinterWeatherGameTests`, including the calendar boundaries, natural timer rolls and command overrides. This checks scheduling directly. No live weather was changed.

## Player experience
- **Colours.** Grass and tree leaves in four-season biomes change colour through the year, following the **server's** date:
  - **Winter** (around January) gives biome-tinted foliage a cool green shade. Seasonal deciduous trees retain their full crowns, with a winter shade for each species.
  - **Spring** (March to May): first green, then a fresh, bright green.
  - **Summer** (July): the vanilla colours.
  - **Autumn** (September to November):
    - Leaves yellow from September.
    - In late October they turn gold, orange and red in patches about 12 blocks across, with smaller speckles, so neighbouring trees turn different colours.
    - By late November the leaves are copper and amber. Grass goes straw-coloured.
- Colours change a little each day (no sudden jumps) and blend smoothly into neighbouring biomes that have no seasons.
- **Winter weather.** From 1 December through March 14 on the server's calendar, storms bring snow to every outdoor Overworld biome, including deserts and jungles. Clear weather, shelter and other dimensions keep their usual behavior. The server also synchronizes date previews and fixed seasons with clients.
  - With `seasons.snow=on`, snow settles on the ground, roofs and tree crowns, up to `seasons.snow_depth` layers (default 2). With cover off, players still see falling snow during storms.
  - Sunlight, torches and lamps leave the layers intact all winter. Shovels still work. Seasonal layers start thawing one at a time on March 15.
  - Storms only freeze water in naturally frozen biomes, subject to normal light and shoreline checks. Existing ice and Frost Walker are unchanged.
  - Ground cover leaves occupied blocks, farmland and paths alone. Natural and player-placed layers stay vanilla and resume their usual light response in spring.
- **Events**, all on the same clock. An event is announced in chat when it begins and when a player joins during it (not while an operator previews a date).
  - **Harvest Feast** (Thanksgiving). By default it follows the US date: from the fourth Thursday of November over the weekend (26–29 November 2026). Operators can use Canada's date instead (the weekend up to the second Monday of October: 9–12 October 2026) or turn it off.
  - **December**: 1 December to 6 January by default.
  - The Halloween event, in the agriculture pull requests, joins this clock once both are merged.
- **`/jugcraft season`**:
  - Anyone can see the season, the day, the events running and the snow.
  - Operators can use:
    - `set <auto|spring|summer|autumn|winter|off>`;
    - `date <MM-DD>` to preview a date (season and events), and `date today` to end the preview and go back to the mode held before it;
    - `snow <on|off>`.
  - These changes last until the server stops; the config file is unchanged. A server starting, including the next world opened in the same game, begins from the file again.
  - A preview is not announced in chat, but seasonal content follows it as it would the real date (`JugcraftSeasons.isActive`): preview on a test server.
- **Biomes with seasons** (`#jugcraft:has_seasons`, listed in `tools/seasons.py`):
  - plains, sunflower plains and meadow;
  - forest, flower forest, birch forest, old growth birch forest, dark forest, dappled forest and cherry grove;
  - taiga, old growth pine taiga and old growth spruce taiga;
  - windswept forest, windswept hills and windswept gravelly hills;
  - swamp.
  - Not rivers: a river runs through jungles and deserts too, and its banks would turn autumn-gold there.
  - Jugcraft's four-season biomes (their `"seasons"` flag in `tools/biomes.py`) and the landscape collection's temperate woods, open country, hills and swamps (by their kind, `tools/landscape_kinds.py`; see the [seasonal biome audit](seasonal-biome-audit.md)). A new Jugcraft biome with no seasons decision fails the data check.
  - Ominous Woods and Origin Valley also change grass and leaf colours with the calendar. They retain their native summer palette and regional precipitation.

- **Regional winter snow** in the southern hemisphere's June–August winter still uses `#jugcraft:has_winter_snow` when cover is enabled.
- **Biomes that keep their usual foliage tint all year** include
  - the tropics (jungles, mangrove swamp);
  - dry lands (deserts, savannas, badlands);
  - always-frozen biomes (snowy plains, ice spikes, the peaks, grove);
  - oceans, beaches and caves;
  - the pale garden's grey.

## Connections
- Input producer: the server's clock. Nothing in the game feeds it.
- Output consumer: Alpine Spawn's larch needles (`docs/features/alpine-spawn.md`) turn gold in autumn and cool green in winter with `today()`.
  - The seasonal snow block drops snowballs, as vanilla snow does, so snow adds nothing new.
  - `JugcraftSeasons.isActive(event)` and `today()` are the shared clock that seasonal content reads, such as the Halloween and Harvest Feast content in the agriculture branch.
- Technology connection: none.
- Magic connection: none yet.
- Reachable entry path: nothing to unlock.
- Required vs optional connections; trade and solo routes: not applicable.
- How this stays useful without other branches: it needs none.
- Cosmetics and data packs:
  - It works in every Overworld biome in the tags.
  - Modded biomes in the Overworld receive December–February snowfall along with vanilla biomes. Biome tags still control foliage tints and southern regional snow.

## Balance and automation
- No resources, units, conversions or rewards.
- Seasonal snow gives snowballs (1 per layer) when dug, exactly like vanilla snow layers. Snow is already unlimited in vanilla (snow golems), so this is no new source.

## Multiplayer and persistence
- **Server authority.**
  - The server works out the season day, the events and whether snow is falling.
  - It sends the day and the snow flag to each player when they join (`SeasonPayload`: a number and a flag).
  - It checks the date once a minute (`JugcraftSeasons.CHECK_TICKS` = 1,200) and tells everyone again when anything changes.
  - The client never reads its own clock.
  - Commands are checked on the server. Changing the season needs permission level 2.
- **Operator settings** in `config/jugcraft.properties`, read at startup:

  | Setting | Values | Default |
  | --- | --- | --- |
  | `seasons.mode` | `auto` follows the date; `spring`, `summer`, `autumn` or `winter` hold that season (for testing and off-season worlds); `off` gives vanilla colours | `auto` |
  | `seasons.hemisphere` | `north` or `south`. Southern colours are half a year ahead. June through August also brings optional snow in tagged biomes. | `north` |
  | `seasons.timezone` | an IANA zone such as `Europe/London`. It decides when the day turns over, for colours and events alike. | `UTC` |
  | `seasons.snow` | `on` lays temporary ground cover. `off` keeps the winter storm visuals. **Upgrading an existing server?** Change the old generated `seasons.snow=off` to `on` in `config/jugcraft.properties` before startup to enable accumulation. | `on` |
  | `seasons.snow_depth` | the most layers winter lays, 1–8 | 2 |
  | `harvest_feast` | `us`, `canada` or `off` | `us` |
  | `harvest_feast.days` | how long the feast lasts, 1–7 | 4 |
  | `december` | `MM-DD..MM-DD` or `off` | `12-01..01-06` |

  An unreadable value falls back to its default and logs a warning.
- **Client.** `BiomeColorsSeasonMixin` adjusts the shared grass and foliage color resolvers. Vanilla and Sodium both sample those resolvers when they draw a chunk.
  - Each renderer caches the blended result.
  - When the season day changes, the client clears the tint cache and rebuilds the chunk meshes once (about once a day).
- **Snow.**
  - Server precipitation queries and the client weather renderer use the server's winter flag. December 1 through March 14 storms bring snow across the outdoor Overworld, including deserts. Rain checks and cauldron weather use the same precipitation. The game still controls storm timing, roofs shelter the blocks below them, and other dimensions use their usual weather.
  - Winter checks the underlying biome at sea level before allowing a weather freeze. High ground alone cannot freeze warm-biome water. Outside global winter the vanilla decision applies.
  - Storms reuse the game’s ordinary precipitation samples across ticking chunks, including old terrain. This adds no player scans or chunk loads. A zero vanilla snow accumulation limit also disables new cover. The season caps its own layers at `seasons.snow_depth`.
  - Temporary layers use `jugcraft:seasonal_snow` in `#minecraft:snow`. Grass stays snowy and survives under less than eight layers. Once winter ends or cover is switched off, each random tick removes one layer. Spring never removes ordinary snow this way.
- A client without the mod, or a server without Jugcraft, shows vanilla colours and rain. Leaving a server resets both.
- **Saved data.** Nothing is saved for colours or events. Seasonal snow is ordinary block data in loaded chunks:
  - It melts away in spring wherever it is ticked.
  - It also melts if snow is switched off.
  - Turning seasons off never unregisters the block, so old saves still load it.

## Dependencies and assets
- Fabric API only: networking, lifecycle events, the command API, and MixinExtras (bundled with Fabric Loader).
- No textures:
  - Colours are code (`season/SeasonPalette`).
  - Seasonal snow uses vanilla snow's models by name; no Mojang file is copied.
- No new dependencies.

## Verification
Results are recorded under "Results" below after CI runs.
- `python3 tools/check_mod_data.py` (offline) checks:
  - both biome tags match `tools/seasons.py`, and Java reads them;
  - every winter-snow biome but the pale garden has seasons;
  - the seasonal snow block's ID and its tags;
  - the palette keyframe and mode days lie within the year;
  - every `seasons.*`, `harvest_feast*` and `december` option exists.
- Server game tests (`SeasonGameTests`):
  - Calendar days: northern and southern hemispheres, leap years, New Year; every day of a leap year is within 1–365.
  - Mode overrides, and the time zone deciding the day at midnight.
  - A runtime override is not written to the config file, and a server starting goes back to the file (it runs what `SERVER_STARTED` runs).
  - Every test that changes the season puts the file's settings back even when it fails.
  - The palette:
    - summer and off are vanilla;
    - autumn leaves are redder, with alpha kept;
    - no day-to-day change is bigger than 4 levels per colour channel;
    - autumn patches include red and gold.
  - The biome tags and flags: four-season biomes in, the tropics, dry lands, frozen biomes, oceans and the pale garden's colours out; rivers have no winter snow.
  - Events:
    - US and Canadian Thanksgiving dates and windows;
    - December across New Year;
    - events off;
    - events in the southern hemisphere;
    - the snow season by hemisphere;
    - a preview date.
  - The command: `set winter`, `date 11-26` (Harvest Feast), `snow on` (none in November, falling on 10 January), `snow off`, `date today`.
  - Winter snow, in a patch of plains:
    - rain becomes snow in winter;
    - two layers lie, and no third past the depth;
    - no snow on farmland, on water (which stays water) or over vanilla snow;
    - grass under two layers stays grass (snowy) through random ticks;
    - in spring rain falls as rain again;
    - each random tick melts a layer, while vanilla snow stays.
- Client game test (`SeasonClientGameTests`):
  - A real client joins a flat world, receives today's day, and sees a grove of oaks in each mode, with checks on the tints.
  - Then winter snow with rain:
    - the client sees snow falling;
    - the grass under the season's snow is snowy;
    - a screenshot `jugcraft_season_winter_snow`.
- Not run:
  - a dedicated server with two clients;
  - a server restart across midnight;
  - real biomes in a normal world;
  - a whole winter of snowfall and a spring thaw in real time;
  - performance under many players.

### Results
Seasonal colours, from Build run [36915807158](https://github.com/jimbozoomer-byte/jugcraft/actions/runs/36915807158) on 86eae42 (Minecraft 26.3, Fabric Loader 0.19.3, Fabric API 0.161.0+26.3, Temurin JDK 25, GitHub-hosted Ubuntu, Mesa for the client), run on 1 October 2026:
- `./gradlew build`: all 125 game tests pass, including the five `SeasonGameTests` of that version.
- `./gradlew runClientGameTest`: pass.
  - The client had the server's season day as soon as it joined.
  - After each mode change, the client's day matched the server's.
  - Logged tints at one leaf and one grass block (vanilla plains foliage #77ab2f, grass #91bd59):

    | Mode | Day | Foliage | Grass |
    | --- | --- | --- | --- |
    | summer | 196 | #77ab2f | #91bd59 |
    | spring | 105 | #7aba35 | #8ec458 |
    | autumn | 293 | #e2aa27 | #a9b053 |
    | winter | 15 | #828243 | #98a468 |
    | off | 0 | #77ab2f | #91bd59 |
    | auto (1 October) | 274 | #ccab2a | #a4b354 |

- I looked at the screenshots (`jugcraft_season_<mode>`):
  - summer and off are identical and vanilla;
  - spring is a brighter green;
  - autumn shows orange-red and gold oaks side by side, with straw-coloured grass;
  - winter is dull olive-brown;
  - today's date (1 October) shows the oaks partly turned.
- An earlier screenshot round (run 36914731990) showed autumn as a flat olive-gold, because leaf textures darken the tint. The palette was strengthened, and the autumn patches made smaller, before these results.

Upgrade (events, command, more biomes, winter snow), from Build run [36950495928](https://github.com/jimbozoomer-byte/jugcraft/actions/runs/36950495928) on e9a0f11, run on 2 October 2026:
- `./gradlew build`: all 128 game tests pass. That includes the eight `SeasonGameTests`:
  - events;
  - the command;
  - winter snow lying, then melting in spring;
  - the new biome tags.
- `./gradlew runClientGameTest`: pass.
  - The tints are as above. Auto on 2 October is day 275: foliage #ceab2a, grass #a4b354.
  - Winter snow was logged as "client sees snow falling true, grass under the season's snow is snowy true".
  - I looked at the screenshot `jugcraft_season_winter_snow`: snow is falling, two layers lie on the ground and on the oak crowns, the grass is white under it, and the dormant winter leaves show beneath.

Later, on a branch built on this one (run [36968803297](https://github.com/jimbozoomer-byte/jugcraft/actions/runs/36968803297)), `winterSnowLiesAndMeltsInSpring` failed once ("Winter rain does not fall as snow"). Its plains covered only its own blocks, and a biome lookup blends the biome cells up to 5 blocks around, so near its edge it could read the natural biome of wherever the test happened to be placed (placement changes from run to run). The test now fills plains 5 blocks past every block it reads and checks that the fill took.

## World and event applicability
- **Seasonal rules** ([CONTENT_BRANCHES.md](../CONTENT_BRANCHES.md)):
  - **Activation** and **deactivation**: tested by switching modes (including `off`), previewing dates, and switching snow on and off.
  - **Timezone and manual override**: tested; one zone serves the colours and every event.
  - **Restart across the boundary**:
    - The season and events are worked out from the date on every check, and nothing about them is stored.
    - Overrides do not persist; this is tested.
    - Seasonal snow left at a restart melts if the new date is past winter.
  - **Duplicate rewards**: none exist.
  - **Earned content**: none is created.
    - Seasonal snow only lies on top of blocks and melts away, leaving them as they were.
    - Player-placed snow is vanilla snow and never melts this way.
- Old chunks pick up snow as they receive weather ticks. Unloaded areas resume accumulation or thaw when they tick again.

## Rollout and open questions
- **Colours and winter snowfall follow the real date** with the default `seasons.mode=auto`. Placing seasonal snow on outdoor surfaces requires `seasons.snow=on`.
- **Fixed leaf colours.** Birch, spruce, cherry, poplar, mangrove and azalea leaves have fixed colours in vanilla, so they do not change. Their biomes still change grass, and oak and dark oak leaves change.
- **The Halloween event** (agriculture pull requests) has its own dates and time zone settings for now. Once both are merged, a small follow-up moves it onto this clock, as a third event window, and drops the duplicate time zone setting.
- **Content for the Harvest Feast and December**, such as a feast table or gifts, belongs to the branches that own the food and decorations. This change only provides the dated windows and the announcements.
- **Data packs that change tags** (`/reload`) are picked up the next time tags load.
- **Autumn colour work** is done for each biome sample the client blends, so at large biome blend radii a chunk rebuild costs more, and the blend softens the smallest autumn speckles. It happens only when chunks are drawn or the season day changes.
- **The Alpine Spawn biome** (next) will use all of this:
  - a large alpine valley where new worlds start, with villages;
  - larches with golden autumn foliage and full winter crowns;
  - seasonal flowers and berries;
  - a moving snow line.

November 22 local validation used OpenAI Codex (GPT-6). All ten focused server season GameTests passed, including December 1 storms in deserts, clear weather, roof shelter, layer limits and spring melt. The canopy tests checked packed sprites against the editable sources, leaf coverage and fruit placement. The Minecraft 26.3 graphical client test passed with the installed Sodium renderer. It captured the same oaks and maple in every season and during winter snowfall, verified the active maple texture's coverage, and checked the biome samples used by chunk renderers. The winter scene showed a full russet maple, green oak crowns and settled snow during a storm.

## December 1 — Winter leaves in the packaged game

The incremental December gameplay build inherited the old winter textures and omitted the shared biome tint hook, even though the editable artwork was correct. OpenAI Codex (GPT-6) restored the November canopy assets and the matching seasonal renderer and calendar code in the local playtest build. Existing trees pick up the corrected artwork when the matching server and client builds load.

All 12 leaf block types that save a winter state resolve to full crowns, including aspen, holly, and both walnut blocks. Across their 22 distinct winter textures, 239 to 256 of the 256 pixels are visible. Winter maple went from 61 to 242 visible pixels and keeps its russet color. Deliberately dead trees remain part of their biome designs.

Release packaging now checks the actual JAR. It follows winter blockstates through their models to the delivered textures, checks the fruit variants, and verifies that the client loads the shared foliage tint hook. The previous candidate failed this check and the corrected one passed.

Both the stock Minecraft renderer and Sodium passed the in-game canopy and seasonal tint tests on the repaired JAR. Each rendered the same green winter oaks and full russet maple, including during snowfall. All 20 selected dedicated-server tests passed.

## December 7 winter checks

OpenAI Codex (GPT-6) verified the March 14 inclusive boundary in normal and leap years. All 15 season and biome server tests passed. WinterCoverReview opened a world twice, checked seasonal and ordinary layers by glowstone, and sampled a high taiga pool and a frozen river across the boundary. Only the river froze. On March 15 the temporary layer thawed, the lit vanilla layer resumed melting and existing ice stayed intact. These checks previewed the server calendar.
