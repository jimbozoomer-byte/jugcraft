# Placed-food remodels: eight plated meals sculpted on real dishware

The eight plated meals below were verified with offline renders and repository checks. See also the December [tabletop drinks](#tabletop-drinks) and [bakery and café servings](#bakery-and-café-servings).
Proposal issue: none; requested directly by the owner (Group C, "High-quality placed-food remodels, all eight").
Owner: @jimbozoomer-byte
Target milestone and tier: unchanged from [the menu](the-menu.md) (Milestone 3, Discovery tier); this is an art change only.
Primary specialty and supported player role: cooking; builders dressing kitchens, dining rooms and market stalls.

Implemented with Claude Code.

On 3 November 2026 the owner made this way of building food the rule for every future dish: see [FOOD_MODELS.md](../FOOD_MODELS.md).

## Player experience
Eight of [the menu](the-menu.md)'s dishes, set down with a sneaking use, were a flat tray or plate of coloured sticks and
squares (the old template sampled the inventory icon's colours). They are now the food itself, built piece by piece in
the owner's palette at vanilla's 16 x 16 density, in the manner of the Shepherd's Pie, Gleaming Salad and Nachos feasts:

| Dish (ID) | Dishware | The food |
| --- | --- | --- |
| Cornbread Stuffing (`cornbread_stuffing`) | the owner's cast-iron Skillet, handle to the back | a bed of crumbs with toasted cornbread cubes of every size, three turned askew, cranberries, sage leaves and a mushroom slice |
| Vegetable Noodles (`vegetable_noodles`) | a flared wooden bowl, lined inside | wavy noodles heaped in the middle with strands draped over them; carrot batons and red pepper strips laid at angles, cabbage, onion and rings of green onion |
| Squid Ink Pasta (`squid_ink_pasta`) | the glazed cream-and-blue plate, so the dark pasta reads | ink-dark spaghetti twirled into a nest (each round turned further than the one below), lit strands wound round it and loose on the plate; cherry tomato halves, curls of squid, parsley |
| Bacon and Eggs (`bacon_and_eggs`) | the wooden plate | two strips of bacon (lean and fat rows) that rise and dip, a raised piece arching clear of the plate; two fried eggs with round, crisp-edged whites and raised yolks |
| Steak and Potatoes (`steak_and_potatoes`) | the wooden plate | a thick steak with its fat cap and grill-marked crown, cut across its front to show pink, a slice lying in front; mashed potato with a pat of butter, two golden roast potatoes and parsley (the sides of the owner's icon) |
| Roasted Mutton Chops (`roasted_mutton_chops`) | the wooden plate | three chops with round eyes of meat and a roasted fat edge, their bones rising over the back of the plate to knuckles; roast potatoes, red onion and a rosemary sprig |
| Pasta with Meatballs (`pasta_with_meatballs`) | the glazed plate | a mound of spaghetti with strands draped over it, sauce pooled on top, three rounded meatballs nestled in it with sauce on them, basil and grated cheese |
| Tomato Sauce (`tomato_sauce`) | a flared wooden bowl, lined inside, the sauce capping it below the rim | stirred sauce, two basil leaves and a wooden spoon standing in it, its handle leaning on the rim |

The ID "Mutton Chops" in the request was resolved to `roasted_mutton_chops`, the plated meal with dishware (the
language file's `block.jugcraft.roasted_mutton_chops`). The ingredient items `mutton_chops` and `cooked_mutton_chops`
(placed through the generic food servings) and `pasta_with_mutton_chop` are unchanged.

Nothing else changed: the IDs, blockstates (four facings, no servings), recipes, food values, eating, setting down,
taking back, drops and the flat item icons are as they were. The blocks have no servings property, so each keeps one
model (no portion stages were added; adding them would need Java and blockstate changes). Every model stays inside its
block's outline (`PlacedDishBlock.DishShape`: PLATE 1..15 across and 5.5 high, BOWL 3..13 and 6.5) and the particle
texture is still the owner's icon.

## Connections
- Existing input producer: unchanged (Cooking Pot and crafting recipes in `tools/menu.py`).
- Existing output consumer: unchanged (the player eats the dish; placing and breaking are as before).
- Technology connection: none (cosmetic).
- Magic connection: none (cosmetic).
- Reachable entry path (prove no circular unlock): unchanged.
- Which connections are required vs optional; trade and solo routes: unchanged.
- How this specialty stays useful without mastering every other branch: unchanged.
- For infrastructure/cosmetics, supported systems and reason resource links do not apply: block models and textures only; no gameplay data changed.

## Balance and automation
No change. Recipes, hunger and saturation, bowl return and loot are generated from the unchanged `tools/menu.py`.

## Multiplayer and persistence
No change. Same block IDs and states, so placed dishes in existing worlds keep working and show the new models.

## Dependencies and assets
- Source of truth: `tools/menu_meal_models.py` (the dishes' pieces and dishware) and `tools/menu_meal_textures.py` (their
  textures, drawn by code). `tools/menu_data.py` `dish_model` sends these eight there; every other placed dish still uses
  its template in `tools/feast_meal_models.py`, whose now-unreachable branches for these eight were removed (no other
  model's output changed). `tools/generate_textures.py` draws the textures; `tools/generate_material_data.py` writes the
  models through `menu_data`, so a regeneration reproduces both.
- How the textures fit the models: each meal wears `<dish>_top` (the dish seen from above, one texel a model pixel, read by
  position by every upward face) and `<dish>_side` (each material's rows seen from the side, plus small swatches for the
  tops of turned pieces), like the owner's `shepherds_pie_top`/`_side`. The top drawing is rasterised from the model's
  own pieces (each piece's material, its north and west edges lit and south and east edges shaded, as the owner draws),
  then a short grid of placed details (grill marks, glints, sauce dabs, herb flecks), so drawing and geometry always agree.
- New textures (16 x 16, opaque, drawn by code, deterministic): `textures/block/<dish>_top.png` and `<dish>_side.png` for
  the eight dishes, and the shared dishware `meal_wood_plate_top`, `meal_wood_side` (plate and bowls),
  `meal_glazed_plate_top` and `meal_glazed_side`. No other generator writes these names.
- Palettes: written out as hex in `tools/menu_meal_textures.py`, taken from the owner's library drawings of the same food
  in `art/owner-library/originals/Blocks/farming and food textures/` (the eight dishes' icons, `cooked_bacon.png`,
  `fried_egg.png`, `cornbread.png`, `raw_pasta.png`, `cooked_mutton_chops.png`, `beef_patty.png`, `tomato.png`,
  `cabbage_leaf.png`; the woods from `bowl.png` and `platter.png`). No library file is copied, read at runtime or changed.
  The glazed plate takes the cream and blue of Jugcraft's own Plate (`tools/feasts_textures.py`), its large whites kept
  under 235.
- Reused runtime textures: the owner's Skillet (`block/skillet_top`, `skillet_side`, `skillet_bottom`, already imported
  by `tools/owner_art.py` from the library's `skillet_*.png`), unchanged.
- No new dependency.

## Verification
What actually ran (offline, no game client):
- Targeted regeneration through the repository's own writers (`menu_data.assets` with `generate_material_data.write`,
  `menu_meal_textures.draw_all` with `generate_textures.save`): only the eight models change; the other 65 placed-dish
  models and every blockstate regenerate byte-identically; a second run is byte-identical (idempotent).
- `tools/art_check.py`'s block-model rules (I1, U1, Z1, N1, O1) on the eight models: no findings. A face-burial probe
  finds no face wholly inside other boxes (they are dropped, `menu_meal_models.drop_buried`), and no element is left
  without faces.
- Every model, including its turned pieces, stays inside its block outline; 21 to 33 elements each.
- Offline renders (back faces culled, every face shaded as the game shades it) at normal game scale from four sides, up
  close, from below, and turned through all four facings, beside the reference feasts.
- `python3 scripts/check_repository.py`: passes.
- `python3 tools/check_mod_data.py`: exits 1, with exactly the same 48 findings (O1 holes in imported `newest/` models)
  as on the untouched base commit; nothing new from this change.
- `python3 tools/generate_material_data.py` (in a copy of the tree): stops at `tools/newest_shapes.py`, which needs
  pinned vanilla model files the environment cannot download, after the menu's models are written; up to there it
  writes the eight models byte-for-byte as committed and leaves the other menu models unchanged.

Not run: Gradle compilation, server or client game tests, and looking at the dishes in game (the build's Maven
repositories are unreachable from the environment this was made in).

## World and event applicability
Not applicable: decorative models of existing foods.

## Rollout and open questions
- To check in game: the dishes at normal distance and up close, each facing, and from below (on a glass block).
- The glazed plate (Squid Ink Pasta, Pasta with Meatballs) departs from the owner's icons, which show every meal on a
  wooden plate, so the dark squid-ink pasta reads; switch `MEALS[...]["dish"]` to `wood_plate` if the owner prefers wood.
- Turned pieces (bones, strands, the spoon) use 22.5 and 45 degree turns, which vanilla model rotation allows.
- Reversible: restoring the old look is removing the eight entries from `menu_meal_models.MEALS` with the old
  `feast_meal_models.py` branches; no saved data depends on the models.

## Tabletop drinks

Added on December 2, 2026 with OpenAI Codex (GPT-6). Crouch and use a mug on a solid tabletop to set it down facing you. Use an empty main hand on it to pick it back up. You can then drink it normally. The five industrial mugs use the existing food-serving display, which stores the individual item and its components.

| What to serve | How it looks on the table |
| --- | --- |
| Hot Cocoa | A blue-rimmed glass mug with an open handle, a chocolate surface and two raised marshmallows |
| Coffee | A pewter mug with a warm brown surface and a light swirl |
| Dark Coffee | The same mug with a deep brown surface and a small reflection |
| Iced Coffee | Two pale ice cubes rise above the coffee |
| Beer | Amber beer with a raised cream-colored head |
| Empty Mug | A lined hollow vessel with a visible floor |

For hot chocolate, make **Hot Cocoa** in the Cooking Pot with one glass bottle, two cocoa beans, one milk bucket and one sugar. Existing mugs of Hot Cocoa in saved worlds pick up the new model. For the Cavern recipe, see [Hot Chocolate Bottle](#pantry-drinks). The industrial drinks retain their brewing recipes, effects and empty-mug return.

### Model sources and reproduction

The cocoa and marshmallow palette comes from the owner's farming and food artwork. The pewter mugs follow the original industrial item drawings `itemMugEmpty`, `itemMugCoffee_0` through `itemMugCoffee_2`, and `ic2.itemMugBooze.beer.Beer`. Each mug has a dedicated 16 × 16 side texture and top texture. The hand-held items retain the original drawings.

The shared vessel, handle, surface and toppings are in `tools/tabletop_drinks.py`. The existing menu writer emits Hot Cocoa. The food-serving writer emits the five industrial mugs, their four facings and the bounds used to select them. The texture generator calls `tabletop_drinks.draw_all`. For a targeted asset regression check, point `GRADLE_USER_HOME` at a cache containing Minecraft 26.3 and run `python -B -m unittest discover -s scripts/tests -p test_food_servings.py`.

### Minecraft verification

The six mugs were photographed together in Minecraft 26.3. The client also photographed Hot Cocoa up close, across four horizontal facings and from below a glass shelf. The server tested placing each industrial mug, taking back its named contents, drinking it and receiving its normal effect and empty vessel. All 413 catalog entries passed the existing place-and-pick-up test. The reviewed build combined the December 2 release with the changed runtime resources and compiled classes.

![Six mugs on a two-tier spruce counter in Minecraft](../images/tabletop_drinks_counter.png)

## Seasonal café drinks

Set these four drinks on a solid counter with a crouching use. Use an empty main hand to take one back. Existing placed drinks in saved worlds use the new models. OpenAI Codex (GPT-6) implemented this set.

| Drink | Where to make it | Ingredients for one serving |
| --- | --- | --- |
| Mulled Cider | Cooking Pot, 10 seconds | 1 Sparkling Cider and 1 Mulling Spices |
| Pumpkin Spice Latte | Shapeless crafting | 1 milk bucket, 1 pumpkin, 1 sugar, 1 cocoa bean and 1 glass bottle |
| Mint Tea | Cooking Pot, 10 seconds | 1 glass bottle, 2 mint and 1 sugar |
| Mug of Egg Nog | Shapeless crafting | 1 milk bucket, 1 egg and 1 sugar |

Cider gives Regeneration I for 15 seconds. Latte and tea give Speed I for 30 seconds. All three return a glass bottle after drinking. The Mug of Egg Nog restores six hunger points when eaten.

![From left, mulled cider, pumpkin spice latte, mint tea and eggnog on a café counter in Minecraft](../images/seasonal_cafe_drinks.png)

### Artwork

The mulled cider follows the owner's apple cider drawing. The latte follows the amber flask painted in `tools/decor13_textures.py`. The tea follows the green bottle painted in `tools/herb_textures.py`. The white handled eggnog mug follows the owner's pocket-pet item illustration. Each tabletop vessel uses separate 16 × 16 top and side paintings. The shared model and texture definitions for these four servings live in `tools/cafe_drinks.py`.

The Minecraft 26.3 Survival test set down and retrieved all four drinks, checked their contents, and checked the cider tankard's outline after rotation. The client photographed all four at normal scale and up close, then all sixteen combinations of drink and facing on a glass shelf and from underneath.

## Pantry drinks

Crouch and use a drink on a solid top surface to set it down facing you. Use an empty main hand to pick it up, then drink it normally. Drinks already on display in saved worlds use the new models.

![Six pantry drinks on a counter in Minecraft](../images/pantry_drinks.png)

From left to right, the upper shelf holds Orange Juice, Lemonade and the Hot Chocolate Bottle. The lower shelf holds Creamy Corn Drink, Melon Juice and the Milk Bottle.

Set a Cooking Pot over a lit campfire for the corn drink. For the other five recipes, arrange the ingredients in any order in the crafting grid.

| Drink | Ingredients | When you drink it |
| --- | --- | --- |
| Creamy Corn Drink | Cook 1 corn, 1 milk bucket, 1 sugar and 1 glass bottle for 10 seconds | Absorption for 30 seconds |
| Melon Juice | 3 melon slices, 1 sugar and 1 glass bottle | Speed for 45 seconds |
| Milk Bottle | 1 milk bucket and 4 glass bottles make 4 servings | Clears status effects |
| Orange Juice | 2 oranges and 1 glass bottle | Health Boost for 60 seconds |
| Lemonade | 1 lemon, 2 sugar and 1 glass bottle | Speed for 30 seconds |
| Hot Chocolate Bottle | 2 × Block of Chocolate (Cavern), 1 sugar and 1 glass bottle | Restores 3 hunger points |

The first five drinks return a glass bottle. The rose-colored Hot Chocolate Bottle is the Cavern drink. The [Cooking Pot Hot Cocoa](#tabletop-drinks) comes in a mug with marshmallows.

### Artwork and placement

OpenAI Codex (GPT-6) modeled these drinks against their inventory illustrations. Each uses two 16 × 16 textures for the sides and top. The selection outlines turn with the handles and fruit.

- `tools/pantry_table_drinks.py` follows `creamy_corn_drink.png`, `melon_juice.png` and `milk_bottle.png` in the owner's `Blocks/farming and food textures` folder. A cream curl, two kernels and a folded husk top the corn drink. The melon glass has red fruit on a bent stem with a leaf. Milk has a rounded shoulder, blue neck and red stopper.
- `tools/orchard_table_drinks.py` follows the juice illustrations in `tools/orchard_textures.py` and the glass in `tools/decor13_textures.py`. A whole orange wheel sits on the squat bottle. A half lemon slice sits higher on the lemonade.
- The same module models dark cocoa in rose glass from the owner's `Edited-2026-10-18-Part2/jims caves/textures/item/hot_chocolate_bottle.png`. The food-serving display stores the original `jugcraft:cavern_hot_chocolate_bottle` and its components, including custom names. The other five use the placed dishes in `tools/menu_data.py`.

### Verification

The Minecraft 26.3 client photographed all six drinks up close and in all four directions, including views through a glass shelf from below. The Survival test placed and retrieved each drink, checked the rotated dish outlines, tested milk against poison and checked the named chocolate bottle after pickup. All 413 catalog entries passed the placement and pickup test.

A separate in-game check cooked the corn drink over a campfire and verified the five crafting results, including the four bottles of milk per batch. The Python food tests check that every omitted face on these models is fully covered, including the narrow steps at the milk bottle's shoulder.

## Bakery and café servings

Crouch and use a serving on a solid tabletop to set it down. Use an empty main hand to pick it up. Each single cookie comes with a small glazed saucer. To mix several cookies on one plate, set down a kitchen plate first and [add cookies to its three spots](winter-building-kits.md#cookie-assortments-and-christmas-candy-bowls).

| Food | Table setting | Recipe |
| --- | --- | --- |
| Honey Cookie | Golden biscuit with four raised drops of honey | 2 wheat and 1 honey bottle make 4 |
| Sweet Berry Cookie | Browned biscuit with four uneven red berry pieces | 2 wheat and 3 sweet berries make 4 |
| Apple Cider Donut | Toasted ring with a cinnamon-sugar crown. The glazed plate shows through the center. | 2 wheat, 1 sugar, 1 egg and 1 Sweet Cider make 4 |
| Dumplings | Two pleated dumplings on cabbage leaves on a wooden plate | Cook Wheat Dough, Minced Beef, a cabbage leaf and an onion in the Cooking Pot for 10 seconds to make 2 servings |
| Corn Dog | Golden batter with a raised mustard zigzag and a wooden handle | A stick, Cornbread Batter and a cooked porkchop |
| Barbecue Stick | Grilled chicken, red pepper and onion threaded onto a skewer | A stick, Cooked Chicken Cuts, a pepper and an onion |

Use the crafting grid for everything except the dumplings. The Corn Dog here is the base recipe. Adding a tomato crafts the separate Classic Corn Dog.

### Modeling notes

OpenAI Codex (GPT-6) added these servings. The single cookies use the same geometry, size, topping placement and textures as the honey and sweet berry slots on the assorted plate. Only the dish scales down. The eight-pixel saucer has a lower rim so the browned edge shows. Edit the shared cookies in `tools/cookie_plate_art.py`. Their colors come from the owner's `honey_cookie.png` and `sweet_berry_cookie.png` in `Blocks/farming and food textures`.

The other four servings use the shared dishware and paired 16 × 16 top and side textures in `tools/menu_meal_models.py` and `tools/menu_meal_textures.py`. The doughnut follows the cinnamon-sugar drawing in `tools/cider_textures.py`. It uses the food-serving catalog, which stores the individual item and its components.

The savory dishes follow the owner's `dumplings.png`, `corn_dog.png` and `barbecue_stick.png` in the same food artwork folder. The leaves and grilled chicken use colors from `cabbage_leaf.png` and `cooked_chicken_cuts.png`. Each skewer turns as a unit on its glazed plate so the painted details follow the food.

![Honey and berry cookies beside Santa’s plate and the apple cider donut](../images/meals_bakery.png)

## Corn dishes and fair snacks

Crouch and use the food on a solid surface to set it down. Use an empty main hand to take it back. The serving includes its plate, bowl or carton.

| Food | Table setting | How to make it |
| --- | --- | --- |
| Classic Corn Dog | Red sauce, mustard and a green sprig on the same fried shell as the [Corn Dog](#bakery-and-café-servings) | Craft a Corn Dog with a tomato. |
| Popcorn | Red and cream paper stripes, a folded rim and a heap of split golden kernels | Cook Corn Kernels. |
| Caramel Popcorn | Amber stripes and glossy caramel with darker toasted centers | Craft 2 Popcorn with 1 Caramel. |
| Corn Popsicle | Two ridges of golden ice with green husk leaves around the stick | Craft a stick, corn, ice and sugar. |
| Melon Popsicle | Scarlet ice, raised seeds and a band of pale pith against the green rind | Craft a stick, 2 melon slices and ice. |
| Boiled Corn | Pale kernels in raised rows, with two loose kernels on the glazed plate | Cook corn in the Cooking Pot for 5 seconds. |
| Roasted Corn | A tapered ear with diagonal grill marks | Roast corn in a furnace, smoker or on a campfire. |
| Creamed Corn | A wooden bowl of swirled cream with whole kernels breaking the surface | Cook a bowl, 2 corn, a milk bucket and sugar in the Cooking Pot for 10 seconds. |
| Cornbread | A split golden crust, a torn piece and crumbs on a glazed plate | Craft 2 corn, an egg and a milk bucket into Cornbread Batter, then cook it. |
| Tortilla | A soft round with a curled edge and raised toasted pockets on a wooden plate | Craft 2 corn into 3 Raw Tortillas, then cook them. |
| Tortilla Chip | Two triangular chips with curled edges and bubbles on a glazed plate | Cut a Tortilla on the Cutting Board to get 2 chips. |

### Artwork and batch status

OpenAI Codex (GPT-6) modeled these servings on December 3. The shapes live in `tools/menu_meal_models.py`. The paired 16 × 16 top and side paintings in `tools/menu_meal_textures.py` use the owner's drawings in `Blocks/farming and food textures`. The filenames follow the food IDs, with `grilled_corn.png` supplying the roasted corn colors. Both popcorn flavors use the striped paper design in `popcorn.png`. The caramel coating follows `caramel_popcorn.png`.

The carton is eight model pixels wide. Its selection outline reaches 9.5 pixels high to cover the heap. Both popsicles and both ears of corn turn with their painted details on the plate.

![Both popcorn cartons and both corn dogs on the same counter](../images/meals_fair.png)

## Kitchen menu

Crouch and use the food on a solid surface to serve it. Use an empty hand to take it back. The plates, bowls and glass belong to the serving. Recipes, inventory icons, nutrition and pet feeding stay the same.

![Hamburger, chicken, bacon and egg sandwiches](../images/meals_lunch.png)

| Group | Servings |
| --- | --- |
| Lunch | Hamburger, bacon sandwich, chicken sandwich, egg sandwich, mutton wrap, taco, stuffed potato |
| Supper | Ham, smoked ham, grilled salmon, ratatouille, pasta with mutton chop, cabbage rolls |
| Bowls | Beef stew, chicken soup, baked cod stew, fish stew, bone broth, corn soup, noodle soup, onion soup, vegetable soup, pumpkin soup |
| Salads and rice | Fruit salad, Nether salad, cooked rice, fried rice, mushroom rice |
| Sushi | Salmon roll, cod roll, kelp roll, kelp roll slice |
| Other servings | Dog food, horse feed, glow berry custard |

![Fish laid on rice and two cuts of kelp roll](../images/meals_sushi.png)

![Bone broth, corn soup, noodle soup and onion soup](../images/meals_soups.png)

OpenAI Codex (GPT-6) built these 35 servings from the owner's matching menu drawings in `art/owner-library/originals/Blocks/farming and food textures`. The ingredient colors, cut faces and geometry live together in `tools/menu_kitchen.py`. The shared meal writers fit each food to its dish and paint the visible top. Tall sandwiches and the stemmed dessert have their own selection heights.

### December 3 batch checks

The 35 dishes and the preceding 17 bakery and corn servings were checked together. Two passes over the menu models and meal textures produced 193 byte-identical files. The local model review checked UVs, positive volumes, open faces, competing surfaces and selection bounds.

The local Minecraft 26.3 test build used the updated classes and resources over the existing development jar. All 15 required tests in the selected server run passed. `MenuGameTests` sets every registered menu serving down on glass facing each direction and takes exactly one back in Survival. `FoodServingGameTests` covers the separate placement system, including the donut. `TabletopMealClientGameTests` took 42 pictures across 14 groups, including all four facings and the view through glass underneath. The pictures above come from that run.

## Orchard, butcher and biscuit saucers

The separate tabletop catalog now has 38 individually modeled vanilla servings. A cut melon has a stepped rind, honey sits in a stoppered glass jar, and cooked cuts have raised grill lines. Raw and cooked fish have different shapes. The stews sit inside their bowls with ingredients breaking the surface.

![Apples and chorus fruit](../images/meals_apples.png)
![Melon, berries and a honey bottle](../images/meals_orchard.png)
![Stews on the counter](../images/meals_stew.png)
![Fish on the counter](../images/meals_catch.png)

The six single cookies here use the assorted plate drawings. Vanilla chocolate chip, bat wing, gingerbread, maple, holiday and mana join the menu's honey and sweet berry cookies. All eight can now be set down alone. The mana cookie uses a special eating action, so the catalog includes it explicitly.

![Individual cookie saucers](../images/meals_saucers.png)
![More plate flavors](../images/meals_biscuits.png)

OpenAI Codex (GPT-6) used the owner's farming and food artwork for the orchard, roots, baked potato, melon, berries and soups. See `tools/table_produce.py` for the palette sources and original End and spoiled food colors. The shared writers make the painted surfaces, dishware and selection heights. Crouch and use to serve, then use an empty main hand to retrieve the item.

The two generation passes matched across 211 files. The review checked the 44 models for bounds, competing faces and contact with the dish. Minecraft 26.3 captured the twelve groups at counter distance, up close, facing four directions and through glass from below. All 15 selected server tests passed, including Survival placement and retrieval.

## Complete tabletop catalog

Crouch and use the item on a solid top to set it down. Take it back with an empty main hand. The dishes are part of the model. You keep the same item, including its components. A fish pail stays a pail when displayed this way.

The separate [serving catalog](../../tools/food_servings_catalog.json) now covers 414 items. Ten retain their supplied solid models, ten use the earlier mug, café, bottled cocoa and donut work, and 394 use the new sculptures. The last 350 break down as follows.

| Batch | Count | Details to look for |
| --- | ---: | --- |
| Pantry and confectionery | 101 | Preserves, stoppered drinks, pie crusts, layered cake slices, breads and sweets. Three seasonal candies use the candy bowl shapes. |
| Garden and deli | 89 | Seeds, peel, caps, cut fruit, leafy vegetables, toasted edges and pizza toppings. |
| Fish and pails | 55 | Different body shapes, fins, markings, whiskers and four open pails. |
| Seafood, meats and bowls | 105 | Seafood platters, raw and cooked cuts, sauces and ingredients above the rim. |

![Pie slices on saucers](../images/food_pies.png)
![Layered desserts](../images/food_cakes.png)
![Fruit on the counter](../images/food_fruit.png)
![Pizzas](../images/food_pizza.png)

OpenAI Codex (GPT-6) modeled the food using the matching owner library artwork, including the farming, household, aquatic, creature and cavern collections. The category modules linked from `tools/table_produce.py` record sources and palette choices. The writer now checks the full surface before hiding a covered face. This fixed small holes where several toppings covered only part of a plate.

The [food modeling guide](../FOOD_MODELS.md) covers regeneration, adding dishes and taking the photos. A future flat item without a serving definition stops generation with its ID.

![Four fish pails](../images/food_pails.png)
![A colorful catch](../images/food_reef.png)
![Four bowls on the counter](../images/food_bowls.png)

### Catalog checks on December 3

Two generation passes agreed on 1,955 files for the 394 newly sculpted servings. The geometry review included underside views. The catalog check caught loose catfish whiskers and a tuna fin, now attached. The Python food tests compare the generated models with the shipped files, including the shared cookie and candy shapes.

Local Minecraft 26.3 captured all 350 final entries in 89 counter views across three runs. Each corresponding server run passed all 15 selected tests. These were development runs. The last used the compiled mod before Gradle finished nesting its libraries. A subsequent run with the finished package passed all 26 selected server tests together, including the menu and serving fixtures.
