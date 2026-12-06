# Six lessons at Frostward

Local implementation by OpenAI Codex (GPT-6), 3 December 2026. This is a playable portion of the [college personnel plan](../plans/winterhold-grand-academy-2026-10-20/04_TEACHERS_NPCS.md).

Talk to Arctus or examine a teaching model to add the College to your Concordance Journal. Look there for each instructor, room and question. Show the instructor the answer in either hand. Sneak while speaking for the exact item name. Nobody takes your sample. A completed lesson replaces the question with the instructor's field note. Completing all six reveals the story of the winter globe. This is optional lore, with no payment, research grant or prerequisite for existing magic.

| Person | Room | Craftable teaching model |
|---|---|---|
| Jori Fen | Apprentice common room | Miniature of the bridge, court and towers |
| Sister Valenne Moss | Faculty common room | Enlarged teaching blossom |
| Quartermaster Heda | Bakehouse downstairs | Illustrated kitchen book |
| Keeper Meren Quill | Arcanaeum | Colour-tabbed index |
| Tutor Orren Thale | Upper gallery of the Grand Reading Hall | Brass table orrery |
| Magister Elowen Vey | Arch-Mage study | Winter memory globe |

Each teaching model offers its clue wherever you build. The instructor belongs to a particular campus. Only the matching model at its authored position permits the Memory Ward to introduce that instructor. Both areas must be loaded. There are no chunk tickets. Existing campuses retain their original population unless their desks are fitted. Avoid replacing player builds.

## Implementation and limits

- Stable role IDs, evidence items, lesson bits and four local stops are in `academy/AcademyFaculty.java`. Each NPC uses the existing town rig. The new robes and individual back emblems are drawn in `tools/academy_skins.py` using the original Jugcraft town UV helper. Desk geometry and printed pages are original work in `tools/home_faculty.py`.
- Staff move within their own room through morning, work, evening and night. Night is a quiet station. They do not claim student beds, cross the campus for meals or run shops. Movement uses ordinary navigation near players. Occupied stops can delay a change. A conversation interrupts travel.
- Each instance has deterministic staff IDs and saves successful introductions on the ward. A blocked home can retry. Unloading or killing an introduced instructor does not cause the ward to duplicate them. An operator must handle intentional removals. Routes are transformed at placement and saved with each person. Arctus retains the original orientation behavior.
- Answers are checked on the server, limited by interaction distance and rate, recorded per player and copied on death. Item checks do not consume or modify stacks. The journal reads the same progress bits.
- Rebuild with the normal material generator, `python tools/academy_skins.py` and `python tools/winterhold_academy.py`. Run AcademyGameTests and AcademyClientGameTests. The camera poses the six staff for portraits only after the normal walkthrough. Check the ordinary multiplayer experience separately.
