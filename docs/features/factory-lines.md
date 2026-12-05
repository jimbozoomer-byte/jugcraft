# Factory lines

OpenAI Codex (GPT-6), local development. Install the same build on client and server. Existing blocks, inventories and machine identifiers stay in place. This pass concentrates on making a line understandable from raw stock to a finished part.

## Try one production line

1. Supply power to a Metal Press and a Wire Drawer. Face both fronts the same way. Standing in front, put the drawer directly to the right of the press and a barrel directly to the right of the drawer.
2. On each machine choose **Sides → Layouts → Left to right**. Check the compass names in the preview before applying. It enables pushing finished items. The preview lists all six changes. **Undo layout** restores the preceding settings while that menu is still open and the settings still match. Redstone, power and fluids keep their own settings.
3. Put a copper ingot into the press. Follow its plate into the drawer and look for three wires in the barrel. For a shorter line, feed the drawer ingots directly. The plate route uses spare material at the same yield.
4. If nothing arrives, use the Workshop Diagnostic Probe on the exact touching faces. Check the JE socket, item direction, push setting, redstone and free output space. For a formed installation, open **Factory lines → Port map**, choose a socket and count from the front left at the bottom. The front is the near edge of the drawing. Installed machines show compass directions. In a catalog preview, **Turn** changes the hypothetical orientation.

## Plan before building

Open **Factory lines** from a machine, starter workshop, formed installation or the Technology section of the Field Guide. Search by station, recipe, item or fluid. Selecting the station header lists that machine's jobs. Select an input for sources and an output for uses. **Makes** and **Uses** reverse the lookup. Hover for tank numbers, alternatives and chances. **Back** retraces a route. **Done** returns to the original menu. Powered work can continue. Leaving manual bench work pauses your input.

Pick 1, 4, 16 or 64 batches. **Plan** starts a worksheet. Select an ingredient on the left, then a supplier on the right. The worksheet rounds up to whole batches and exposes that supplier's inputs. Keep expanding or leave any part on **Gather**. **Run order** starts with the earliest dependency. **Copy list** copies a text version on request. **Resume** reopens this session's plan from another station. A new server recipe snapshot or disconnect clears it.

- Counts are gross supplies. Each branch budgets its own inputs. Check storage and reuse the displayed spare stock yourself. Alternatives are choices. A recipe with a bonus roll appears in search, but the worksheet only credits guaranteed products.
- Time and JE assume sequential base batches on one lane. Reserve tools and retained tank stock once per step. Allow for wear, fuel, startup, upgrades, availability and pauses. The worksheet never moves inventory or queues production.
- The index covers standard single and multi-input recipes, ordinary electric smelting, fluid jobs, formed recipes and the three starter stations. Special simulations, generation and world gathering can have no rows. Use the ordinary Field Guide or Build list for crafting. Reopen after a data reload. Large custom packs may hit the transfer limit. The panel reports an incomplete index.

## Choose between overlapping products

Some stock has two uses on one machine. For example, a Metal Cutter can turn copper plate into casings or wire. Open the idle machine, find casings in **Factory lines**, choose **Output filter**, then **Set output**. The confirmation page shows the proposed product. Clear the filter there to restore automatic choice. Simply looking at a job never changes production.

This edits the existing companion product filter. It selects a possible product, so any matching recipe that can yield that product remains eligible. It also affects helpers. Finish active batches and deliveries first. Clear a single entry before replacing it. Manage multiple entries and stock targets in the companion editor. The server rejects stale revisions, foreign or closed menus and edits without permission. Formed installations retain their dedicated recipe controls.

## Which machines can share work

| Equipment | Shared work | Reason to keep both |
| --- | --- | --- |
| Crusher and Pulverizer | The larger mill adds 42 missing breaking jobs from the shipped packs. | The Crusher is still useful early. Existing mill outputs, ore routes and bonus chances win on overlapping inputs. |
| Compressor and Metal Press | The press takes 18 plate jobs, including forming, laminating seven materials and reclaiming pairs of metal casings. | The Compressor retains high compression, storage packing and dense lead and steel. Those two plates already have press uses. |
| Press, drawer and construction | Draw copper or aluminum plate into wire. Press steel into siding, plate flooring into tread, concrete into pavers and board cast into fluting. Fire red kiln brick into clinker in the arc furnace. | Hand crafting remains available for builders. The starter bench keeps its original costs. |
| Small workshop and powered line | Compare hand, fuel, bellows and electric jobs in one browser. | Hand work still provides a low infrastructure start. |
| Legacy and formed processing | Compare common fluid recipes, power, lanes, retained inputs and products. | Formed machines have dedicated ports, clearance and throughput. Changing a saved footprint would disturb attached pipes. |

The detailed Crusher flywheels, Metal Press ram, Wire Drawer reels and Pulverizer drum animate on the client while powered work lights the controller. They coast to rest. The raised press clears its bed. Compact and alternate housings keep their own models. The animation adds no ticking entity or stream of packets.

## Maintenance and next decisions

- The server projects loaded recipes in `FactoryRoutes`. The index is requested on demand and reused until recipe reload. Hand and powered jobs share display code. The client sends no arbitrary stacks. Port geometry comes from placement data.
- `tools/machines.py` shares a reviewed subset at generation time. Rerun material generation after changing the independent industry packs. Custom server recipes remain independently editable. Keep input multiplicity in the guide, recipe viewer, audit and actual JSON.
- Run FactoryGameTests, MachineConsolidationGameTests, MachineMotionGameTests, JimtaDiagnosticsGameTests and JimtaProductionGameTests. FactoryClientTests exercises the browser, quantities, supply tree, filters, maps and menu return. FactoryDriveClientTests checks moving, idle, compact and alternate housings and restores the selected resource packs.
- Next compare specialist utility panels, particularly heat, battery direction, pumps and storage. Show a real cause and one remedy when a network stalls. Review large fluid ports against a running pipe line. Consider crediting surplus between worksheet branches only when the production order makes it available. Test a populated multiplayer factory before any retirement or conversion of placed equipment.
