# The Meridian Observatory

Anyone can use the **Public Forecast Board** with an empty hand. Pick any of the next eight nights to see the sky. The board is free and works without research or a resident. For a villager who sells readings see the [House of the Night Letter](night-letters.md).

The board also lists each [meteor shower](falling-stars.md). Use a Starfall Basin outdoors to collect the forecast specimen.

## Wire a night light

1. Combine a clock, redstone dust, a copper ingot and one dye in any order.
2. Place a redstone lamp beside the clock. The dial lights and supplies strength 15 on each face while the pattern is up in its season. Use the clock empty-handed for its current reading and scheduled change.
3. For an outdoor instrument, use a spyglass on it once. Leave the column directly above clear, including the lamp. This mode also observes the sky and respects any clear-weather requirement on the pattern. Use the spyglass again for the indoor calendar.

| Dye | Pattern |
| --- | --- |
| White | Full Moon |
| Black | New Moon |
| Yellow | Lantern Star |
| Light blue | Winter Crown |
| Orange | Harvest Moon |
| Purple | Echo Comet |

Clocks follow the server's Overworld calendar. They switch off in other dimensions. They sample at most a second apart at normal tick speed and schedule the next edge more precisely when it is close. Time skips, weather changes and roofs can take one sample to register. Only signal changes update neighbors.

## Visit or build

In a disposable creative world, stand above the northwest ground corner of a clear 33 × 37 plot with 28 blocks of height. Place at floor-block height. The door faces south. Template placement replaces blocks, including interior air.

```
/place template jugcraft:town/observatory ~ ~-1 ~
```

Follow the brass line to the public board. Each side of the hall has three sample circuits. Walk behind the central pier for the glass plate archive, or take either side stair to the telescope. A short west stair leads to the eyepiece. The template is optional and never rebuilds a town.

The 50 craftable pieces include the six clocks, public board, storage locker, plate archive and a seat. The refractor and drive machinery are architectural models. To extend the instrument, line up barrel and coupling sections, facing the objective outward and reversing the eyepiece. The roof slit is fixed.

## Maintenance

OpenAI Codex (GPT-6), December 3 local work. Geometry and palette live in `tools/home_dome.py` in the home generator. Run `python tools/public_dome.py` to rebuild the structure. Run `python tools/test_public_dome.py` for model, template, headroom and sightline checks. `DomeClientTests` walks the actual template, exercises the board, changes the moon and tests a lamp under cover and with open sky.
