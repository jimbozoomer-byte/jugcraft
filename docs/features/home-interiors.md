# Home interiors

Use the [nine room references and modeling checklist](../plans/home-interiors-dec02/README.md) to compare the pieces in their original settings. Search the Functional Blocks tab by the names below or craft them year-round with agriculture enabled.

## Fireside

![A lit brick hearth, scrollwork, woven seat, gramophone and cream cabinetry in Minecraft](../images/home_fireside.png)

- Put a music disc on the **Brass Horn Gramophone** to play it. Use it again to eject the disc. The red record label appears when the platter is occupied. The vanilla jukebox stores the disc and plays the song.
- Use the **Woven Fireside Pouf** with a free hand to sit. Leave space above it.
- Line up **Recessed Brick Fireboxes** for a wider hearth. Use an empty hand to toggle each fire. The flames light the room without spreading to nearby timber. Place the separate **Scrollwork Fire Screen** in front, facing the room.
- **Cream Base Cabinet** and **Cream Kitchen Drawers** each hold 27 stacks. The fronts open while someone is looking inside. Both include the wood top. Use the thin **Honey Oak Countertop** by itself for matching ledges.
- Lay **Coral Polka-Dot Rug** tiles side by side. The cream edging follows outside corners and inside turns. The short ends carry the fringe. A driver's rug next to it keeps its own border. **Grouted Terracotta Tile** is the matching hard floor.

## Christmas entry and gallery

![Basket fir, doorway textiles, gold clock and carved fireplace in Minecraft](../images/home_entry.png)

Place the **Ribbon Fir in a Woven Basket** on a sturdy floor with three clear blocks above the floor. Leave some elbow room for the outer branches. The woven basket, looping white ribbon, red, gold and cream ornaments and wooden gold star form one piece. Break any section to collect the tree. This indoor decoration is independent of the seasonal tree in the spawn square.

The **Walnut Divided-Light Door**, **Paneled Entry Door** and **Ivory Filigree Door** each work as a single door or a pair. Place the second leaf alongside the first. Frame the opening with cream casing and wall panels. Place the gingham valance above the opening facing the room. The round piece above the doorway is a decorative clock with a fixed dial.

![Entry doors, openwork, shelves and framed notes in Minecraft](../images/home_doors.png)

Alternate the two recessed cubbies to mix books and pale flower pots. The pinboard, clock, woven hanging, brass sconce and sunflower wall basket need a backing wall. The sconce gives off light. The mantel houses, tower and jade vase stand on shelves. Repeat the white radiator and carved mantel side by side. Finish the room with the herringbone floor, potted topiary and broad potted shrub.

## Authoring and verification

OpenAI Codex (GPT-6) made the original block geometry, pixel art, integration and tests for this collection on December 3, 2026. The owner supplied the room references. The screenshots guide proportions, color and placement. The runtime models use newly drawn swatches and vanilla materials, including the animated fire and brick textures. The photos on this page are local Minecraft captures.

- `tools/home_interiors.py` lists recipes, drops, block states and model references. Run the normal material and texture generators to rebuild the resources. Keep the output names in sync with `HomeInteriors.java`. Multi-block inventory models use display scaling to retain spacing between details.
- `tools/home_art.py` supplies common timber, cloth and metal colors. The fireside, tree, entry and hall modules hold the individual silhouettes. The coral carpet shares the driver's rug quarter geometry and client neighbor checks. Each pattern has separate baked parts.
- Run `HomeInteriorsGameTests` for the Survival interactions. Run `HomeInteriorsClientGameTests` to rebuild the rooms, inspect shared pieces from different angles and compare a connected rug with an inside corner. Keep the review photos alongside the originals in the checklist when evaluating changes.

## Crafting list

The ingredients below can go anywhere in the crafting grid. Numbers in parentheses indicate how many pieces a recipe gives.

| Piece | Ingredients |
| --- | --- |
| Brass Horn Gramophone | Jukebox, Brass Ingot, Gold Nugget |
| Brass Swing-Arm Sconce | Brass Ingot, Torch, Gold Nugget, Stick |
| Butter Yellow Gingham Valance (2) | Yellow Wool, White Carpet, Stick, String |
| Carved Timber Mantel | Dark Oak Planks, Oak Slab, Dark Oak Slab, Stick |
| Coral Polka-Dot Rug (2) | Red Carpet, White Dye, String |
| Cream Base Cabinet | Chest, Oak Slab, White Dye, Iron Nugget |
| Cream Doorway Casing | Cream Paneled Wall, Birch Slab |
| Cream Kitchen Drawers | Chest, Oak Slab, White Dye, 2 Iron Nugget |
| Cream Paneled Wall (2) | 2 Birch Planks, White Dye, Stick |
| Framed Pinboard | 2 Paper, Oak Slab, Leather, Iron Nugget |
| Gilt Hall Clock | Clock, Dark Oak Slab, Gold Nugget |
| Grouted Terracotta Tile (2) | 2 Terracotta, Clay Ball |
| Honey Herringbone Parquet (2) | Oak Planks, Birch Planks, Honeycomb |
| Honey Oak Countertop (4) | 2 Oak Slab, Honeycomb |
| Ivory Filigree Door | Birch Door, Glass Pane, White Dye, Gold Nugget |
| Lattice Gallery Ledge (2) | Oak Slab, 2 Stick, String |
| Miniature Mantel Houses | Oak Slab, Brick, White Dye, Green Dye |
| Miniature Mantel Tower | Dark Oak Slab, Iron Nugget, Gold Nugget |
| Paneled Entry Door | Dark Oak Door, Glass Pane, Gold Nugget |
| Potted Hall Shrub | Flower Pot, Stick, 2 Oak Leaves |
| Potted Topiary | Flower Pot, Stick, Spruce Leaves, Oak Leaves |
| Recessed Book Cubby | Book, Oak Slab, Birch Planks, White Dye |
| Recessed Brick Firebox | Bricks, Campfire, Brick |
| Recessed Flower Cubby | Flower Pot, Oxeye Daisy, Oak Slab, Birch Planks, White Dye |
| Ribbon Fir in a Woven Basket | Spruce Sapling, Spruce Leaves, White Wool, Red Dye, Gold Nugget, Wheat |
| Scrollwork Fire Screen (2) | Iron Bars, Black Dye, Iron Nugget |
| Trailing Jade Vase | Flower Pot, Green Dye, White Dye, Vine |
| Walnut Divided-Light Door | Dark Oak Door, 2 Glass Pane |
| White Cast-Iron Radiator (2) | 2 Iron Bars, White Dye, Iron Ingot |
| Woven Diamond Wall Hanging | White Wool, Black Dye, Brown Dye, Stick, String |
| Woven Fireside Pouf | 2 Wheat, Brown Wool, String |
| Woven Sunflower Wall Basket | 2 Wheat, Sunflower, Poppy, String |
