# Factory lines

OpenAI Codex (GPT-6), local development. Install the same build on client and server. Existing blocks, inventories and machine identifiers stay in place. This pass concentrates on making a line understandable from raw stock to a finished part.

See [Pump house and machine sockets](factory-utilities.md) for direct controls, bank contents, battery cutoffs and pinning a working connection on the installed machine.

## Try one production line

1. Supply power to a Metal Press and a Wire Drawer. Face both fronts the same way. Standing in front, put the drawer directly to the right of the press and a barrel directly to the right of the drawer.
2. On each machine choose **Sides → Layouts → Left to right**. Check the compass names in the preview before applying. It enables pushing finished items. The preview lists all six changes. **Undo layout** restores the preceding settings while that menu is still open and the settings still match. Redstone, power and fluids keep their own settings.
3. Put a copper ingot into the press. Follow its plate into the drawer and look for three wires in the barrel. For a shorter line, feed the drawer ingots directly. The plate route uses spare material at the same yield.
4. If nothing arrives, use the Workshop Diagnostic Probe on the exact touching faces. Check the JE socket, item direction, push setting, redstone and free output space. For a formed installation, open **Factory lines → Port map**, choose a socket and count from the front left at the bottom. The front is the near edge of the drawing. Installed machines show compass directions. In a catalog preview, **Turn** changes the hypothetical orientation.

## Plan a JUGANISM batch

Search **electric furnace raw iron** in **All jobs** to find the Energized Smelter. One ingot takes 200 ticks at 50 JE per tick. For a solar line, open the **Sun furnace** drawing below. To compare infusion supplies, search **metallurgic infuser redstone**.

* Choose **Feed** to run a batch with a solid ingredient or **Pipe** to supply the same batch in mB. Pick one route. A 20 mB redstone job takes two dust on the solid route. The worksheet assumes an empty machine and uses the base recipe without upgrades.
* The Presser consumes its listed parts. The CNC Stamper holds the die through the entire batch. The Precision Sawmill may drop sawdust, and the Recycler can finish without producing scrap. Only guaranteed output can cover the next job.
* The planner shows one base lane. Multiply capacity by the lanes you can keep supplied. An upgraded factory changes throughput and power demand.

## Plan before building

Open **Factory lines** from a machine, starter workshop, formed installation or the Technology section of the Field Guide. Search by station, recipe, item or fluid. Selecting the station header lists that machine's jobs. Select an input for sources and an output for uses. **Makes** and **Uses** reverse the lookup. Hover for tank numbers, alternatives and chances. **Back** retraces a route. **Done** returns to the original menu. Powered work can continue. Leaving manual bench work pauses your input.

Pick 1, 4, 16 or 64 batches. **Plan** starts a worksheet. Select an ingredient on the left, then a supplier on the right. The worksheet rounds up to whole batches and exposes that supplier's inputs. Keep expanding or leave any part on **Gather**. **Run order** starts with the earliest dependency. **Copy list** copies a text version on request. **Resume** reopens this session's plan from another station. A new server recipe snapshot or disconnect clears it.

