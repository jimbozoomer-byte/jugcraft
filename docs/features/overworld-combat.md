# Overworld combat checks

Updated December 25, 2026 · Local development · OpenAI Codex (GPT-6)

## Latest result

The December 25 follow-up covered [moving ships and cannonballs in flight](#moving-ships-and-cannonballs-in-flight) and [seven encounters with reinforcements](#two-players-and-the-first-wave). All 253 required checks passed in `mobStepN` and all 12 passed in `mobStepQ`. The group encounters have their own measurements below.

### Solo encounters

The December 25 run (`mobStepM`) passed 231 required checks. A second run (`orbitVentA`) repeated all 331 timed Jugcraft trials alongside station and flight checks and passed all 247 required checks. The solo trials covered **all 284 non-boss Jugcraft mob IDs in the Overworld spawn survey**, including all 46 hostile contacts. The survey found one boss, the Hullbreaker, which stayed out of these tests.

| Timed checks on Hard | IDs in the survey | Additional IDs | Trials |
| --- | ---: | ---: | ---: |
| Attacks, retaliation and contact damage | 156 | 22 | 203 |
| Peaceful or fleeing behavior | 128 | 0 | 128 |
| Total | 284 | 22 | 331 |

A player in full unenchanted diamond started at 20 HP. Every solo defeat took at least four separate health losses. Both Bluff encounters took five. The earliest defeat came at tick 80 against a Blazing Weald Walker. Each of the four approaching Weald Walkers reached the largest loss in a rolling second, 9 HP. These figures count the Jugcraft encounters only. The same mob may have multiple trials, and a single test can run several trials in sequence.

### Animal encounters and ship gunners

- The player provoked each of the 44 ordinary neutral animals with one weak hit. Thirty approached on land. Five swimmers and nine flyers stayed within reach. All 44 used their own retaliation AI for 220 ticks. The player survived all 44 trials, taking six to ten hits of 1.10 HP each with no additional effects.
- The peaceful controls include 90 ordinary passive animals, the camel and whale, 35 creatures without an attack attribute and the fleeing Grottol. The free Starbuncle rejected the initial hit. The Grottol burrowed away.
- The aquatic Jellyfish can sting a swimmer without an attack attribute. Continuous contact over 220 ticks cost 3.42 HP in 22 small stings. The separate Wildlife Jellyfish can poison a player who provokes it. A Sea Bear summoned with fish oil took six hits to defeat the player.
- A lone Plunderer used the port aft gun of a stationary test ship and a loaded, unowned cannon boat in separate trials at seven blocks. Each landed four shots at least 80 ticks apart, with a peak of 6.02 HP. The cannon boat now identifies its NPC gunner by the occupant of its single seat. The previous steering check excluded the mounted pirate. A pirate forcibly seated in a player-owned boat spent none of its ammunition and caused no damage in 120 ticks.

### Earlier December 25 follow-up

The December 25 follow-up (`mobStepF`) passed 185 checks across combat, building and recipe discovery. It includes 155 timed Jugcraft encounters on Hard, covering 132 distinct Jugcraft mob IDs. All 46 hostile contacts in the expanded spawn survey have timed encounters. Every solo defeat in those Jugcraft trials took at least four health losses. Both Bluff trials took five. The largest loss within a rolling second was 9 HP. The player started with 20 HP and unenchanted diamond armor.

| Encounter | Before | After | Control |
| --- | --- | --- | --- |
| Evoker Fort Magehunter with Sharpness V | 8.61 HP per hit, defeated in 3 hits over 44 ticks | Up to 4.52 HP, 5 hits over 85 ticks | Same sword still deals 14 HP to an iron golem |
| Fully merged wild Ferrouslime | 5.25 HP per hit, defeated in 4 hits over 60 ticks | Up to 4.52 HP, 5 hits over 100 ticks | Still deals 10 HP to an iron golem |

These times run from first contact to last. A normal swing and a charged strike from a fully merged wild slime now share a 20-tick recovery against a player. The Magehunter adjustment applies to sword attacks against players. Neither adjustment changes equipment drops, bosses or vanilla combat.

The expanded set includes all four provoked Weald Walkers, swimming predators, underground enemies, the Strength-boosted Catacombs Zombie, a Burned with and without room to escape lava, both armed Dead Beard lackeys and a lone scarab. The camel and whale remained peaceful despite their high attack attributes.

### Earlier full-suite baseline

The final December 25 run (`rosterFinal`) passed 1,462 required checks. The 75 timed Jugcraft encounters on Hard include every one of the 34 types classified as hostile by the natural spawn contact survey. The 178 forced contacts count separately because many of those creatures are peaceful. The tests kept vanilla encounters as comparisons and left bosses out of balance changes.

With a full 20 HP and unenchanted diamond armor, the earliest defeat came at tick 81 against a Shadow Werewolf. Every defeat took at least four separate health losses. The Dropbear and Tusklin each reached 7.68 HP in a rolling second. The Bluff took five hits at both distances, defeating the player at tick 343 from 0.8 blocks and tick 336 from 6 blocks. Attack timing varies between runs.

### Earlier December 25 comparison

The December 25 Hard run (`rosterDec25`) included 64 timed Jugcraft encounters against a 20 HP player in unenchanted full diamond. Each solo defeat involved at least four recorded health losses. The earliest was at tick 81 against a Shadow Werewolf (4.05 seconds at 20 ticks per second). The largest loss in a rolling second was 7.68 HP, from the Dropbear and Komodo Dragon in separate trials. Health losses include damage over time. These results describe the listed setups. Other difficulties, attack patterns and groups can behave differently.

The Bluff took five hits at both 0.8 and 6 blocks. The player fell at ticks 343 and 359 respectively. Only Jugcraft non-boss mobs are in scope for balance changes. Vanilla comparisons remain controls.

## Bluff

The distant stone spike used magic damage and passed through armor. At six blocks it took 18 health points from a 20-point player in full diamond armor on Normal. The landing at 0.7 blocks took 6.84 health points. The moving fissure caused no damage. The initial landing and its immediate spike did not stack in this test.

The Bluff now uses its attack attribute of 9 for both the landing and the stone projectile. Diamond armor absorbs part of both hits. The change keeps the existing warning, recovery, cooldown and other casters’ magic damage. Boss fights were left alone.

| Unenchanted full diamond | Landing at 0.7 blocks | Traveling fissure | Spike at 6 blocks |
| --- | ---: | ---: | ---: |
| Normal before | 6.84 | 0 | 18 |
| Normal after | 2.61 | 0 | 2.61 |
| Hard after | 4.52 | 0 | 4.52 |

Numbers are health points. One heart is two points. Run `BluffGameTests` on a private server to exercise both distances with a survival player and the actual ground attack. The fixture keeps the combatants in place so the player cannot dodge the hit. It verifies that a close spike adds no immediate damage after the landing.

## Wild Weald Walkers

All four wild variants dealt 10.5 health points with a single forced contact hit on Hard. This is spell damage, so diamond armor could not prevent a two-hit defeat. Wild Walkers now deal at most 3 base damage to players with contact or a targeted cast. The test measured 4.5 health points per contact on Hard for Blazing, Cascading, Flourishing and Vexing Walkers. They keep their original strength against hostile mobs. This change leaves player-owned guardians alone.

## Overworld roster

Run `OverworldMobAuditGameTests` on the full-feature server with `-Djugcraft.mobAudit=true` to write `overworld-mob-audit.csv` in the isolated test directory. It combines the generator’s possible biomes, biomes tagged as Overworld and Jugcraft’s own Overworld regions. The expanded survey found 335 types in 301 biomes. The 285 Jugcraft entries include 46 hostile contacts, 201 forced contacts, 36 creatures with no attack attribute, the fleeing Grottol and one excluded boss. Adding the regional list brought 36 cave species into the survey. The largest measured Jugcraft contact hits were 4.522 HP from the Bluff and Rotten Immortal. Some types have additional spawning conditions.

For mobs with an attack attribute, the test measures one direct call against a survival player in new, unenchanted diamond armor on Hard. It separates hostiles from other creatures. A forced contact hit does not mean the creature would choose to attack. The effects column records effects present immediately after contact. Entries without a measured hit need separate review.

The December 14 run measured 48 hostile and 192 forced contact attacks. Another 54 creatures lacked a contact attribute. The Grottol, sulfur cube and zombie horse were flagged for separate checks. The highest direct hits after tuning were 5.25 health points for the Rotten Immortal and a forced attack by a passive frog. The timed checks below follow up on the Immortal.

The earlier December 25 repeat before adding regional biomes found 249 Jugcraft entries among those 297 natural types. The direct-hit test measured 34 hostile and 178 forced contact hits. Another 36 Jugcraft mobs had no attack attribute. That run left Grottol behavior unclassified. Bluff and Rotten Immortal tied for the largest measured Jugcraft contact hit at 4.522 HP in the CSV. This survey excludes mobs added only by structures, special events or commands.

## Timed encounters on Hard

Run `OverworldBurstGameTests` on a private, full-feature game test server. Filter the cases with `jugcraft-test:overworld_burst_game_tests_*`. Each line starting with `Overworld Hard diamond` records the starting range, health left, observed effects and a timeline of health lost. Twenty ticks equal one second at normal server speed. The peak is the greatest HP lost in any rolling 20 ticks. It counts the remaining HP on the killing blow, so the log cannot measure overkill.

Each trial starts a fresh survival player at 20 HP with all four pieces of unenchanted diamond armor, no absorption and hunger below the regeneration threshold. Stone walls and a roof keep the arena out of surface protection. The observer holds the player in place without a shield, food or dodging. The Raptor counter trial simulates repeated frontal strikes. The Komodo and tower wizard trials start with one weak hit to provoke the defender. In the campsite test the player opens the Mimic. In a fixed-range trial, the attacker keeps its target and starting range except during leaps and ambushes. Approach trials let the attacker move normally. The server runs the attack AI, projectiles, armor wear and damage cooldowns. Mock players need one manual player tick per server tick to advance their effects.

The standard arena uses `jugcraft-test:diamond_hard`. Both diamond test environments disable ambient spawning to keep unrelated creatures out between trials. The roster still reads the biome spawn lists. For the batched animal trials, match the IDs in the `Overworld Hard diamond` and `Overworld passive control` lines against the CSV. Only count completed trials from a passing run. The night cases use `jugcraft-test:diamond_full_moon` with the Overworld clock set to 18000, the first night of the eight-day cycle. The tests check the game's own full-moon predicate and keep the werewolves outside one another's frenzy range.

### Measured encounters

The December 25 run (`outside4`, 31 required checks passed) included these 20 encounters. All ranges are horizontal distances in blocks. Ticks start when the encounter begins, including the warning and flight time. These are observations from that run. AI timing can vary.

| Opponent and setup | Range | First damage | Peak HP lost in 20 ticks | Defeat tick or outcome |
| --- | ---: | ---: | ---: | ---: |
| Rotten Immortal, full health under cover | 1.2 | 1 | 4.52 | 81 |
| Undead Miner, natural diamond pickaxe roll | 1.2 | 1 | 3.84 | 101 |
| Swampy, repeated hits and poison | 1.2 | 1 | 2.10 | 221 |
| Swampy removed after one hit | 1.2 | 1 | 2.10 | 13.90 HP left at 200 |
| Snow Werewolf, frostbite | 1.2 | 1 | 3.84 | 101 |
| Shadow Werewolf, original melee | 1.2 | 1 | 6.02 | 61 |
| Shadow Werewolf, original ambush | 7 | 204 | 12.045 | 262 |
| Elokosa Howler, alone at night | 2 | 131 | 7.56 | 264 |
| Bluff, landing and close spike | 0.8 | 53 | 4.52 | 320 |
| Bluff, distant spike | 6 | 69 | 4.52 | 336 |
| Wild Blazing Weald Walker, provoked at close range | 1.35 | 1 | 6.50 | 80 |
| Wild Blazing Weald Walker, provoked at range | 6 | 80 | 4.50 | 400 |
| Wilden Guardian, spines | 6 | 89 | 6.00 | 329 |
| Wilden Stalker, spine and physical leap | 4 | 86 | 6.00 | 326 |
| Wild Foliaath, repeated bites | 3.5 | 27 | 3.84 | 147 |
| Naga, acid and poison from 1.75 blocks above the player | 5 | 118 | 4.50 | 516 |
| Cave Centipede, repeated bites and poison | 1.2 | 1 | 2.10 | 373 |
| Desert Guster, ranged blasts | 6 | 100 | 2.06 | 1346 |
| Vanilla uncharged Creeper, lit fuse | 2 | 30 | 20.00 | 30 |
| Vanilla uncharged Creeper, lit fuse | 4 | 30 | 5.50 | 14.50 HP left at 30 |

### What the timing revealed

The Rotten Immortal originally took 5.25 HP every 20 ticks and defeated the player on the fourth hit at tick 61. Its player melee now uses 9 base damage. The same player setup survived until the fifth hit at tick 81 with the Channelled effect still present. The same attacker then dealt its original 10 HP to an unarmored iron golem. This test covers melee under cover. The outdoor trial below isolates the strike used at low health.

One Swampy hit cost about 1.10 HP on contact plus five later points of poison damage, ending at tick 116 even with the attacker gone. The Blazing Walker's cast landed 19 ticks after its fourth melee hit. The Stalker's leap made physical contact but did not stack a second damaging hit on the spine. The Howler's double claw and scythe sequence was tested without its summoned pack.

Vanilla Creepers are comparisons only. Both have the same lit fuse, including the one held outside normal ignition range. The two-block blast can still defeat a player in full diamond. Vanilla balance is unchanged.

### Shadow Werewolf retest

The full-moon ambush exposed a short gap between bites. After stepping behind the player, the Shadow landed hits at ticks 204 and 222 for 12.045 HP in one second. Starting the melee goal again could reset its attack timer. The Shadow now keeps its full attack interval between player bites during a chase. A bite uses 9 base damage against players and still deals 11 HP to an unarmored iron golem. The howl, Darkness and teleport are unchanged.

The next run (`outside5`, 33 required checks passed) included 24 encounter cases. The player survived the first four bites both up close and after the teleport. The ambush hit at ticks 204, 224, 244, 264 and 302. The same run checked the other two werewolf tiers and three effects that can make retreat difficult.

| Opponent and setup | Range | First damage | Peak HP lost in 20 ticks | Defeat tick |
| --- | ---: | ---: | ---: | ---: |
| Shadow Werewolf, revised melee | 1.2 | 1 | 4.52 | 81 |
| Shadow Werewolf, revised ambush | 7 | 204 | 4.52 | 302 |
| Brown Werewolf | 1.2 | 1 | 2.61 | 141 |
| Snow Werewolf, frostbite | 1.2 | 1 | 3.84 | 101 |
| Frostbitten, freeze | 1.2 | 16 | 1.10 | 376 |
| Fable Hound, root | 1.2 | 16 | 1.10 | 376 |
| Fable Scarecrow, stumble | 1.2 | 16 | 1.10 | 376 |

The last three cases check that the effect reaches the player. The fixed position means they cannot measure how far a player can retreat while affected.

### Closing distance and counterattacks

The next batch (`outside6`, 40 required checks passed) let four attackers chase the stationary player from eight blocks away. Each had to approach within four blocks. The Murmur and the provoked Jinx stayed at range. The savanna Raptor used its normal leader mask and weapon roll without spawning its pack.

| Opponent and setup | Starting range | First damage | Peak HP lost in 20 ticks | Defeat tick |
| --- | ---: | ---: | ---: | ---: |
| Rotten Immortal, approach | 8 | 61 | 4.52 | 141 |
| Wilden Guardian, original approach | 8 | 52 | 6.00 | 112 |
| Wilden Stalker, original approach | 8 | 53 | 6.00 | 113 |
| Umvuthana Raptor, blade approach | 8 | 54 | 2.61 | 413 |
| Provoked Jinx, poison darts | 4 | 63 | 1.69 | 543 |
| Murmur, ranged blasts | 6 | 100 | 2.06 | 1402 |

A Wilden projectile could hit once per 80 ticks, but a Guardian or Stalker that reached the player could deal the same 6 HP every 20 ticks. The follow-up run (`liftoffTrials`, 49 required checks passed) started a Guardian, a Stalker and a Hunter individually at 1.2 blocks. Each defeated the player on the fourth hit at tick 61. The solo Hunter test ends at tick 79, before it can call a wolf.

The Raptor had a separate problem. Its regular blade attack took 2.61 HP. Five blocked frontal attacks triggered a counter that took 12.69 HP at tick 32. A second counter at tick 74 finished the player. The test applies a weak frontal hit every six ticks while the Raptor can block. Its AI handles the block count, windup and strike. The blowgun test uses a different roll and holds the Raptor at two blocks because its arcing darts often sailed over the target at four.

### Wilden and Raptor retest

Ordinary wild Stalkers, Guardians and Hunters now deal up to 3 base damage on player contact, or 4.5 HP on Hard. Their spines retain the original 6 HP on Hard. The Raptor keeps the same five-block trigger and seven-tick counter windup. Its player counter now uses up to 9 base damage. Its ordinary blade attack is unchanged.

The December 25 retest (`outside7`) passed all 70 required checks in the combined run. The combat class contributed 35 player trials and two non-player controls. At point-blank range the Guardian and Stalker each dealt 4.5 HP at tick 77. Their spine then took an additional 1.5 HP at tick 82 during the player's damage cooldown. The heaviest rolling second cost 6 HP.

| Opponent and setup | Starting range | First damage | Peak HP lost in 20 ticks | Defeat tick or outcome |
| --- | ---: | ---: | ---: | ---: |
| Wilden Guardian, close | 1.2 | 17 | 6.00 | 97 |
| Wilden Stalker, close | 1.2 | 17 | 6.00 | 97 |
| Wilden Hunter, before wolf summon | 1.2 | 16 | 4.50 | 2.00 HP left at 79 |
| Wilden Guardian, approach | 8 | 52 | 6.00 | 132 |
| Wilden Stalker, approach | 8 | 53 | 6.00 | 133 |
| Raptor, repeated counters | 1.5 | 32 | 4.52 | 200 |
| Raptor, blade approach | 8 | 54 | 2.61 | 413 |
| Raptor, poison darts | 2 | 109 | 0.69 | 13.79 HP left at 870 |

The player survived four counters before the fifth at tick 200. Against an Elokosa Howler, the same five blocked attacks still triggered an 18 HP counter. Each of the three Wilden dealt the original 4 HP on contact against an unarmored iron golem. The tests leave the Wilden Chimera, player-owned guardians and vanilla combat alone.

### Flying attacks, encounters and pirate cannons

The December 25 run (`outside8`) added six encounters. The Black Knight and the Phantom Shadow each started eight blocks away. The Shadow also started 2.7 blocks above the floor. It circled first, then hit at intervals of at least 30 ticks. The Howler reached its leaping strike animation. Its heaviest second came later from a claw hit and scythe follow-up. The Mimic woke when the player interacted with it at 2.5 blocks.

| Opponent and setup | Starting range | First damage | Peak HP lost in 20 ticks | Defeat tick |
| --- | ---: | ---: | ---: | ---: |
| Elokosa Howler, night approach | 8 | 255 | 7.56 | 1285 |
| Phantom Shadow, dive | 8 | 77 | 2.06 | 377 |
| Black Knight, approach | 8 | 54 | 3.20 | 174 |
| Campsite Mimic, opened | 2.5 | 22 | 2.06 | 202 |
| Plunderer, golden sword | 8 | 28 | 4.52 | 115 |
| Plunderer, original cannon | 8 | 42 | 12.29 | 122 |

The original cannon was the only failure among 91 checks. Natural spawn equipment gave the Plunderer its golden sword, which took five hits to defeat the player. In a separate test, one Plunderer stood by an unowned cannon with six rounds. Its AI located the cannon, aimed and fired. The first hit cost 12.29 HP and the second finished the player 80 ticks later.

### Cannon retest and wildlife

The cannon now caps base damage at 11 when the gunner is a Plunderer and the victim is a player. Slow ricochets still use their lower speed-based value. The separate hit checks for ship hulls, other mobs and player-fired rounds are unchanged. In `outside9`, the Plunderer took four shots to defeat the same player. Three hits at ticks 42, 122 and 202 cost 6.02 HP each, leaving 1.93 HP for the last shot at tick 282.

The first wildlife tests in that run also cover a level-three Frogman. A natural spawn roll selects among three equally weighted forms. The highest level gave the player Poison II. Staying within reach cost 1.10 HP per hit and led to defeat at tick 361. With the attacker removed after one hit, the player lost another 2 HP each at ticks 31 and 56. The player had 14.90 HP remaining at tick 120. The Dropbear approached from eight blocks away, first hit at tick 43 and defeated the player at tick 163. Its heaviest second cost 3.84 HP.

The exact movement and timing can vary. In `outside9`, two Mimic hops put its attacks 19 ticks apart. That raised its measured peak to 4.13 HP in one second, with the same defeat tick as the previous run.

The next run (`outside10`) confirmed that a real Plunderer shot and a player shot each took 19.06 HP from an unarmored golem at the same initial speed. A player shot passed through a second survival player without taking any HP and struck the hostile Plunderer behind them. This follows `PlayerProjectileMixin`, which excludes other players from projectile collisions.

A weak hit provoked a Komodo into retaliating at tick 35. Poison was active. Its wound-up bite at tick 100 and next bite at tick 115 each cost 3.84 HP, for a peak of 7.68 HP and defeat at tick 135. The Dropbear reached the same peak with bites at ticks 100 and 118. Both took six hits. These encounters show why one direct hit and the heaviest second of a real fight can differ.

### Wilden attack timing

One Guardian approach failed in `outside10`. Its first two melee hits came at ticks 51 and 71. The spine hit at tick 81 and another melee hit followed at 91. Exactly ten ticks between hits allowed both the 6 HP spine and a 4.5 HP melee hit in the same second. The attack clocks were independent.

Wild Guardians and Stalkers now withhold ordinary player melee during the spine windup. Recovery starts on launch and lasts a full second after a successful player impact. The Stalker's leap contact, regular 6 HP spine, Hunter, Chimera, other targets and player-owned attacks keep their own handling.

The December 25 run (`outside11`) passed all 124 required checks. The mobile Guardian hit at ticks 38, 58, 81, 118 and 138. Its spine at tick 81 cost 6 HP, with no melee in the 20 ticks before or after. Both Guardian and Stalker peaked at 6 HP at close range and during approach. At 1.2 blocks each defeated the player at tick 121. Both approach trials ended at tick 138. Ranged spines still dealt 6 HP per hit at the original four- and six-block distances. The Guardian tests now require an actual full-strength spine separated from its contacts.

### Ice Spider and spellcaster encounters

A one-hit test misses the Ice Spider's pounce and the extra damage after a wizard's bolt. The tower tests provoke the wizard with a single weak hit. The Catacombs and Mountain Tower tests end before the Necromancer's third cast and the Cryomancer's fourth to keep out extra attackers.

| December 25 encounter (`outside13`) | Starting range | First damage | Peak HP lost in 20 ticks | Defeat tick or outcome |
| --- | ---: | ---: | ---: | ---: |
| Ice Spider, close swipes | 2.5 | 15 | 3.84 | 226 |
| Ice Spider, emerging patrol | 8 | 84 | 3.84 | 328 |
| Catacombs Necromancer | 6 | 64 | 2.06 | 14.88 HP left at 180 |
| Mountain Tower Cryomancer | 2.5 | 65 | 2.06 | 13.81 HP left at 240 |
| Pyromancer Tower | 2.5 | 64 | 2.61 | 414 |

The Necromancer's wither effect took another 1 HP at tick 84, before the blood bolt at tick 134. Ice bolts chilled and slowed the player. The Pyromancer's first direct hit cost 2.61 HP plus another 1 HP from burning 20 ticks later.

An Ice Spider patrol spends 45 ticks emerging. The end of the emergence animation starts a recovery period. In this test the spider walked into swipe range during that time. The original test expected a grab, so the patrol case and an already awake spider were separated.

In `outside14`, an awake Ice Spider began eight blocks away and pounced. The first hit took 3.84 HP at tick 31. The observer stopped pinning the player once the spider grabbed them. The player rode the spider for 40 ticks, then the hostile ice tomb for 101 ticks, and was released alive. The heaviest second cost 4.84 HP, including a freezing tick. The spider finally defeated the player at tick 221. No damage adjustment was needed.

All 91 required checks passed in that combined run. The combat class contributed 51 timed player encounters and five controls. The two previously recorded vanilla blast comparisons remain separate from Jugcraft balancing.

### Outdoor lightning and solo hunting encounters

The December 25 run (`outsideSnow`) passed all 72 checks. The Glacial Hunter and its wolf faced the player separately. The hunter carried its usual spear. The Skelewag fought underwater with the player's air replenished to isolate the bites. One weak hit provoked the Tusklin.

| Encounter | Starting range | First damage | Peak HP lost in 20 ticks | Defeat tick or outcome |
| --- | ---: | ---: | ---: | ---: |
| Wounded Rotten Immortal in a thunderstorm | 6 | 110 | 0.95 | 18.10 HP left at 950 |
| Glacial Hunter with spear and Slowness | 1.2 | 1 | 3.84 | 101 |
| Hunter Wolf | 1.2 | 1 | 1.56 | 241 |
| Submerged Skelewag | 1.6 | 1 | 3.84 | 121 |
| Provoked Tusklin, free approach | 2.5 | 33 | 7.68 | 133 |

With open sky, a storm and 35% health, the Immortal struck at ticks 110 and 920. The retry at tick 180 was still on cooldown. The fixture restores the weather after each attempt. The Tusklin landed hits at ticks 100 and 113. The player survived both after taking three earlier hits.

### Crews, spellcasters and ongoing effects

All 201 required checks passed in `rosterDec25`. These ten timings are from the same run. The player stayed in range unless the case calls for an approach or retreat. A time limit before a summon keeps the encounter solo.

| Encounter | Start in blocks | First loss at tick | Largest loss in 20 ticks (HP) | Defeat tick or remaining HP |
| --- | ---: | ---: | ---: | --- |
| Dead Beard before crew | 1.2 | 1 | 2.06 | 7.63 HP at 110 |
| Space Kook, approach | 8 | 39 | 2.61 | 179 |
| Captain Cutler in water | 1.2 | 15 | 2.06 | 195 |
| Provoked level-three Peacock Spider, poison | 2.5 | 38 | 1.10 | 398 |
| Provoked Apothecarist, poison | 2.5 | 64 | 1.56 | 484 |
| Archevoker before Vex | 6 | 64 | 2.06 | 15.88 HP at 180 |
| Provoked Priest, holy bolts | 2.5 | 65 | 2.06 | 696 |
| Cursed Armor Stand, strike then evocation bolt | 1.5 to 5.5 | 57 | 2.61 | 16.29 HP at 180 |
| Mummy, Hunger III before scarabs | 1.2 | 15 | 1.10 | 14.49 HP at 110 |
| Provoked Froststalker, slowing bites | 2.5 | 37 | 2.21 | 397 |

The stand originally landed two ranged shots when movement carried it out of melee reach. The fixture now holds the opening distance until the first hit and checks both the distance and source of each attack.

### Cave chases and charged strikes

These eleven trials ran alongside the earlier cases in `rosterFinal`. The eight approaching mobs start eight blocks away and acquire the player on their own. The Corpse Eater inflicted Hunger. The longer Skreecher test waited for the charged attack from outside normal striking distance.

| Encounter | Start in blocks | First loss at tick | Largest loss in 20 ticks (HP) | Defeat tick or remaining HP |
| --- | ---: | ---: | ---: | --- |
| Skreecher | 1.2 | 18 | 2.21 | 7.87 HP at 220 |
| Skreecher | 3.4 | 100 | 1.10 | 17.80 HP at 300 |
| Corpse Eater | 1.2 | 18 | 1.10 | 7.87 HP at 220 |
| Garch | 8 | 59 | 1.10 | 419 |
| Gob | 8 | 65 | 1.10 | 425 |
| Gobber | 8 | 65 | 1.10 | 425 |
| Goblo | 8 | 59 | 1.10 | 419 |
| Goom | 8 | 66 | 1.10 | 426 |
| Hobgob | 8 | 66 | 1.10 | 426 |
| Mimic | 8 | 58 | 1.10 | 418 |
| Ogre | 8 | 63 | 1.10 | 423 |

## Moving ships and cannonballs in flight

`mobStepN` combined `OverworldBurstGameTests`, `PirateShipGameTests`, `PirateCrewGameTests` and `PirateGunneryGameTests`. The two gunnery checks ran again in `mobStepQ`.

- `sailingShipReloadsBetweenBroadsidesAgainstDiamond` put a captain and two aft gunners on a sailing ship in a straight water lane. On Hard, the port gun fired twice in 110 ticks. The ship advanced more than five blocks and at least 80 ticks elapsed between launches. Each shot spent one cannonball and one powder. Each hit cost the stationary player in full diamond at most 6.1 HP. The starboard gun spent nothing.
- `abandonedBroadsideCannotHitAStrangerEvenAfterReload` put an unarmored bystander in a test ship's line of fire. A cannonball now remembers the firing ship's UUID. When the ship sank and released its gunner, the round disappeared before impact. Restoring the saved projectile gave the same result. A fresh shot fired independently by the former gunner reached the bystander along the same path.

## Two players and the first wave

`OverworldReinforcementGameTests` uses two server-side survival test players in full unenchanted diamond on Hard. Both start at 20 HP and stay in place. The fixture selects the initial target, except that each player provokes the neutral Cryomancer with a weak hit. The mobs summon their own helpers. The first player leaves 60 ticks after the wave arrives or upon defeat, whichever happens first. Each leader then chooses the second player. Helpers can switch earlier, and some stay focused on the first player.

The table reports the largest HP loss in any rolling 20 ticks for each player. The second player's observation ends 150 ticks after the first wave arrives. These group figures from `mobStepQ` are separate from the 331 solo trials.

| Test | First wave | Wave tick | First player peak | Second player peak | Second player HP left |
| --- | --- | ---: | ---: | ---: | ---: |
| `glacialHunterEscort` | Hunter Wolf | 1 | 5.40 | 5.40 | 10.76 |
| `wildenHunterCall` | Wolf | 80 | 4.82 | 9.00 | 2.00 |
| `mummyScarabs` | Five scarabs | 115 | 1.79 | 1.70 | 15.54 |
| `deadBeardCrew` | Three zombies and one skeleton, all armed lackeys | 120 | 6.24 | 5.96 | 8.09 |
| `necromancerZombie` | Zombie | 195 | 2.06 | 2.90 | 14.90 |
| `archevokerVex` | Vex | 195 | 2.06 | 2.06 | 17.94 |
| `provokedCryomancerBear` | Polar bear | 268 | 2.61 | 2.06 | 17.94 |

In this run, the first player fell at tick 118 against the Wilden Hunter and at tick 161 against Dead Beard. All seven second players survived the observation window. Timing varies. In `mobStepO`, two Hunter hits and a wolf bite cost the first player 9.32 HP within a second.

### Wizard servants across chunk boundaries

Both `servantReturnsBeforeWizardAndAfterDeath` and `servantReturnsAfterSlotReleased` failed at tick 230 in `mobStepP`. A Necromancer summoned a zombie at tick 195. Removing the zombie from the loaded entity index caused the wizard to drop its UUID from the four-slot roster. A returning zombie could then outlive the wizard or exceed its cap.

Non-boss wizards now retain a missing servant's slot for 40 ticks after the first missed check. A returning servant carries the wizard's UUID and waits up to 40 ticks for the wizard to load. Once the roster is available, a stale servant is dismissed. The server checks at most 32 pending IDs per level per tick without loading chunks. Existing servants acquire the marker when their saved UUID and expected type match a loaded wizard. A servant forgotten before this change has no reliable marker to distinguish it from an ordinary mob.

Both cases passed in `mobStepQ`. They exercise entity save, chunk-unload removal and restore in one running level, including the servant returning before its wizard, after the wizard's death and after release of the slot. An unrelated vanilla zombie survived both cases. All three wizard combat trials also checked dismissal on death with the servant loaded.

## Remaining coverage

The spawn survey identifies mob types. It cannot enumerate every loadout, attack pattern, structure encounter or event. Further checks could cover repeated waves, real chunk travel across a server restart, moving players, different weather and ongoing effects at other difficulties. The fixtures do not measure escape in open terrain or replace human multiplayer trials. Boss balance remains separate.
