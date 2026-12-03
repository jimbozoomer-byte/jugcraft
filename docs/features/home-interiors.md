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

## Kitchen and pantry

![Candle wheel, fresh produce, hanging utensils, larder and blue china in Minecraft](../images/home_kitchen.png)

The candle wheel lights the kitchen and extends slightly past its center block. Leave room around the rim. Frame a window with repeated swags. Alternate wall shelves with the stocked kitchen shelf and the open crockery shelf. The produce, preserves, plates and utensils on display are fixed decorations.

![Red enamel fridge, wicker hamper, carrot crate and stained glass in Minecraft](../images/home_pantry.png)

Both halves of the **Red Enamel Refrigerator** and **Paneled Kitchen Larder** open the same 27 slots. Each needs two blocks of height. Use a pickaxe to take the refrigerator home. The glazed cabinet and open hamper also hold items. The plaid cloth drapes over the front of a counter. Place the rack on top of a cabinet and the slatted carrot crate on the floor. The two-block stained glass includes the carved crown and sill. Its colored panes are decorative.

## Living room and television corner

![Settee, striped table, window seat and display case in Minecraft](../images/home_lounge.png)

Place the **Red Gingham Settee** with clear floor space on your left. Each cushion seats a different player. The open bench and both colored window seats also work as seats. Use an empty hand to sit and sneak to stand up. The white pillows are sewn into the settee model.

Build a long dining table with straight runner sections between two draped ends. Face the ends outward so the cloth hangs down at both ends. Add a plain table alongside for a wider surface. Fit the gold fringe between the gathered curtains, suspend the red pull under the middle and alternate plates and tins on the ledge above.

![Color bars, floor speaker, cassette plaques and sunflowers in Minecraft](../images/home_television.png)

Use the **Wood-Cased Television** with an empty hand to switch the test bars and light on or off. The speaker, telephone and cassettes are decorative. Mount the phone below a sunflower wall basket. The gold vase holds a separate freestanding bouquet. The parlor tree and butterfly case each need two clear blocks above a solid floor. The butterfly is my interpretation of the patterned ornament.

## Authoring and verification

OpenAI Codex (GPT-6) made the original block geometry, pixel art, integration and tests for this collection on December 3, 2026. The owner supplied the room references. The screenshots guide proportions, color and placement. The runtime models use newly drawn swatches and vanilla materials, including the animated fire and brick textures. The photos on this page are local Minecraft captures.

- `tools/home_interiors.py` lists recipes, drops, block states and model references. Run the normal material and texture generators to rebuild the resources. Keep the output names in sync with `HomeInteriors.java`. Multi-block inventory models use display scaling to retain spacing between details.
- `tools/home_art.py` supplies common timber, cloth and metal colors. The room modules hold the individual silhouettes. The coral carpet shares the driver's rug quarter geometry and client neighbor checks. Each pattern has separate baked parts.
- Run `HomeInteriorsGameTests` for the Survival interactions. Run `HomeInteriorsClientGameTests` to rebuild the rooms, inspect shared pieces from different angles and compare a connected rug with an inside corner. Keep the review photos alongside the originals in the checklist when evaluating changes.

## Crafting list

The ingredients below can go anywhere in the crafting grid. Numbers in parentheses indicate how many pieces a recipe gives.

