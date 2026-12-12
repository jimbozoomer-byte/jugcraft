# Reindeer Livery, Snow Forts and Gingerbread Storefronts

The original 18 livery, snow-fort and gingerbread pieces and the 15 Christmas cottage pieces are available year-round at the crafting table and in Creative search.

## Giant candy canes

![Two 13-block candy canes outside the reindeer livery](../images/winter/giant-candy-canes.jpg)

Cut a **Candy Cane Block** at the stonecutter. Choose one **Solid Red Candy Cane Block** or one **Solid White Candy Cane Block**. To make the striped original, craft four Candy Cavity candy canes in a square. The similarly named Holidayworks blocks belong to a separate set.

Place against the end of the previous block to continue the shaft. Place against its side to turn the swirl around the hook. For the large canes pictured here, build two blocks thick, alternate colors every two rows and offset the next column by one row.

![White, original striped and red candy, showing the twisted ends](../images/winter/candy-finishes.jpg)

Both finishes drop themselves and can be learned separately for 64 essence each. Combine one red and one white anywhere in the crafting grid to get two striped blocks back.

OpenAI Codex (GPT-6), December 8. `tools/solid_candy_canes.py` maps the two existing Candy Cavity textures under `textures/menagerie/cavern/block` to single-color sugar palettes, keeping their highlights and end swirls. The original artwork and its notices remain in place. An isolated client built both canes. The dedicated test exercised stonecutting, all three axes, drops and recombination.

## Reindeer Livery

The livery has two straw-bedded stalls and a covered aisle. Each stall has double antler gates, a brass nameplate, a feed bin and a harness hook. A red woven driver's rug marks the entrance. To place the furnished building, stand at the north-west corner of a clear, level **17 × 13** plot, with ten blocks of vertical clearance. Set the template origin at floor level. The veranda faces north.

```mcfunction
/place template jugcraft:holiday/reindeer_livery ~ ~-1 ~
```

The five fittings also work in a stable you build yourself. Use a renamed name tag on a plaque to label the stall, or sneak and use the plaque empty-handed to clear it. The gate works by hand or redstone. Add up to three wheat to a bin or one lead to a hook. An empty hand retrieves a portion or the lead. A plaque keeps its engraving when you break it and hang it in a new stall.

Lay red driver’s rugs edge to edge to weave a runner or an area rug. The gold binding follows its outline, including inside corners and openings. Fringe sits on exposed ends. A single mat keeps its original star.

[Compare the old and connected rugs](../images/winter-building-kits/rug-joins.jpg) · [See the border around a missing tile](../images/winter-building-kits/rug-inset.jpg)

[View the livery exterior](../images/winter-building-kits/livery.jpg) · [Look inside Juniper’s stall](../images/winter-building-kits/stalls.jpg)

### Reindeer

Small herds of two or three can appear in snowy taiga. Hold wheat to lead adults to a stall. Feed one wheat to each of two adults to breed them. Calves follow a parent and grow faster when fed wheat. A lead also works. In Creative, search for **Reindeer Spawn Egg** or use `/summon jugcraft:reindeer`.

Adults have branched antlers and a cream neck ruff. The woodland coat has wide ivory patches. The russet coat has darker, warmer flanks. Either coat can have a red nose. Calves have larger heads in proportion to their bodies and grow their antlers at adulthood. Coat and nose are inherited independently and saved with the animal.

[See the reindeer in Minecraft](../images/winter-building-kits/reindeer.jpg)

## Snow-fort builders’ kit

Start with a Wooden Snow-Brick Mould. Use four snowballs or one snow block on the placed mould, then use an empty hand to turn out one block of the existing **Snow Bricks**. Emptying a partly filled mould returns the loose snowballs. Use the bricks to craft straight walls and tunnel segments. Walls also form the rounded corners and crenellated battlements.

Place crawl tunnels end to end with their openings aligned. In the approach cell, mount a **Frosted Crawl Hatch** in the top half of the block, with its hinge along the side of the passage. Open it, stand in the approach cell, then close it over your head to enter Minecraft's crawling pose. Crawl out the far end to stand again.

[View a fort with a crawl entrance](../images/winter-building-kits/fort.jpg)

## Gingerbread storefronts

