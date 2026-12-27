# Jugcraft guide trees

Open the inventory scroll or press **B**. The list on the left groups the different workshops, schools and adventures. Click a heading to fold it or a name to switch trees. A selected handbook expands to show its own chapters. The small arrow beside Jugcraft hides the list. Scroll over the list to reach later groups.

## Learn from a picture

Press **C** on a tree or click the compass beside Jugcraft. Pick an activity, then a stop. If you already have something in mind, hold it and press **I** on the map. The list shows where that item appears, including ingredients inside diagrams. An empty main hand uses the off hand.

| Try this | What to look for |
| --- | --- |
| Build a turbine | Open the cutaway with **C**, rotate with **R**, switch to the top view with **T**, and peel off layers with **L** or the wheel. |
| Make a circuit | Pause the Infuser with **P**. Click the timeline or use **↑** and **↓** to move one second at a time. |
| Pack for a build | The crafting grid compares your inventory with the pictured ingredients. Hover to identify a part. Alternate materials may also work. |
| Go prospecting | Compare your Overworld height with the ore bands. Click a band for its neighbours or an ore icon for sources. The bands show possible depths only. |
| Start a Moon dairy | Follow the cow to the milk can, press and cheeses. Use **Explore** to cross into a related chapter. |
| Learn a double jump | Click the highlighted board squares or use arrows and Enter. **U** undoes a move and **R** restores the example. Practice stays on your screen. |

Click a pictured material to see its sources or select it with **←** and **→** and press Enter. On small screens **Plan** and **Steps** switch between views. The footer icons show connected stops. **Map** or Backspace takes you back to the branch.

## Try a route

* Choose **Technology → JUGANISM → First machines**. Hover over **Your First Circuit** for the ingredients and time. Click for the full lesson, then go back to pick up the same branch. Other chapters cover automation, ore and fluids, generators, Meka gear and factories. **Engineering** has a separate set of branches for mechanical and industrial work.
* Choose **Magic → Magical materials** to follow the path to a wand. Open **Arcane Concordance** for research and milestones, **Jug Nouveau** for spells or **Jugania** for flowers. **J** opens the Concordance journal tree. **Shift + J** opens the detailed report.
* Under **Quests**, pick **Workshop**, **Magic** or **Blackpine Hollow**. Open an objective and choose **Pin quest** to track it during play. Under **Field projects**, follow the steps for a specific build.
* **First steps** connects item lookup, saved pages, goals, magic recipes, the build list, fishing, town life and spaceflight. Use its book icon for a full-text guide search. Looking directly at a block can open an inspection tree when the server has notes for it.

## Read the map

Arrows lead from an earlier step to something it helps with. The larger junctions mark starting points and major branches. Hover for an explanation and click to follow a link, open a lesson or inspect a recipe. Right-click an item to highlight its path back through the tree. Right-click it again to clear the highlight. This stays on the map and leaves your tracked quest alone.

Green checks on material and machine paths reflect what you carry now. Placed builds, quests and research use their own records. Moving an item out of your inventory can remove its check. Reading a page never grants an advancement. The server still decides which recipes, discoveries and workstations you can use.

| Control | Effect |
| --- | --- |
| Drag the map, turn the wheel | Pan, zoom around the pointer |
| Home, + or − | Fit the tree, zoom in or out |
| C, I | Open the activity map, find guides for the held item |
| Ctrl + F or the Jugcraft title | Search tree and node titles across chapters. Use Up, Down and Enter to jump to a result. |
| Tab, arrows, Enter | Switch between the list and map, select a neighbour, open it |
| Space | Trace the selected branch |
| Backspace or the return arrow | Retrace visits to other trees |
| H or ? | Show the controls |
| F6 | Request fresh guide and journal data |
| Esc | Dismiss search or help, then leave the map |

Each tree remembers its position and zoom while the guide is open. A detail screen returns to its parent. Specialist tools such as the spell composer and recipe planner keep their own controls.

## Extending the guide

Use `GuideAtlas.tree` with a stable identifier, group, title and real item icon. Add each step with `Tree.node` and supply a short action tip, optional progress check, optional destination and the IDs of earlier nodes. Use `Tree.place` for deliberately arranged clusters or let `AtlasLayout` arrange the chapter. For a series, register its parent in `GuideAtlas.family` so the sidebar expands that series together. Keep alternate or suggested paths clear in the lesson text.

`AtlasChapters`, `SupplementTrees` and `EngineeringTrees` supply the fixed chapters. `EncyclopediaTrees` and `FieldTrees` rebuild from current guide and journal data. Only the visible tree polls its progress checks every ten ticks. Link order has no effect on unlocking, costs or rewards. Keep the existing checks when opening a lesson that requires a nearby station or a held book.

For illustrated branches, register a `PictureGuide` in `AtlasChapters` before `activities(atlas)`. The compass discovers chapters with picture steps. Give each stop one action, a real item, a short hint and its parent IDs. Use `flow` for a sequence, `grid` for a workbench recipe, `plan` for a fixed overhead view, or `scene` plus `tier` for layers from the ground up. A dot is empty space. Bind each other character with `key` and use `jump` to connect a related tree. A `grid` must craft the stop's item. Use a plan for positions that are only illustrative.

## Verification

With the picture chapters, the fresh test world exposed 17 groups, 159 trees, 3,111 nodes and 3,010 links. Counts vary with server content and discoveries. The graph check inspects each tree's node spacing and link targets. The earlier atlas checks covered 16 Fabric test classes, including spell lessons, pins and bookmarks, workstation studies, the Dream Folio and inspection on a local dedicated server.

At 960×720, `PictureGuideReview` opened all 1,088 illustrated stops in 86 chapters and returned to each parent map. The client counted 1,029 flow rows, 168 layouts, 265 crafting grids, 72 collections, 28 depth charts, eight lunar phases, five practice boards and three size comparisons. The integrated server verified the result item for every grid. `AtlasReview` also passed at this size. At 1920×1080 the combined run stalled before its first world. A separate run passed `AtlasReview` and `GuideKeyboardReview` with 160 trees in that fixture. The exhaustive picture pass used the compact window.

A recipe check caught a conflict between Milkglass cheesecloth and white sheets. Follow the ranch guide to the cloths under the calf sign on a generated Milkglass dairy porch. See the [open recipe issue](../TODO.md#finding-and-starting-content).

Local client work by OpenAI Codex (GPT-6), 26 December 2026. See [test notes](../TESTING.md#guide-trees) and [the field journal](field-journal.md) for the related tools.
