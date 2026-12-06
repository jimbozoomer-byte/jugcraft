# Bulk coke oven and steel foundry

Local Jugcraft work by OpenAI Codex (GPT-6). Install matching builds on both sides. The ordinary machines keep their existing IDs and saves. Both upgrades are optional and crafted around the corresponding empty machine. Empty the slots and tanks before picking it up.

| Upgrade | Clear floor | Height | Normal production at 20 ticks/s |
| --- | --- | --- | --- |
| Bulk Coke Oven | 4 × 4 | 6 | One coke from coal every 15 seconds |
| Bulk Steel Foundry | 5 wide × 6 deep | 6 | One steel from iron and coke every 10 seconds |

Stand at the front, looking into the footprint. Place the item at the front left. Use **Encyclopedia → Workshop projects → Bulk furnaces** for the sequence. The recipe book unlocks each upgrade on obtaining the corresponding smaller machine.

* For the oven, put blast furnaces either side of the ordinary oven, iron plates above and below and brick blocks in the four corners.
* For the foundry, flank the ordinary foundry with blast furnaces. Place a hopper between steel blocks across the top. Place a steel block between brick blocks across the bottom.
* A full oxygen supply gives a five-second pour at 400 mB per ingot. Partial supplies buy only the extra work performed. Allow three bulk ovens to keep up continuously. The four channels in the casting bed depict the pour. Take the product from the normal output slot.
* Connect through the existing side configuration, including on remote parts. The station job list is shared with the small machine. Times quoted on base recipes refer to the standard machine. The new casings use the same progression and processing logic with two steps per tick.

## Models and checks

Run `python tools/bulk_furnaces.py --check` for the two original voxel models, item miniatures, collision plans, linked data and foundry motion. Run without the flag to regenerate. Requires Pillow and NumPy for the art pass. The common material generator also writes the recipes, tags, loot, translations and rotor definitions. The static mesh is cut at cell boundaries. After omitting buried cuboids the generator checks the remaining shell and closes faces exposed by the removal. The inventory miniature also seals the seams and bakes the parked drive into the solid so its guides cannot overlap. Collision uses the matching local boxes in four rotations. The casing has one controller. Only the selected hot sections change on transitions, with periodic reconciliation at loaded chunk edges. The blower and slide use the existing client renderer.

The owner inspection tiles are byte copies from `art/owner-library/originals/Blocks/coke_oven_off.png` and `coke_oven_on.png` into `textures/block/hearth/eye_off.png` and `eye_on.png`. UVs on the rear inspection door join across slices. Original SHA-256 values in that order are `3f19f20bc131f69a45a79547a0af4148b106e2cde4060a33dc86ecbf486386a1` and `fe798e0706039402dcb81c14bfc11a9fd7899854a15155830d8f4a236ad8ea2c`. The existing Jugcraft gauge, grille, warning and panel tiles supply fittings. The generator authors the other surfaces and all geometry.

Run `BulkHearthGameTests` for placement, occupied cells, drops, ports, processing and a controller save in mid-pour. Keep the independent domestic `HearthGameTests` registered. `HearthReview` photographs both machines idle and working, checks the two moving parts and visits the yard after dark. The local geometry audit covered 199 distinct models, including the inventory versions.

## Cast parts

Open **Field Guide → Workshop → Steel casting**. This optional branch skips the plate step when making repeat parts. It costs the same steel and extra furnace fuel. The ordinary gear, blank and beam recipes still work.

1. Hammer one steel ingot into one plate at the Workshop Bench, or use a press. Craft a Foundry Casting Basin with steel plates at the top corners, a ceramic crucible in the middle, a furnace below it and brick blocks on either side of both. Place it by clicking any outside face of the bottom row of a complete Bulk Steel Foundry. The basin faces out. If placing on the floor, stand facing the foundry.
2. At a Workshop Bench use the arrows or scroll the list. Shape an Unfired Fireclay Lining and one unfired mould with a workshop hammer. Each blank costs four clay balls, one sand and two individual bricks. In a Small Ceramic Kiln fire the lining for 20 seconds and the mould for 15. Install both in the basin. They stay fitted after the pour.
3. Face Crucible Bellows into an exposed side. Choose the matching product, add ordinary furnace fuel and put finished steel ingots in the basin. It has its own inventory. You can move ingots with hoppers or carry them from the foundry. Smelting can continue independently.
4. Choose **Start Pumping** and keep the window open. For unattended work supply 8 KE per working tick through the back of the bellows. A crank and shaft work before electricity. The glowing channel shows a live pour.

| Fitted mould | Steel ingots | Batch out | Seconds at 20 ticks/s |
| --- | ---: | --- | ---: |
| Gear | 4 | 1 steel gear | 8 |
| Shaft | 2 | 2 steel shaft blanks | 5 |
| Beam | 7 | 6 steel I-beams | 14 |

Loss of air, an obstructed output or an incomplete or partly unloaded foundry pauses the job. Restore the condition or cancel to recover reserved steel. Spent heat stays spent. To change products, stop feeding steel, finish or cancel the batch, clear the output, then switch the mould and job. Hoppers leave both fittings in place.

OpenAI Codex (GPT-6) authored the basin, relief patterns and original cuboids in `tools/steel_casting.py` using the existing Jugcraft furnace surfaces. The normal starter workshop generator writes them. `CastingGameTests` covers shaping, firing, restart data, loss of support, refunds, drive direction and yields. `CastingReview` exercises paging and both drives on the client.


## Press batches

The **Batch Metal Press** works independently of the casting basin. Choose it for repeated orders or surplus shaft power. Use the ordinary press for single ingots or specialist recipes. Open **Field Guide → Workshop → Batch press** or read **Starter workshop** in the Engineer’s Handbook.

* Craft with a piston between two steel gears on top, a steel plate at either side of the middle row and an iron shaft between two steel blocks below.
* Stand at the front left of a clear 3 wide × 2 deep × 3 high space. Place facing into it. Connect the brass socket on your left at floor level. A hand crank supplies the full 16 KE per tick. Weaker feeds can combine. Later try a motor. The probe reads the socket and clutch without sending power.
* Hammer two steel plates, four clay balls and sand into the desired unfired die at a Workshop Bench. Fire it for 20 seconds in a Small Ceramic Kiln. Select the press job and fit the matching die. Feed above and extract below. A blocked output stops work. The die stays locked during the batch. Cancel to reclaim reserved stock if there is space.
* A plate die turns four matching ingots into four plates in five seconds. It supports iron, copper, tin, zinc, lead, nickel, brass, bronze, steel, aluminum, aluminum magnesium, invar, stainless steel, titanium, tungsten and thallite. The rod die makes four existing steel shaft blanks from four steel ingots in six seconds. The beam die makes six I-beams from seven steel ingots in nine seconds. Times assume continuous power and 20 ticks per second.

OpenAI Codex (GPT-6) authored the frame, dies, moving wheel and ram with the existing Jugcraft furnace palette. Run `python tools/batch_press.py --check` for the shell, collision, icon and motion. The regular material generator owns recipes and die items. `BatchPressGameTests` covers yields, firing, all orientations, partial work, overload, refunds, dismantling and a physical shaft. `BatchPressReview` checks motion on both parts and captures the controls.