- **Use stock** assigns a share of your own stored material to the selected input. Enter the total available across the plan and the amount for this input. Use available fills the latter up to the remaining total. Release sets it to zero. Apply saves the edit. If you try to allocate the same stock twice the old plan stays intact.
- The planner deducts assigned stock and earlier guaranteed surplus before rounding batches up. A step can use leftover output or a guaranteed side product only after the producing step completes. **Earlier** moves an entire branch ahead of the preceding sibling. The planner recalculates downstream counts. Bonus rolls never pay a requirement.
- For interchangeable ingredients, choose a producer or select **Exact only** in the stock panel to use one particular variant. An assignment also fixes the variant so the rest of the stack will match. To reopen the choice, release the assignment, select Any match and switch the source to Gather this. Item and fluid stores stay separate.
- **Gather** totals the remaining shortages. **Balance** lists assigned versus available material and leftover production. **Copy list** includes allocation by step. Stocks and choices are worksheet estimates. Check physical access, item condition and the right fluid grade.
- Time and JE assume sequential base batches on one lane. Reserve tools and retained tank stock once per step. Allow for wear, fuel, startup, upgrades, availability and pauses. The worksheet never moves inventory or queues production.
- The index covers standard single and multi-input recipes, [JUGANISM workshop jobs](#plan-a-juganism-batch), fluid jobs, formed recipes and the three starter stations. Special simulations, generation and world gathering can have no rows. Use the ordinary Field Guide or Build list for crafting. Reopen after a data reload. Large custom packs may hit the transfer limit. The panel reports an incomplete index.

### Start from a Field Guide build list

Set a building goal in **Build list** and expand the crafting steps you want to do by hand. Choose **Factory order** next to the pin button (**Factory** on narrow screens). It copies each missing material and its acceptable variants. A fully covered list needs no order. The pack has already been counted. Enter only additional storage here. The order leaves the original list, its pin and the separate machine worksheet alone.

Ten ladders take four crafting batches and 28 sticks. Expand sticks into planks, then planks into logs. With two of four logs already covered, send the two remaining logs to the factory worksheet. Choose a machine source or assign logs from storage. Back returns to the book. Reopening an unchanged order resumes it. If the shortages changed you can keep the old snapshot or replace it. Both worksheets are local to the current recipe session. Split a tree larger than 192 inputs. Repeated jobs on the current path and paths deeper than twelve inputs are excluded.

BuildListClientTests exercises transfer, pack credit, assignments and both replacement choices. FactoryPlanChecks covers ordering, repeated material, change rollback, separate units, exact alternatives and guaranteed co-products. FactoryClientTests runs it with real menus.

## Choose between overlapping products

Some stock has two uses on one machine. For example, a Metal Cutter can turn copper plate into casings or wire. Open the idle machine, find casings in **Factory lines**, choose **Output filter**, then **Set output**. The confirmation page shows the proposed product. Clear the filter there to restore automatic choice. Simply looking at a job never changes production.

This edits the existing companion product filter. It selects a possible product, so any matching recipe that can yield that product remains eligible. It also affects helpers. Finish active batches and deliveries first. Clear a single entry before replacing it. Manage multiple entries and stock targets in the companion editor. The server rejects stale revisions, foreign or closed menus and edits without permission. Formed installations retain their dedicated recipe controls.

## Which machines can share work

| Equipment | Shared work | Reason to keep both |
| --- | --- | --- |
| Crusher and Pulverizer | The larger mill adds 42 missing breaking jobs from the shipped packs. | Build the JUGANISM Crusher for new workshops. The original Crusher still works in existing factories. Mill outputs, ore routes and bonus chances stay intact. |
| Compressor and Metal Press | The press takes 18 plate jobs, including forming, laminating seven materials and reclaiming pairs of metal casings. | The Compressor retains high compression, storage packing and dense lead and steel. Those two plates already have press uses. |
| Press, drawer and construction | Draw copper or aluminum plate into wire. Press steel into siding, plate flooring into tread, concrete into pavers and board cast into fluting. Fire red kiln brick into clinker in the arc furnace. | Hand crafting remains available for builders. The starter bench keeps its original costs. |
| Small workshop and powered line | Compare hand, fuel, bellows and electric jobs in one browser. | Hand work still provides a low infrastructure start. |
| Legacy and formed processing | Compare common fluid recipes, power, lanes, retained inputs and products. | Formed machines have dedicated ports, clearance and throughput. Changing a saved footprint would disturb attached pipes. |

The detailed Crusher flywheels, Metal Press ram, Wire Drawer reels and Pulverizer drum animate on the client while powered work lights the controller. They coast to rest. The raised press clears its bed. Compact and alternate housings keep their own models. The animation adds no ticking entity or stream of packets.

## Follow a working example

Open **Factory lines → Build guides**, or hold the **Workshop Diagnostic Probe** in your main hand and use it while looking at open sky. Choose a line. The drawing looks down with north up. Use **+** and **−** to change floors, select a numbered square for setup, and read **Start + test** before loading anything.

| Guide | Build and check |
| --- | --- |
| Sun furnace | Leave sky above the Solar Generator. Place a Basic Energy Cube beside it. Sneak and use the empty output face with an empty hand, then place the Energized Smelter there. In daylight, try one raw iron. |
| Spring tank | Line a one-block hole and add still water. Put the pump over the spring, the tank over the pump, and feed the pump from a solar battery. The source stays. |
| Coal to wire | Point the heater and Stirling at each other. Feed its power through a battery and two cables. Follow the press, drawer and barrel instructions above. |
| Steam cascade | Stack a tank, two turbines and a boiler. Give each turbine its own iron shaft and Tree Farm. Feed both farms oak saplings. Connect a coal heater to the boiler's front. Select Superheated with an empty outlet, enable Auto down on all three stages, then add water and fuel. In a test with free capacity, 100 mB came back as 100 mB of water and the two loads received 400 and 200 JE. Keep both loads working. |

These four basic drawings share controls with the four [drive drawings](factory-utilities.md#measure-a-conversion) and four [alert circuits](factory-utilities.md#shift-change). All twelve can be pinned.

Stand where the first numbered block belongs, turn the drawing and choose **Pin at my feet**. Hold the probe in either hand within 48 blocks in that dimension. Gold outlines need parts, red indicates an obstruction or wrong facing, green fits. Blue shows front or shaft axis. The next requested position appears on the HUD. **Parts** groups repeated components, credits matching nearby placements and inventory, and opens known crafting recipes. **Copy list** includes startup notes. Manually check settings, supply and access. A pin never places or turns a block. Pin again to move or rotate the marks. Stowing the probe hides them. Clear the pin in the guide or disconnect.

## Read a running line

Use the probe normally for a quick reading. Sneak and use it for a live panel. Stay nearby, keep it in the main hand and keep the inspected block in sight. A protected neighbor can be unavailable. Each open panel samples twice per game second.

- **Connections** compares the two faces at a joint. A direction match is a starting point. Check contents, capacity, filters, controls, claims and specialist adapters separately.
- **Stored amounts** graphs up to thirty game seconds of levels. A level can stay flat under load.
- **Sent here** counts completed standard network pushes from the exact source block, by face. Check the source itself. Totals run from opening the meter. Rates cover up to the last five game seconds. Fluid volume combines all fluids. A zero can mean a pull, an item move, a different part of a large machine, a pass-through cable, a transfer outside the standard networks, or an actual stall. Closing the panel ends that viewer's counts.

Open a heat device with an empty hand. The manual crank works directly. The other panels show the relevant stores, directions, operating advice and a **How it works** page. A normal brass wrench click turns a heat device in place, including a filled boiler. Sneaking with that wrench on a heat device does nothing. Take care around other wrench targets where sneaking dismantles them.

The exchanger, boiler and steam turbine start in **Pull only**. **Auto down** sends up to 320 mB per tick through the ordinary transfer path. A blocked outlet keeps its contents and retries. Redstone pauses sending. The setting survives reload. All fourteen devices have detailed housings, with the existing alternate machines pack available for the original look.

## When a line stops

Start with the last machine that received anything. Sneak and use the Workshop Diagnostic Probe there. Watch one complete cycle, look at the sending face, then compare the receiving face. A full tank or battery alone cannot tell you whether the line is moving.

| What you see | First check | A small test |
| --- | --- | --- |
| The pump has power but takes nothing | The ordinary intake is underneath. The factory tube needs a clear path and permission down the column. A delayed draw can pause between strokes. | Put a still water source directly underneath and an empty compatible tank above. Watch the last intake and delivery separately. |
| The pump fills once and stops | Its output goes up or sideways. A different liquid left in a receiver can block a new supply. | Try a separate empty tank above the pump. Recover the old liquid before changing feeds. |
| A bank of tanks seems smaller than expected | Joined storage follows adjacent permitted faces within loaded chunks, up to 64 tanks per lookup. | Inspect both ends from inside the loaded area. Check the connection across any property boundary. |
| A charged battery sends nothing | Read the mode, front, reserve and restart value. A battery that reached reserve can still be waiting to recharge. | With a receiver that has room, charge past the displayed restart value and inspect the front again. |
| Steam stops at a full outlet | Check the grade of steam accepted below. Check **Auto down** at each sender, including the last turbine. | Give the bottom stage an empty receiver and a shaft load. Work upwards once that stage clears. |
| A press is busy but its neighbour stays empty | Check the selected product, output space, item faces and transfer method. Item transfers do not appear as delivered JE or liquid. | Take one finished batch to the next input by hand. If it runs, check the two connecting faces and the route between them. |

## Maintenance and next decisions

- The server projects loaded recipes in `FactoryRoutes`. The index is requested on demand and reused until recipe reload. Hand and powered jobs share display code. The client sends no arbitrary stacks. Port geometry comes from placement data.
- `tools/machines.py` shares a reviewed subset at generation time. Rerun material generation after changing the independent industry packs. Custom server recipes remain independently editable. Keep input multiplicity in the guide, recipe viewer, audit and actual JSON.
- Run FactoryGameTests, MachineConsolidationGameTests, MachineMotionGameTests, JimtaDiagnosticsGameTests and JimtaProductionGameTests. FactoryClientTests exercises the browser, quantities, supply tree, filters, maps and menu return. FactoryDriveClientTests checks moving, idle, compact and alternate housings and restores the selected resource packs.
- Run LineGameTests, JimtaHeatGameTests and LineReview for the four drawings, transfer counters, pressure, sight checks, real boiler and probe clicks, diagrams and housing views. ExampleLines supplies the drawings and the tested block arrangements. Keep changes to the drawings and their instructions together. Regenerate utility art through jimtafacts_heat and thermal_housings.
- The [utility controls and trace guides](factory-utilities.md) and earlier guaranteed surplus are implemented. Next compare a populated workshop with the [isolated measurements](../plans/factory-measurements.md). Check the latest tank updates, several real viewers, an unloaded boundary and the effect of moving an assigned stack to another step. Keep placed equipment, settings and inventories intact when combining jobs.

## Budget the utilities

Choose **Plan → Utilities** after assigning suppliers. The list follows only jobs still required. It reports one lane at base rates, in sequence. The peak electrical draw is the largest single step. Parallel machines, upgrades, transmission losses and setup time can change actual demand. The worksheet does not start equipment.

* A Batch Metal Press needs shaft power. Sixteen five-second plate batches take 25,600 KE at the socket. A motor's electrical input depends on the drive you actually build.
* Pump bellows by hand or supply the separate optional shaft amount. The heating fuel is required either way. Heated bench work also needs fuel.
* Coal is a comparison at 1,600 working ticks per piece. Fractions carry between jobs at the same station type. The estimate rounds up separately for each station. Bring extra when splitting work. Coal used as an ingredient stays in Gather.
* Select an item on **Gather** to check where to find it. Return to keep the worksheet. A crucible job lists reusable fittings alongside its feed. A saved plan can reserve tools separately for multiple steps. Check what you can move between them.
* **Copy list** includes the budget. The new heated bench mode uses the updated shared factory index. Use matching client and server builds.

OpenAI Codex (GPT-6), December 5. FactoryPlanChecks exercises mixed work, pooled fuel, optional pumping and overflow. FactoryClientTests follows the shopping link and checks electric, shaft and casting plans.
