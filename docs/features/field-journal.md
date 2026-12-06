# Finding a project in the Jugcraft Field Guide

Open the inventory scroll or press **B** by default. If the book opened on a block, choose **Contents**. You do not need to carry a book. Use the contents pages to pick a task.

* **Find items** connects materials to their sources, recipe ingredients and workshop jobs. See [Find items](#find-items).
* **Magic recipes** shows the server’s station recipes and checks selected ritual layouts. See [Magic recipes](#magic-recipes).
* **Angler’s log** shows your catches and the waters to try next. See [Angler’s log](#anglers-log).
* **Quests** shows the illustrated paths and the individual things you still need to find. See [following a quest](#following-a-quest).

* **Search all guides** finds a topic, an item and the ingredients shown on recipe pages. Try `aurora concert globe`, `plan a night outside` or `technology map`. The list ranks exact titles first. A match in the body can also find a page. Select the result and press **Open page**. Escape returns from the reader. A chapter also has a **Find** shortcut.
* **Goals** groups existing accomplishments into 20 suggested paths. Choose any medallion to see what counts, your progress, and a related reading. The order is a suggestion. For instance steel and electric power are separate projects. Choose **Pin goal** for a small reminder during play. Open Goals again to resume, choose a different medal, or unpin. A completed pin stays until you change it.
* **Saved pages** holds up to 64 bookmarks, newest first. Save a path to keep the whole set of medals, or save an individual reference. **Remove** forgets that bookmark. If a page disappears you can remove its placeholder.

* **Build list** plans a recipe you have learned. Search by result with **Makes**, switch to **Uses** to look up an ingredient, or use **In hand** for an exact match. Set the total you want to own, up to 4,096. Choose **Build a list** and select a marked part to make it from another recipe. **Up** goes to its parent and **Gather** turns the part back into a shopping item. **Grid** shows the current step. **Pin supplies** tracks up to three shortages on the HUD. **Clear** asks before dropping the plan.

Use the wheel over the list to turn result pages, or over the description for longer text. With the search box focused, Up and Down select a result, Enter opens the reading, and Escape clears the query first. Buttons also work by keyboard. Hover for full titles on small displays.

## Find items

Choose **Find items** on the contents spread. Search a name, registry ID, place, moon or activity. Try `raw tin`, `waning crescent` or `Sugarplum Theatre`. Switch between field notes and the full enabled item registry, or hold a material and choose **In hand**. Scroll the left page for more matches and the right page for longer readings.

Ore pages mark the usual height range for the start of a vein and your current Overworld height. Check the surface biome too. The notes describe standard generation and possible finds. They never scan terrain or inventories in nearby chunks. Packs, feature switches and existing terrain can differ.

Follow a Hollow entry into the Blackpine Atlas. Use **Recipes** for server-shared crafting and **Factory** for the connected job list. The first learned recipe links to its ingredients. Click a shopping row or grid ingredient to compare all acceptable items. Returning keeps your existing plan unless you explicitly replaced or cleared it.

The 245 notes include wild crops, orchard fruit, trellises, fishing catches and everyday ingredients. Try `tomato seeds` or `clay ball`. First builds links directly to these notes from its shopping lists.

Run `python tools/field_sources.py --check` after changing deposits, harvests or chest tables. Regenerate without the flag. Check the illustrated route with ItemSourcesReview. OpenAI Codex (GPT-6) added this directory.

## Stamps and titles

Open **Quests → Stamps**. The twenty prints match the twenty paths. Select a print to see the title, your progress and a shortcut to the next objective. A faded print on the left is still locked. The enlarged print previews the design. Workshop stamps use rust ink, magic uses violet and the Hollow uses blue.

Complete all objectives on a path, then open the journal. Existing completions count too. The server records each earned stamp once, even if an administrator later resets an advancement. The quest checks themselves still follow current progress. Choose **Wear title** to display the corresponding title beside your existing name. Select that print again and choose **Remove title** to take it off. Titles start hidden. They grant no stats, currency or permissions.

The album belongs to the individual player and persists through death. Only the selected title key goes to observers. The client decorates an already visible vanilla name tag. Team visibility, chat names and the scoreboard stay intact. The first objective ID is a permanent collection key. Keep it stable, give any new path a server title and matching client die, and extend the five-column album before adding a fifth row. The dies are original pixel designs in the client. Run FieldJournalGameTests and QuestReview for award validation and the album controls. Implemented by OpenAI Codex (GPT-6).

### Two-player review

Run `TitleReturnReview` for an automated check. A real observing client follows a simulated second account through logout, reload, team hiding and title removal. For a manual check use two isolated profiles against one disposable server. Keep the clients windowed on a private desktop. Open the same collection on both. Earn two different pieces, pin on just one player and reconnect. Each player should see their own missing items. Restart the disposable server from its saved world and check the pin again.

Finish one path on the first account and open **Stamps**. Equip the title while the second account is nearby. The second account should see the gold title next to the first name, with their own stamp still locked. Removing the title should restore the plain name. Check that a hidden vanilla name remains hidden. Reopen the album after an advancement reset to compare the permanent print with the live objective.

## Following a quest

Choose **Quests**, then **Workshop**, **Magic** or **Hollow**. On small screens Workshop reads **Work**. Wheel over the left page or use Page Up and Page Down to turn through paths. Pick an icon on the right. Left and Right move between objectives when an icon has focus. Scroll the notes independently. The count beside the path is finished objectives. The count inside a collection is the number of finds.

For example, open **Hollow → The four houses** and choose the last icon. You can visit the houses in any order. Finding a keeper's prize marks that row. Choose its name to check recipes you have learned, or **Read guide** to find the place. A prize can come entirely from exploring. Some objectives also have a four-step project or a factory job lookup. The old **Goals** search still works. Choose **Quest details** there to open the same spread.

**Pin quest** follows one objective. When the server can name each part of a collection, the display suggests the first missing item. You can still collect any other part first. **Pinned** takes you back from another path. **Unpin** hides the display and keeps progress. The journal reads personal advancements, including existing saves and server revocations. It consumes no items and adds no payout or claim button. Any original advancement rewards still apply.

The server checks the open objective roughly every two seconds while the page is visible. Outside the book it checks only a pinned count. The checklist accepts at most 16 plain, single-item inventory criteria in separate required groups on a visible, authored advancement. Other conditions keep their written hint. Hidden predicates and arbitrary advancement data never go to the client. Disconnect clears the client cache. Install the matching mod on both sides.

## Tracing a recipe

Choose **Technology** or **Magic**, then **Map**. Jump to a chapter on the right or choose a tile. **Trace** draws just that junction. Read down from sources through the selected step to later uses. Each card says whether it represents a quantity, a station, a tool, another route or a related step. Choose a neighbor to follow it. Choose the highlighted step or **Full map** to return to the overview. The two small arrows beside Trace revisit up to 64 views with both scroll positions. Left and Right also travel through that history. Backspace steps back in a trace and returns to the route chooser on the overview.

Try **Steel Foundry → Trace → Iron Plate**. The recipe example needs two plates. You can see the workshop bench, its tool and the alternative metal press together. Clicking a listed input traces its source or checks your learned recipes. **Plan supplies** opens the build list. **Live recipe** shows the server page. The diagrams cover selected examples and the server can change recipes. A line alone imposes no unlock requirement.

OpenAI Codex (GPT-6) implemented the local quest and trace pages. Regenerate the three original landscape strips with `python tools/quest_landscapes.py`. Run QuestReview, FieldJournalClientTests, EncyclopediaProgressionClientGameTests and ProjectReview in the isolated client suite. FieldJournalGameTests covers the server checklist.

## What counts

The 91 goals use the existing personal Minecraft advancements. Reading the journal records any earned stamps at no cost. The original trigger decides whether finding an item, trading for it, visiting a place or performing an action counts. No separate claim, shared party total or second payout exists. A revoked advancement changes the live checklist. Earned stamps remain in the album. Reopen the index after earning unpinned goals. Your active pin updates during play.

The two route maps, the Engineer's Handbook, the Blackpine Atlas and the live topics share an index. The two printed books still work independently. Printed instructions describe the shipped edition. Server recipe rows come from the current server. Locked research stays out of the live index until the server supplies it. The public advancement paths and the atlas describe later discoveries, so readers avoiding spoilers can stay in their current chapter.

## Planning a build

For ten ladders, start with the three-ladder recipe. Four batches need 28 sticks. Follow the stick recipe and the oak plank recipe to see four logs on the right. Two oak logs and six birch planks cover that list because the sticks accept either wood. Move materials into a chest and the shortage returns.

The plan lasts for this connection. It reads normal crafting, furnace and stonecutting displays in your synced recipe book. An unavailable recipe drops out of the plan. Count on the pack and offhand only. The estimate uses item types, including alternatives shown on hover. Check special components yourself and allow for fuel, returned containers and tools. It cannot see installed blocks. It never crafts or moves anything.

Each layer allocates stock once, including overlapping choices. It rounds batches up and shares spare output across matching recipes on the same layer. Different depths and alternative production paths can leave spares. Expand at most six levels and 48 steps. A branch cannot loop back to its own product. Run `BuildListClientTests` for live recipe changes, stock, rounding, cycles, alternatives and the pin.

## Implementation and maintenance

* Edit the introductions, fallback chapters and ordered advancement IDs in `tools/field_journal.py`. The material generator reads the advancement display text and criteria. It rejects repeated IDs, hidden entries, missing translations and unsupported requirement groupings. Keep the atlas goals represented so both readers show the same counts.
* The client builds the text index when requested. Both readers split live pages with the same heading rules. Goal links prefer the matching illustration in the appropriate guide and fall back to a chapter or map. These are reading suggestions. The normal route diagrams remain the authority on dependencies.
* The server stores an optional advancement ID and up to 64 page fingerprints on a versioned player attachment copied on death. Fingerprints identify an edition entry by source and title or stable ID plus occurrence. Renamed, translated or temporarily inaccessible headings may need bookmarking again. Clients cannot supply progress, choose another reader or execute a command with a bookmark.
* A bounded private snapshot accompanies reads and changes. Only a pinned advancement needs a periodic comparison, once per two seconds. A changed count triggers an update. Disconnect clears the client copy. Keep both sides on the same edition.
* Exercise `FieldJournalGameTests` and `FieldJournalClientTests` alongside the Encyclopedia suites. For manual review try a second account, death and reconnect, a changed server recipe, a locked topic and a long title at minimum GUI size.

Local development, 4 December 2026. Code, guide text and checks by OpenAI Codex (GPT-6). The presentation uses existing Jugcraft book art and registered item models.

The local development fixture passed 41 required dedicated checks including the vanilla control. A hidden 960 by 720 client exercised the index, route and progression suites, including a jump into the third Night Garden topic, a partial four-house goal, saving, pinning and returning. Larger-window screenshots covered the reading list and HUD.

## Guided projects

Open **B → Contents**, choose the technology or magic route and select **Projects**. Try **Keep a tank topped up** in search. Bookmark a project to find it again. Page Up and Page Down turn the list. The four numbered stops are suggestions you can visit in any order. Back retraces a related project and returns to your previous reading.

* The workshop offers 22 starts, including [Bulk furnaces](bulk-furnaces.md). A hand bench can lead to fired building pieces or a mechanical line. Steel and electrical power have independent entries. Pick a problem first, such as sorting a shipment or keeping a buffer full.
* In a workshop step, **Factory jobs** looks up that station in the connected server's index. For a material it tries **Makes**, then **Uses**. Switch direction or choose **All jobs** to explore. A gathering, wiring or hand craft step can have no indexed job. **Recipes** looks up the example in the existing learned crafting browser. Your building worksheet stays available.
* Ten magic projects lead back to readings your character can use. A locked reading offers **Start here** until the relevant discovery. Where a step points to a diagram, **Open map** centres the matching node. **Guide** opens the named handbook page.
* The goal counter belongs to the existing advancement. Pin it to follow your character's progress. Visiting steps never awards credit, consumes items or requires a new quest save.

### Adding a project

Edit `src/main/resources/assets/jugcraft/encyclopedia/projects.json`. Keep the ID stable for saved pages. Give each card a short title for narrow windows, a concrete first action and four examples. Resolve a reading by its map key, handbook title or guide key. Link a relevant existing goal or leave it empty. Use the next project link for a practical follow-up. Keep optional advice separate from actual recipe requirements. Run `tools/check_mod_data.py` and the ProjectReview client walkthrough. It visits every step, tests the foundry links, follows a gated reading through discovery and exercises search and pinning.

OpenAI Codex (GPT-6), December local implementation. Further specialty writing, keyboard review across the entire book and multiplayer editorial acceptance remain open.

## Keyboard and reading history

Choose **?** on Contents for controls. Tab through controls and use Enter or Space on a button. The highlighted border shows keyboard focus on book tabs. Search guides, Find items and the Build list browser support Ctrl + F. In Find items use the arrows to choose a result, Enter to read it and F6 to switch sides. In Stamps use arrows or Home and End to inspect prints without changing your title.

In chapter readings use Alt + Left and Alt + Right to retrace links, or use the arrows in the footer. The last sixteen visits keep the topic and scroll offset for this connection. A fresh branch clears the forward trail. Pages removed on refresh fall out of the trail. Child screens retain their own Back controls.

The navigator tests cover repeats, branching, removal and disconnect. GuideKeyboardReview exercises actual handlers, including compact controls, returning from item notes, restoring a chapter topic and browsing the stamp grid. A complete screen reader and controller pass remains open.

## Magic recipes

Open **Contents → Magic recipes** or use **Magic recipes** at the foot of an item’s notes. The second route limits the book to work involving that item. **Clear** removes this limit. Search accepts station names, results, supplies and recipe IDs. Cycle **All arts** to narrow the results. Ctrl + F focuses search. Up, Down and the page keys move between results. Enter or F6 moves to the instructions.

* Try **Terrasteel Ingot**. The right page gives the mana cost and station. Scroll for your ingredient counts. **Copy missing** puts the remaining amounts and instructions on the clipboard. Click an ingredient for its acceptable substitutions and sources. A **Make** link follows a single ingredient into related magic recipes. Back restores the previous search.
* Counts cover one operation and include offhand supplies. The book assigns each carried item only once, even across overlapping alternatives. Check installed fittings, catalysts, individual enchantments and other stack properties yourself. The station decides whether it can perform the job. Opening the book grants no recipes or discoveries.
* For a Jug Nouveau glyph, look up its XP cost before visiting the Scribe’s Table. Search the apparatus for base items, charge and offerings. Enchantment cards show a book as an example. Check the starting level on the actual target. The catalogue omits levels that the connected server's enchantment cannot accept.
* For garden work, try **Pure Daisy**, **Brewery**, **Runic Altar** or **Elven Gateway Core**. Vials, flasks, incense and pendants have separate entries where supported. For forge rituals check the tier, centre piece, pedestal quantities, enhancers and base essence costs.

### Building a ritual

Choose **Layout** on a plate, gate or forge recipe. Horizontal plans face north at the top. Switch between floor and equipment. The gateway shows the front of the upright frame. Each letter corresponds to a material link. The large forge uses 48 plain, 9 gilded and 4 arcane stones. Keep space over the floor while forming it. Use Mundabitur Dust on the centre Smithing Table and upgrade the resulting forge through its rituals.

Aim within six blocks at the station, the middle floor tile or the gateway core before opening the guide. **Check** compares the nearby blocks, marks problems and gives coordinates. The gate chooses the closer match along X or Z. Use **Turn frame** to check the other direction.

**Trace in world** draws temporary outlines after closing the book. Follow the thicker white outline first. Amber marks a missing piece, red flags an obstruction or mismatch and blue offers optional stand positions. Hold the needed block to prioritize it. Finish the floor before the equipment appears. The guide rechecks four times a second within 32 blocks. It clears after the pattern matches, five minutes of play, a dimension change or disconnect. **Stop tracing** on any layout clears it early. It never places blocks, loads distant chunks or inspects anyone’s inventories. Verify gateway pools, mana, pedestal contents, permissions and other operating conditions separately.

### Catalogue maintenance

OpenAI Codex (GPT-6) added the station catalogue, shared pattern geometry and local tracing. The standard data yields 386 Nouveau, 294 garden and 72 forge cards. The server prepares this public list on demand, caches it for the current data load and invalidates it on reload. Choose **Refresh** after changing packs. Bounds are 800,000 bytes, 4,096 cards, 40 distinct supply rows per card and 128 example items per row. Excess and unsupported entries in covered families are counted. The catalogue is selective. Dynamic transformations, other schools and private discoveries still use their own guides. The compact and wide checks are MagicRecipeReview. MagicRecipeGameTests checks the payload, costs, alternate layouts and bad placements.

## Angler’s log

Choose **Angler’s log** in Contents. You can also find a fish by name under **Find items** and follow the link in its notes. The illustrated entry shows your personal count, best recorded weight, the biome where you landed it and possible waters. Hold the same species to compare its weight. For suitable fish the book estimates the fillets from a catch of your record size.

* Cast first to read the biome under your float. Alternatively aim at water within 32 blocks before opening the book. Without either, the entry uses your position. Cross a biome boundary and the local list changes.
* Cycle **All fish → Here → Uncaught → Caught**. Search by species or biome. Try Frozen Ocean, Jungle or Swamp. Ctrl + F returns to search. Use the arrows or page keys to browse, Enter or F6 to read. **Sources** opens the item directory. **Refresh** requests the latest rod records.
* Each new catch rolled on your own line counts, including extra catches in the same haul. Ordinary rods work. There is no backfill from inventories, trades, companions or buckets. Where fish weights are disabled or absent, the count still advances and the book remembers the first catch biome until a weighted record arrives. A tie keeps the earlier record.
* The standard tables include 38 entries across vanilla fish, regional fish, leeches and turtles. Some require biome tags that may have no matching waters on a particular server. **Here** describes potential catches for that biome. You still need fishable water. Ordinary fishing rolls, luck and other loot still apply. The separate field notes also describe boxes and open-water treasure.

OpenAI Codex (GPT-6) added the log. The server saves the player's own versioned records across death. It indexes the two public rod tables once on demand per data load, using registered biomes and loaded tags. The book does not roll loot, send private records to other anglers or scan the world for coordinates. The index supports direct item entries with biome predicates, including combined and inverted predicates. Other custom pool structures or modifiers can fall outside the guide. Limits are 128 species and 1,024 biome IDs. AnglerGameTests covers the habitat index, serialization and two separate players. AnglerReview supplies a known catch at the existing rod reward callback for a repeatable UI check.
