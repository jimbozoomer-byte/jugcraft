# Merchant Yard

A shopping street that players can build outside town. OpenAI Codex (GPT-6), local build, December 4, 2026.

![Four shops facing the public pavilion](../images/merchant-yard/street.jpg)

## Lay out a street

1. Choose five neighboring chunks in a cross outside town. Level the street first. Give the center to a host who will maintain the public pavilion. Each shopkeeper claims their own outer plot through **Exchange → Land**. Use the existing trust controls for helpers. Buying or transferring land follows normal server rules.
2. Craft a Blueprint Table from three paper, four planks and a copper ingot. Open **Individual Structures** and print the plan you want. These are standard [blueprints](blueprint-system.md). You supply materials and build by hand or with the usual drone system.
3. Stand inside your plot and face **away from the street**, looking into your future shop. Run `/workshops stake`. It reports land status and the exact stake X and Z. The larger particle puff marks the stake, the smaller puffs mark the two front corners. Keep facing that direction and use the printed plan on the ground there. Check the hologram before building. The command does not buy, reserve, clear or place anything.
4. Keep a flat path to the steps and leave at least 20 blocks clear above the ground. The center pavilion can face any direction. Each footprint, including eaves and stake, stays inside one 16 × 16 chunk.

| Example lot | Face when placing | Plan |
| --- | --- | --- |
| North | North | Briar Bakehouse with a brick oven and baking loft |
| East | East | Blue Pennant Chandlery with a lookout and model clipper |
| South | South | Lilac & Linen with a projecting dress window |
| West | West | Green Dial Works with a copper clock tower |
| Center | North | Merchant Yard Pavilion with a striped canopy and a bell |

![Four shop fronts at street level](../images/merchant-yard/fronts.jpg)

![Under the striped pavilion](../images/merchant-yard/pavilion.jpg)

## Open for business

Leave the gap in the counter until the plan is complete. Install your own **Barter Station** or **Energy Vendor** there. Set the price, supply stock or power and publish. Visitors can trade at an authorized public vendor without becoming builders. Keep room in the till. Redstone pauses trading. Ownership, protection and the server's rules for an absent shopkeeper still apply.

For sales priced in **Jugs**, post a listing through the [Exchange](finance-exchange.md). Corporation controllers can also manage their company through a Market Chest. The neighborhood board covers in-person barter and charging. It has no access to bank funds, private safes or Exchange orders.

![Local offers with goods, prices, status and distance](../images/merchant-yard/offers.jpg)

Use an empty main hand on a **Local Offers Board** or **Shop Service Bell**, or run `/workshops browse`. Search for goods or payment, toggle open stalls and select a row to pin walking directions. Select it again to clear the pin. This shares the directions line with `/neighbors`. Hover for the full text and coordinates. Use **Refresh** for a new snapshot.

The list covers the nearest 64 published, authorized offers in loaded chunks within 64 blocks of you. It shows whether the shop can supply a trade at that moment. Check the exact item and price at the stall before buying. Trading always happens there.

## Build your own

![Craftable signs, counters and displays](../images/merchant-yard/fittings.jpg)

The 24 fittings also work in existing shops. Find recipes by item name. Each uses two sticks and two planks around a trade material. Place signs against a wall. Counters support tabletop displays. The street lamp emits light. The miniature clocks, sailboat, baking displays and sewing pieces are decorative.

For maintainers, edit `tools/merchant_plans.py` and `tools/merchant_yard.py`. Check `tools/test_merchant_yard.py`, `MerchantYardGameTests` and `MerchantYardClientTests`. The screenshot street is a disposable test build. No streets or claims are automatically added to any save.
