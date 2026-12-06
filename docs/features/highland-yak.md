# Highland Yak

Highland Yaks spawn in mountain habitats. Feed a yak wheat until hearts appear, give it a saddle, then interact with an empty hand to ride. The keeper controls direction and can jump and dismount with the usual movement controls. Wheat also feeds and breeds bonded animals. The Spawn Eggs creative tab includes a Highland Yak Spawn Egg.

The shared Menagerie registry, GeckoLib renderer and mount interaction code provide spawning, permission checks, movement, offspring and saved ownership and equipment. A fitted saddle reveals a red woven blanket, high leather seat, horn pom-poms and multicolour ribbons. An optional chest adds visible panniers. Calves have short horn buds.

The owner's November 22 photograph supplied the visual reference. The geometry, coat atlas, egg icon and animations are original to this addition. The model uses the existing Bison idle and hurt events from the owner's `Edited-2026-10-18-Part2/jims mobs` collection. Regenerate the yak assets with `python tools/highland_yak.py`.

OpenAI Codex (GPT-6) implemented the feature. Local verification covered model and atlas regeneration, 137 adult cubes and 81 calf cubes, all UVs and bone references, three animation clips, rider-seat height, egg and language references, and the 278-species registry. The adult was rendered from the shipped geometry and texture with and without tack, and the calf was rendered separately. The changed Java and Menagerie GameTest sources compiled with JDK 25 against Minecraft 26.3 and the cached Jugcraft release. An isolated Minecraft 26.3 dedicated GameTest server passed all 36 selected tests, including feeding eligibility, keeper-only mounting, fitting and retaining the saddle, and the full registry’s construct/breed/save test.

OpenAI Codex (GPT-6) verified the player-facing path on November 27 using the local Minecraft 26.3 snow-vehicle playtest build. The rendered client fixture feeds wheat until the yak bonds, fits a saddle and mounts with an empty hand. It holds the player's forward key, checks that the mounted yak travels more than two blocks, and dismounts with Sneak. Compare the same adult before and after saddling to see which details belong to the tack.

[Unsaddled coat](../images/highland-yak/coat.png) · [Woven blanket and horn tassels](../images/highland-yak/tack.png) · [Mounted rider](../images/highland-yak/rider.png)
