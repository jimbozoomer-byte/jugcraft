# Reverie Workshop

OpenAI Codex (GPT-6), local development. Install matching game builds. Six studies offer 72 placeable items. The second set adds 52 of them. All visions here are fictional game mechanics.

## First print

Craft a Dream Folio with a book, compass and amethyst. Make four Dream Study Canvases with three paper, lapis and amethyst. Use the recipe book for the instruments and puppets. Place one in the Overworld where you have building permission. Carry the folio. If you carry several, notes go into the first one in inventory order.

Face the instrument. Use an empty main hand to try a design. Put a canvas in that hand and use the instrument to keep the result. Leave enough room for the whole batch. The private stage lasts 45 seconds. It clears on travel, death, removing the instrument or moving 16 blocks away. Reduced motion stills the private scenes. Other players see the physical decorations you place.

Use the folio in your main hand while looking into open air. A plus marks a print recorded in this book. The other entries give clues. The book keeps all sixteen original discoveries and your eight most recent distinct weave layouts alongside its existing plinth locations. Choose **More studies** for plays, tides and duets. Prints count when you make them. Songs count when you finish the duet. Trading a lantern lets its new owner see the projection without filling in their own book.

### Listening Stump

During Dream Sight or stronger, put a log, moss and leaves in a three-block row against the back at stump height. Each order brings a different singer and instrument. Mushroom blocks, stems and shroomlights also fill the moss position. Use persistent leaves in a permanent stage.

Print one chime. Place a row of them for a playable path. Step through or use one to ring it. Sneaking passes quietly. Contact lights the cap and holds a strength 15 signal. It checks for release every eight ticks. You can play them by hand without a vision.

### Sky Prism

During Resonance, set a prism under open sky. A clear glass skylight works. Local rain and thunderstorms have their own plates and take precedence. Otherwise look for dawn around sunrise, amber evening around sunset, stars at night and the polar veil at night in snow. Four daytime plates distinguish snow, coast, dry country and ordinary inland landscapes. The artwork is original layered scenery for each condition.

One print gives a light you can use anywhere afterward. Use the placed lantern with an empty hand to see the scene. Use again to close it.

### Folding Loom

During Pattern Sight or deeper put a flat three by three square of wool against the back at loom height. The far left becomes the upper left in the preview. Empty your off hand for reflection, or hold a feather for a quarter turn around the center. One canvas gives eight panels and leaves the wool in place. Use them on floors, walls and ceilings. Breaking or picking a panel keeps its design.

For more copies hold a finished panel off hand and a canvas in the main hand at the loom. This works without the vision, original wool or book. Carry a book if you want to remember the pattern. Hover over its diagram for the nine wool names.

### Shadow Theatre

Face the little stage. On the same level immediately behind it place three standing puppets from left to right. The number of brass studs on each foot matches its position.

| Studs | Part | Puppets |
| --- | --- | --- |
| One | Face | Fox, hare, heron |
| Two | Body | Moth, whale, walking house |
| Three | Tail | Comet, fern, winding key |

With Dream Sight or stronger, try the cast and watch the joints move. A canvas makes one permanent paper lantern. It lights a room and replays the act on use. Use again to close it. In **Shadow plays** choose any combination or jump to the next missing print. The book reveals the picture when you print it. There are 27 plays.

### Low Water Basin

Put one water source immediately behind the bowl at bowl height. A waterlogged block holding source water works too. Set the bowl directly on one of the beds below. The next low tide appears in the folio under **Low water**. Tide time follows the Overworld clock, including sleep and time changes. Low water runs from ticks 4000 through 7999 and 16000 through 19999 each game day. The basin never moves water.

| Bed | Visitor |
| --- | --- |
| Sand | Kite Ray |
| Dried kelp block | Orchard Whale |
| Amethyst block | Bell Jelly |
| Prismarine | Stair Nautilus |
| Clay | Reed Horse |
| Moss block | Island Turtle |

During low water, use Dream Sight and a folio to see the second shore. One canvas prints eight shell mosaic blocks. Place them side by side for a continuous wave border. Use any tile to see its visitor again at home.

For the last print, replace the water with one straight horizontal row containing one of each tile in any order. Put the basin immediately in front of any one of the six. The bed no longer matters. Print once at low tide to make the **Crown of Tides**. Use it any time for the full procession.

### Mirror duets

Carry a folio and open the Mirror Duet Stand with an empty hand. Choose any of the six tunes. The person starting a tune needs Dream Sight. A second musician only needs their own book and permission to use the stand.

* **Solo echo** plays the reply for you. Play the six highlighted calls.
* **Invite here** leaves an invitation on that stand for two minutes. Your friend opens the same stand and chooses **Join**. Only one invitation waits at a stand. Nobody gets pulled into a performance.
* Click the numbered keys or press 1 through 5. The upper line is the call, the lower the reply. Follow the highlighted column. A wrong note lets you try that beat again. After the duet begins there is no timer. Stay close to the stand with your book. Either player can end an unfinished duet.
* Both performers learn the tune in their own books when the last reply sounds. Return with that book any time. **Print music box** spends one canvas from your off hand or pack. Leave a free slot. A print needs no partner or vision.
* Use a music box to start or stop. A rising redstone signal plays once when idle. Switch off and back on after it finishes for another pass. The figure moves with the two parts. Anyone nearby can hear a placed box. Only the participating players hear a lesson.

## Implementation and checks

The server validates reach, permission, effect and supplies. Only the operator gets a short scene cue. The client waits briefly for the matching block update. Chimes use scheduled contact checks. Lanterns and instruments have no standing ticker. A weave packs nine dye numbers and one fold bit into a component. The placed block saves it, includes it in loot and provides a render snapshot for chunk tinting. There is no separate texture allocation per design.

The theatre stores 27 bits, tides seven and songs six in separate optional folio fields, leaving older marks untouched. The server pairs players at a loaded stand, checks each note against the outstanding score and closes unfinished performances if access ends. A music box stores beat and power in its block state. Only a playing box schedules work.

OpenAI Codex (GPT-6) drew original paper silhouettes, shore scenes, inlays, figures and scores with the project’s model and pixel tools. The owner catalog includes other paper lights and animal assets. These scenes need shared pivots, continuous borders and matching miniature prints. The sources live in `tools/reverie_workshop.py`, `reverie_theatre.py`, `reverie_tides.py`, `reverie_duets.py`, `reverie_choir.py` and `reverie_skies.py`. Regenerate through the normal material and texture generators.

Run ReverieGameTests, TwilightGameTests, DuetGameTests, ReverieReview and TwilightReview. Check all six folio pages, a completed duet, the near and far ends of a frieze and replay with reduced motion. Recheck woven walls with third-party chunk renderers and listen to the six scores with two players before release.

### Local paired review

Two independent clients connected to the same disposable dedicated world. One opened Painted Carousel with Dream Sight and the other joined with a plain folio. They alternated all twelve keys and printed separately. Both server inventories contained the learned Carousel bit, one box and one remaining canvas out of two. This verifies the visible exchange and inventory cost. The private clients used silent audio. A listening pass is still useful. The paired review harness stays with the local screenshots. The checked-in server tests also exercise stale actions and interrupted sessions.
