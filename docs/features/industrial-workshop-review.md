# Industrial workshop review

OpenAI Codex (GPT-6), December 4, local development.

## Reproduce the display

Run `IndustrialWorkshopClientTests` in the client game test fixture. It builds a temporary exhibition in a flat test world. It leaves existing worlds alone. The fixture checks 55 catalog entries as inventory icons, held items and framed items. For blocks it also checks the baked model and its quad sprites across 10,097 states. Many are combinations of cable connections. A state check alone cannot tell whether a machine looks right, so the fixture captures the placed objects too.

Read each display from left to right.

| View | Contents |
| --- | --- |
| Benches | Lathe, programming table, charging table, advanced crafting table |
| Service | Personal safe, barter station, magnetizer, luminator |
| Water | Regulator, distributor, solar distiller, steam condenser |
| Power | Four transformer tiers in ascending order |
| Engines and drive | Redstone, Stirling, combustion, electric and creative engines, followed by the kinetic dynamo |
| Transfer | Joined glass tanks, pump, chute |
| Field | Civil terraformer and brewing barrel |
| Copper, gold, iron and controls | Fourteen cable families with a straight connected run behind each end |
| Tools and packs | Forge hammer, wire cutters, toolbox, biogas jetpack and construction foam pack |
| Climate and terrain | All six terraformer plans |
| Hulls and boats | Rubber, carbon and electric boat items, then the three floating entities |

The last three views show the drives at rest, under power and after shutdown. The owner is a Creative test player so the creative engine can operate. Fuel, stored power and kinetic input are supplied in the fixture. The fixture draws power from the creative engine to keep its buffer from filling during the picture. The client waits for all six active flags and then waits for all six to clear after the signal is removed.

## Check the mechanics

Run `JimtaWorkshopTableGameTests` and `JimtaDiagnosticsGameTests` together. They exercise ownership, payment, failed outputs, energy use, fluids, engine quotas, transformer limits, lift conditions, boat travel, brewing, portable storage, programming, charging and cable routing.

Two new fluid checks are useful when changing the machines.

* Start the solar distiller with two millibuckets of water. Cover it after part of a cycle and leave it covered longer than a full cycle. It must keep both units. Uncover it. The saved progress should complete one unit before a fresh cycle could finish.
* Feed a distributor with its inlet facing a third tank. Hold it with redstone, then release it. Both side tanks should receive the same amount and the inlet tank should remain empty. Fill one side tank and switch modes. Only the remaining side should accept water. Account for the extra fill separately.

The companion regression run includes `JimtaTransportGameTests`, `JimtaUpgradeGameTests`, `JimtaAutomationGameTests`, `JimtaCivilGameTests`, `JimtaPaintbrushGameTests`, `JimtaWireGameTests` and `JimtaProductionGameTests`. Those checks cover representative routes and failure cases. Leave full multiplayer, every terrain transformation, long-duration throughput and loaded network combinations for their own review.
