# December gun additions

[Jugcraft TODO](../../TODO.md) · December 8, 2026 · Implemented December 11

## Review the existing collection before modeling

- [x] Reviewed the complete registered collection in Minecraft. Seven inventory sheets cover all 111 items in registry order. The owner-library parts, paint maps and clips resolve for all 111. The new set calls for seven silhouettes and ten appearances. See the [comparison and in-game finishes](catalog-review.md).

## Requested looks

The numbers follow the owner's upload order. Keep every pictured option in scope. The catalog links each appearance to its in-game name and recipe.

- [x] 01 · Burgundy and gold (local file `references/01.png`) — Paint rich red-brown texture, deep charcoal, small gold flourishes and a bright emblem.
- [x] 02 · Satin silver and honey wood (local file `references/02.png`) — Keep the pale silver softly shaded, with fine ornamental accents and warm grain.
- [x] 03 · Graphite and silver (local file `references/03.png`) — Keep the long, clean two-tone silhouette and the hanging brown leather detail.
- [x] 04 · Four finishes (local file `references/04.png`) — Preserve the full lineup from left to right. Include matte black, silver with smoky gray grain, dark metal with warm striped wood, and silver with charcoal.
- [x] 05 · Sand and midnight blue (local file `references/05.png`) — Keep the broad tan shapes, dark inset color and restrained blue highlights.
- [x] 06 · Both silver designs (local file `references/06.png`) — Track the left and right separately. One pairs polished silver with black. The other pairs softer silver with warm figured wood.

## What each addition needs

- [x] **Source and art.** Check the owner library and record source paths, changes and credits. Follow the [furniture art standard](../../ART_DIRECTION.md#standard-for-every-new-model-and-building). Model the silhouette, gaps and depth. Paint grain, fine ornament, edge light and shadows at consistent pixel scale on every visible face. Give the finishes distinct material textures.
- [x] **Generated assets.** Follow `write_files` for geometry, animation sidecars and texture atlases. Follow `write_all` for item definitions, display transforms, localized names, tooltips and game recipes. Preserve editable sources so regeneration keeps the artwork. Check inventory readability at actual size using the [icon guidelines](../../ITEM_ICONS.md).
- [x] **Game integration.** Review [registration](../../../src/main/java/io/github/jimbozoomer/jugcraft/guns/JugcraftGuns.java), creative inventory placement, acquisition, balance and sound events. Check [client rendering and animation](../../../src/client/java/io/github/jimbozoomer/jugcraft/client/guns/) against the shared [ArmsMotion](../../../src/client/java/io/github/jimbozoomer/jugcraft/client/arms/ArmsMotion.java) poses. Keep one animation owner per action.
- [x] **Verification.** Run the [data checker](../../../tools/check_mod_data.py) and relevant server and client tests. Use the [isolated test launcher](../../TESTING.md) for inventory, dropped, first-person and third-person views. Compare each finish with its photo in ordinary Minecraft lighting. Check that animations return to idle without switching items.

The six original images were supplied by the owner as visual references. Keep them outside the game package. Planning notes by OpenAI Codex (GPT-6).
