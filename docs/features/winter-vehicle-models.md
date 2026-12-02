# Winter vehicle models

OpenAI Codex (GPT-6) authored both rigs, the illustrated kit items, their texture atlases and motion from the owner's two vehicle photographs. The reference for the bike is the olive motorbike with separate triangular front and rear treads. The sled reference is the red and black snowmobile with twin swept skis and a rear track. The photographs supplied the proportions, palette and mechanical layout. All runtime geometry and pixels come from the editable generator in `tools/winter_vehicles.py`.

## Fit and motion

| Machine | Geometry | Rider contact | Body length |
| --- | --- | --- | --- |
| Tracked Snowbike | Two independent tread loops, fork and shock sleeves, two barred headlamps, finned motor, perforated rear subframe, brown saddle and olive petrol tank | Centerline at Y 14, Z +2.75 | 35.90 pixels |
| Twin-Ski Snowmobile | Two swept skis and open tip loops, blue front coils, red and graphite hood, slit headlamps, stepped seat, alloy tunnel and one rear tread loop | Centerline at Y 13, Z +3.25 | 42.99 pixels |

One block is 16 model pixels. The model origin is at ground level and the nose points toward negative Z. Both machines use the GeckoLib entity model, texture and animation directories under their registered IDs. Each has a transparent 16×16 kit icon rendered from its model at the native hotbar size.

The occupied idle has a slight engine vibration. Under power, each grouser travels around its own wheels and reaches the next shoe's rest position at the loop boundary. Playback follows signed road speed, with a separate reverse loop and a capped visual cadence at speed. The sprockets turn by one spoke spacing per shoe. Traveling backward reverses both the belt and hubs.

The Tracked Snowbike leans into a corner, pitches under acceleration and braking, and compresses on a step or landing. Its front track turns with the fork and retracts along the fork angle. The rear bogie follows the swingarm. The Twin-Ski Snowmobile keeps its runners planted as the sprung body rolls outward. The inside ski turns more sharply than the outside ski. Each front A-arm and coil assembly follows its chassis mounting point as the body settles over the ski spindle. The rear skid rocks under braking or acceleration, and the hinged rubber snow flap streams back at speed. Rider contact and chassis attitude use `SnowVehiclePose` on the client.

Both dashboards have a physical 0–60 km/h speedometer. The analog needle uses ground speed in blocks per tick multiplied by 72. The bike's brass instrument turns with the steering head and its needle vibrates when occupied. The snowmobile's fixed dashboard adds a two-digit readout and an amber R that illuminates in reverse. The gauge art is drawn in `tools/winter_vehicles.py` from fixed pixel lettering.

Each machine's powered headlamps and rear running lens draw at full light with the housing and guards shaded normally. The bike steers its two barred headlamps with the fork, and the sled's twin slit headlamps follow the hood. Operating the brake or counterthrottling in motion brightens the red lens and lights three additional brake filaments.

## Verification

Run `python -B -m unittest scripts.tests.test_winter_vehicle_models -v` to check the packed geometry, UV atlases, kit silhouettes, ground clearance, saddle positions and track-loop continuity. Run `python -B tools/winter_vehicles.py --sheets <directory>` to rebuild the assets and render four textured inspection views of each completed model. The development renderer evaluates the same Gecko geometry and keyframes used by the game.

`WinterVehicleClientGameTests` stages the two registered vehicles on snow in a flat test world and captures each from the front quarter and side. It mounts the local player with an empty hand, checks the passenger relationship and captures the saddle occupied. It also holds the normal forward and left inputs and verifies that the client receives both movement and steering.

The November 22 local client run completed all six captures on Minecraft 26.3. The parked machines showed their full textured track and ski assemblies. The riding views showed the rider seated and the bike's fork and front track changing heading during the turn.

The November 23 client fixture captures five views per machine on Minecraft 26.3. These cover the parked front quarter and side, the driver's view looking down at the grips, a seated front view, and a moving turn. It also holds the brake and checks that the client sees the forward weight shift. The player's skin and visible sleeves bend at the elbows and the boots land on the bike pegs or sled boards. The first-person driver uses that same measured pose and world lighting. Ordinary held items keep their item hand. A bow gets both hands.

The same fixture switches to midnight to photograph the gauges at rest and at speed, the sled in reverse, and both rear lamps with the brake released and held. It checks that the sled needle remains visible while driving and that the red brake lenses brighten from the chase camera. A stationary observer compares the snow and a brick wall with the headlight off and on.

The final November 23 client run passed on Minecraft 26.3 with Sodium and Iris installed. Its 21 views include both brake lamps, the bike's analog gauge under throttle, the sled's backlit display in reverse and the shadow cast onto the snow by the illuminated brick wall.

A separate Minecraft client joined a local dedicated server as an observer. It photographed both occupied machines, checked elbows and knees on both skin widths and an armor elbow, then observed the driver turn right and brake to rest. Rider body yaw matched chassis yaw on both turning samples. The driver and observer completed the run independently.
