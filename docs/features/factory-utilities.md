# Pump house and machine sockets

OpenAI Codex (GPT-6), local Jugcraft development. Use the same build on both sides. Start with [Factory lines](factory-lines.md) or the new pages in the Engineer’s Handbook.

## Fill a tank

1. Place a still water source under an Electric Pump. Put an empty tank above it and feed JE from the side. **Build guide** in either panel opens a drawing you can rotate and pin.
2. Open the pump with an empty hand. The center of the compass is the pump. North, east, south, west and up are eligible outlets. Each button shows whether that outlet is enabled. Hover to identify its neighbor. The blue intake is underneath. The brass collars indicate possible outlets. In the detailed machine pack the small rotors turn after successful strokes and coast for up to 12 ticks.
3. For a quick amount, sneak with an empty hand. Use buckets directly on tanks as before. Sneak with a Workshop Diagnostic Probe to take readings without changing settings. **Sent here** counts completed network pushes during this visit. Pulls by other machines and passing pipe traffic are excluded.
4. **Always** ignores redstone. **Signal on** and **Signal off** require the corresponding redstone state. **Paused** stops the pump. All four settings leave external extraction available. **Intake open** switches to **Drain only**, so the pump can finish delivering its buffer before you change liquids. Leave power on, wait for **Drained**, change the source, then reopen the intake. Closing an automatic outlet does not lock the tank or block independent pulls.
5. The workshop tube checks a loaded path up to 32 blocks down every five ticks. The operator needs access along that path. Legacy unbound tube pumps offer **Bind to me**. Opening the screen does not take ownership. Supply power and check that the operator can act if the tube does not extend.

| Pump | Storage | Ordinary transfer per stroke | JE per productive stroke |
| --- | ---: | ---: | ---: |
| Electric | 4 buckets | 100 mB | 8 |
| Heavy | 16 buckets | 1,000 mB | 40 |
| Workshop tube | 4 buckets | 100 mB | 8 |

A water source remains in place. A finite source such as lava requires room for a full bucket and has a cooldown after collection. Moving both in and out on one stroke costs once. Existing saves default to all five outlets enabled, intake open and continuous operation.

### When flow stops

| Reading | What to try |
| --- | --- |
| Tank full | Draw from the indicated bank, extend it with another tank or enable a different outlet. |
| Different liquid | Check the indicated receiver. Route the buffer to a compatible bank before changing feeds. |
| External pull only | Open a delivery face or use a separate extractor. |
| Intake idle | Check that the source is directly below an ordinary pump. Check access, fluid type and the source block. |
| Waiting for power signal | Redstone operates the switch. The motor also needs JE. |

