# Workshop and Reverie play review

OpenAI Codex (GPT-6). Local December build based on the production changes through `76c3237365`. The following test and documentation edits leave the game jar unchanged. No deployment or world conversion took place.

## Try it in play

1. Open the Field Guide with **B**. Pick a workshop project, select a step, then open the associated map, reading or live job. Try a locked magic entry on a fresh character. It should point back to introductory reading. [Guide notes](../features/field-journal.md)
2. In learned recipes, choose ten ladders. Use Parts and send the shortage to Factory order. Assign a log from storage once, then inspect Balance. Move it to another step and watch what changes. The worksheet never moves inventory. [Factory lines](../features/factory-lines.md)
3. Open **Build guides**, select Alerts and follow Auto refill. Start with an empty tank. At 12 the relay should rest, then restart when you draw down to 3. Follow the fluid route, close one valve and read the probe again. Try the same operation across a protected boundary. [Workshop instructions](../features/factory-utilities.md)
4. During Dream Sight, try the hare, walking house and key in the theatre. Print a lantern. Change one puppet and compare the two performances. Visit the basin at low water, collect the six tiles and arrange the procession. [All three studies](../features/reverie-workshop.md)
5. Bring two players with folios and two canvases each to the same Mirror Duet Stand. Have the lead invite the other player to Painted Carousel. Alternate the twelve keys. Print independently. Listen to the boxes at different distances and try reduced motion in the clockwork vision.

## Evidence from this build

- Java 25 Gradle jar, game test classes and metadata checks passed. The repository data and art audit passed for 17,415 material IDs and 41,889 models using the existing exceptions. Compared 198 changed production class files and 434 changed resources with the archive.
- The local jar SHA-256 was `faa4d5df199eb6068670f3d55e5e54c0096d9c27a27cca3b308665016a8f2646`. A dedicated test server with a 6 GiB maximum heap passed all 4,523 required tests across 564 registered suites in 6.509 minutes. This repeat loaded the packaged Cobalt library with the separate development copy removed.
- The private 1920×1080 client passed ProjectReview, ItemWalkReview, TwilightReview, UtilityReview, RelayReview, AdapterReview, SocketReview, BuildListClientTests, MineralSandProcessingClientGameTests and PharmacologyStrainClientGameTests together. It produced 88 captures. RelayReview, AdapterReview and ProjectReview also passed together at 960×720 with 20 captures. These are selected suites. The initial wide run exposed a test label mismatch and the drive review needed to pass through the new Alerts page. Updated test classes were compiled against the same jar.
- Two separate private clients completed the duet against the packaged build. Both learned the tune and ended with one box and one canvas. The clients used silent audio. The browser samples reconstruct the notes at normal tick speed.
- Seven offline [price review](alchemy-craft-review.md) tests passed. The ten acquisition tests passed with the optional tablet export. An initial isolated attempt omitted four JSON fixtures. Restoring the resources left the resulting report unchanged.
- Earlier development sweeps also exposed intermittent timing or isolation failures involving the haunting, hunter, observatory, crow and aircraft checks. The observatory now reads fresh cover. Hunter and crow checks received isolation fixes. The passing repeat does not establish a long-term failure rate.

## Still open

Listen in a normal game, check visuals with the player's preferred renderer and try the new controls in a populated workshop. The [nine isolated measurements](factory-measurements.md) exclude client rendering and real network traffic. Hosted CI and owner acceptance remain open. A future release needs matched clients and server.
