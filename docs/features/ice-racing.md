# Time an existing ice track

OpenAI Codex (GPT-6) · December 4, 2026 · Jugcraft

A course is a set of invisible, directional gates in one dimension. The ice, bridge, scenery and signs can stay exactly where the builders put them. Several courses can share the same blocks. Matching server and client builds are required.

## Set up the first course

1. As an operator, stand on the track with one free inventory slot. Run `/icerace create harbor`. Substitute a short name using lowercase letters, digits, underscores or hyphens.
2. Equip the **Ice Course Survey Wand**. Face the direction boats should travel. Right-click the surface at the **left edge**, then the **right edge** of the starting line. Walk across if necessary. The wand records the exact points you click. Sneak and use a block to cancel a pending edit.
3. Follow the road and mark more pairs in driving order. At each bend, point the gate across the lane. Add pairs before and after a change in width, slope or direction. Each white arrow should point along the race. Blue lines should follow both shoulders.
4. **Right-click the air** with the wand to open the editor near the closest gate. The arrows page through gates. Adjust either edge, move both, flip a backwards gate, insert a pair after a gate or remove one. The half-block buttons change vertical clearance. The draft saves after each completed edit.
5. For a loop, leave gate 1 as the shared start and finish. Mark at least two more gates. Set the lap count in the editor. **Do not mark gate 1 twice.** For a one-way run, switch to **Sprint**. The last gate finishes the run. Two gates are enough for a straight sprint.
6. Keep **Limits on** to invalidate runs that cut outside the surveyed lane. Choose **Gates only** for open terrain between checkpoints. Both modes require the correct direction, height and gate order.
7. Press **Publish** and **Confirm**. Ride a practice lap in both a regular boat and the fastest allowed skiff. To adjust the route later, use `/icerace edit harbor`. Racers keep the last published layout until the new draft is published.
8. Write a sign with any wording you like, look directly at it within six blocks and run `/icerace bind harbor`. Players can use that sign with an empty hand to open the standings. You can bind several signs. Use `/icerace unbind` while looking at a sign to unlink it.

## Tall water elevators

Keep the boat centered over a continuous rising bubble column. Take the water outlet onto the ice at the top. Each tick in an upward column clears the submersion timer for a player steering a boat. Ordinary water and downward columns still eject submerged riders after 60 ticks. A prolonged gap in the bubbles can still cause a dismount.

In the December 14 server check, `WaterElevatorGameTests` advanced a player and an oak boat through 72 blocks at 0.5 and 0.25 blocks per tick. Before the change both runs ended on tick 60. Afterward the rider reached the top on both runs. This controls the boat position on a test server. The course itself still needs a test lap. OpenAI Codex (GPT-6).

## Bridges, tunnels and figure eights

Survey the lower road when you first drive through it. Mark the approach, the crossing and the exit **on the lower surface**. Continue around the route and repeat on the upper deck when you reach it. The two gates may share X and Z. Point each arrow in its own direction. Keep the lower gate's top below the upper driving surface. For a close crossing, select that lower gate in the editor and lower its ceiling.

The boat's centre is the measuring point. A gate extends 2.5 blocks above the clicked line by default, with 1.05 blocks of tolerance below for low curbs. Width can be 1 to 128 blocks. The ceiling can be 0.5 to 32 blocks above each gate. Track limits interpolate the two edges and heights between consecutive gates. They follow climbs, dips and banked ice. At a jump, allow room above the arc. At a crest, put a gate on top.

Only the current section can keep a run inside the limits. A neighbouring lane directly above, below or across it cannot rescue a shortcut. Even a flat crossover works when the gates lead racers into and out of each branch in order. For very tight bends, add shorter sections. If the editor reports a fold, check the arrows and look for intersecting blue edges **between that pair of gates**. Narrow the inside edge or insert a gate at the turn.

The overlay is private. Editing shows it for about a minute. Use `/icerace show harbor` for a longer inspection and `/icerace hide` to clear it. Green marks the start, amber marks intermediate gates and red marks a sprint finish. In a loop the green start also finishes each lap. Limits affect scoring only. Boats can still physically drive off the track.

## Race and read records

* Use `/icerace list` for open and closed courses, dimensions and start positions. Click **Board**, **Show**, **Info** or **Select** beside a course. Use `/icerace info harbor` for the gate list and follow the page links on long routes. Operators see their draft when one exists.
* Approach the start from behind the arrow. Drive through in the indicated direction. Several drivers can race at once. Each gets an independent clock, checkpoint splits, distance to the next gate and a finish time. Loops roll into the next timed attempt immediately.
* If multiple courses share a start, run `/icerace select harbor` first. Use `/icerace auto` to restore automatic detection. Use `/icerace stop` to abandon one run.
* Stay in the same boat as driver. Leaving a bounded lane, dismounting, switching boats, changing dimension, disconnecting, a position jump over eight blocks in a server tick or exceeding four hours ends an attempt. A run also ends when its course closes or changes. Return behind the start to try again.
* Use `/icerace board harbor` or a linked sign. Separate tabs cover vanilla boats, vanilla chest boats and 50, 100 and 150 cc skiffs. Other modded boat hulls share the **Other** tab. Each shows the fastest ten drivers plus your own best and rank. Tied times share a rank. Reopen the board to refresh it.
* The server measures crossing fractions within simulation ticks, including fast passes between samples. Displayed milliseconds are interpolated game time. A server running below 20 ticks per second advances the clock more slowly than a wall clock. Records are keyed by player UUID. Guests cannot submit times through the editor.
* Drafts, signs, published layouts and personal bests live in the world's saved data. Active runs end on restart. Publishing an unchanged draft keeps its records. Changing the layout, laps or limits starts another numbered edition. Use `/icerace board harbor 1` to read the original. Bound signs follow the latest edition.

## Operator shortcuts

| Command after `/icerace` | Effect |
| --- | --- |
| `wand harbor` | Resume a saved draft or replace a lost wand. Use after reconnecting. |
| `editor harbor` | Open the draft menu directly. |
| `edit harbor` | Copy the published layout into a draft or resume the existing draft. |
| `loop harbor`, `laps harbor 3`, `sprint harbor` | Choose a loop, set 1–99 laps or finish at the final gate. |
| `bounds harbor true` | Enforce continuous limits. Use `false` for ordered gates alone. |
| `left harbor 4`, `right harbor 4`, `move harbor 4` | Mark one edge or both edges again. Gate numbers start at 1. |
| `start harbor 4` | Make gate 4 the start of a loop. The editor calls this **Start here**. |
| `height harbor 4 1.75`, `flip harbor 4` | Set exact clearance or reverse the gate. |
| `insert harbor 4`, `remove harbor 4` | Insert a gate after number 4 or remove number 4. Up to 256 gates per course. |
| `undo harbor` | Remove the last gate only. |
| `discard harbor` | Remove the unpublished draft. Published editions stay intact. |
| `publish harbor`, `close harbor`, `open harbor` | Publish a valid draft or suspend and resume timing without erasing scores. |

The optional checkered ice, turquoise stripes, arrows, marshal light, flags, class boards and cups are decorations. The marshal can switch the light by hand. Timing always follows the surveyed points.

## Development checks

`RaceCourseGameTests` covers a stacked two-lap figure eight, sloped and banked limits, wrong-way passes, missed gates, multiple crossings in a tick, stored drafts, ties and archived scores. `CourseClientTests` surveys existing ice, edits a gate, publishes, drives a vanilla boat and a skiff, then opens both the sign and command boards. Test only in disposable worlds. Follow the private desktop instructions in [Testing](../TESTING.md).
