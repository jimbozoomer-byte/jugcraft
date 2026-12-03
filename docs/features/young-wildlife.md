# Young wildlife

Local work by OpenAI Codex (GPT-6), 3 December 2026.

The October Beasts and Caves exports share many adult meshes with their young. Their render methods also change individual parts and the distance from the floor. Those adjustments were missing when only the geometry and movement tracks were imported.

`YoungWildlife.java` covers 56 bound meshes. Examples include the short trunk and raised head on an elephant calf, little gazelle horns, shorter maned wolf legs, longer moose calf legs, a hornless Candicorn foal and the very small crocodile hatchling. The shared renderer applies these changes after movement so attached parts move with the parent. Models with dedicated baby meshes retain their existing sizing. Collision, breeding, growth time and save data stay as before.

The measurements come from the juvenile branches of the original model render methods in `art/owner-library/originals/Creature-beasts-2026-10-19.zip` and `Creature-caves-2026-10-19.zip`, inspected statically. The switch keys match the model filenames in `assets/jugcraft/recovered_creatures`. Minecraft applies parent scaling to descendants. This is a visual adaptation where the original used independent child scaling. The renderer also caches whether a model supplies its own head tracking, avoiding repeated expression serialization.

Run YoungWildlifeClientTests with the other client fixtures. It alternates adult, juvenile, juvenile and adult on shared meshes, checks finite transforms, checks specific juvenile parts and captures twelve live pairs. Review ear tips, floor contact and the adult next to each young animal. Equipment layers, additional movement helpers and encounter parity remain separate tasks.
