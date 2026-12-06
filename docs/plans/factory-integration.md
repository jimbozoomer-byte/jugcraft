# Factory integration follow-up

Design proposals after the first [Factory lines](../features/factory-lines.md) pass. OpenAI Codex (GPT-6). The current build has working diagrams, diagnostics, shared jobs and the first utility connections. The [utility panels and port maps](../features/factory-utilities.md) now implement the first four rows. [Conversion meters](../features/factory-utilities.md#measure-a-conversion) cover the last row. The [measurement log](factory-measurements.md) covers all nine server cases. Player usability checks and unloaded-edge tests remain useful.

## Start with the spring tank

Build the existing spring drawing. Give the pump power, leave its tank full, and have a new player find the reason it stopped. Repeat with a blocked intake and a mismatched liquid. The next pass should let that player solve each fault at the machine without knowing the name of a probe.

Use the same drawing in the guide, machine panel and probe. In the pump panel put the intake below the body and the five eligible outlets above and beside it. Show a short live sentence under the body, for example “Water waiting. The tank above is full.” Allow a jump to the relevant guide. Put the metal intake ring underneath the model and paint the same outlet marks on the other five sides. Include an arrow and a shape for every colour cue.

| Existing equipment | Share | Preserve | Practical check |
| --- | --- | --- | --- |
| Electric and heavy pumps | One panel, assembly drawing, last intake, last delivery, fluid and charge. Read the installed tier. | Energy cost, rate and buffer. Show tube depth only for a tube machine. Keep the owner check separate from passive inspection. | Start with 1,000 mB in an isolated tank. Every mB removed must remain in the pump or receiver. Repeat with the outlet full and power interrupted. |
| Joined tanks and individual machine buffers | One gauge with the liquid name, amount, remaining space and compatible receiver. Label local and joined readings separately. | Bucket use, capacity, contents, comparator behaviour and claim boundaries. | Split a filled bank, reconnect, unload one side and return. Compare total fluid. Never disclose inaccessible storage. |
| Battery variants | One reserve drawing with current charge, cutoff and actual resume marks. Keep the existing mode names. | Installed modules, front direction, priority, power limit and reserve hysteresis. | Drain to cutoff, charge halfway through the restart band, reload, then cross the threshold. Confirm exactly when export restarts. |
| Large fluid sockets | Reuse the layer map. Highlight the selected socket on the placed structure while holding the probe. Display accepted liquid and direction next to the matching recipe. | Each footprint, retained fluid requirements and independent sockets. | Rotate through all four facings. Try the correct liquid in the wrong port, then the correct port with a full output. |
| Specialist adapters | Add a guide entry showing what enters, what leaves, conversion loss where applicable and one working neighbour on each side. | Different units, throughput, heat limits and transaction boundaries. | Show source debit and destination credit for one transfer. A blocked destination must never consume the same input twice. |

## Decisions on combining equipment

1. Share the recipe search, side labels, gauge drawing and explanations first. Compare input **counts**, guaranteed and chance outputs, retained ingredients, time, power and unlocks before sharing another job. Keep alternate products selectable. A new machine should earn its footprint through capacity, conversion or a genuinely different process.
2. Keep existing registry names and placed inventories. If a station becomes redundant, first mark its replacement in search and let both finish the same saved work. Replacing blocks automatically risks attached pipe orientation, filters and in-progress batches.
3. Use the same snapshots for the guide panel and probe where possible. Sample on demand, bound the history and forget it on close. Inspection must never claim a pump, load distant chunks or move items. Preserve explicit owner setup on older factory pumps.
4. Measure before expanding live dashboards. Run a fixed spring, steam and wire workshop after warm-up for five minutes with zero, one and four viewers. Record median and 95th percentile tick time, bytes per viewer, storage totals and completed batches. Repeat across a chunk edge and with a second claim denying transfers. Close every view and check that traffic and sampling return to idle.

## Useful combinations to prototype

* **Shift change.** Implemented the [Stock Relay](../features/factory-utilities.md#shift-change) to hold a warning until a second threshold. Four working drawings cover the bell, store, cell and automatic pump.
* **Maintenance walk.** [Fluid outlet tracing](../features/factory-utilities.md#walk-a-fluid-line) is implemented. [Cargo and power](../features/factory-utilities.md#follow-cargo-and-power) also support on-foot tracing. [Rotation tracing](../features/factory-utilities.md#follow-rotation) crosses inclined belts and stops at flywheel buffers. Direct heat exchange uses the adjacent face reading.
* **Construction orders** are [implemented](../features/factory-lines.md#start-from-a-field-guide-build-list). They remain a worksheet. No inventory reservations are implied.
