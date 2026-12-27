# Jugcraft space travel

[Master TODO](../TODO.md) · December 10, 2026 · Local first expedition and longer-term plans

The [Wayfarer guide](../features/spaceflight.md) covers flight between home, orbit, the Moon and Mars. Visit [the lunar districts](../features/lunaryan-districts.md) and [the Martian canal cities](../features/mars.md). Meet the first three visiting factions above Bellmarket aboard [Seven Sails](../features/pleiadians.md) and at [the public pier](../features/lunar-convoy.md).

A first expedition should leave a launch tower visible from town, put friends together in a cabin with the Overworld shrinking below the windows, and end with a discovery. On the Moon, a perfectly ordinary crater rings like a bell. Follow the echo and an entire inhabited city unfolds beneath the dust.

The owner wants [Ad Astra](https://modrinth.com/mod/ad-astra) as the reference for rocketry, interplanetary exploration and powered, sealed habitats. The Moon, farmable cheeses, Lunaryans, friendly and hostile cities, Martian pyramids, the asteroid belt and all the outer giants are core requests. The names, story, destinations beyond those requests and mechanics below are design proposals. Build them with Jugcraft's art, industry and multiplayer systems.

[Flight](#flight) · [Stations](#stations) · [Moon](#moon) · [Cheese farms](#cheese-farms) · [Mars](#mars) · [Alien factions](#visitors-from-other-stars) · [First contact](#first-contact) · [Other destinations](#other-destinations) · [Delivery order](#delivery-order)

**Design direction, December 10.** Start new destinations with a reason to go there and something useful or memorable to do. Favor exploring, tending local farms, salvaging cargo, taking jobs and seeing a community change. Use puzzles sparingly where the story calls for one. Keep existing quests intact. This direction applies to the earlier sketches below.

## Flight

- [ ] **Spaceport.** Give players a buildable pad, gantry, boarding bridge, mission console, fuel loader, cargo lockers and landing beacon. Let spectators see the countdown, lift-off, distant exhaust trail and return. Protect nearby builds from launch effects.
- [ ] **Ships.** Start with a reusable lunar lander, then offer a crew shuttle with big windows and a cargo hauler with interchangeable holds. Model cabins, seats, instrument lights, hatches and deployed landing feet. Show what each upgrade buys in range, seats or freight capacity. Support solo launches on every route.
- [ ] **Spacesuit.** Build a pressure suit, visor, replaceable air tank, refill dock and maneuvering pack. Show air time, reserve, local hazards and whether the player can lift their visor. Let players refill at a settlement. Give an audible and readable low-air warning with enough time to turn back.
- [ ] **Launch check.** Show seats, passenger readiness, suit air, loaded freight, fuel needed each way, destination weather and a reason for any failed check. Offer a cancelable countdown. Warn clearly when the ship lacks a return reserve.
- [ ] **Fly it.** Lift off from the actual pad. Give the pilot steering, braking, a horizon indicator and optional landing assistance. Fly locally between docks, rocks and landing sites. Pick long transfers on an orbital chart, see the departure and approach from the cabin and resume control near the destination. Allow direct planet-to-planet journeys and station stops. Avoid generating an empty corridor of chunks between worlds.
- [ ] **Navigation.** Show visited ports, crew beacons, public stations, local gravity, suit requirements and a return route. Reveal hidden places through maps and exploration. Keep the pilot's selected route visible to passengers.
- [ ] **Launch windows.** Extend the [Meridian Observatory](../features/public-observatory.md) forecast with the next favorable Mars transfer. Display normal and discounted travel costs side by side. Use the Overworld calendar everywhere. Honor a quoted fare through countdown. Players can always leave at ordinary cost. Offer an ordinary onboard chart even on servers with optional astronomy disabled.
- [ ] **Recovery.** Drift Harbor has a free passenger ferry and remembers each traveler’s last Overworld launch. Provide rescue berths at the other first landings. Handle a pilot disconnect, full landing pad, destroyed beacon, death abroad and rescue of a stranded crewmate. Keep a ship, its fuel, its passengers and its cargo together exactly once across transfers and restarts.
- [ ] **Progression.** Build the first flight from accessible industrial materials. Lunar trade or exploration opens longer routes. Belt salvage improves cargo and station construction. Mars, Venus and the outer system reward specialization. Keep trading, building and exploration viable ways to advance. A player can fly home without winning a boss fight or waiting for a calendar event.

## Stations

**Players build the pressure hull themselves.** Start from an orbital docking collar and a small sealed starter cabin with finite emergency air. Let crews extend it block by block into a home, farm, freight port or public hotel. Show the planet below, local sky, sun and approaching ships through the windows. Offer orbital sites around multiple worlds.

### A working first station

1. Dock the ship, claim or name the berth and keep suits on. Fit hull panels, ordinary solid building blocks, windows and sealed service ports around the room. Close the inner and outer airlock doors.
2. Connect a generator or solar array, battery, water supply, powered oxygen maker, tank and room vent. Reuse [Jugcraft electricity](../features/machines-and-power.md), [battery controls](../features/batteries-and-power-management.md) and [fluid transport](../features/fluid-logistics.md). A small combined life-support unit can teach the same process before players build a larger plant.
3. Run a seal check. The panel reports room volume, power draw, production, consumption, stored air and time remaining. Highlight the first reachable opening when a room leaks. Distinguish an empty water tank, flat battery, open hatch and unfinished scan.
4. Wait for **Breathable** before removing helmets. A filled room holds air. Occupants consume it, leaks vent it and the powered system replaces it. Plants and sleeping quarters should work inside a habitable room.
5. Add a greenhouse and isolate it behind a bulkhead. Cut one window in a test bay. The bay should lose pressure, the closed living quarters should stay safe and repairing the window should allow the bay to refill.

### Airlocks and failure behavior

| Event | What the crew sees and can do |
| --- | --- |
| Leave for space | Enter from the cabin, close the inner door, recover chamber air into storage where possible, then open the outer door. Only the chamber cycles. |
| Come home | Close the outer door, fill the chamber from reserve or active production, then open the inner door when pressure matches. Provide controls on both sides and inside. |
| Two players press opposite buttons | The controller accepts one cycle, shows it in progress and keeps the opposite door closed. Check that nobody is trapped by a canceled cycle. |
| Door is broken or deliberately overridden | Trace the actual open path to vacuum, warn the crew and drain only connected rooms. Closing an intact bulkhead contains the loss. |
| Power or water runs out | New air production stops. Batteries, stored oxygen and the room's remaining air buy time. Display the countdown and offer a manual exit for suited players. |
| More rooms are joined | Equalize their available air by volume. Splitting a room, moving a vent or adding a second producer must conserve the air already present. |
| Station unloads | Persist the room state. Pause inactive simulation consistently. Recheck changed boundaries when loaded. An unloaded neighbor is unknown, never an automatic opening to space or a free supply of air. |

- [ ] **Construction set.** Include structural ribs, patterned hull plates, curved-looking corner trim, reinforced glass, viewports, grated walks, insulated pipes, sealed cable passages, bulkheads, double doors, docking tunnels, ladders, service hatches and numbered bay signs.
- [ ] **Interiors.** Add bunk pods, suit racks, lockers, galley counters, hydroponic trays, observation seats, instrument desks, a rotating planet display, emergency lights and wall gauges. Let players personalize home stations with ordinary Jugcraft furniture.
- [ ] **Controls.** Give a working two-door airlock a simple cycle button, text and icons for each state, optional redstone signals and a deliberate emergency release. Show which faces seal on glass, slabs, stairs, decorative panels, pipes, tunnels and doors. Furniture inside a room must not create false leaks.
- [ ] **Co-op.** Support named private, crew and public docks, guest visits, build permissions, protected controls and owner transfer. A public visitor can cycle an allowed lock and leave safely. Keep private cargo and destructive overrides restricted.
- [ ] **Performance.** Cache connected rooms. Recheck affected boundaries after edits or door changes, spread large checks across ticks and explain room size limits in the panel. Track air per connected volume on the server. Do not scan every block for every player every tick. Use the same rules in surface bases.

## Agriculture and settlement design

Follow the [planetary agriculture plan](planetary-agriculture.md) for every destination, including later additions. Start with [native lunar trees and building materials](planetary-agriculture.md#start-with-the-moon). Give each society its own farms, animal relatives, pollinators, foods and architecture. Apply the [project art standard](../ART_DIRECTION.md#standard-for-every-new-model-and-building) from individual servings to settlement skylines. The locations below describe the broader adventures.

## Moon

**Playable locally, December 7.** One answered court unlocks its archive. At marked sites a second lift reaches Bellmarket, Milkglass or the Closed Gate. Each has a vaulted hall, its own trades or trials, and individual progress. Charts can skip answered courts. World Designer controls spacing in new terrain. The merchants stay at their posts. The Closed Gate Keeper runs a timed or untimed floor encounter. The table below includes ambitions beyond the current game.

- [x] Build a first route through all three districts with distinct inhabitants, heraldry and rewards. Provide text cues for the bells, a shared working air room and an optional reserve fitting for an existing EVA pack.

### Why some cities welcome visitors and others became dungeons

Centuries ago the Lunaryans heard a second heartbeat inside the Moon. Their obelisks formed a vast instrument that could mask the sound and hide the entrances to their cities. When a signal from Mars answered, the cities split over whether to reply. Some reopened trading halls. Others sealed their gates and still enforce the quarantine. A third group wants to wake whatever is answering.

- [ ] **First clues.** Scatter solitary black obelisks, half-buried avenues, broken rings, enormous crater-edge processions and whole forests of pale stone needles. Give them distinct glyphs, silhouettes and tones. A safe landing near a small damaged marker teaches the first pattern by sound, visible pulses and matching carvings.
- [x] [A second way down](../features/lunaryan-districts.md#climb-down-without-the-lifts). At new sites with clear rock, follow a split in the regolith, cross the archive and climb down to the street. The original lift and its checks still work.
- [ ] Keep the existing tuning quest. For a future crater walk, let distant notes carry from the monuments to an open fissure. A visitor can follow the sound, spot the entrance from the rim or simply dig in.
- [ ] **Lunaryans.** Keep the moon-grey skin, tall mottled foreheads, large dark eyes and Western ranch clothes. The [Milkglass ranch hand](../features/lunaryan-districts.md#milk-rounds) now walks the pens and calls cattle. Extend the town with children, elders, porters, archivists and wardens with distinct clothing and routines. Write conversations about surface lights, rival cities, Earthrise and famous local cheeses.
- [ ] **Living city generation.** Carve large underground skylines with terraces, aqueducts, hanging gardens, market lifts and vaulted transit tunnels. Vary street plans, elevation, materials and neighborhoods. Use the same recognizable architecture for abandoned and occupied districts, with different layouts, inhabitants and purposes.
- [ ] **Readable allegiances.** Open gates, pennants, greeting voices and staffed air docks signal hospitality. Sealed crescents, evacuation notices and pulsing alarm obelisks mark hostile entrances before players commit. Give each faction its own standing per player. One visitor's choices should not close a public city for the server.

| Place | Who lives there and what players do | What comes home |
| --- | --- | --- |
| **Bellmarket**, a friendly city | The Open Chime guild runs an underground canal market. Deliver a cracked bell to a tuner, trade with map sellers, rent a breathable berth and ride a public lift. | City charts, chime doors, crescent lamps, a little bell moth companion and obelisk music blocks. |
| **Milkglass Terraces**, a friendly agricultural city | Herd soft, six-legged moon calves, tour luminous dairies and enter a cheese fair. Farmers exchange cultures and decorate their balconies with aging wheels. | Renewable livestock and crops, cheese molds, dairy tiles, recipes and a tiny calf plush. |
| **The Closed Gate**, a hostile quarantine city | Pale Wardens patrol empty squares and fortified galleries. Find three old inspection seals, escort stranded archivists through service passages or challenge the Gatekeeper beneath the customs hall. | Warden regalia, heavy vault doors, suit reserve upgrade and a quarantine ledger pointing to Mars. |
| **[The Inverted Choir](../features/lunaryan-districts.md#the-inverted-choir)**, a dungeon district | Follow a new Closed Gate's northern path under the suspended city. Salvage the belfry or opt into the Bell Below encounter and dodge its gravity rings. | Playable Undertone Stones and the Inverted Skyline. The mantle and reversible furniture remain proposals. |

- [x] **[Lunar fieldwork](../features/lunar-fieldwork.md).** Photograph the Earthrise observatory, stranded Groundfall cabin and glass tube nursery. Share contact prints. Bring a brood home and raise glass moths beside native leaves. Older terrain can be bare, so the book carries eight sets of bearings.
- [x] **The ranch porch.** Drain Cloud Cheese in the shade of the west pen and serve it with pears and honey. Look for the painted calf. Follow the pale treads at Closed Gate.
- [ ] **More discoveries.** Cut vaults under lonely obelisks and leave a derelict landing set with painted stars. Let visitors walk backstage, see how the scenery was built and recover a prop.
- [ ] **City variants.** Vary the plans within each guild, add more approaches to the lifts and check a first trip across old and new terrain. Keep returning visitors able to find fresh sites.

## Cheese farms

Make cheese a renewable lunar farming profession. Let visitors see the entire process working in a Lunaryan village before buying their first culture.

- [x] Raise both Moon cattle coats, grow Silver Clover under glass and milk adults. Import calves using carriers. Keep curd caps as a second farming route.
- [x] Sell replacement cultures. Drain a bundle in the vat, retain the starter, return the can and press a fresh wheel. Give hoppers distinct input and output access. Show progress and pause rack aging when conditions change.
- [x] Make Crescent Cream toast, Crater Swiss fondue, Eclipse Blue and Sunward Gold. Let players reproduce all aging conditions indoors.
- [x] Serve shrinking wheels and individual wedges, assemble a Four Moons board, exhibit a prize wheel, collect a rosette and fill rotating orders. Give farmers the Guild Orrery and other orbital furnishings. See the [food model rules](../FOOD_MODELS.md).
- [x] [Connect aging racks](../features/lunar-orchards.md#run-a-cheese-cellar) and keep separate wheels and timers. Verify a hopper line from cans through collection in a powered orbital test room across unload and restart.
- [x] Exchange copyable kitchen letters between Milkglass and the canal growers. Both recipes use produce from Mars and cheese from the Moon.
- [x] Run a sealed orbital herd and dairy with two clients. Save during aging, unload, restart and let the second visitor collect both wheels. The original test starts with a furnished station. The [construction run](../features/lunar-orchards.md#build-a-small-orbital-dairy) also passed from one hull anchor with supplied items, assisted movement and faster growth.
- [ ] Repeat with a crew building and stocking the farm entirely in survival. The cart currently stays where placed.

## Mars

- [x] [First expedition](../features/mars.md). Land and return with two travelers. Survey plazas, open the quay, trade from moored skiffs, play the Wind Harp, grow two crops and raise canal chickens. Enter a shared pyramid and collect the six panels and music individually.
- [x] Build the Cydonia relief beside Water Stair. Make the cheek climbable. Let each visitor read stored sunset through the eye and bring home a print.

- [x] [Regional markets](../features/mars.md#ride-the-market-tide) with a traveling pilot, new streets, local weavings, mirror beetle gardens and two return trades.
- [x] [The lost shore reply and Station Zero](../features/station-zero.md). Pair recordings in either order or visit the lunar Cantor. Project the coast, chart the next ridge, raise a local gust at the mast, compare three films and ride the two-seat tram. Visitors keep separate discoveries. The mast is available in clear weather.

- [x] [Survey Cydonia](../features/mars.md#see-the-face-from-orbit) at three angles from orbit. Mark the eye and use stored sunset on the ground to locate the pyramid.
- [x] [The Singing Cut](../features/singing-cut.md). Cross the glass tubes to a buried orchard and a glazier. Raise sailbacks and burrowing beetles. Hear competing accounts of the pyramid builders. Send parcels by miniature saucer.
- [x] Let natural dust storms uncover Station Zero near visiting players. Keep the mast usable on demand.
- [x] Divert water inside the flooded archive. Face the Red Archivists and the three-legged Keeper of Tides. Let each visitor recover the reply after a shared victory.
- [x] Bring home the miniature canal pump, hovering freight cart, capstones, two saucer exhibits, pressure glass and survey clothes. Return for copies and building supplies.

Use old space serials, hidden bases and optical illusions as fictional mysteries. Give players enough evidence to tell geology from theater and recognize the older signal underneath.

- [x] **[The pyramids](../features/river-ports.md).** Fresh cities use one of three regional skylines. Each has a public route beneath it. The eastern grower buys salt harvested in the baths. Silk from wrecked ferries keeps a market shaded. A buried theatre still plays for a crowd. The original tidal archive and older towns keep their quests.
## Visitors from other stars

The first local encounters introduce three civilizations inspired by UFO folklore. The wider settlements, visits to player stations and recurring relationships below are proposals. Keep the Lunaryans in charge of their own history. The Martian reply and lost ocean still have their existing explanations.

Give players a way to recognize a visitor through a station window before anyone speaks. A Pleiadian ship unfolds seven bright sails and offers a berth. A Reptilian vessel casts a long triangular shadow and demands a toll. A Grey disc is already there when the player turns around.

### Pleiadians

**Friendly.** Draw on stories of Nordic visitors from the Seven Sisters, telepathic contact and peaceful journeys aboard luminous ships. Their first act should be helping somebody. They offer directions and emergency aid even to strangers.

- [ ] **Model the visitors.** Tall, fair-skinned humanoids around 2.4 blocks high, with pale gold to platinum blond hair, light eyes and expressive faces. Give individuals different ages, braids, swept hair and profiles. Use ivory flight clothing, blue mantles, fine gold seams and a seven-star clasp. Animate an open-handed greeting. Show telepathy as readable dialogue with an optional soft chord.
- [x] **Meet the relief crew.** Aboard [Seven Sails](../features/pleiadians.md), patch the hatch, feed a rescued Moon calf and take home a rooted Pendant Orchard. Pilot Eira rewards the three jobs with a nightlight. The medic offers emergency care on arrival.
- [ ] **Ferry a family.** Carry supplies or fly a stranded family to Bellmarket. Later, those same people recognize the player at their destination.
- [ ] **Visit the garden ship.** Dock under a glass lake with fish swimming above the arrival hall. Explore an infirmary, seed exchange, sunlit homes and an observatory looking toward the Pleiades. Eventually follow the fleet to terraced settlements around Alcyone. Let farmers earn passage by supplying lunar cultures and restoring rare plants.
- [ ] **Invite a guest.** Earn a station call lamp. With permission to dock, a traveling medic or seed merchant visits a breathable guest room and takes local orders. Give the merchant a schedule on the dock board and a public port alternative.
- [ ] **Bring home** a powered recovery bed that consumes supplies, seeds for luminous hanging orchards, a seven-star cloak and a building set of pearl arches, gold inlay, blue glass, floating reading lamps, woven couches and star ceilings.

### Reptilians

**Hostile.** A conquering court from Draco steals navigation records so it can seize isolated ports and control the routes between them. Its officers wear stolen appearances. Give players fair, visible ways to uncover an impostor and rescue the person being impersonated.

- [ ] **Model the court.** Heavy scales, slit eyes, long tails, ridged brows and dark copper regalia. Give scouts narrow silhouettes, jailers broad plated shoulders and the sovereign a sweeping gold crest. Show the disguise slipping in a depot mirror, with a matching discrepancy in a readable passenger manifest for players without special graphics.
- [ ] **Follow the prisoners.** Start with an apparently helpful freight clerk at a staged belt depot. Two arrivals have the same name, but only one remembers where the cargo came from. Compare shipping seals, question witnesses or follow the departing barge. Keep impersonation inside authored encounters. Leave actual players, villagers, pets and personal stations alone.
- [ ] **Descend beneath Venus.** Hide a basalt capital below the cloud markets, with heated throne terraces, false embassies, hatcheries, confiscated cargo galleries and prison lifts. Vary smaller outposts across the belt and Mars. Route rescued captives back to their own ports where they can offer trades.
- [ ] **Challenge the Molting King.** In the first chamber the ruler borrows the appearances of the captives. Match each captive to a lit cell seal to strip away a disguise. In the second, enormous shed skins rise as decoys. The real king casts a moving crest shadow and leaves glowing tracks. Freeing prisoners opens a shorter escape and remains possible without defeating the king.
- [ ] **Bring home** a freight lift that connects two decks, a trophy crown with a shedding animation, a miniature prison barge, scale-pattern tiles, black basalt pillars, amber floor grates, bronze doors and a throne with glowing eyes. Let rescued artisans sell repeatable building supplies.

### Greys

**Neutral and deliberately hard to read.** They collect memories of places that might disappear. Sometimes their records save a life. Sometimes they finish recording a disaster without helping anyone. Leave open whether the visitors are individuals or different bodies sharing one mind.

- [ ] **Model the observers.** Short, slight figures around 1.3 blocks tall with oversized ash-grey heads, long fingers, tiny mouths and glossy black eyes. A taller archivist moves a moment before the others copy it. Use slow head turns, synchronized blinks and nearly silent movement.
- [ ] **The extra window.** Outside an observation port, a Grey looks back from an upside-down copy of the room. It taps a sequence on the glass. Repeat the sequence using a console to receive a boarding invitation. Render a small staged room with a few recognizable furnishings. Never copy a real base, chest or inventory. Offer the encounter at Station Zero for players without stations.
- [ ] **Missing time.** Aboard the saucer, opt into an examination, observe from the gallery or leave. After the examination the cabin clock jumps forward and a new memory appears in the player's journal. Keep actual world time, equipment, return berth and other players unaffected. Provide an obvious exit throughout.
- [ ] **Trade observations.** A Grey first offers three pictograms. Bring a recording of a ringing obelisk, a cheese wheel being opened or a thunder whale surfacing. The returned projection teaches one symbol in context. Keep translations in the Encyclopedia with text alternatives. Novel discoveries unlock exchanges. Repeated visits can fill gaps.
- [ ] **Find the archive.** Beneath the saucer port at Station Zero, walk through exhibits of the lost Martian sea, abandoned lunar streets and one room dated tomorrow. Later find the larger archive near Pluto. Let players disagree about whether its exhibits are predictions, reconstructions or mistakes.
- [ ] **Bring home** a projector that replays collected miniature scenes, a hovering specimen display, seamless silver paneling, dark viewing glass, recessed light strips, examination couches, a saucer ceiling lamp and a blinking Grey desk figurine.

### First contact

**Playable locally.** In [The Ship That Came Home Twice](../features/lunar-convoy.md), crouch and use the deck star aboard Seven Sails with both hands empty. The public pier is open even before the relief jobs. Read the invoice, speak to the Grey or inspect the blue shuttle's breakfast table. Pay four Moon Curds or volunteer to fight the Draco Jailer, then release Kit and Roan and decide who keeps the recording.

The longer story treatment below includes proposed scenes and interactions. The local route needs no signal puzzle, station or faction standing.

1. **Two arrivals.** A battered lunar dairy shuttle limps into port with a Pleiadian escort and one rescued cheesemaker. A second, spotless version with the same registration appears outside the window. Through its glass the entire crew is sitting down to breakfast, including the survivor standing beside you.
2. **The wrong breakfast.** Speak to the survivor. The crew always cut the prize wheel before departure. On the second ship the wheel is whole, the same cup falls every minute and nobody answers the radio. Answer three flashes to board. A Grey lets you pause and rotate the scene. Find a Reptilian freight seal reflected in the cup, also visible on the manifest when the scene pauses.
3. **Find the living crew.** The second ship is a recording. The Greys watched the abduction and preserved its last ordinary minute. Use the seal to locate a prison barge. A player who declines boarding can trace the same shipment through Bellmarket invoices. Repair a service lift, arrange a prisoner exchange with recovered cargo or defeat the jailer. The Pleiadians fly survivors home if the player's craft lacks seats.
4. **Decide who keeps the memory.** Ask the survivors whether to share the recording with their families, donate it to the Grey archive or keep it private. Reflect the choice in personal dialogue and a display scene. Everyone can earn the rescue rewards. Rewind past the start of breakfast and the supposedly empty ship has one passenger. A Grey is already sitting at the head of the table.

### Implementation order and checks

- [x] **Open the public berth.** Both shuttles, the Draco barge, Marn, the Grey observer and the optional jailer encounter are in the local build. Each visitor can rescue the crew, choose a recipient, take home a three-scene Breakfast Projection and trade more curds with Marn.
- [ ] **Extend the berth.** Add a dedicated Grey viewing room and a personal passport stamp before generating capital cities.
- [ ] **Give each relationship its own rules.** Pleiadians remember people helped and invite trusted guests. Reptilians remain enemies, with deeper strongholds revealed by recovered records. Greys remember observations exchanged and reveal symbols. Show discoveries and the next available lead in the Encyclopedia. Keep choices personal and let friends participate even at different stages.
- [ ] **Extend into player stations.** Add a powered contact console with hail, invite, decline and quiet settings. Respect berth permissions, seals, air reserves and dock availability. Stage outside sightings only near interested players. Visits expire cleanly. Never force boarding, interrupt life support or strand a returning player.
- [ ] **Make repeat trips worthwhile.** Rotate relief orders, prisoner origins and archive exhibits. Add matching stairs, slabs, trims, furniture, recipes and tablet prices for ordinary building pieces. Protect personal records and unique trophies. Give cosmetic titles such as *Friend of the Seven*, *Chainbreaker* and *Witness*.
- [ ] **Verify shared play.** Test the story solo, with two crews making different choices, with sound disabled and without shaders. Cover declining the saucer, a full dock, a closed airlock, logout aboard a visiting ship, server restart mid-rescue and repeat rewards. Keep return travel available and prevent copied cargo or duplicate survivors.

## Other destinations

Give every destination an inhabited place to return to, a distinctly dangerous expedition, an alien ecosystem, a renewable export and a recognizable building style. The giants use explorable cloud decks, floating settlements, ring habitats and nearby moons. Players should see the parent planet fill the sky and be able to descend into its fantasy landscapes.

### Asteroid belt

- [x] **[Drift Harbor](../features/asteroid-belt.md).** Land on the quay of a hollow asteroid, tend ice-fed roots and mineral grazers, trade with the crab salvager and salvage a shared wreck. Pilot the short hop to the ice tender and trace its hull pattern.
- [x] Brush [Grip Hares](../features/asteroid-belt.md#bring-grip-hares-home) for renewable climbing gear. Raise kits and transport them to other farms.
- [ ] Show slow rotation around the harbor and develop encounters between the working ports.
- [ ] **The Missing Convoy.** A rival salvage crew has towed wrecks into a maze around a dormant crystal creature. Reconnect lighted moorings to find the original passenger ship. Recover a tug upgrade, magnetic walking boots, salvage lockers and living crystal geodes. Add ordinary ore rocks, icy caves and empty drifting greenhouses between major sites.

### Venus

- [x] **[Orchid flotillas](../features/venus.md).** Ride trade balloons between floating markets. Trade nectar for greenhouse panes, shear balloon sheep and keep lantern moths at the nursery.
- [ ] **The drowned conservatory.** Descend through temporary clearings to a black-glass palace. A rival court of porcelain gardeners keeps grafting plants into its enormous Glass Queen. Restore ventilation to expose her flowering chambers. Earn heat-resistant suit lining, stained greenhouse ribs, glass roses and a living chandelier.

### Jupiter

- [ ] **Thunder ports.** Huge ray-like sky shepherds tow brass villages along the cloud bands. Ride a ferry alongside migrating thunder whales. Trade shed scales for barometers, striped cloudstone and insulated windows. Visit volcanic Io or the ice harbors of Europa as later excursions.
- [ ] **The Red Spot citadel.** Storm collectors have chained a weather palace above a permanent vortex. Follow the calm eye between moving towers and free a captive whale from the Tempest Regent. Earn a storm-powered generator upgrade, floating brass platforms, a whale mobile and red cloud glass.

### Saturn

- [ ] **Ring monasteries.** Bell makers with many delicate arms carve instruments out of singing ice. Follow luminous skate migrations along the rings. Trade tuned shards, pale tessellated floors, instruments and hanging planet ornaments.
- [ ] **The Silent Ring.** Exiled bell makers keep an abbey inside a fractured ring segment. Match moving constellations and bell patterns using visible symbols or sound to open the Choir Vault. Earn an orbital music box, shimmering ice arches, a ringed halo cosmetic and a navigation instrument that marks nearby ruins.

### Uranus

- [ ] **Sideways cities.** Build pale aquamarine settlements across cliff faces with the horizon turned on its side. Gliding ribbon creatures carry mail between the homes of friendly glasswrights. Cultivate hanging frost vines and trade for mirrored tiles, suspended lamps and unusual window shapes.
- [ ] **The overturned palace.** A rival glass court sealed itself into a rotating labyrinth. Change which walls become walkable inside marked rooms and find the real palace among its reflections. Recover gravity boots for special traversal zones, ceiling gardens, a captive aurora display and reversible stair ornaments. Offer a fixed-camera accessibility mode.

### Neptune

- [ ] **The deep blue.** Follow lantern buoys down through violent winds into an imagined abyssal ocean under the clouds. Bioluminescent navigators maintain pressurized bathysphere towns. Raise pearl polyps, meet long translucent eels and trade luminous coral masonry, portholes and pressure instruments.
- [ ] **The sunken lighthouse.** A splinter group lures expeditions into a trench with false beacons. Restore the real signal, cross flooded galleries and wake the enormous Sleeper Under Glass. Bring back an abyssal suit finish, long-range rescue beacon, luminous aquarium creatures and a rotating lighthouse lens for home ports.

### Further voyages

- [ ] **Mercury.** Move between shadow markets run by copper beetle merchants and sunlit mirror temples occupied by a rival foundry. Collect folding solar shades, reflective mosaics and solar upgrades.
- [ ] **More moons and distant worlds.** Explore Europa's under-ice libraries, Io's migrating kiln towns, Titan's amber sailing ports and a Pluto observatory receiving a signal from beyond the chart. Leave room for original star systems and seasonal expeditions.

## Reasons to return

- [ ] Give each people a local profession, readable silhouettes, distinct homes, foods, music, greetings and at least one civilian story. Vary encounters by location. Visiting a second planet should teach the player a different way to explore.
- [ ] Give each region small roadside discoveries, a friendly hub and multiple hostile site layouts. Vary the visits with navigation, rescue, salvage, farming and combat. Put useful trade stock and building recipes in settlements. Reserve memorable trophies and unusual upgrades for longer discoveries.
- [ ] Let merchants offer repeatable orders and sell bulk materials after discovery. Keep rare finds personal or renewable on a shared server. Record discoveries per player. Add optional passport stamps and cosmetic titles to the [Encyclopedia](../features/jugcraft-encyclopedia.md).
- [ ] Give builders matching stairs, slabs, walls, lights, doors, signs and furniture for regional materials where appropriate. Include search terms, survival recipes and [tablet prices](tablet-building-coverage.md) for ordinary building pieces. Keep unique quest objects, inventories and personal rewards protected from duplication.
- [ ] Make the trip home visible in a player's base. A finished observatory could hold a ringing Moon needle, a living orchid lamp, a projection of the lost Martian sea and an orrery that fills in as its owner travels.

## Delivery order

Each stage remains open until implemented and checked. Build one complete return trip early so travel, survival and exploration can be tested together.

1. **First round trip.** Launch from an existing Overworld save, steer a crewed ship into orbit, land near a lunar marker and return with an object and both passengers. Check saves, reconnects and failed arrivals.
2. **Habitable orbit.** Build a station by hand. Cycle a working airlock, live without a helmet, expand through a second compartment, exhaust backup power, isolate a breach and restore air. Test simultaneous visitors and a station crossing chunk borders.
3. **A living Moon.** Ship the first market, farm, hostile city and obelisk trail together. Verify a peaceful farmer and a dungeon explorer can each make progress. Expand to the other city variants and the Martian clue.
4. **Belt and Mars.** Deliver local free flight, salvage, launch forecasts, Martian trade and a complete pyramid expedition. Let players finish the two-world mystery in either visit order.
5. **[First contact](#first-contact).** Play the missing crew story at a public dock, then connect it to player station visits. Introduce all three visitors before opening their larger settlements.
6. **Venus and outer worlds.** Develop one destination at a time with its own inhabited settlement, dungeon, rewards and return route. Check variety at player scale before extending the chart again. Expand the Reptilian court beneath Venus, the Grey archive near Pluto and eventually the Pleiadian route beyond the solar system.

### Existing Jugcraft systems to build on

- Preserve [Rocket Post](../features/rocket-post.md) pads, delivery rockets, routes and saved freight. Give crew launch facilities distinct names and IDs. Reuse [vehicle assembly](../features/vehicle-assembly-bays.md) and existing industrial resources where they fit.
- Check [existing industrial gases](../features/cryogenics-and-rocket-fuels.md), [generation](../features/advanced-power.md) and [hydroponics](../features/hydroponics.md) before adding parallel machines. Keep lunar varieties distinct from household cheese.
- Use [World Designer](../WORLD_DESIGNER.md) and the [shared settlement tools](../features/world-designer.md) for authored terrain and cities. Register stable destination and station identities. Preserve old worlds and player builds. Bound generation, cabin checks and active encounters on a busy server.
- Add an illustrated first-flight guide, a cutaway airlock tutorial and a station troubleshooting page. Verify multiplayer and performance with the [isolated testing workflow](../TESTING.md). Compare memory and tick time with empty orbit, a large sealed station and several crews traveling at once.

OpenAI Codex (GPT-6) developed this proposal from the owner's December 7 brief.
