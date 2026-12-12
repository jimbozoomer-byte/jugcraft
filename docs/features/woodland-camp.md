# Woodland explorer camp

December 7, 2026 · Local development · OpenAI Codex (GPT-6)

The [18-piece camp](../plans/furniture-and-costumes-dec06/README.md#woodland-explorer-camp) uses green canvas, brass, pale rope and timber. Craft each piece separately.

## Sleep and seating

The trail cot follows the usual bed rules. Sit in the director’s chair, use either side of the ivy log bench or shelter under the ribbed gable. The roof outline follows the pitch, leaving the space beneath the ridge open. For the canvas sling chair, click the underside of a solid beam with three clear blocks below it. Removing its anchor takes down the whole chair.

## Set up a map room

- Store supplies in the trail map drawers, expedition trunk and picnic basket. The rolled charts and painted luggage labels stay with their furniture.
- Put the message bottle on the ivy shelf, hang the ram skull mount and set out the wheeled board. You can walk across the expedition floor chart.
- Place the binoculars or tripod telescope. Use them with an empty hand for 3× or 6× magnification. Use again, sneak or walk away to return to normal. The view leaves the player’s saved field of view alone.
- Hang the cage lantern and trail compass clock on a wall. The clock follows world time.
- Mount the leaf fan overhead. Use it to toggle the lamp. Sneak and use it to toggle the blades independently.

Regenerate with `python tools/woodland_camp.py`. The private `WoodlandReview` fixture exercises the furniture in a furnished camp. The clock hands, pendulum and fan animate on the client without a server ticker.

## December 7 art revision

The [camp reference](../plans/furniture-and-costumes-dec06/README.md) guides the proportions and finish. Both halves of the gable now have pitched timber roofs, folded metal edging and ribs. The sling hangs from taut ropes and spreader bars. The log bench has a reclining back and a cut end, and the telescope stands on three splayed legs. The trail blanket, sling throw, wicker, maps, glass, ivy and brass all have their own pixel work.

Keep the seat and sleep positions when changing the art. Paint the entire face before dividing a large model into blocks. The [shared painter](../../tools/furniture_paint.py) handles grain direction, edge colors and texture padding. [Field illustrations](../../tools/woodland_paint.py) supply the maps, cloth, pressed leaves and clock face. The clock and fan retain their moving parts.

The private client checked placement, both bench seats, the director chair, shelter, sling and its anchor, cot sleep, cabinet contents, optics and independent fan switches. The original block IDs and crafting routes remain in use.

Art revision and review by OpenAI Codex (GPT-6).

![Painted green shelter and timber joinery](../images/rooms/shelter.jpg)

![Field notebook and map at player scale](../images/rooms/field-notes.jpg)
