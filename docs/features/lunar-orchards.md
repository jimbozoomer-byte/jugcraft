# Lunar orchards and the three rebuilt districts

December 9, 2026 · Local Jugcraft development · OpenAI Codex (GPT-6)

[Getting to the districts](lunaryan-districts.md) · [Planetary farm plans](../plans/planetary-agriculture.md) · [Building and art standards](../ART_DIRECTION.md)

Look in **new Moon terrain**. Generating a district never searches old chunks for buildings to replace. An old settlement keeps its original blocks. A site on a generation boundary can contain parts of both layouts. Back up the world and use matching builds. This change needs no new World Designer fields.

See [lunar fieldwork](lunar-fieldwork.md) to grow silk beside the leaves and serve Moon Pears with Cloud Cheese.

## What to look for

![Two bridges lead to the bell stage between the canals](../images/wayfarer/native-canals.jpg)

**Bellmarket.** Follow the split canal to the island stage. Look up for the single bell tower, the loft and the blue crowns of the willows. The public air room still needs supplies. Listen to hanging seed cups with an empty hand. Their pitch rises with ripeness.

![The pale orchard canopy and split tasting pavilion in Milkglass](../images/wayfarer/native-orchards.jpg)

**Milkglass.** Look for the low striped market, round dairy building and pear trees. Visit the hollow trunks near the lift. Below the market, look for the blue floor tiles and the rows of ripening shelves.

![The Milkglass cheese cellar](../images/wayfarer/native-cellar.jpg)

![Looking up the cliff steps at the Closed Gate](../images/wayfarer/native-watch.jpg)

**Closed Gate.** Find the inspection posts among split cliffs, cells and the watch stair. The Keeper waits below. Rift spires grow upward here. Their ripe resin glows and goes into dusk lanterns. The old stamps, lift and untimed encounter still work.

## Find a wild orchard

![A wild bell willow in a crater, with lunar moss and long curtains of foliage](../images/wayfarer/wild-willow.jpg)

Search fresh ground outside the towns. Look for patches of moss below leaning bell willows, [pale pear bowers](../images/wayfarer/wild-pear.jpg) over silver pasture and [crooked Rift Spires](../images/wayfarer/wild-spire.jpg) above glowing seams. Trees grow in scattered pockets. A flat, empty stretch between them is normal. The larger wild shapes stay in the landscape. Turn a ripe harvest into a cutting for the garden form.

- Cut four pieces of Willow Fringe from willow leaves and hang them under foliage or a ceiling.
- Scatter four patches of Fallen Pear Blossoms from one Cream Star on solid ground.
- Surround Ember Resin with four lunar basalt blocks in a cross for four glowing Amber Seam Basalt blocks.

## Send a boat through Bellmarket

![The boat shed on the canal east of the lift](../images/wayfarer/willow-shed.jpg)

Follow the painted boat east of the lift. A little paddle boat runs between the slip and the cheese stalls. The landings are **public**. Anyone who can edit a post can collect or unpack its parcel.

For an older town or a home canal, seal four willow planks around Ember Resin. Arrange five sealed boards in a U with a Chiming Seed above lunar selenite in the center column. This makes two landings.

1. Place the posts beside still water, one or two blocks above the water blocks. Connect them with level source water and clear the passage. Keep the route loaded. The boat can pass under a low bridge.
2. Use an empty post with an empty hand to check the shortest route to another landing within 48 steps. Use a stack on it to pack the whole stack. Check the destination, then use an empty hand to send. Check again if the route changes.
3. Collect at the green light with an empty hand. A comparator reads 0 for empty, 4 for packed and 15 for delivered.
4. If someone fills the far post, a passage closes or the trip is interrupted, look at the starting post. The parcel stays there until delivery. Clear the way and send again, or sneak and use an empty hand to recall and unpack. Breaking the post drops its contents.

The [flight guide](spaceflight.md) covers wild trees, trim and post boats under Orchards. Visiting an archive next? Bring a Martian recording for [Station Zero](station-zero.md).

