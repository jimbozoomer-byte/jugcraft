# Furniture, food and holiday costumes

[Jugcraft TODO](../../TODO.md) · December 6, 2026 · In development

December 7 local progress covers **198 of 198 tasks** across 14 sets. See the [painted rooms](../../features/painted-rooms.md), [fireside, signs and costumes](../../features/christmas-fireside.md) and [woodland camp](../../features/woodland-camp.md).

Follow the [owner’s furniture painting direction](../../features/christmas-fireside.md#painting-the-set) for every set. Compare the in-game silhouette and the painted surfaces to the reference at both room distance and close range.

Model and implement the pieces in all 22 references. The 198 checklist entries below include related variants and fitting work. Several entries can share one item with different placement states. Room views and close-ups of the same piece share a task.

The numbers refer to the owner's local reference set. Original images remain in the local references folder. The images retain the creators’ visible credits. Use them as visual references for original Jugcraft meshes and pixel textures. The proposed interactions and working names for ambiguous props can change during implementation.

| Set | Original images | Tasks |
| --- | --- | ---: |
| [Christmas fireside](#christmas-fireside) | 1 | 8 |
| [Christmas tree costume](#christmas-tree-costume) | 2 | 4 |
| [Woodland explorer camp](#woodland-explorer-camp) | 3 | 18 |
| [Vampire castle parlor](#vampire-castle-parlor) | 4, 5 | 17 |
| [Village smithy](#village-smithy) | 6, 7 | 18 |
| [Walnut library](#walnut-library) | 8, 9, 10 | 20 |
| [Plaid living room](#plaid-living-room) | 11, 12 | 21 |
| [Cream and walnut kitchen](#cream-and-walnut-kitchen) | 13 | 12 |
| [Chicken yard and hay barn](#chicken-yard-and-hay-barn) | 14, 15 | 17 |
| [Valentine garden party](#valentine-garden-party) | 16 | 17 |
| [Valentine dessert table](#valentine-dessert-table) | 17 | 12 |
| [Snowy shop signs](#snowy-shop-signs) | 18 | 5 |
| [Gingham patio and outdoor kitchen](#gingham-patio-and-outdoor-kitchen) | 19 | 17 |
| [Festive outfits and miniatures](#festive-outfits-and-miniatures) | 20, 21, 22 | 12 |

## When to check off a piece

1. **Compare existing pieces.** Check the [earlier interiors list](../home-interiors-dec02/README.md), [furniture authoring notes](../../features/home-interiors.md#authoring-and-verification) and [winter decorations](../../features/winter-building-kits.md). Reuse matching behavior. Keep distinctive new silhouettes and finishes available alongside older designs.
2. **Model at player scale.** Match proportions, palette, visible joinery, fabric edges and depth from the supplied angles. Finish exposed backs and undersides. Keep loose accessories separately placeable where pictured apart. Make the room layouts possible with normal placement.
3. **Make it usable.** Give seats sensible rider positions and exits, storage reliable insertion and retrieval, and lights appropriate illumination. Check wall, floor and ceiling mounts, rotations, mirrored joins and selection outlines. Keep connected tables, counters, fencing and upholstery correct when neighbors change.
4. **Fit the existing systems.** Start kitchen work with the [farmhouse kitchen](../../features/farmhouse-kitchen.md). Apply the [food modeling rules](../../FOOD_MODELS.md) to every serving, including [drinks and baked goods](../../features/placed-food-remodels.md) and [shared platters](../../features/feasts-and-food-displays.md). Check [costume behavior](../../features/costume-disguises.md) before fitting wearable parts, including how other players see them.
5. **Add the item to Jugcraft.** Include inventory art, a searchable name and creative category, survival acquisition, appropriate drops and instructions for special interactions. Check [tablet learning and prices](../tablet-building-coverage.md) for building pieces. Preserve existing saves and prevent storage contents from being copied.
6. **Verify a finished set.** Rebuild the pictured arrangement and compare it at the reference angle and at player eye level. Test breaking, replacing and reloading, including occupied seats, shared servings and stored items. Use the [isolated test launcher](../../TESTING.md). Link the finished feature notes and in-game pictures before closing the set.

## Christmas fireside

See [Fireside and tree costume](../../features/christmas-fireside.md) for recipes, controls and model sources.

Build a little seating area around a working hearth. Keep the wood warm, the stone pale and the textiles visibly thick.

<details>
<summary>Show image 1</summary>

Reference 1, fireside (local file `references/01-fireside.png`)

</details>

- [x] Stepped brick fireplace with a timber surround, gabled chimney trim, raised hearth, iron grate and glowing split logs. Give it lit and cold states.
- [x] Evergreen mantel spray with red berries. Let it sit on other mantels too.
- [x] Open iron firewood stand with wooden rails and visible stacked logs. Show the fill level.
- [x] Tall slatted armchair with a tufted red seat, red back band and broad wooden arms.
- [x] Low sled lounger with runners, a sloping back, red pillow and fringed tartan throw. Give it a seated pose.
- [x] Removable wooden serving tray sized for the lounger or a side table.
- [x] Dark steaming mug and small red and green parcels for the tray. Allow separate placement.
- [x] Red carry lantern with a tall handle, warm panes and a small foot. Support placement on the floor or table.

## Christmas tree costume

Make the player look like a walking decorated tree. Keep the face opening readable from across a room.

<details>
<summary>Show image 2</summary>

Reference 2, tree costume (local file `references/02-tree-costume.png`)

</details>

- [x] Pointed evergreen hood with a raised gold star and a clean opening around the player's eyes.
- [x] Layered bough tunic and flared skirt with red sleeves peeking through. Step the foliage outward toward the hem.
- [x] Wrap alternating gold and red garlands around the whole outfit. Hang bright, chunky blue, pink, orange and yellow ornaments at staggered heights.
- [x] Fit the pieces together on both player builds. Check the star, moving sleeves, boots, crouch pose and first-person view.

## Woodland explorer camp

Use olive canvas, cream fringe, live vines and brass fittings. The same pieces should furnish a tent, a trail shelter or a map room.

<details>
<summary>Show image 3</summary>

Reference 3, explorer (local file `references/03-explorer.png`)

</details>

- [x] Folding camp cot with crossed legs, a pillow and a fringed green blanket. Support sleep.
- [x] Green director's chair with wooden armrests and a light folding frame.
- [x] Double log bench with two slatted backs, bark edges and trailing ivy.
- [x] Little gabled trail shelter with a green ribbed roof, pale edging, timber lining and two seat pads.
- [x] Ceiling-hung green sling chair with rope bridle and a folded cream throw.
- [x] Leaf-bladed ceiling fan with a warm square light. Let the fan and light switch separately.
- [x] Black cage lantern on a chunky wooden wall bracket.
- [x] Square wooden wall clock with a compass face, ivy and a swinging brass pendulum.
- [x] Horned animal skull on a wooden wall mount.
- [x] Narrow four-drawer map cabinet with brass pulls, trailing vines and rolled charts on top.
- [x] Small bracket shelf with hanging ivy and a usable top.
- [x] Corked blue message bottle with a rolled letter visible inside.
- [x] Wicker picnic basket with a rigid handle, woven sides and packed provisions.
- [x] Brass-bound expedition trunk with colorful luggage stickers and a map draped over one side. Give it storage.
- [x] Binoculars with blue lenses and a strap. Allow display on the trunk.
- [x] Tripod telescope with a green barrel, brass collars and a large blue objective. Offer a zoom view.
- [x] Wheeled expedition board with a landscape map, pinned notes and sample cards.
- [x] Spread floor chart with a compass, magnifier and loose notes. Keep its collision low enough to walk over.

## Vampire castle parlor

[Play instructions and in-game views](../../features/painted-rooms.md#nightbloom)

Pair almost-black carved wood with orchid upholstery. Reserve bright gold for the throne, piano trim and lamp hardware.

<details>
<summary>Show images 4, 5</summary>

Reference 4, vampire room (local file `references/04-vampire-room.png`)

Reference 5, vampire pieces (local file `references/05-vampire-pieces.png`)

</details>

- [x] Left and right violet curtains with deep folds, gathered swags, finials and gold ties. Allow a clear opening between them.
- [x] Carved double bed with tall posts, a crest, twin violet pillows and a turned-down white sheet. Support sleep.
- [x] Purple damask rug with dark edging and repeating diamonds. Join adjoining sections cleanly.
- [x] Two-seat tufted loveseat with rolled arms and short carved feet.
- [x] Matching padded square footstool.
- [x] Low three-drawer sideboard with purple fronts and a dark top.
- [x] Square parlor table with a carved border and splayed feet.
- [x] Gilt high-backed throne with a crown-like crest, violet seat and curled arms.
- [x] Black and gold upright piano with a purple runner, visible keys, an open score and a candle. Let players play notes.
- [x] Chandelier on gold chains with staggered hanging violet crystals.
- [x] Table lamp with a pleated plum shade, gold fringe and pale sculpted base.
- [x] Small pink cube lantern or ornament with a dark bat finial. Preserve the silhouette in image 5.
- [x] Candle in a low, studded square tray.
- [x] Pink perfume bottles and matching vanity jars.
- [x] Purple bouquet in a lilac vase.
- [x] Carved display pedestal sized for the vase or lamp.
- [x] Stack of three carved pumpkins in orange, green and gold with glowing faces.

## Village smithy

[Play instructions and in-game views](../../features/painted-rooms.md#ashcombe)

Keep the two brick hearths distinct. Build the surrounding workshop from smaller pieces so a player can furnish a narrow village shop or an open yard.

<details>
<summary>Show images 6, 7</summary>

Reference 6, smithy room (local file `references/06-smithy-room.png`)

Reference 7, smithy pieces (local file `references/07-smithy-pieces.png`)

</details>

- [x] Tall masonry forge with a stepped chimney, projecting hearth and a wide glowing coal bed.
- [x] Compact arched brick forge with a dark inset opening and a shallow ember shelf. Give both hearths cold and lit models.
- [x] Bench-mounted grinding wheel in a timber stand.
- [x] Broad gray anvil block with a hammer resting across the top.
- [x] Wooden worktable with papers, bench tools and space for a small light.
- [x] Loose squat workshop lantern with a warm cross-braced pane.
- [x] Iron-banded quenching tub with a visible water surface.
- [x] Matching dry bin of pale, upright metal stock.
- [x] Open iron lattice floor bin with assorted upright workshop props.
- [x] Long framed metalwork display for the chimney breast.
- [x] Small square framed iron sample for a wall.
- [x] Hanging anvil shop sign on a curled iron bracket.
- [x] Freestanding timber display frame with the gray metal fittings shown at the left of image 6.
- [x] Wooden barrow with a stone load, projecting handles and a little side lantern.
- [x] Individual loose stone and a flat rubble patch.
- [x] Tall stack of irregular masonry offcuts.
- [x] Split firewood in single, crossed, fanned and neatly stacked arrangements.
- [x] Low slatted timber cradle for a larger pile of logs.

## Walnut library

[Play instructions and in-game views](../../features/painted-rooms.md#walnut-library)

Recreate the walk-through bookcase arch, the reading table and the separate writing desk. The individual shelf faces in image 9 are especially useful for avoiding repetition.

<details>
<summary>Show images 8, 9, 10</summary>

Reference 8, library room (local file `references/08-library-room.png`)

Reference 9, library pieces (local file `references/09-library-pieces.png`)

Reference 10, library detail (local file `references/10-library-detail.png`)

</details>

- [x] Paneled empty bookcase cube with finished sides and back. It must also work overhead as a lintel.
- [x] Ten colorful book arrangements from image 9. Include upright rows, leaning volumes, horizontal stacks and partly filled cubbies.
- [x] Matching drawer bases and closed cabinet faces. Keep the arch opening walkable and the lower storage accessible.
- [x] Short and tall climbable wooden library ladders.
- [x] Deep, upholstered blue reading chair with a high back.
- [x] Slim wooden guest chair with blue back and seat pads.
- [x] Long plank reading table with trestle feet and a center stretcher.
- [x] Paneled writing desk with storage pedestals and knee space.
- [x] Low square end table or display plinth.
- [x] Tall grandfather clock with a cream dial, gold pendulum and visible case molding.
- [x] Raised chessboard with alternating squares and two contrasting sets of pieces.
- [x] Black inkwell with a white feather quill.
- [x] Freestanding easel showing six framed book covers.
- [x] Projecting BOOKS sign with an open book and an iron scroll bracket.
- [x] Small blue and green globe on a short stand. Include the two visible orientations.
- [x] Turquoise leafy arrangement in a tall ochre vase.
- [x] Square cream ceiling light with a gridded underside, including a dropped stem version.
- [x] Matching box lantern on a short wall arm.
- [x] Matching desk lamp with a stepped wood foot.
- [x] Chain-hung timber chandelier with warm pendant bulbs suspended at different heights.

## Plaid living room

[Play instructions and in-game views](../../features/painted-rooms.md#plaid-living-room)

Build the sectional and media wall as pieces players can rearrange. Use image 12 for the joins, skirt folds, plaid scale and cabinet proportions.

<details>
<summary>Show images 11, 12</summary>

Reference 11, living room (local file `references/11-living-room.png`)

Reference 12, sectional (local file `references/12-sectional.png`)

</details>

- [x] Checked sofa sections with armless center, left end, right end and inside corner. Keep the plaid continuous and arms on exposed ends through rotations and removals.
- [x] Matching standalone lounge chair with two arms and a fabric skirt. Allow one sitter per cushion throughout the set.
- [x] Small square side table with an inset glass pane and turned legs.
- [x] Large matching glass coffee table. Allow tabletop objects without hiding the glass.
- [x] Central walnut entertainment cabinet with recessed CRT, books above and working lower cupboards.
- [x] Separate left and right media towers with shelves, books, stereo components and lower drawers. Align trim when joined.
- [x] Standalone rabbit-ear television with switchable screen and a low two-drawer TV stand.
- [x] Narrow wooden end table for the radio or lamp.
- [x] Small portable tabletop radio with tuning dial, speaker grille and handle.
- [x] Brown upright piano with sheet music and a matching playable keyboard.
- [x] Separate wooden piano stool.
- [x] Paired cream curtains tied back on a wooden rod.
- [x] Dark square wall clock with a white face.
- [x] Ceiling fan with broad dark blades, a glass light and pull chain.
- [x] Brass floor lamp with an offset arm and pleated cream shade.
- [x] Straight silver floor lamp on a stepped foot with a square patterned shade.
- [x] Matching shaded bedside or end-table lamp.
- [x] Green bordered area rug with fringe.
- [x] Broad potted palm in a square planter.
- [x] Small portrait-format floral print and wide landscape print in different frames.
- [x] Identify the small gray square fixture on a stand beside the piano in image 11. Preserve its shape when modeling it.

## Cream and walnut kitchen

[Play instructions and in-game views](../../features/painted-rooms.md#cream-kitchen)

Build a continuous counter run with matching work heights. Check that every door, handle, tap and appliance faces the cook when placed.

<details>
<summary>Show image 13</summary>

Reference 13, kitchen (local file `references/13-kitchen.png`)

</details>

- [x] Wall-mounted paneled cupboards with paired doors and small square pulls.
- [x] Base cupboard with inset doors and a pale tiled countertop.
- [x] Two-drawer base with matching counter and backsplash. Join worktops without double seams.
- [x] Inset sink with a rear tap, open lower shelf and folded white towels. Support filling containers.
- [x] Cream range with oven door, control knobs and a dark burner grate. Connect to existing cooking behavior.
- [x] Blue stovetop kettle with a raised handle, spout and lid.
- [x] Blue sandwich press with brown handles. The owner chose a working press for grilled cheese.
- [x] Blue two-slot toaster with side lever and visible bread states.
- [x] Rounded ivory refrigerator with separate upper freezer door, brown handles and accessible storage.
- [x] Layered square pendant lamp with a walnut cap and white diffuser.
- [x] Slatted wooden water station cart with open shelves.
- [x] Blue inverted water bottle dispenser, cup stack and mug. Show when water is available and let players fill a cup.

## Chicken yard and hay barn

[Play instructions and in-game views](../../features/painted-rooms.md#chicken-yard)

Give players the pieces to assemble the pen in image 14. Use image 15 for the straw ends, pale ties, tool poses and individual hay sizes.

<details>
<summary>Show images 14, 15</summary>

Reference 14, chicken yard (local file `references/14-chicken-yard.png`)

Reference 15, hay (local file `references/15-hay.png`)

</details>

- [x] White pointed picket fence with connecting straight runs, ends and corners.
- [x] Matching hinged gate with diagonal brace and gray hardware. Check adjoining fence connections while open and shut.
- [x] Raised red chicken coop with a loft, offset roof, nest openings, timber legs and access ramp.
- [x] Small red nesting hutch with a sloped roof and straw-lined run.
- [x] Red and white poultry waterer with a low drinking tray.
- [x] Feed trough with visible grain and empty or full states.
- [x] Woven egg baskets with visible fill stages. Let players collect and retrieve real eggs.
- [x] Scattered feed and little green tufts around the run.
- [x] Thin scatter of loose straw for floors and paths.
- [x] Heap of tangled straw or shallow nest.
- [x] Small bound hay bundle sized to fit the barrow.
- [x] Large rectangular strapped hay bale with projecting straw ends.
- [x] Two-high and staggered bale stacks with plain and leaning-tool variants.
- [x] Low wooden manger or bedding tray filled with hay.
- [x] One-wheel wooden barrow with long handles and removable hay load.
- [x] Freestanding timber farm tool rack with shovel, fork, rake and hoe.
- [x] Separate leaning shovel and fork props that can sit against a bale or wall.

## Valentine garden party

[Play instructions and in-game views](../../features/painted-rooms.md#rose-garden)

Use rose pink, white lattice, warm gold and real gaps between the vines. Leave space for players to sit together and pose in the frame.

<details>
<summary>Show image 16</summary>

Reference 16, valentine decor (local file `references/16-valentine-decor.png`)

</details>

- [x] Rose-covered white pergola with open heart lattice, corner vines and a suspended two-person wooden swing.
- [x] Freestanding photo frame with cream drapes, rose ties, green swag and rear braces. Leave the center open.
- [x] Tall white fluted urn and plinth with a dense, trailing rose arrangement.
- [x] Low wooden rose box with a pink ribbon.
- [x] Low white ribbed rose planter.
- [x] Pink square candleholder with a raised candle and lit or unlit wick.
- [x] Small pink camera-like keepsake with a pale loop strap. Check image 16 before naming it.
- [x] Wooden chair with pink seat pad and tied bow across the back.
- [x] Gold heart-backed chair with a tufted pink seat.
- [x] Single and paired dangling heart ornaments with long ribbon tails.
- [x] Vertical beaded heart curtain with a passable opening.
- [x] Sagging LOVE pennant string with one letter per flag.
- [x] Stackable, rotatable L, O, V and E letter cubes that also read around corners.
- [x] Square party table with pale pink top, scalloped white hem, gold piping and darker pink skirt. Join cloth edges on longer tables.
- [x] Pink gift box with a gold ribbon and bow.
- [x] Loose bouquet of red, violet and pink heart balloons with crossed strings.
- [x] Matching balloon bouquet anchored in a wrapped present.

## Valentine dessert table

[Play instructions and in-game views](../../features/painted-rooms.md#rose-tea)

Use the garden party table above. Follow the existing modeled food rules for scale, edible portions, ingredient detail and placement. The names below describe the pictured shapes where a recipe is unclear.

<details>
<summary>Show image 17</summary>

Reference 17, valentine desserts (local file `references/17-valentine-desserts.png`)

</details>

- [x] Stackable pink-rimmed square plates and a larger matching serving platter. Allow different treats on neighboring settings.
- [x] Berry shake in a handled glass with whipped topping and a striped red straw.
- [x] Single cherry cupcake with high cream frosting and colored paper wrapper.
- [x] Mixed cupcake arrangement with pink, violet and turquoise wrappers. Remove servings one at a time.
- [x] Large cocoa-colored drink jar with a pink lid, raised heart handle and front tap.
- [x] Matching short glasses with visible drink levels.
- [x] Pancake stack with pink drizzle, butter pats and a square plate.
- [x] Platter of pink iced pastries and contrasting chocolate or berry wedges. Preserve the angled arrangement and exposed filling.
- [x] Pink sundae in a shallow dish with a tilted cone, chocolate drizzle and cherry.
- [x] Whole square golden berry bake with a red lattice pattern, fruit and leaf garnish.
- [x] Cut berry portions with visible filling and a partially served platter.
- [x] Individual pale layered slice with a stripe of dark berries and a separate pink plate.

## Snowy shop signs

Model the raised lettering, snowy top edges and projecting decorations. Adapt the wording to Jugcraft shops. Check readability from both directions along a street.

<details>
<summary>Show image 18</summary>

Reference 18, shop signs (local file `references/18-shop-signs.png`)

</details>

- [x] Pet shop with a snow-roofed, warmly lit doghouse over a bone-shaped name board.
- [x] Blacksmith board with dark planks, a red header, white lettering and a thick snow cap.
- [x] Green cosmetics board with a tilted Santa hat and small gift blocks along the top.
- [x] Bracket-mounted general store sign with a cream upper board, a red goods strip and a row of bulbs.
- [x] Red and gold furniture sign with a snowy rim and a garland of brightly wrapped presents.

## Gingham patio and outdoor kitchen

[Play instructions and in-game views](../../features/painted-rooms.md#gingham-patio)

Make the red-check dining area, pergola seats and mint outdoor kitchen usable independently. Keep the hanging lights high enough to walk under.

<details>
<summary>Show image 19</summary>

Reference 19, patio (local file `references/19-patio.png`)

</details>

- [x] Braced timber pergola with exposed rafters and suspended white checked bench. Include the narrow and wide arrangements, with a seat per cushion.
- [x] Wooden posts and sagging strings of warm glass lanterns. Join spans at shared posts.
- [x] Red gingham upholstered patio armchair and matching banquette.
- [x] Plain slatted dining chair and cream seat-pad variant.
- [x] Wide picnic table with full red gingham cloth and draped edges.
- [x] Smaller square wooden table with a narrow fringed gingham runner.
- [x] Tabletop wooden napkin holder with visible folded napkins.
- [x] Mint plank cupboard with diagonal bracing, dark hinges and a continuous wood worktop.
- [x] Matching open prep shelves, drawer section and lower firewood cubby.
- [x] Compact outdoor pizza oven with a dark mouth, tall flue and hot or cold states.
- [x] Floured work board, round dough or pizza and serving peel for the prep surface.
- [x] Sloped wooden serving rack with red and cream contents.
- [x] Overhead rail with hooks, woven produce basket, hanging utensils, cloth and board.
- [x] Small stacked open crates with red and yellow provisions.
- [x] Low herb planters in square stone and terracotta pots.
- [x] Tall tomato vine with ripe fruit and a wooden planter.
- [x] Wall rail holding a long pizza peel and oven brush.

## Festive outfits and miniatures

The little Santa and helper are tabletop figures. The hood, clothing, hat and drum pieces can be mixed independently.

<details>
<summary>Show images 20, 21, 22</summary>

Reference 20, festive outfits (local file `references/20-festive-outfits.png`)

Reference 21, reindeer and elf (local file `references/21-reindeer-and-elf.png`)

Reference 22, snowman (local file `references/22-snowman.png`)

</details>

- [x] Red-nosed reindeer hood with an open face, blue eyes, protruding ears and tall branching antlers strung with pale bulbs.
- [x] Matching reindeer outfit with gold neck bow, red top, tan legs and red shoes.
- [x] Miniature Santa with spectacles and a white beard seated in a red sleigh with gilded runners and curled tips.
- [x] Green helper elf with a folded red-trimmed cap, striped stockings and an oversized red and gold present. Include the glowing parcel detail.
- [x] Separate wrapped parcel with chunky raised ribbon, sized for the helper or a player's hand.
- [x] Wearable red gift box with a broad gold ribbon, star detail and matching bow headpiece.
- [x] Red and gold bell-trimmed festive hat from the group view.
- [x] Floppy Santa cap, green shirt and blue overalls from the left of the group view.
- [x] Red parade drum with gold rims and a wearable strap.
- [x] Snowman hood with carrot nose, black eyes, twig sides and a floppy Santa hat. Leave a clear face opening.
- [x] Two-tier snowman body with shoulder loops, raised coal buttons and red sleeves. Fit it separately from the hood.
- [x] Oversized striped candy cane hand accessory with an icy white bow and trailing ribbon ends.

OpenAI Codex (GPT-6) recorded this plan from the owner’s references.
