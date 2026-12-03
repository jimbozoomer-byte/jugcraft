# Frostward after hours

Local implementation by OpenAI Codex (GPT-6). These rooms arrive in newly placed College templates. An existing campus is never pasted over. Players can build the same puzzles with the craftable pieces at home. The journal entries are optional stories and grant no research, money or items.

## Playing without spoilers

Read the open, numbered books in the two small Arcanaeum wings and the Grand Reading Hall. Try their marginal symbols at the back of Special Collections. Sneak and use a seal to read its name without guessing. Every attempt reports progress in words. A mistake restarts the phrase, counting the first symbol immediately if it was the one just pressed. Allow less than 90 seconds between presses.

The hidden room preserves a second instruction for the Midden. Anyone can walk through an opened passage. To record the discovery in your own journal, play its sequence yourself. Friends cannot finish or interrupt each other's phrases.

## Builder key and local template coordinates

* S02. The Last Courier at (101,26,30), Vespers at Sea at (123,26,38) and The Locksmith's Debt at (153,26,27) give Wing, Bell, Key. Place Bell, Key and Wing in a straight horizontal line at one height. Put two Sliding Bookcases one above the other immediately below Key. Face everything the same way. Either mirror works. The example is centered at (112,27,45).
* The shelves slide aside permanently. Use either closed shelf from the back to leave even if the other blocks are gone. Replacing a shelf closes that piece. The doorway is a discovery, never a security lock. The landing turns east to seven steps. Five Fingers of Winter lies between two crescent lamps at (112,19,35).
* S07. Center the Relic Hand at (43,19,39). Line up Seed, Wave, Sun, Leaf and Moon or their mirror. The carved fingers are optional trim. Press Seed, Wave, Leaf, Sun, Moon. All five glow together for 30 seconds. This ward illuminates the stone and records the gardeners' story. It grants no combat effect.
* The array check only reads nearby loaded blocks. Attempts are temporary and specific to a player, dimension, center and puzzle. Story bits persist across saves and death. A repeated solution during an active light interval does not extend that interval.

## Maintenance

The pieces use the normal Home recipe, loot, item and block model generator. See `tools/home_secrets.py`, `tools/academy_secrets.py` and `academy/AcademySecrets.java`. Regenerate material data, academy translations and the Winterhold template together. Run the Winterhold layout tests, AcademyGameTests and AcademyClientGameTests. The server fixture exercises two readers, save data, a reflected layout, incomplete doors and light expiry. The client walkthrough uses the actual switches.
