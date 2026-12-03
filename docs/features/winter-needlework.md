# Winter Needlework and the Ribbon Stall

Edda sells winter clothes at Winter Needlework in the western district. A red runner leads between ten racks of wool swatches to the cutting counter, two looms and a copper-framed fitting mirror. Thea's striped Ribbon Stall faces the central square from the north-east, beside the main street. Both merchants take Jugs at the usual daytime shop hours.

| Clothing | Stock | Price per item |
| --- | --- | --- |
| Sweaters | Snowstar, Fir Bough, Cable Knit, Argyle, Candy Stripe, Snowflake, Hearth Plaid, Holly, Herringbone, Nordic Wave | 18 Jugs |
| Hats | Black Wool Watch Cap, Brown Cable-Knit Wool Cap, Cranberry Wool Pom Hat, Cream Wool and Fur Cap | 12 Jugs |
| Coats | Black Wool Peacoat, Brown Wool Duffle Coat, Spruce Travel Coat, Fur-Lined Parka | 32 Jugs |
| Snow boots | Black or brown | 14 Jugs |
| Snow pants | Black or white | 16 Jugs |
| Scarf | Candy-Cane Scarf | 12 Jugs |
| Full outfits | Nutcracker Costume, Snowman Costume, Santa's Outfit | 38 Jugs |

The tailor carries everything in the table except Santa's Outfit. The square stall carries the scarf and all three full outfits. The regular garments use the corresponding vanilla equipment slots. The scarf occupies the head slot so a player can wear it over a sweater or coat. The head-slot costumes use the existing bat and werewolf costume renderer and work with the Costume Trunk. They are cosmetic and stay available throughout the year.

## Existing towns

The western public works install includes the salon furniture and Edda's district post. Its 225 changes have exact previous and replacement states in the waterfront installation journal. The frontages and apartment lobby overlays occupy different cells.

The original town blueprint is now revision 5. Towns built from this revision include the Ribbon Stall. Existing towns obtain it through the town upgrade command. The stall adds 61 cells in previously empty market space and appends Thea after the existing roster. Her counter is at town-relative (106, 1, 92). The previous blueprint remains packaged under revisions/4.json.gz. A mismatched, claimed or protected cell is preserved when upgrading.

## Art and validation

OpenAI Codex (GPT-6) drew the stitch charts, garment icons and role costumes in the editable winter wardrobe generators. The fur edging samples the owner's original bison fur tile under art/owner-library/originals/Edited-2026-10-18-Part2/jims mobs/textures/block/bison_fur.png. The regular worn textures use vanilla equipment UVs. The costumes use the same piece geometry, face packing and animated body attachments as the existing costume collection.

All nine local town GameTests passed. The winter shop test spoke to both merchants, bought the last offer in each menu, purchased all 29 offers across the two catalogs and equipped all 26 distinct garments using the player's normal item-use action. The asset and town tests compare the packed art and catalogs with the generators, validate the costume body parts and tags, reconstruct revision 5 from revision 4, and check that western furniture and public works cells do not overlap.

The Minecraft 26.3 graphical client captured the black winter set, a patterned sweater with scarf, Nutcracker, Snowman and Santa together on armor stands.
