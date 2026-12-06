# Current House

A public electricity lesson for survival players. The 48 craftable pieces include navy enamel benches, copper trim, illuminated glass, student desks, two lesson boards and a collection of cutaway instruments. The small exhibition models are for display. The central circuit uses the same machines players build at home.

## Try it

1. In a disposable world with a clear 29 × 19 × 27 space, place `/place template jugcraft:town/current_house ~ ~ ~`. The entrance faces south. Placement can overwrite blocks. Existing towns stay as they are.
2. Use the right board with an empty hand. Choose **5. Share materials with magic**. The other board opens the magic guide.
3. Turn the crank once. Follow the arrows along the bench from the iron shaft to the dynamo and Ley Pylon. Wait five seconds. An empty, isolated demonstration line gives one Ley Charge and 200 JE toward the next one.
4. Use the meter to read the exact amounts. Crouch and use the lamp with an empty hand to spend one charge for five minutes of light. Inspecting it normally is free. A second click while lit spends nothing.

## Rebuild it

Line up a crank pointing into a shaft, a dynamo and a pylon. Face the meter away from the pylon, immediately beside it, and set the light directly on top of the pylon. Other consumers on a shared line can change the yield. Check both ownership and building permission if the lamp refuses a charge.

The meter checks one loaded neighbor each second. Its comparator gives zero when empty, three on the first charge, six, nine and twelve through the upper quarters, then fifteen at capacity. The lamp has no continuous drain. Replacing a lamp and paying for a new interval cancels that position's old expiry.

## Maintenance

Use `tools/home_works.py` through the home generator, `tools/current_house.py` for the building and `tools/starter_guidance.py` for the lessons. Run `tools/test_current_house.py`, CurrentHouseGameTests and CurrentHouseClientTests. No automatic placement, new research requirement or spawn protection change.