The automatic hint covers directly touching tanks. Use [Fluid](#walk-a-fluid-line) for longer runs. The stroke display reports the last amounts and may read zero between draws. Use the history and delivery tabs to look over a longer interval.

## Read storage

**Tanks** compares the visible bank with an individual tank. Select a row to see the block position, liquid and amount. Hover for exact droplets. The list follows fill order, lowest first. Extraction starts at the highest. A tank keeps its own share when broken. A mixed group is labelled as mixed. Separate it or draw off the unwanted liquid. Each reading covers up to 64 loaded tanks connected along permitted faces. The meter stops at cells the viewer cannot inspect.

**Batteries** now show the actual reserve latch. At Keep 10%, discharge stops at 10% and restarts at 15%. A bank at 13% may be available or waiting, depending on the last crossing. Both states survive saving. Older saves without this bit use the previous startup default. With no reserve, any available charge may leave. Check the output direction, rate limit, priority, mode and any missing flow modules. A net rate of zero can mean supply matches demand.

## Connect a large machine

Open **Factory lines** at the machine. Choose the recipe you want to run and select **Port map**. The drawing faces you. The front is the near edge. Choose a row or tap a marked square. Repeated taps cycle through sockets sharing the same casing. The amounts are for one batch of the highlighted recipe. Browsing leaves the running job unchanged.

* Formed machines have exact ports. Inputs and outputs count separately. The live reading includes reserved output space where the menu exposes it. Check the machine's own status for venting, drain rules, other lanes and recipe locks.
* On ordinary fluid processors, **Other face** cycles through candidate exposed positions. Input 3 of the Chemical Reactor needs the top. The distillation tower suggests the delivery layer for each product. Suggested positions do not check whether another block occupies the adjoining space.
* Choose **Pin face**, close the menus and hold the probe. A frame outlines the selected face and an arrow follows the flow. The second coordinate is where a neighbor connects. Walk around to see the face. The marker respects depth and is local to the nearby loaded installation. Use the probe in air and choose **Clear socket** to reveal any previous build drawing.
* A catalog preview has no installed position. It can turn the drawing. Reopen at the actual machine to pin a face.

## Measure a conversion

Sneak and use the Workshop Diagnostic Probe. **Conversion** reports one real exchange, totals since observation began and the average per game tick over the last five seconds or less. JE means electric charge, KE means shaft work and HU means heat. A unit can stay in a buffer. **Sent here** measures separate deliveries, which may happen later. Pulls by neighbors are outside that count.

**Build guide** goes to a working example. In the guide, **Drives** and **Basics** switch between the two groups of four. Rotate, pin, follow the part list, then use **Start + test**. The four new drawings exercise both horizontal and six-way placement.

| Converter | Supply and load | Exchange |
| --- | --- | --- |
| Electric Motor | Battery on any face, shaft in front to a Tree Farm supplied with oak saplings | Up to 96 KE/t at 75% |
| Magnet Motor | Battery, front shaft to magnet dynamo | Up to 384 KE/t at 95% |
| Dynamo | Stirling rear shaft, empty battery input on another face | Up to 128 KE/t in at 75% |
| Magnet Dynamo | Magnet shaft, second battery | Up to 512 KE/t in at 95% |
| Workshop Kinetic Dynamo | Rear shaft, redstone on, operator available, battery input touching front | Processes up to 64 buffered KE/t at 85% |
| Electric Heat Generator | Charged battery, hot front against Stirling front | 5 JE buys 4 HU, up to 256 HU/t |
| Stirling Generator | Heater against front, cable or battery behind | 2 HU buys 1 JE, up to 64 JE/t |
| Stirling Kinetic Generator | Heater against front, shaft behind | 2 HU buys 1 KE, up to 64 KE/t |
| Electric Kinetic Generator | Stirling charge supply, front shaft to workshop dynamo | Up to 64 KE/t at 80% |

Motor costs round up per working tick. Dynamos carry hundredths of charge, shown before and after the last turn. A copper motor touching a dynamo can drive it and take its output back. Inspect that joint for a loss warning. Insert a shaft to separate the electrical faces. For ordinary electrical distribution, connect a cable directly.

The meter counts completed conversions only while someone is watching. It does not change balances or add saved state. The existing workshop owner and party check also guards that dynamo's readings. AdapterGameTests exercises all nine machines, including a stalled motor, a partial turn and the loop warning. AdapterReview opens a working bench and follows the meter into the guide.

## Implementation and art

* The existing meter owns the subscription. A direct opening can edit only its original pump. Server checks cover reach, visibility, build access, menu identity, controller replacement, rate and command bounds. The probe remains read-only. Opening a meter neither enumerates the pipe graph nor attempts a transfer. The client stores at most 61 samples.
* The first packet carries the complete reading. Later ordered updates omit unchanged fields. A 64-bit row mask covers a changing subset of a bank. Idle readings advance graphs with just a header. Controller coordinates use four signed menu words plus a validity flag. Pins read only local loaded blocks and clear on disconnect.
* Regenerate the new native block models with `python tools/utility_housings.py`. The standard generators also call it. New castings, enamel, gauges, rims and rotor frames are original procedural pixel art. The workshop variant retains its supplied side, top and moving tube from the existing Jimtafacts import in `tools/jimtafacts_factory.py` under `block/jimtafacts/factory/pump`. Its original model remains in Classic Machines. The owner library’s general machinery pump faces informed the contrasting intake and outlet marks. No originals were changed. Only a working-state transition rebuilds a mesh for rotor activity.
* Regression coverage lives in UtilityGameTests, UtilityReview, SocketGameTests, SocketReview and FactoryLoadGameTests. The benchmark uses simulated readers and an isolated server. See the [factory measurements](../plans/factory-measurements.md).

## Walk a fluid line

Open the pump or sneak and use a Workshop Diagnostic Probe on a processing outlet. Under **Connections**, select the outgoing face and press **Fluid**. Try the pipe itself if you are partway along a run. Use the arrows below the report to switch destinations.

* **Space** means a known receiver has room for this product. Power, redstone, scheduled strokes and competing outlets can still affect delivery. Check **Sent here** at the sender for measured deliveries.
* **Blocked** points to a mismatch, covered joint, closed pipe, outlet filter or full receiver. For example, a tank with lava stops a water line even with plenty of headroom.
* **Check** means the reader needs more information. A dry pipe has no product to compare unless the final filter specifies one. **Partial scan** means the reader reached a limit or an edge it could not inspect.
* **Pin route** copies this reading. Close the meter, hold the probe and follow the arrows to the end frame. It shows how old the reading is. **Refresh** at the source after changing anything. A replacement path may need a fresh pin. Use the probe in air and choose **Clear route**. The mark expires after ten minutes of game time and clears on disconnect.

Only an explicit click starts a scan. It checks at most 48 pipe positions and returns at most twelve results in breadth-first order. A loop visits each pipe once. The server checks access and loaded chunks before following each edge. It respects directional joins and the delivery filter at the last pipe. It can read native joined tanks and processor inputs including rotated formed ports. It never calls external storage providers, makes trial transfers, routes contents, loads distant chunks or predicts the share a branch will receive. Inspect unfamiliar equipment locally. A small accessible subset of a bank cannot certify the whole bank.

## Shift change

A single threshold can ring the Shift Bell repeatedly as deliveries cross the same mark. The Stock Relay remembers which limit it last crossed. Point a stock, tank or battery meter into its back. A comparator or redstone dust also works. The brass arrow sends strength 15 only out the front while on. The needle follows the input. Removing the source clears the output even in low mode. A connected zero counts as empty. An unloaded neighboring chunk is treated as absent and sampled again when available.

Open with an empty hand. In low mode 3 starts a refill and 12 ends it. In high mode 15 can light a full store and 10 clear it. Presets change limits only. Inside the band the output keeps its previous state, including after edits. Both limits, mode and output survive a save. Editing requires local build access.

Under **Build guides → Alerts**, try Bell, Store, Cell and Refill. Each can rotate and pin. The refill drawing powers the pump from a tank reading, routes liquid behind the switch and uses separate JE. It needs a water source. Try drawing down and filling again while watching the needle.

OpenAI Codex (GPT-6). RelayGameTests exercises real circuits and boundary values. RelayReview covers both extremes, the guide and the placed housing at compact size. Rebuild the gauge, its 17 needle positions and the two power states through tools/stock_relay.py in material generation. No per-frame renderer is needed.

## Follow cargo and power

Sneak and use the Workshop Diagnostic Probe, open **Connections**, select the outgoing face and choose **Fluid**, **Items** or **Power**. Page through findings, choose **Pin route**, close the meter and carry the probe. Follow the arrows to the marked block. Use the probe in air to clear the route. After a repair, refresh and pin the new reading. Both sides need this build because reports now include the network type.

* For **Items**, carry an example in your off hand. Start ahead of the first paint joint when testing coloured routes. Try an apple leading to an empty sorter. Add a matching filter and face the sorter into a barrel. Refresh to see whether one apple fits. The example stays with you. Component differences matter. An ordinary single chest or barrel can report room. Locked boxes, joined chests, unopened loot and unfamiliar handlers need local inspection. Check the actual supply, extraction and competing destinations yourself.
* For **Power**, start at a sender or cable. Compare free space and priority at each known receiver. Check the battery reserve before replacing wire. A low-rated spur can limit the connected network even when the direct path uses better wire. The lowest observed rating has its own pin. Compare against **Sent here** while the line runs.
* A scan is a snapshot with up to 48 network steps or states and 12 findings. A loop can send the same sample through one pipe in different colours. Private or unloaded edges can shorten the report. Missing or unsupported branches can change the real result. The probe never reserves space, moves a sample, opens loot, loads a distant chunk or continuously polls the route.

ItemWalkGameTests and PowerWalkGameTests compare inspection with real deliveries. FactoryLoadGameTests covers denied access. ItemWalkReview visits the controls and world trails. OpenAI Codex (GPT-6), local December follow-up.

## Follow rotation

Choose **Shaft** in Connections. Start at the drive and follow a selected branch through straight shafts, gearboxes and linked pulleys. A steam engine pushes behind its front. A crank pushes along its facing. A pulley inspected on its own starts at the chosen axle end. Begin upstream to include its belt. Arrows span inclined belts in a straight line. A hop counts the whole span once, regardless of length.

A flywheel ends one delivery and starts another. The marked face sends rotation. Check its stored work, then trace again from that face. For unfamiliar loads inspect the local setup. A turning texture alone cannot tell you how much work arrived. The scan checks at most 48 transmission parts and 12 results and applies the same access limits as the other readings. Heat passes between neighbors. Check the touching faces in **Connections** and the heat unit's local reading.

ShaftWalkGameTests compares the report with real delivery across an inclined belt, including a reversed wheel, a full wheel, a misplaced axle and a gearbox corner. The client walkthrough pins the distant wheel. Only the two pulley blocks count as route members along a belt.