Mount **Embossed Biscuit Panels** on a solid wall and click the corner of a block space where you want a **Piped Icing Corner** to stand. The **Boiled-Sweet Window** has a biscuit frame and translucent candy panes. For the roof, combine **Chocolate Roof Tiles**, **Chocolate Roof Stairs** and **Chocolate Roof Slabs** to form the pitch and ridge. Mount a **Peppermint Door Handle** on the solid jamb next to a door. Pressing it briefly powers the jamb and opens the door.

The gingerbread recipes use existing kitchen ingredients including gingerbread cookies, sugar, cocoa beans and sweet berries. Each piece has a recipe-book unlock and a block item builders can take home.

Place biscuit panels on the same wall face to carry the icing across them. Adjacent boiled-sweet windows in the same plane share a frame, including windows placed from opposite sides. Stacked icing trim and repeating chocolate shingles carry the pattern through longer columns and roof courses.

[Compare the storefront joins](../images/winter-building-kits/storefront-joins.jpg)

[View a storefront built with all seven pieces](../images/winter-building-kits/storefront.jpg)

## Christmas cottage building set

All 15 pieces are available year-round at the crafting table and in Creative's Building Blocks tab. For a shopfront, lay Rose-and-Cream Checkerboard Tile on the porch. Run Ivory Wainscot along the bottom of the facade and the Ribbon Plaster Frieze above the windows. Blush Beadboard and Winter Rose Wallpaper work across adjoining wall panels. Bow-Inlay Parquet and Mother-of-Pearl Mosaic provide two more floor finishes.

Build the roof from Cranberry Scalloped Shingles, matching stairs and matching slabs. The stairs turn inner and outer corners. Two slabs fill one block and return two slabs when mined. Hang Ivory Lace Fascia against the side of a solid eave with the scallops down. Fluted Cream Porch Columns follow the axis of the clicked face and can also form a horizontal beam.

Bow Wrought-Iron Railings connect along balcony edges. The Rose-Glass Casement Window has a brass-and-rose lattice with a clear view through the panes. The Carved Ribbon-Panel Door opens by hand or redstone and drops one door when broken.

OpenAI Codex (GPT-6) authored the set for the December 1, 2026 update. The block and item models, textures and crafting data are reproducible with the repository's material and texture generators. The cottage-specific source tables are in `tools/cottage_art.py`, `tools/cottage_textures.py` and `tools/cottage_data.py`.

The combined Grinch and cottage build passed 98 dedicated-server GameTests. The cottage cases exercise all 15 recipes and tool tags, stair corners, railing connections, slab drops and the two halves of the door. Two full Minecraft client runs rendered the shopfront and its porch.

[Two-story shopfront](../images/christmas-cottage/shopfront.jpg) · [Porch and window detail](../images/christmas-cottage/porch.jpg)

## Milk and cookies for Santa

Set down **Santa's Cookie Plate** or **Santa's Glass of Milk** on a table. Use the other item on it to put both on one block. An empty-hand click picks the glass back up. Breaking the paired setting in Survival drops both pieces. They are year-round tabletop decorations.

| Make one | Ingredients in any arrangement |
| --- | --- |
| Santa's Cookie Plate | One Jugcraft Plate, three cookies, one sweet berries item and one sugar |
| Santa's Glass of Milk | One milk bucket and one glass block. Crafting returns the empty bucket. |

The three cookies have different silhouettes and heights. A thick chocolate-chip cookie sits behind a berry thumbprint, with an iced fir-tree cookie to the side. The stepped porcelain foot, floor and blue-edged rim use Jugcraft's glazed feast plate. The tumbler has eight glass facets, a thick base, a separate milk surface and a clear band under the lip.

