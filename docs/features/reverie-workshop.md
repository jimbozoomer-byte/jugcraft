# Reverie Workshop

OpenAI Codex (GPT-6), local development. Install matching game builds. The three instruments, six chimes, ten lanterns and one customizable panel add twenty placeable items. All visions here are fictional game mechanics.

## First print

Craft a Dream Folio with a book, compass and amethyst. Make four Dream Study Canvases with three paper, lapis and amethyst. Use the recipe book for the three instruments. Place one in the Overworld where you have building permission. Carry the folio. If you carry several, notes go into the first one in inventory order.

Face the instrument. Use an empty main hand to try a design. Put a canvas in that hand and use the instrument to keep the result. Leave enough room for the whole batch. The private stage lasts 45 seconds. It clears on travel, death, removing the instrument or moving 16 blocks away. The reduced motion setting stills the singers. Other players see the physical decorations you place.

Use the folio in your main hand while looking into open air. A plus marks a print recorded in this book. The other entries give clues. The book keeps all sixteen discoveries and your eight most recent distinct weave layouts alongside its existing plinth locations. Prints count when you make them. Trading a lantern lets its new owner see the projection without filling in their own book.

### Listening Stump

During Dream Sight or stronger, put a log, moss and leaves in a three-block row against the back at stump height. Each order brings a different singer and instrument. Mushroom blocks, stems and shroomlights also fill the moss position. Use persistent leaves in a permanent stage.

Print one chime. Place a row of them for a playable path. Step through or use one to ring it. Sneaking passes quietly. Contact lights the cap and holds a strength 15 signal. It checks for release every eight ticks. You can play them by hand without a vision.

### Sky Prism

During Resonance, set a prism under open sky. A clear glass skylight works. Local rain and thunderstorms have their own plates and take precedence. Otherwise look for dawn around sunrise, amber evening around sunset, stars at night and the polar veil at night in snow. Four daytime plates distinguish snow, coast, dry country and ordinary inland landscapes. The artwork is original layered scenery for each condition.

One print gives a light you can use anywhere afterward. Use the placed lantern with an empty hand to see the scene. Use again to close it.

### Folding Loom

During Pattern Sight or deeper put a flat three by three square of wool against the back at loom height. The far left becomes the upper left in the preview. Empty your off hand for reflection, or hold a feather for a quarter turn around the center. One canvas gives eight panels and leaves the wool in place. Use them on floors, walls and ceilings. Breaking or picking a panel keeps its design.

For more copies hold a finished panel off hand and a canvas in the main hand at the loom. This works without the vision, original wool or book. Carry a book if you want to remember the pattern. Hover over its diagram for the nine wool names.

## Implementation and checks

The server validates reach, permission, effect and supplies. Only the operator gets a short scene cue. The client waits briefly for the matching block update. Chimes use scheduled contact checks. Lanterns and instruments have no standing ticker. A weave packs nine dye numbers and one fold bit into a component. The placed block saves it, includes it in loot and provides a render snapshot for chunk tinting. There is no separate texture allocation per design.

See `tools/reverie_workshop.py`, `reverie_choir.py`, `reverie_skies.py`, the pharmacology package and `ReverieClient` / `ReverieBook`. Run ReverieGameTests and ReverieReview. Check a wall with both folds, every singer and sky, and all three folio tabs at a small GUI size. Recheck the wall on third-party chunk renderers before release.

## Further ideas

- A tide memory could reveal a second shoreline at low tide with a peaceful guide and shell mosaics to collect.
- A shadow theatre could let players arrange ordinary silhouettes into impossible creatures, then keep the result as a paper lantern cutout.
- A duet could give two willing visitors different halves of a melody. Include a solo echo partner and visible rhythm cues. Finishing could teach a music box the duet.

These are proposals. Keep each encounter optional, bounded and readable with motion and audio off.
