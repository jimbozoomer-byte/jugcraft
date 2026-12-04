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

## More discoveries

* S03. The kitchen pantry hides a sewing nook. Between 16000 and 22000 on the Overworld clock the Draught Candle sends small flames sideways. Use it at any hour for a written hint. Walk through the two Star Curtain panels and read the stitched diary for a craft pattern. The journal remembers the pattern. The two panels can be crafted independently.
* S04. Sneak while consulting Valenne or Meren to hear about the missing glassworker. Orren gives a lead. Examine the desk on the Countenance faculty landing at (105,34,98) after speaking to him. The eastern laboratory has Sella's notes under a band of colored glass. Finding them early is fine. Ask Orren again to hear the ending.
* S08. The Echo Cylinder at (65,18,68) plays a five-note phrase. Use it for the full written sequence. Sneak and use an individual chime to hear and identify it freely. Play Snow, Pine, Tide, Ember, Pine. A row of Tide, Pine, Ember and Snow, or its mirror, works anywhere. Single chimes can be played as instruments. The cylinder advances on five scheduled ticks and rests between plays.
* These paths add 18 craftable pieces in `tools/home_echo.py` and room dressing in `tools/academy_echo.py`. The Hand also gains a separate stone knuckle. The journal discoveries are per player. Lights, sounds and the open doorway are shared.

## Sky and wind

These four discoveries add 30 craftable pieces to the previous 112. Coordinates below are local to the template. New placements include the rooms. Existing builds stay intact. The instruments work in player homes too. Read with an empty hand unless holding notes. The journal remembers discoveries per player, while other people can see the positions of the dials and the light of the stones.

### A walk without answers

1. From the south, stop at the three snowy carvings on the west rail. Read each one. Look for a copper swallow inside the Hall of Elements.
2. Upstairs, find the Nightbell Planters and the sight in the Archmage's garden. Look under its feet. Visit after dark to see the flowers and glass change. There is no clock requirement to solve the puzzles.
3. Follow the star mosaics to the flat files. Read the blue almanac and compare the instruments to the windows. Turning a dial names its sign in chat. Sneak and use to check your work.
4. Take Research Notes down to the round chamber by the Echo Vault. Read the font twice, once while sneaking. Speak to Elowen while sneaking afterwards.

### Builder and test notes

* S05. The Garden Sight at (74,51,36) takes its answer from the mosaic immediately below it. The College uses Crown. A home build can use any of the four mosaics. The planters and opaque inset constellation windows sample the Overworld clock every five seconds while ticking. They brighten from 13000 through 22999. The story is stored in the journal.
* S12. At (68,52,46) set three adjoining Turning Sky Plates facing the same direction. Sail, Hare, Fir or its reflection works. Check the middle plate. Only the reader receives the short particle display. Nothing changes the weather, time or research. Reduced particles can make the effect hard to see, so chat and the journal carry the story too.
* S11. Breath, Feather and Bell at x64, y25 and z152, 140 and 130 brighten briefly in open sky on random ticks. Using a stone triggers the gust directly, even indoors. The marks can be recorded in any order. Read the Wind Reader's Lecture at (61,26,31) and ask Jori for a follow-up.
* S10. Use the Listening Font at (68,18,62) with Research Notes in either hand. Activating it with the clue gives a short shared glow. The answer depends on whether the reader already has knowledge entries. Sneaking selects the shell story. The two hanging chimes play high and low notes. The font leaves the notes and research intact.
* Sources are `home_night.py`, `home_wind.py`, `academy_night.py` and `academy_wind.py` in tools, plus AcademyNight, AcademyWind and AcademySecrets. The layout test checks sight lines and the bridge lane. The server fixtures check a rotated replica, a mismatched plate, personal progress, unchanged notes and light expiry. The client walkthrough visits the actual stations.

December 3 implementation and original models by OpenAI Codex (GPT-6).

## Fire and the hidden passage

These two discoveries complete the twelve in the current fresh College template. Coordinates are local to the unrotated structure. Previously placed colleges keep their original rooms. The 37 new furnishings can also be crafted and placed elsewhere.

* S06. Read the formula book at (39,18,32). Face the hearth at (42,18,31) from the south. Put Leather Foot Bellows on your left and the Star Casting Mould on your right. All three pieces face the same way. Hold a glass bottle and a pinch of glowstone dust in opposite hands and use the hearth. Try prismarine crystals, amethyst or redstone for the other colours. Allow five seconds between casts. Each cast spends one of each ingredient. The four bottled lights also have ordinary recipes. Casting records a discovery and leaves research gates intact.
* S09. Read the survey at (56,18,31) and follow the brass arrows through the laboratory. Press the copper seam in the stonework at (86,17,38). Look for the bunks and guestbook. The other exit at (79,17,43) leads back to the stairs. Open doors stay open for everyone. Later visitors can sign the book for their own discovery. Both doors can be opened from inside.
* Edit the furnishings in tools/home_midden.py, placement in tools/academy_midden.py and interactions in AcademyMidden. The layout checks, server tests and client walkthrough exercise these rooms. Use a disposable fresh placement to review them.

December 3 models and implementation by OpenAI Codex (GPT-6).