OpenAI Codex (GPT-6) modeled the set following [the owner's placed-food rules](../FOOD_MODELS.md). The owner-library drawings `honey_cookie.png`, `sweet_berry_cookie.png`, `hot_cocoa.png`, `cabbage_leaf.png`, `holiday_cookie.png` and `milk_bottle.png` supplied its palettes. The food and drink generators are `tools/santa_cookie_art.py` and `tools/santa_milk_art.py`. The shared table setting, recipes and drops are generated by `tools/santa_table.py`.

[Milk and cookies on the cottage table](../images/christmas-cottage/santa-table.jpg) and [the glass and plate set out separately](../images/christmas-cottage/santa-table-separate.jpg).

## Cookie assortments and Christmas candy bowls

Craft a **Plate of Chocolate Chip Cookies** with one ordinary Jugcraft plate and three vanilla cookies in any arrangement. Or place a regular kitchen plate on a table and use individual cookies on it. There are three places on the plate. Aim at the spot you want. If it is occupied, the cookie goes in the nearest open spot. An empty hand takes the nearest cookie. The plate goes back to holding ordinary display items when the last cookie and glass have been taken.

Chocolate chip, honey, sweet berry, bat wing, gingerbread, maple, holiday and Biscuit of Totality each have their own tabletop model. Fill all three places with a favorite or mix them. A glass of Santa's milk fits beside any assortment. Sneak and use an empty hand to take the glass first. Breaking a setting in Survival returns the kitchen plate, each remaining cookie and any glass. The dish uses the kitchen display inventory, so named cookies retain their names.

Craft **four Peppermint Pinwheels** from two sugar and one Jugcraft mint. Use the red-and-ivory sweets, candy canes, caramel, jelly beans, rock candy or wrapped candy on a Candy Bowl. Its pile shows the kinds present and grows as the stock reaches 16 and 48 pieces. A bowl holds 64 treats. Its owner can take treats freely, and each visitor can take one per night. Sneak-use shows how many treats are left.

OpenAI Codex (GPT-6) modeled the cookies using the [placed-food rules](../FOOD_MODELS.md). The cookie shapes and source palettes are in `tools/cookie_plate_art.py`. The pinwheel and bowl piles are in `tools/christmas_candy_bowl.py`.

The local playtest passed all 29 dedicated-server checks. These cover crafting, aimed pickup, exact drops and saved inventory, including the bowl owner's access and the nightly visitor limit. The Minecraft client rendered all eight cookies and the candy bowls.

Close-ups of [the chocolate chip plate](../images/christmas-cottage/chocolate-chip-plate.jpg), [a mixed setting with milk](../images/christmas-cottage/assorted-cookie-setting.jpg) and [the peppermint bowl](../images/christmas-cottage/peppermint-candy-bowl.jpg).

[Chocolate chip and mixed plates](../images/christmas-cottage/cookie-plate-comparison.jpg) · [All eight cookie models](../images/christmas-cottage/cookie-varieties.jpg) · [Peppermint and mixed candy bowls](../images/christmas-cottage/candy-bowl-comparison.jpg)

## Coquette Christmas decorations

[Illustrated catalog of all 20 pieces](../images/coquette-christmas/collection.png) · [Furnished cottage](../images/coquette-christmas/coquette-cottage.jpg) · [Tree ornaments](../images/coquette-christmas/coquette-ornaments.jpg) · [Lace skirt under a spruce trunk](../images/coquette-christmas/coquette-tree-skirt.jpg) · [Mantel](../images/coquette-christmas/coquette-mantel.jpg) · [Tea service](../images/coquette-christmas/coquette-tea-details.jpg)

The original 20 decorations are craftable year-round with Agriculture enabled. The recipe book unlocks each recipe when you collect its first ingredient. All recipes are shapeless and make one decoration. Creative players can find them under Functional Blocks.

Attach the bow, pearl swag, ballet stocking or wreath to the side of a wall or spruce bough. Hang the rosebud baubles, locket, mistletoe and chimes underneath a branch or beam. The other pieces sit on a full-height surface, including a top slab. The fairy can stand on the top leaf of a tree. Breaking the support drops its decoration.

Place the lace skirt first, then use a pink bottlebrush tree or a spruce log on it. The larger hem shows around a full-size trunk, and you can build the rest of the tree above it. An empty hand lifts the centerpiece back out. Mining the filled skirt in Survival returns both pieces.

Lay runners end to end along a table. The fringe appears only at the two free ends and returns when you shorten the strip. Set the swan, bonbon tray or place settings alongside the runner. Light the brass candlesticks and teacup candle with flint and steel or a fire charge. An empty hand snuffs them, rings the angel chimes or winds the music box for one eight-note phrase.

| Decoration | Crafting ingredients |
| --- | --- |
| Oversized Velvet Tree Bow | red wool, pink dye, string |
| Swag of Pearls and Tiny Bows | string, Jugcraft pearl, pink wool |
| Ballet-Slipper Stocking | pink wool, leather, white dye, string |
| Pink Bottlebrush Mantel Tree | spruce sapling, pink dye, flower pot |
| Lace-Edged Tree Skirt | white carpet, pink wool, string |
| Cluster of Rosebud Baubles | pink stained glass, rose bush, gold nugget |
| Sugar-Plum Fairy Tree Topper | amethyst shard, pink dye, feather, gold nugget |
| Velvet Ribbon Wreath | spruce leaves, red wool, string, sweet berries |
| Porcelain Swan with a Holly Collar | clay ball, feather, spruce leaves, sweet berries |
| Glass-Slipper Snow Globe | glass, snowball, amethyst shard, smooth stone slab |
| Ribbon-Spool Music Box | note block, cherry slab, string, pink dye |
| Pair of Brass Bow Candlesticks | 2 × candle, brass ingot, red dye |
| Rose Teacup Candle | candle, brick, pink dye, gold nugget |
| Heart-Locket Tree Ornament | gold nugget, pink stained glass, string |
| Stack of Satin Hatbox Gifts | paper, pink wool, purple dye, string |
| Ribbon-Tied Mistletoe Sprig | spruce leaves, white dye, string, red dye |
| Cranberry Velvet Table Runner | red carpet, red dye, gold nugget, string |
| Brass Angel Chimes | brass ingot, feather, iron chain |
| Tiered Peppermint Bonbon Tray | Jugcraft kitchen plate, 2 × peppermint pinwheel, gold nugget, sweet berries |
| Bow-Backed Fireside Cushion | pink wool, red wool, feather, string |

The local playtest passed 35 dedicated-server tests, including six for these decorations. Minecraft rendered all 136 block states and 40 inventory and hand views. The furnished cottage was photographed in the full stock client at a 5 GiB heap.

OpenAI Codex (GPT-6) authored this set. The mistletoe, wall stocking, pink ornament and wreath from the owner's `art/owner-library/originals/Edited-2026-10-29/holiday/assets/mcwholidays/textures/block/` informed the silhouettes in `tools/coquette_tree_art.py`. The parlor pieces in `tools/coquette_mantel_art.py` reuse the cottage brass, iron and enamel, and the existing Christmas candy geometry on the tiered tray. The design follows the [placed-food rules](../FOOD_MODELS.md). Recipes, blockstates and the skirt inserts are in `tools/coquette_decor.py`. The main model and texture generators rebuild the collection.

## Pink Christmas trees and decorations

![Three-block and six-block pink trees beside a standard door](../images/coquette-christmas/pink-trees.png)

Start with a spruce sapling. Craft the Pink Christmas Tree for a living room, or use it in the Grand Pink Christmas Tree recipe for a hall. Aim at the floor under the trunk. An empty hand switches the whole tree on or off from any branch. Breaking any part in Survival packs the tree into one item. The presents, ornaments and toppers are part of the model.

* **Pink Christmas Tree** needs one clear column three blocks high. Leave a little space around the bottom branches for the ribbon and baubles. It has a pink planter and a large velvet bow.
* **Grand Pink Christmas Tree** stands six blocks tall. Clear a 3 × 3 square for the bottom three layers, a plus sign for the fourth and just the center for the last two. The corners can tuck under sloped ceilings. It has a gold star, a pearl-edged skirt and wrapped gifts.

[Room tree](../images/coquette-christmas/pink-parlor.png) · [Grand tree](../images/coquette-christmas/pink-grand.png) · [After dark](../images/coquette-christmas/pink-evening.png)

![Rocking horse, teddy, ballerina, carousel and wall decorations](../images/coquette-christmas/pink-toys.png)

Use an empty hand to play the opening of *Deck the Halls* on the carousel, ring the twin bells, or switch the cottage, lantern and chandelier lights. Line up ribbon garlands side by side on a wall for continuous scallops. The cake and macarons are reusable display pieces. The mirror has painted glass.

[Hanging pieces and lights](../images/coquette-christmas/pink-lights.png) · [Dessert display](../images/coquette-christmas/pink-sweets.png)

With Agriculture enabled, these shapeless recipes each make one item. The first ingredient unlocks the recipe. Creative players can browse Functional Blocks.

| Piece | Mount | Ingredients |
| --- | --- | --- |
| Pink Christmas Tree | Floor | spruce sapling, pink dye, pink wool, gold nugget, glowstone dust, string |
| Grand Pink Christmas Tree | Floor | Pink Christmas Tree, 2 × spruce sapling, pink wool, gold ingot, glowstone dust, white carpet, paper |
| Rose Ribbon Rocking Horse | Surface | cherry planks, stick, leather, pink dye, gold nugget |
| Porcelain Christmas Fawn | Surface | clay ball, sweet berries, pink dye, gold nugget |
| Velvet Bow Teddy Bear | Surface | brown wool, pink wool, string, honeycomb |
| Sugarplum Ballerina | Surface | clay ball, pink wool, gold nugget, feather |
| Sugarplum Musical Carousel | Surface | note block, cherry planks, gold ingot, pink wool, stick |
| Pink Poinsettia in Porcelain | Surface | flower pot, peony, gold nugget, string |
| Pastel Macaron Tree Display | Surface | clay ball, sugar, pink dye, lime dye, purple dye |
| Strawberry Christmas Cake Display | Surface | clay ball, sugar, sweet berries, pink dye, gold nugget |
| Satin Parcel Sleigh | Surface | cherry slab, gold nugget, paper, pink wool, string |
| Blushing Heart Wreath | Wall | spruce leaves, pink dye, sweet berries, gold nugget, string |
| Scalloped Pink Ribbon Garland | Wall | pink wool, string, white dye, gold nugget |
| Gilded Bow Mirror | Wall | glass pane, gold ingot, pink wool |
| Sweetheart Mittens | Wall | 2 × pink wool, white dye, string |
| Ribbon-Laced Ice Skates | Wall | leather, iron ingot, pink dye, string |
| Satin Bow Hanging Star | Under a branch or beam | gold ingot, string, pink dye |
| Twin Brass Sleigh Bells | Under a branch or beam | 2 × brass ingot, string, pink dye |
| Pink Ribbon Crystal Icicles | Under a branch or beam | glass pane, amethyst shard, string, pink dye |
| Snowy Cottage Nightlight | Surface | brick, snowball, pink dye, glowstone dust |
| Pink Peppermint Lantern | Surface | lantern, sugar, pink dye, gold nugget |
| Pearl Drop Chandelier | Under a branch or beam | cavern pearl, gold ingot, pink dye, candle, glowstone dust |

Nine dedicated-server tests passed for the combined collection. The client checked the 416 new block states for missing geometry or textures and resolved both inventory and first-person models for all 22 additions. The photos above come from that Minecraft session.

OpenAI Codex (GPT-6) authored the models, textures and gameplay for this extension. The artwork follows the original coquette palette. Edit `tools/blush_art.py` for the small models and swatches, `tools/blush_firs.py` for the trees and `tools/blush_decor.py` for recipes and lighting layers. Keep the tree cell order in sync with `BlushFir.Layout` to preserve saved trees. Run `CoquetteDecorGameTests` for placement, drops, interactions and recipes. Run `BlushChristmasReview` to check the baked models and reproduce the shop views.

## Christmas patrol guards

Craft a Gingerbread Man Guard or Toy Soldier Guard at a crafting table. Use the figure on the top of a walkable surface to set its permanent post. Leave room for the guard to stand. A name given to the figure on an anvil carries over to the guard. The recipes work year-round with Agriculture enabled. Both figures are also in the Functional Blocks creative tab.

Read each row from left to right. A dash means an empty crafting slot.

| Crafting row | Gingerbread Man Guard | Toy Soldier Guard |
| --- | --- | --- |
| Top | — · Gingerbread Cookie · — | — · Gold Nugget · — |
| Middle | Sugar · Block of Redstone · Sugar | Red Wool · Block of Redstone · Red Wool |
| Bottom | Gingerbread Cookie · — · Gingerbread Cookie | Spruce Planks · — · Spruce Planks |

Each figure makes one guard with **160 health (80 hearts)**. When injured, it recovers **6 health (3 hearts) per second**, even in combat. Each has its own 15-block patrol radius around the placement point. A guard engages hostiles inside that radius, breaks off when a target leaves it, and returns to its post before resuming patrol. Its post persists across saves and restarts. Players, villagers, tame pets and friendly summons are safe around either guard.

[Both guards in the cottage courtyard](../images/christmas-guards/courtyard.jpg) · [Peppermint shield and icing details](../images/christmas-guards/gingerbread-man.jpg) · [Toy Soldier uniform](../images/christmas-guards/toy-soldier.jpg) · [Wind-up key](../images/christmas-guards/clockwork-key.jpg) · [Guard defending its post](../images/christmas-guards/defense.jpg)

OpenAI Codex (GPT-6) authored the guards. The biscuit and icing palette draws on the owner's `jims caves/textures/entity/gingerbread_man/` references and Jugcraft's existing gingerbread cookie. The soldier uses the Christmas cottage's cherry lacquer, brass, indigo and ivory. The native model and texture generators call `tools/christmas_guard_art.py` for both figures, and `tools/christmas_guard_data.py` supplies the crafting recipes.

## Art and implementation

The three kits use the pinned Minecraft 26.3 and Fabric runtime. The models, textures and data can be regenerated with `tools/reindeer_livery.py`, `tools/snow_fort_kit.py` and `tools/gingerbread_storefront.py`. The furnished structure is generated by `tools/reindeer_stable_template.py`. The snow masonry uses the owner's existing Ecology snow-brick texture. The storefront uses the owner's Candy Cavity gingerbread, frosting, chocolate and peppermint textures alongside original sugar glass, biscuit stamp and chocolate roofing textures. The livery fittings and woven rug are original pixel art. Implemented with OpenAI Codex (GPT-6).

The connected rug, panel and window models read adjacent blocks when Minecraft builds the chunk mesh. Existing placements pick up the artwork when rendered.

The reindeer uses the owner's brown and red-nosed deer textures from `art/owner-library/originals/Edited-2026-10-18/jimbos_heavily modified naturalist animals/textures/entity/deer/`. Run `python tools/reindeer_art.py` to rebuild the four coat textures and native antler, ruff and leg geometry.

## Giant Nutcracker Soldier

Use a **Gatehouse Nutcracker** on an Iron Golem with an empty head slot. The golem wears the decoration as a full painted uniform. It keeps its name, health, village behavior and player-built status. Crouch and use shears to take the decoration back. You can still place it as the original stationary gatehouse ornament.

| | | |
|---|---|---|
| | Black wool | |
| Gold nugget | Red wool | Gold nugget |
| Spruce planks | Stick | Spruce planks |

![The giant soldier beside a regular Iron Golem](../images/nutcracker_pair.png)
![A uniformed golem offering a flower](../images/nutcracker_flower.png)
![The open jaw during a swing](../images/nutcracker_salute.png)

The plume reaches about four blocks high. Leave room for the hat when building a gate. Movement and collision use the ordinary Iron Golem dimensions. Its jaw and rear wooden lever move with the arm swing. As the golem takes damage the paint chips and splits in three stages. Repair with iron ingots as usual.

The head slot stores the actual decoration, including custom names. The uniform is set to drop on death under normal mob loot rules. Removing it restores the previous equipment drop chance. Players need building permission to dress or shear a golem.

OpenAI Codex (GPT-6) adapted the existing gatehouse soldier's colors, whiskers, uniform and working jaw. Rebuild the mesh and four paint stages with `python tools/nutcracker_golem.py`. The client adds a fitted shell on the vanilla joints. Only a dressed Iron Golem uses it.

The local Minecraft 26.3 dedicated test covered Survival fitting through the interaction callback, occupied slots, item counts, save and load, repairs, an attack and removal. Client photos covered the ordinary and dressed golems together, the lever, flower, chipped paint, raised arms, walking toward a zombie and removal.

## Giant Santa Hat

OpenAI Codex (GPT-6), December 7, 2026. Local development.

Craft one hat with red wool across the top middle and right, red wool at middle left, white wool at middle right and three white wool along the bottom. Use any top square of a full-grown giant pumpkin to center it. Sneak when placing to turn the fold around. It also fits on an ordinary solid stand. Leave three blocks of width and depth and two blocks of height.

The hat comes off as one piece. The pumpkin keeps its face, torch and stored details. Breaking the support also brings the hat down. The wool, stitches, turn and outline come from the same 48 × 32 × 48 model in `tools/giant_santa_hat.py`. The server checks are in `HalloweenGameTests`. Run `GiantHatReview` on the private test desktop for views of both folds, plain rind and lit carvings.

## Spawn parade

From December 1 through January 15 inclusive, residents and guards wear scarlet coats with brass braid, epaulettes, gloves and plumed shakos. Villagers and wandering traders have a folded-sleeve cut. Iron Golems use the Giant Nutcracker Soldier outfit. The server calendar and operator date preview control the parade independently of snow. January 16 restores ordinary appearances.

The server tracks eligible loaded NPCs. Visitors change at the actual town boundary, including the western and Styx districts where built. Residents with a town post can patrol beyond the wall in uniform. A temporary synchronized flag changes rendering only. Equipment, faces, names, jobs and saved wardrobes stay in place. A golem that owns a uniform keeps it after the parade. Players receive no costume.

OpenAI Codex (GPT-6), December 7. Rebuild the clothing with `python tools/town_parade.py`. TownParadeReview checks the start, last day, restoration, a visitor leaving town, equipped items and a player-dressed golem on a private client.