| Piece | Ingredients |
| --- | --- |
| Amber Butterfly Display Case | Glass, Glass Pane, Iron Bars, Glowstone Dust, Yellow Dye, Honeycomb |
| Beaded Gold Window Fringe (2) | 2 Gold Nugget, String, Yellow Dye |
| Berry Preserve Jars | Glass Bottle, Sweet Berries, Sugar, Iron Nugget |
| Blue-Rimmed Plate Stack | 2 Brick, White Dye, Blue Dye |
| Books and Jam Display Shelves | Bookshelf, Spruce Slab, Berry Preserve Jars |
| Brass Horn Gramophone | Jukebox, Brass Ingot, Gold Nugget |
| Brass Lever Panel Door | Dark Oak Door, Brass Ingot, Dark Oak Slab |
| Brass Swing-Arm Sconce | Brass Ingot, Torch, Gold Nugget, Stick |
| Brown Plaid Counter Cloth (2) | Brown Wool, White Carpet, String |
| Butter Yellow Gingham Valance (2) | Yellow Wool, White Carpet, Stick, String |
| Candle Wheel Chandelier | 2 Oak Slab, Iron Chain, 3 Candle |
| Carved Stained-Glass Window | Glass Pane, Red Dye, Blue Dye, Green Dye, Dark Oak Planks |
| Carved Timber Mantel | Dark Oak Planks, Oak Slab, Dark Oak Slab, Stick |
| Coral Polka-Dot Rug (2) | Red Carpet, White Dye, String |
| Cream Base Cabinet | Chest, Oak Slab, White Dye, Iron Nugget |
| Cream Doorway Casing | Cream Paneled Wall, Birch Slab |
| Cream Kitchen Drawers | Chest, Oak Slab, White Dye, 2 Iron Nugget |
| Cream Paneled Wall (2) | 2 Birch Planks, White Dye, Stick |
| Dining Table with Draped Runner End | Dining Table with Striped Runner, String |
| Dining Table with Striped Runner | Painted Dining Table, Red Carpet, Light Blue Dye |
| Divided Tabletop Tray | Clay Ball, Red Dye, Blue Dye, White Dye |
| Floating Oak Shelf (2) | Oak Slab, Stick, Honeycomb |
| Floral Plate Ledge | Oak Slab, Brick, White Dye, Poppy |
| Framed Cassette Pair | Item Frame, Black Dye, Red Dye, Yellow Dye |
| Framed Pinboard | 2 Paper, Oak Slab, Leather, Iron Nugget |
| Gathered White Side Curtain (2) | White Wool, White Carpet, String, Stick |
| Gilt Hall Clock | Clock, Dark Oak Slab, Gold Nugget |
| Glass-Front Counter Cabinet | Chest, Spruce Slab, Glass Pane, Iron Nugget |
| Gold Sunflower Vase | Flower Pot, Gold Nugget, Sunflower |
| Gold-Tasseled Cream Swag (2) | White Wool, String, Gold Nugget, Yellow Dye |
| Golden Preserve Jars | Glass Bottle, Honey Bottle, Sugar, Iron Nugget |
| Grouted Terracotta Tile (2) | 2 Terracotta, Clay Ball |
| Honey Herringbone Parquet (2) | Oak Planks, Birch Planks, Honeycomb |
| Honey Oak Countertop (4) | 2 Oak Slab, Honeycomb |
| Ivory Filigree Door | Birch Door, Glass Pane, White Dye, Gold Nugget |
| Kitchen Cutlery Board | Dark Oak Slab, Iron Ingot, Iron Nugget, Stick |
| Lattice Gallery Ledge (2) | Oak Slab, 2 Stick, String |
| Lemon Yellow Saucer (2) | Clay Ball, Yellow Dye |
| Miniature Mantel Houses | Oak Slab, Brick, White Dye, Green Dye |
| Miniature Mantel Tower | Dark Oak Slab, Iron Nugget, Gold Nugget |
| Narrow Walnut Bookcase | Bookshelf, Dark Oak Slab, Stick |
| Ochre Window Seat | Open Window Bench, Yellow Wool |
| Open Crockery Shelf | 2 Spruce Slab, Brick, Blue Dye |
| Open Wicker Hamper | 2 Wheat, Barrel, Stick |
| Open Window Bench | 2 Oak Slab, Spruce Planks |
| Painted Dining Table | Oak Slab, 2 Birch Fence, White Dye |
| Paneled Entry Door | Dark Oak Door, Glass Pane, Gold Nugget |
| Paneled Kitchen Larder | Chest, Dark Oak Planks, Dark Oak Door, Gold Nugget |
| Parlor Tree in a White Planter | Flower Pot, Jungle Sapling, Bone Meal, White Dye |
| Pink Check Side Table | Oak Slab, Birch Fence, Pink Wool, White Dye |
| Potted Hall Shrub | Flower Pot, Stick, 2 Oak Leaves |
| Potted Topiary | Flower Pot, Stick, Spruce Leaves, Oak Leaves |
| Recessed Book Cubby | Book, Oak Slab, Birch Planks, White Dye |
| Recessed Brick Firebox | Bricks, Campfire, Brick |
| Recessed Flower Cubby | Flower Pot, Oxeye Daisy, Oak Slab, Birch Planks, White Dye |
| Red Curtain Pull | 2 String, Red Wool, Gold Nugget |
| Red Enamel Refrigerator | Chest, Iron Door, Iron Ingot, Red Dye, Snowball |
| Red Gingham Settee | Red Wool, White Wool, Oak Planks, 2 Feather |
| Red Window Seat | Open Window Bench, Red Wool |
| Ribbon Fir in a Woven Basket | Spruce Sapling, Spruce Leaves, White Wool, Red Dye, Gold Nugget, Wheat |
| Scrollwork Fire Screen (2) | Iron Bars, Black Dye, Iron Nugget |
| Slatted Carrot Crate | Oak Slab, Stick, 3 Carrot |
| Slotted Dish Rack | Birch Slab, Stick, Brick, White Dye |
| Stocked Kitchen Shelf | 2 Spruce Slab, Beef, Carrot, Beetroot |
| Tea Tin Ledge | Oak Slab, Iron Nugget, Red Dye, Yellow Dye |
| Trailing Jade Vase | Flower Pot, Green Dye, White Dye, Vine |
| Walnut Divided-Light Door | Dark Oak Door, 2 Glass Pane |
| Walnut Wall Telephone | Oak Planks, Iron Nugget, Black Dye, Redstone, String |
| White Cast-Iron Radiator (2) | 2 Iron Bars, White Dye, Iron Ingot |
| Wicker Gift Basket | 2 Wheat, Paper, Red Dye, Yellow Dye, String |
| Willow Knitting Basket | Wheat, String, Red Wool, White Wool, Stick |
| Wood-Cased Television | Glass Pane, Dark Oak Planks, Redstone Lamp, Iron Ingot |
| Wooden Floor Speaker | Oak Planks, Note Block, Black Dye |
| Woven Diamond Wall Hanging | White Wool, Black Dye, Brown Dye, Stick, String |
| Woven Fireside Pouf | 2 Wheat, Brown Wool, String |
| Woven Sunflower Wall Basket | 2 Wheat, Sunflower, Poppy, String |
