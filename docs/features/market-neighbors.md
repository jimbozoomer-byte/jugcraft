# Meet the market

Talk to a resident and click **Neighbors** in chat, type `/neighbors`, or use a placed Market Directory. Search by name or trade. **Friends** takes you from one resident to another. **News** lists the six most recent deliveries from the last three hours of running server time. Reopen the directory for fresh news. It never lists contributors.

![In-game directory](../images/market-neighbors/directory.jpg)

**Pin work post** adds a turn hint and distance to your screen in the Overworld. Reopen the directory and choose **Unpin** to clear it. It also clears on disconnect. The marker stays at the public workplace while the resident visits an inn or goes to bed. Watch members keep their posts. Inns carry essentials after other counters close. If the town has never been placed, browsing still works and pinning stays disabled.

The original 39 market residents have individual hair, clothes, accessories, friends and occasional conversation about work and deliveries. Their existing saved slots, names, routes, shifts and trades carry over. Styx, visiting guests and custom residents keep their models. No city rebuild is needed.

![The market roster in Minecraft](../images/market-neighbors/residents.jpg)

## Bring a lesson home

Use the **City Commission Board** near the market. You can deliver plain goods in batches. Return to collect before the board's counter rolls over. Each running server hour starts a fresh quota. Party credit recognizes contributions. Each player collects their own pay and one book per completed order. If the purse or inventory is full, make room and retry during that cycle.

| Order | Supplies | Pay | Illustrated lesson |
| --- | --- | --- | --- |
| Bakery | 32 wheat | 1 Jug | The Baker's Book covers planting, harvest and delivery |
| City Watch | 32 arrows | 1 Jug | The Watch Handbook explains jobs, hours, news and pins |
| Styx's Conservatory | 8 Stolas Starflowers | 1 Jug | The Vesper Journal introduces light readings and observation |
| Public Workshop | 16 Copper Wire | 2 Jugs | The Workshop Manual walks through a first working pylon |

![The workshop manual](../images/market-neighbors/workshop.jpg)

Set a book or its matching miniature on a solid surface and use it with an empty hand. Turn pages with **Next** and **Previous**, hover over examples for their names or choose **Find neighbors**. The desk models teach the same lessons as the books. They do not process items or power a circuit. The beacon, orrery and pylon also cast light.

![Four books and twelve teaching models, in order by commission](../images/market-neighbors/studies.jpg)

All 17 pieces, including the directory, have independent recipes. Pick up a book to reveal them. Use three planks across the bottom, feather at middle left, book in the center and the special ingredient above it. Use an emerald for the directory, wheat for the bakery book, an empty map for the watch, amethyst shard for the garden or redstone dust for the workshop.

## Maintenance

* `tools/market_neighbors.py` checks the original slot and first name in the town plan. Run `python tools/market_neighbor_art.py` after editing profiles. It rebuilds public details, 128-pixel skins, accessories and directory art.
* `tools/civic_studies.py` runs with the material generator. Keep names and footprints aligned with `MarketStudies`. The ordinary shop menu and the directory share counter mapping.
* Run `python tools/test_market_studies.py`, `LivingCityCommissionGameTests`, `MarketNeighborClientTests` and `MarketDirectoryClientTests`. Review the existing seasonal outfits and routes in a populated town before publication.

Local work by OpenAI Codex (GPT-6), December 4, 2026. Client and server need matching builds for the new content and resident data.
