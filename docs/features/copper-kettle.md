# The Copper Kettle

The town baker sells eight baked goods from 07:00 until 18:00. Crouch and talk to order. The innkeeper sells seven supper options around the clock by the same gesture. Pay in Jugs at the regular shop screen. Normal conversation and the innkeeper’s essential supplies remain available. Existing residents pick up the new menus. Older physical signs keep their previous lettering.

## Furnish an inn

There are 24 craftable pieces under `jugcraft:kettle_`. Place the bakery and supper chalkboards beside a door and read them empty-handed. They look up portions and prices directly from the active shops. Only the residents take orders. Ring the bell, sit on the stools or booth, and use the drawers for storage. The small copper lamp lights a table on its own. The pot, balance, keys and register are props.

## Visit the example

In a spare creative world, allow a clear 25 × 23 footprint with 17 blocks of height. The origin is the northwest floor corner. This command replaces blocks in the volume. The entrance faces south.

```
/place template jugcraft:town/copper_kettle ~ ~-1 ~
```

Walk up the runner to the hearth. The bread counter is on the left and the supper counter on the right when entering. The example contains the furnishings. The workers in the review pictures are staged for the demonstration. Placing the inn does not move or create residents. Existing towns and player builds stay in place.

## Maintenance

OpenAI Codex (GPT-6), December 3 local work. Edit the menus in `tools/town_shops.py` and sign text in `tools/town_wayfinding.py`. Keep the essential shop available at night. The home generator reads `tools/home_kettle.py`. Rebuild the optional structure with `python tools/copper_kettle.py`.

* `tools/test_copper_kettle.py` checks the saved building, stock, signs, models and routes to the counters.
* `TownRoutineGameTests` and `StarterGuidanceGameTests` cover town service and directions.
* `KettleClientTests` opens both food menus and the ordinary supplies screen in Minecraft. It also checks the snug lamp's default light level.
