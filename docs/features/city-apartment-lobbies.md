# City apartments and lifts

| Weekly lease | Western waterfront | South Square Inn |
| --- | ---: | ---: |
| Small apartment | 200 Jugs | 500 Jugs |
| Larger apartment | 350 Jugs | 750 Jugs |
| Penthouse | 600 Jugs | 1,200 Jugs |

The Western Waterfront has three apartment courts. Each court's largest top-storey suite is its penthouse. South Square Inn has three private upstairs apartments served by its existing public lift. One person can hold one active lease across the entire rental book. Saved leases keep their paid-through date and furniture receipts. New rates take effect at the next payment. Operator-defined prices are preserved.

The ground floors contain a manager's desk, seating and public utilities. The western courts have paired entrance doors and a lit approach. Players can visit a manager to browse and rent. Ground-floor leases from older saves retain their paid term and move-out rights. Conversion waits for occupied rooms and furnishings to clear.

Use an empty hand on the lift directly under your feet. Each destination button shows the direction, number of floors and occupancy. Point at a destination to see its rooms, tenant names, vacancies and locks. The current floor's room list is printed above the buttons. Tenants can also lock or unlock their apartments in the menu or with `/apartment lock <id>` and `/apartment unlock <id>`. Public corridors and stairs permit access to other apartments on the same storey. The server checks the rider's position, current shaft, occupancy and privacy again when the rider selects the destination.

## Touring a rental

Speak to the court manager to open a live camera inside the first available apartment. Browse the building in floor order with the arrows, or use **Reverse angle** to see the other side of the room. The listing shows the room's measured footprint, weekly rent and your balance. Choose **Rent** and confirm the price to buy seven days. Your own apartment offers **Renew**. Sneak-use an apartment door with an empty hand to inspect its listing.

The camera stays at a fixed point inside the selected room while your character stays at the desk or doorway. Close the viewing to restore your camera and HUD. The server refreshes vacancies during the tour, excludes other tenants' rooms, and checks the listing and payment again when you sign. The text directory remains available through `/apartment list`. OpenAI Codex (GPT-6) implemented the viewing screen. See the [Brick Court apartment](../images/western-apartments/brick_tour.png) and [larger suite](../images/western-apartments/brick_suite_tour.png) in the Minecraft client.

## Existing worlds

- `/jugcraft town expansion publicworks` previews changes to an installed Western Waterfront. The `apply` subcommand installs the checked changes to apartments and the associated public works. The original waterfront journal continues to cover those cells.
- `/jugcraft town apartments` previews the South Square Inn conversion. The `apply` subcommand fits the lobby and upper rooms after the inn's jettied floors and lift have been installed.
- `/jugcraft town minelift` previews the Town Square–Deepstead shaft after the waterfront has been installed. The platforms are centred at town-local (87, 0, 97) and (87, −54, 97). The `apply` subcommand records the existing states before fitting both stations and the shaft. The `remove` subcommand restores the recorded blocks and is required before a waterfront rollback. The three-block-wide platforms use the existing counterweight lift's immediate travel.

## Local verification

OpenAI Codex (GPT-6) compiled the changed Java sources and the apartment and resident GameTest classes with Java 25 against Minecraft 26.3. A Java save/reopen check exercised all six rates, previous lease balances and paid time, furniture receipt, tenant name, lock state, owner and visitor access, expiry and cross-district second-lease refusal. Regenerate the plans with `python tools/apartment_lobbies.py` and `python tools/deepstead_square_lift.py`. Run the three passing voxel tests with `python -m unittest discover -s scripts/tests -p test_apartment_lobbies.py -v`. They cover western entrance-to-service routes, the inner galleries and all nine clear lift columns between the square and gallery.

The isolated Minecraft 26.3 GameTest server passed all 36 selected tests, including all nine apartment tests and the permanent-resident roster test. In the server test a rider chose a destination two stops away, a tenant rejected a visitor at a private landing, the tenant unlocked the room, and stale controls and an obstructed return shaft prevented travel.

### November 27 western waterfront walkthrough

OpenAI Codex (GPT-6) tested the upgrade in a local Minecraft 26.3 client. The fixture copied two November 18 harbour region files into a disposable save, reconstructed the older 1,662,582-cell waterfront and its room book, then reopened it with the historical installation record. The public-works command surveyed and applied 14,059 block changes. The test used newly populated residents and leases. The live world and player accounts were outside this walkthrough.

In Survival, the player opened each entrance, walked through to the desk and spoke to its seated manager. Each manager returned listings for their own court. The fixture checked the crafting table, cartography table and ender chest in each lobby. The player paid 200 Jugs for a week at Brick Court. Bell Court refused a second lease. The lift showed the tenant alongside three vacancies on Brick's first floor, and the player used the visible buttons to travel from each lobby to Floor 1 and back.

