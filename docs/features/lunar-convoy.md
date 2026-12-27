# The Ship That Came Home Twice

Marn made it back to Bellmarket with a damaged dairy shuttle and two passengers missing. Across the pier, a second shuttle has the same call sign. Look through the blue glass. Marn is in there too.

## Reach the pier

At a new teal Bellmarket court on the Moon, go **32 blocks east and 16 south** from the centre. Use the ground star between the ivory beacons to board [Seven Sails](pleiadians.md). On deck, empty both hands, **crouch and use the star**. You can leave Eira's jobs for later. Keep your suit on and leave a slot free for a souvenir.

Use `/flightguide convoy` for directions. The pier star takes you back to Seven Sails. Stand up and use the deck star to descend to the Moon.

## Find Kit and Roan

Talk to Marn on the west side and compare the two breakfast tables. To learn where the passengers went, read the invoice under the canopy just north of the star, talk to the Grey on the east side or inspect the table in the blue shuttle. Any one lead is enough. Each visitor needs their own lead.

Take the south pier to the amber ramp. Choose one way past the Draco Jailer.

| Route | What to do |
| --- | --- |
| Exchange | Use **4 Moon Curds** on the ramp. Two harvests of a [mature curd cap](spaceflight.md#start-a-lunar-dairy) supply enough. This works on Peaceful. |
| Fight | In Survival, crouch and use the ramp empty-handed. Up to four volunteers can join. Enter the ring within ten seconds. Step clear of the sparks, then attack when the bar turns green. Stay inside until the jailer falls to earn clearance. Leaving the ring ends your attempt. You can try again at the ramp. |

**Use the orange release panel** between the cells at the far south end. Even after a group victory, each player needs to do this. Look for Kit and Roan at the west breakfast table. Friends who are still searching see the two prisoners in their cells.

## Who keeps the recording?

Speak normally to hear each offer. Crouch and use an empty hand with **Marn** to send the recording to the families, with **the Grey** to donate it to the archive, or at **the invoice** to keep it private. A full pack leaves the decision open. Each player can choose once at each berth.

All three choices give you a **Breakfast Projection**. Place it and use it with an empty hand to advance through three scenes. Crouch and use it to rewind. Try going back one scene from the whole wheel.

After you decide, bring Marn two more Moon Curds for a Sunward Gold Wedge. You can repeat the trade. The tablet accepts samples of Draco Scale Tiles, Amber Deck Grating, Rift Basalt, Memory Glass and Signal Opal.

## New terrain and checks

The pier shares the Moon district setting `relief` with Seven Sails. Generation skips an obstructed section within its own chunk. Existing chunks keep their terrain. If the berth is missing, try a new Bellmarket. Leave both landing stars clear.

`ConvoyPlanGameTests` checks the route and generation. `ConvoyGameTests` covers travel, the exchange, personal choices and crew visibility. `DracoJailerGameTests` covers joining, dodging and group clearance. `ConvoyReview` stages a client visit.

OpenAI Codex (GPT-6) created the encounter, art and checks. See `tools/convoy.py` and `tools/convoy_crew.py` for the ship fittings and crew.
