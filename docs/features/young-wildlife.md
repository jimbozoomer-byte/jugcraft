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

## Rest, treats and shell reactions

OpenAI Codex (GPT-6), December 3 local build. The importer now connects 45 more model and animation pairs to the archived curves. Some share a motion name across different adult and young rigs.

* Watch settled bears, big cats, capybaras, rats, snakes and adult hippos at night. Individuals settle at different times. Movement, riding or daylight brings them out of the pose. This is visual. A sleeping animal can still notice you and act.
* Crouch and use sweet berries or a honey bottle on a calm adult brown or black bear. It takes one taste, returns the bottle in Survival and will finish before accepting another. The pose lasts four seconds. Treats confer no taming, breeding or healing. Existing ownership and land checks apply.
* A startled hedgehog or giant isopod rolls up. Snails and tortoises tuck in, crabs peek, and clams close and reopen. These short reactions confer no invulnerability. The clam mesh now fits its half-block footprint.
* Look for deer grazing, sniffing bears, tongue flicks and other quiet gestures. Rattlesnakes use the wide eye strip. Shared meshes reset between animals so a closed shell, sticky paw or sleepy face stays with its owner.

Rest and startle are local visual transitions. Two observers arriving at different times can see different phases. The server times treats with the existing action channel. There are no new animal save fields. Other specialized behaviors and equipment remain separate work.

Regenerate the links with `python tools/wildlife_gestures.py` after a source recovery. Run `scripts/tests/test_recovered_wildlife.py`, WildlifeGestureGameTests and WildlifeGestureClientTests. Inspect both animals in each comparison, particularly the rolled isopod and the clam's size.


## Habitat poses

OpenAI Codex (GPT-6), December 4 local work. Eleven more archived clips are connected on nine adult animals. To see the quiet poses, give the animal room to stop moving and watch for about fifteen seconds. Nearby animals can be at different points in the cycle.

| Animal | What to look for |
| --- | --- |
| Mole | On dirt, grass, podzol or mycelium it ducks into a little mound and pops up again. The mound belongs to the model and leaves the surface intact. |
| Ostrich | Pauses with its head in sand, then lifts it. Spreads its wings in the air. |
| Tortoise | Scrapes at sand while resting. |
| Komodo dragon | Basks outdoors in bright daylight. Shade, rain or night ends the pose. |
| Duck | Beats its wings while airborne. |
| Ray | Occasionally moves its fins while floating or cruising slowly. |
| Anglerfish and great white shark | Blend into a faster stroke as they pick up speed in the water. |
| Jellyfish | Has a separate pose when stranded on land. |

The client reads nearby footing and motion. Digging makes no holes or drops, and the wing animations add no flight ability. The server sends no new pose packets. Keep the actual animal and a control in view when checking shared models. Run `HabitatMotionClientTests` on the private test desktop and check the mole and ostrich return views as well as the active poses.