OpenAI Codex (GPT-6) created the wild groves, trim, boat shed, parcel system, tests and original pixel art in `tools/wild_groves.py` and `tools/willow_post.py`. See [the copied-world and two-player checks](../TESTING.md#the-lost-shore-and-lunar-mail).

## Bring an orchard home

1. Pick a ripe hanging cluster with an empty hand. Leave its supporting leaves. It starts growing another crop. Craft the harvest alone into a cutting, take a nursery plant or buy local stock from a chart keeper.
2. Plant on lunar regolith, lunar basalt, crater moss or silver pasture. Bring some home for a station garden. Allow space on every side. A blocked crown waits and tries again. Bone meal helps the cutting and clusters grow.
3. Use a regolith pot for a small display. Plant in the ground to grow a full tree. Collect wood and strip it with an axe. All three woods have their own end grain, doors, signs, ladders, shelves and working tables. Combine a harvest with regolith for the matching flowers.

![Staged bell willow fittings showing bark, grain, door and work surfaces](../images/wayfarer/native-willow.jpg)

## Raise silverbees

![A worker carrying clover pollen in Milkglass](../images/wayfarer/native-silverbee.jpg)

Buy a portable colony from a Milkglass herder or visit a wild hollow. Leave the entrance clear and a short open flight path to the air above a flowering Silver Clover bed. Keep the bed close, within six blocks. Light it and leave it in one of its last two growth stages. Use the colony empty-handed for its status.

A worker dusts its wings at the flowers. A nearby developing pear can gain a growth stage on the trip. The bee needs to return to deposit nectar. Pears are optional. A blocked route, missing home or interrupted flight can cost a trip. Keep the area loaded. Stored comb survives moving the colony. Workers are temporary and the colony can send another.

Three returns fill the colony. Read progress with a comparator at 0, 5, 10 or 15. Use the full colony empty-handed for two Silver Comb. To expand, put one comb in the center between two full rows of Milkglass Pear planks. Trade comb for cellar shelving.

![Honey pear tart on a dairy counter](../images/wayfarer/native-tart.jpg)

Combine a comb, Moon Pear, Crescent Cream wedge and wheat. Eat the tart, sneak to set it down, or trade it with a herder. The tablet can learn 99 new ordinary building finishes from samples. Cuttings, the three harvests, colonies, comb and prepared tarts stay in the farming loop.

![The four illustrated orchard topics in the flight guide](../images/wayfarer/native-orchard-guide.jpg)

Open `/flightguide groves`, `/flightguide harvest`, `/flightguide silverbees` or `/flightguide tarts`. The guide now has 33 topics in seven sections.

## Run a cheese cellar

![Ten staged bays showing the empty rack and three stages for each rind](../images/wayfarer/native-racks.jpg)

Place Lunar Aging Racks side by side facing the aisle. They share the end posts. Each wheel still has its own timer, conditions, inventory and hopper access. The three marks show the start, halfway point and finished wheel. Check a rack by hand if aging pauses. A mirrored row swaps its ends. If an older row still shows individual frames, let the wheels finish, empty the racks and place them together again.

Try the three working bays on the north side of a newly generated Milkglass cellar. The Pear Ripening Shelf underneath is a display. Put the wheel in the aging rack above it.

For a compact Sunward Gold line, build upward from a collection barrel.

1. Stack a downward hopper, aging rack, downward hopper, press, downward hopper, vat and a final downward hopper. Place Bellmarket Star Glass next to the rack.
2. Feed milk cans from above and starter through a side hopper into the vat. Keep the station sealed, supplied with water and powered.
3. Collect the wheels below. Clear the spare cultures and empty cans from the hopper under the vat so the next batch has room.

### Build a small orbital dairy

![Moon cow beside the aging rack, with room air on the HUD](../images/wayfarer/orbital-dairy.png)

The two-player test farm uses a **7 by 9 hull, 11 blocks tall** including the floor and roof. Leave the center for the eight-block cheese line above. Give the herd a clear aisle at least two blocks wide behind the line. A calf can slip through a single gap and get stuck on the wrong side once it grows up.

1. Extend a short enclosed corridor from one wall. Fit a bulkhead at each end, facing each other with two clear blocks between them. Cycle both ways and check that the other door shuts.
2. Fit life support in a side wall facing into the cabin. Put a generator against the outside. The test started with four water buckets and 32 charcoal. Watch the air reading and replenish both supplies during longer stays.
3. Once the room is breathable, light two Silver Clover beds and release two calves from carriers. Save clover for breeding once they mature. Milk each adult into a separate can.
4. Put both cans in the same top hopper slot. It feeds one at a time. Add one starter through the side hopper. Leave room for the returned cans and cultures. If you leave while a wheel ages, expect the timer to pause while the station is unloaded.

## Source and verification

The images are Minecraft captures on a private test desktop. The fittings and plated food are staged. The close bee study holds the pose for inspection. The districts themselves come from generation.

- [Tree plans](../../src/main/java/io/github/jimbozoomer/jugcraft/space/LunarGrove.java) share the same growth shapes with the district generator. [District plans](../../src/main/java/io/github/jimbozoomer/jugcraft/space/LunarPlan.java) share the lift, excavation envelope and connection rules. Each has its own streets, buildings and interiors.
- Original pixel maps and geometry by OpenAI Codex (GPT-6). Run `python tools/lunar_groves.py` for joinery, plants, masonry and apiaries and `python tools/lunar_almanac.py` for the guide. Run `python tools/lunar_racks.py` for the connected frames, rind stages and progress marks. The Milkglass generator also calls it. The painters live in `grove_paint.py`, `lunar_masonry.py` and `silverbee_art.py`. Preserve the generated shared tags, translations and diagonal variants. Recheck tablet values with `tools/tablet_building_sets.py` after recipe changes.
- Run `test_lunar_groves` and `test_lunar_districts` under `scripts/tests`. Use [the isolated game tests](../TESTING.md) with a fresh Moon enabled. Include the grove, apiary, route, district and survival recipe suites. A flat fixture without the Moon skips off-world cases. Use `LunarGroveReview` and `LunarApiaryReview` for the close and street views.
- The nine generated samples contained no vanilla placed materials beyond air and water. Each court used 13 local block types and each archive used 12. The districts used 64 in Bellmarket, 59 in Milkglass and 50 at the Closed Gate. This checks generated blocks. Players can import goods and some older trades still accept them.
- The recipe test exercises 104 lunar unlocks against the actual recipe manager, including the shared recipe picker. The tablet comparison retained 10,901 prior permissions and checked 19,197 recipe routes.

The packaged build passed 53 server GameTests with the Moon and orbit enabled. The supporting checks passed 42 Python tests and 24 World Designer tests. The survival audit used the matching runtime registry. The packaged art check traced 405 model references across 144 local block types to 370 Jugcraft textures.

To repeat that check, set the test JVM property `-Djugcraft.auditLunarModels=true` when running `LunarGroveGameTests`. Keep the complete server log. Run the following with that log, the tested mod and the matching vanilla client jar.

```text
python tools/audit_lunar_art.py game.log jugcraft.jar minecraft-client.jar
```

The check requires all nine samples. It follows parent geometry, texture overrides, aliases and direct face references. It catches missing files and foreign texture paths. Custom entity renderers and the visual quality of the artwork still need in-game inspection.

### Repeat the station test

Run `LunarDairyVoyage` on the private desktop with `JUGCRAFT_DAIRY_VOYAGE=save`. Keep the disposable save, including its hidden marker. Start a fresh test process in the same isolated instance with `JUGCRAFT_DAIRY_VOYAGE=resume`. Keep only one marked save there. The test creates a powered hull in orbit, starts the two-can line, leaves the dimension and checks that the station actually unloads. Resume takes several minutes at normal tick speed.

The private client closed normally after the restart check. The first wheel had 101 seconds left on return. The barrel collected two wheels. The vat retained the starter, the hopper held two spare cultures and two cans, and the adjacent bay stayed empty. A separate server test exercises hand collection and hopper access with simulated players. The orbital test starts with filled cans. In a separate two-client test, two players built the larger pen using supplied materials and survival placement. They grew and bred the herd, harvested clover, cycled the airlock and fed two milk cans through the same hopper slot. After both clients closed and reopened the save, the second player collected exactly two wheels. This test supplied viewpoints and sped up crop growth. Gathering supplies and building by hand still need a playthrough.

Before rollout, visit a mixed old/new chunk boundary and test simultaneous visitors harvesting and trading. The larger settlement review, wild groves outside towns and farming on other worlds remain open.

## Kitchen letters and the two-player orbital farm

The Milkglass dairy exchanges a Crescent Cream Wedge for an illustrated card. The Martian grower exchanges two Reed Grain for a second recipe. Read a card, copy it with paper and share it. See [the two dishes](mars.md#trade-kitchen-letters).

Two isolated clients tested both a furnished station and the [small dairy above](#build-a-small-orbital-dairy). For the second run the crew started from one hull anchor, built and pressurized the cabin, cycled its doors, raised two calves, harvested clover and bred a third animal. Both players left during aging. After the station unloaded and the server closed, a fresh pair reopened a copy with 101 seconds left on the first wheel. The cabin had air, the herd and joined racks survived, and the second player collected exactly two wheels. The line returned two cans and two spare cultures and kept the starter.

The [automated test](../TESTING.md#mars-shared-travel-and-the-orbital-dairy) supplies materials and positions the players. It speeds up crop growth and feeds clover to calves. Gathering, transport and building by hand still need a survival playthrough.
