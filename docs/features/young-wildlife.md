# Young wildlife

Local work by OpenAI Codex (GPT-6), 3 December 2026.

The October Beasts and Caves exports share many adult meshes with their young. Their render methods also change individual parts and the distance from the floor. Those adjustments were missing when only the geometry and movement tracks were imported.

`YoungWildlife.java` covers 56 bound meshes. Examples include the short trunk and raised head on an elephant calf, little gazelle horns, shorter maned wolf legs, longer moose calf legs, a hornless Candicorn foal and the very small crocodile hatchling. The shared renderer applies these changes after movement so attached parts move with the parent. Models with dedicated baby meshes retain their existing sizing. Collision, breeding, growth time and save data stay as before.

The measurements come from the juvenile branches of the original model render methods in `art/owner-library/originals/Creature-beasts-2026-10-19.zip` and `Creature-caves-2026-10-19.zip`, inspected statically. The switch keys match the model filenames in `assets/jugcraft/recovered_creatures`. Minecraft applies parent scaling to descendants. This is a visual adaptation where the original used independent child scaling. The renderer also caches whether a model supplies its own head tracking, avoiding repeated expression serialization.

Run YoungWildlifeClientTests with the other client fixtures. It alternates adult, juvenile, juvenile and adult on shared meshes, checks finite transforms, checks specific juvenile parts and captures twelve live pairs. Review ear tips, floor contact and the adult next to each young animal. Equipment layers, additional movement helpers and encounter parity remain separate tasks.

## Music at the jukebox

Play a record beside a stationary cockroach, maned wolf, rain frog, gingerbread man, gummy bear, Grottoceratops, Relicheirus, Subterranodon, Tremorsaurus or Vallumraptor. Each has its own movement adapted from the supplied dance channels. Try the maned wolf's head and tail swing next to the frog's bounce. Movement fades in and out. Normal actions take priority.

The client listens to the vanilla start and stop events. An animal arriving late or moving back into range can miss the start until the next record. No permanent state, AI goal or server area search is involved. WildlifeMusicTests alternates pose weights on every rig and plays and removes a real disc beside every species. Capture the ten stills for silhouette checks. Review the timing in motion during owner play.

Music adaptation by OpenAI Codex (GPT-6).

## Little birds and coloured coats

The young bird now uses the supplied infant shape with eight newly painted species skins. Sixteen wing bands, sixteen cub collars and six missing capybara colours fill the other openings. The game can show all 46 combinations on the appropriate young shapes. The originals of those paintings are still missing. These are local interpretations, kept separate in textures/entity/nursery.

Use tools/wildlife_nursery.py through the normal recovery generator. It adds the runtime choices after recording what was actually recovered. NurseryClientTests shows all the choices in small groups. Check eyes from the front, wing bands and collars from the side, then age the animal and compare its adult colours.

December 3 UV artwork and integration by OpenAI Codex (GPT-6).
