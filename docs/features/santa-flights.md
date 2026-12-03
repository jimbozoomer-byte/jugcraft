# Santa over the rooftops

Listen for bells outside at night. Five reindeer bring Santa down across the skyline. He turns, waves and gives one “Ho ho ho!” as he passes, then climbs away. The whole flight takes 18 seconds at normal tick speed. Nearby players see the same team.

![The sleigh team](../images/santa_team.png)
![Looking up from a snowy street](../images/santa_street.png)
![Santa waving from his sleigh](../images/santa_driver.png)

## When he visits

- The server's December event runs December 1 through January 6 by default. The season date preview works here too. Set `december.santa_flights=off` in `config/jugcraft.properties` to disable just the flights. Agriculture must be enabled.
- Spend 30 seconds in the world, then be awake and outside in the Overworld between ticks 13000 and 23000. Each eligible player gets a 2% chance each second. Santa tries a few bearings in front of the player and waits for another opportunity if the roofs or sightlines are unsuitable.
- Players within 64 blocks who have a clear line to the closest pass get credit. Spectators and sleeping players sit it out. The game checks visibility through the world, so turning the camera away can still count.
- Expect another chance two or three calendar days later. Christmas Day gives everyone another chance even after a Christmas Eve visit. The persistent `santa_seen` player record survives death and is separate from Halloween.
- Captions identify the bells and greeting. Both sounds use the Ambient volume slider.

## How it works

`SantaSightings` uses the Horseman eligibility and spacing rules with the December calendar. A single unsaved `SantaFlight` marker stays near the viewers. No more flights start within 128 blocks while it is active. Only loaded terrain is sampled. The visual path is scenery, so a newly built roof or distant terrain outside the survey can still intersect it. Santa takes no loot, drops nothing and changes no blocks.

The client computes the same arc as the server from the start tick and bearing. The team bounds in staggered pairs, the red-nosed leader pulls ahead, the runners bank and a trail of small stars fades behind them. No extra animals, chunk tickets or persistent particles are needed.

## Art and checks

OpenAI Codex (GPT-6) built the driver, sleigh, tack, gifts and effects for this visit. The deer reuse the [Jugcraft reindeer](winter-building-kits.md#reindeer) and their owner-derived coats. The owner's inventory pets sleigh clip is stereo. The new positional bells and three-part greeting are original mono synthesis. No speech recording was used.

- Run `python tools/santa_flight.py` for the mesh and painted atlas. The material generator reads its subtitle and sound definitions.
- Run `python tools/santa_sounds.py` with NumPy, SciPy and soundfile to rebuild the three Vorbis files.
- `SantaFlightGameTests` checks the cooldown, Christmas bonus, path, duration, shared street, obstructed witness, distant player and removal. `SantaFlightClientGameTests` photographs a solo flight in Minecraft, including both sides and the departure. It pauses the simulation for pictures and listens to sound events when the audio engine is available.
- The local Minecraft 26.3 runs used the development jar with updated classes and assets. The client reported moving bells, lower departure volume and one greeting with OpenAL's null output. A listening check on real speakers is still worthwhile.