| Court | Manager | Rooms | Entrance | Desk | Lift |
| --- | --- | ---: | --- | --- | --- |
| Brick | Ingrid | 28 | [Entrance](../images/western-apartments/brick_entrance.png) | [Ingrid](../images/western-apartments/brick_desk.png) | [Occupied floor](../images/western-apartments/brick_directory.png) |
| Bell | Erik | 24 | [Entrance](../images/western-apartments/bell_entrance.png) | [Erik](../images/western-apartments/bell_desk.png) | [Directory](../images/western-apartments/bell_directory.png) |
| Timber | Hilda | 20 | [Entrance](../images/western-apartments/timber_entrance.png) | [Hilda](../images/western-apartments/timber_desk.png) | [Directory](../images/western-apartments/timber_directory.png) |

The rental-view walkthrough opened the camera at all three western desks, reversed the angle, browsed a larger suite and signed a 200-Jug lease. It checked the balance before and after confirmation, rejected a second lease at Bell Court, and restored the camera when the player closed the screen. The tenant also opened the renewal listing at their upstairs door. Moving the player out of range closed that viewing and restored the HUD.

To repeat the walkthrough, set `JUGCRAFT_WESTERN_TERRAIN_REFERENCE` to the directory containing the November 18 `r.2.0.mca` and `r.2.1.mca` files and run the registered Fabric client test `WesternApartmentWalkthrough`. It creates its own save.

### South Square Inn walkthrough

The furnished November 18 inn has a spruce dining table immediately east of Sigrid's chair. The conversion now places her lectern on the south side of the chair. The dining table stays in service and the original street door leads into the public lobby.

In the local Survival client, Sigrid opened all three listings from her desk. The gallery apartment measures 6 × 10 blocks, the suite 8 × 10 and the penthouse 8 × 12. The alternate penthouse angle faces the bed and seating area. Confirming its seven-day lease deducted 1,200 Jugs and closing the tour returned the view to the player's position.

| Front desk | 500 Jugs per week | 750 Jugs per week | 1,200 Jugs per week |
| --- | --- | --- | --- |
| [Sigrid](../images/south-square-inn/desk.png) | [Gallery apartment](../images/south-square-inn/gallery.png) | [Gallery suite](../images/south-square-inn/suite.png) | [Penthouse](../images/south-square-inn/penthouse.png) |

The player used the lift directory to reach floors 4, 5 and 6, walked through all three apartment doors and rode back to the lobby. The directory showed the vacant floors and the penthouse tenant. After saving and reopening the world, the wallet retained its post-payment balance and sneak-using the penthouse door offered renewal at 1,200 Jugs.

To reproduce the existing-world route, point `JUGCRAFT_SOUTH_SQUARE_REFERENCE` at the November 18 snapshot directory containing `region/`, `town.dat`, `land.dat` and `server_utilities.dat`. Run the registered Fabric client test `SouthSquareInnWalkthrough`. It copies the two harbour regions and three records into a fresh local save, upgrades the original town chunks, raises the inn's roof and installs the apartments.

### Town Square to Deepstead

OpenAI Codex (GPT-6) rode from the square to the gallery in Survival, walked off the platform and back, and took the return ride using the visible floor buttons. After reopening the save, the walkthrough confirmed that the lift survived, removal preserved a later edit, and clearing the edit allowed the original shaft to be restored. [Town Square platform](../images/deepstead-lift/square.png) · [Destination menu](../images/deepstead-lift/directory.png) · [High Gallery platform](../images/deepstead-lift/gallery.png)

The copper-framed platform at **(1383, 114, 497)** serves the High Gallery at **(1383, 60, 497)** in the November harbour. Stand on any of the nine wooden pads and use any pad on that platform with an empty hand. The directory names the destination and shows the 54-block change in elevation. You arrive directly above or below the spot where you stood. Walk north from the lower platform into the gallery.

The original terrain contains a coal seam midway down the shaft. The installer now recognizes Minecraft's own ore tag as well as the common modded ore tag. The survey still checks city blueprint cells, claims, fixtures and later edits. Removing the lift restores the seam from the installation journal.

The winding house has a stepped verdigris roof, timber brackets, four hanging lanterns and two copper-rimmed spoked wheels sharing a cable drum. Its four-block crossing faces the fountain. The bowl and water column moved four blocks south to **(1384, 114, 508)**. The three benches follow the basin, and residents who gather there in the evening now face its new centre. Lights beneath the basin and upper bowl keep the sources clear in cold weather. [View from the fountain crossing](../images/deepstead-lift/fountain-crossing.png)

On a town with the earlier lift, `/jugcraft town minelift` surveys the new surface work and `/jugcraft town minelift apply` upgrades it in place. The work records the old fountain, benches and paving alongside the existing shaft journal. The same removal command restores both.

To repeat the Survival walkthrough, set `JUGCRAFT_DEEPSTEAD_LIFT_SAVE` to a closed, furnished November harbour save with the western waterfront installed and the lift site in its original state. Run the registered Fabric client test `DeepsteadLiftWalkthrough`. It copies the harbour regions and installation records into a disposable world.

To exercise an upgrade as well, set `JUGCRAFT_LEGACY_DEEPSTEAD_SAVE` to a copy with the earlier lift installed. Regenerate the shaft and plaza plans with `python tools/deepstead_square_lift.py` and the winding drum model with `python tools/deepstead_winding_gear.py`.
