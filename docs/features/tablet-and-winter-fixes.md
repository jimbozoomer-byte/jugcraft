# Transmutation and winter fixes

December 7, 2026. Local development for Minecraft 26.3. OpenAI Codex (GPT-6) implemented this work from player reports. Update the client and server together for the new tablet messages.

## Using the tablet

The Transmutation Table, portable Tablet and Philosopher's Stone share this screen. Purple controls turn items into essence. The green ring spends essence. Hover the balance for the split between the wallet and carried stars.

| Goal | Action |
| --- | --- |
| Check the return before dissolving | Shift-click an inventory stack with Quick off. Read the payout beside the left socket. Moving an item into the socket is safe. |
| Dissolve the staged stack | Click **Dissolve** once. This consumes the stack immediately. You can assign **Dissolve tablet input** in Controls. It starts unbound. |
| Clear many stacks | Turn **Quick** on and Shift-click eligible inventory stacks. Each click consumes a stack directly and leaves any staged sample alone. The mode resets when the screen closes. |
| Find an item | Click search or press Ctrl+F. Type normally, including E. Enter leaves the field. Use the list filter to show favorites and the star to mark a selection. |
| Withdraw directly | Shift-click a ring icon. The server calculates how many fit, up to one normal stack, and what you can afford. It fills matching partial stacks first. Hover the icon to see the quote. |
| Withdraw a chosen quantity | Select a pattern, choose 1, 16, 64 or Max and press **Withdraw**. Collect it from the center of the ring. |

Dissolving a valuable item is irreversible. Learning its pattern does not guarantee that it can be withdrawn. The [output policy](convenience-transmutation.md) still applies. Modified items and stored contents remain protected. A small fractional sample may teach a pattern for zero essence when deliberately staged. Quick mode skips those zero-payout stacks. The Mercurial Eye shares the pattern picker and retains its separate area and building controls.

The static dial artwork is baked once by `tools/draw_tablet_panel.py`. The screen draws the real slots, focus and selection indicators over it. Prices, available space and payments belong to the server. A direct click identifies the menu, slot and displayed item so a changed result can be refused. Room and price estimates refresh when the displayed patterns, funds or inventory change.

## Winter fixes

- **Hanging lantern crash.** An attachment can temporarily have air as its base. The renderer used to set the hanging property unconditionally. It now skips incompatible visuals, clears reusable tint and swing state and can resume when the base arrives. The original player crash log was unavailable.
- **Present Wall Deco.** The present has a thin upright 12 by 14 pixel selection area. Flat Holidayworks wall decorations follow the clicked face, including oblique placements, and leave walking space clear.
- **Buildable Christmas trees.** Cache the original pick boxes and outline edges for identical tree section shapes. Repeated targeting reuses the geometry. Collision, branch gaps and ornament outlines keep their authored shapes. Other household shapes continue down their existing path.

## Verification on December 7

Tests used Java 25, Minecraft 26.3 and disposable worlds. The client ran on a private Windows desktop. The offline Gradle build (`compileGametestJava jar`) succeeded. The packaged mod passed the tablet client test and all 56 selected dedicated server tests, with no skips. The separate lantern and frame checks ran on the development build.

- `ConvenienceTabletClientGameTests` exercised search, paging, selection, Shift withdrawal, normal staging, single-click and keyboard dissolution, Quick mode and reopening through all three providers. Screenshots covered GUI scales 1 and 2.
- `AlchemyPlayabilityGameTests`, `ConnectedAlchemyGameTests` and `HolidayShapeGameTests` covered server accounting, stale requests, separate players, all four mounting faces and the original tree geometry across at least 112 states. These server cases used simulated players. The separate client check below covers the network path.
- The renderer check exercised both regular and soul lanterns with missing, incompatible and restored base states. A return visit to the reporting player's build would help confirm whether any other crash path remains.
- In four 100-frame samples on one isolated client, the 95th percentile frame times were 2.04 and 1.50 ms while targeting a decorated tree, and 2.38 and 1.57 ms beside it. These are frame times for this scene. An isolated geometry benchmark measured roughly 56–63 ms per pick and outline traversal before caching and 0.004–0.005 ms after caching, excluding drawing. Preparing the 32 shared shapes took about 0.54 seconds once on that machine.

## Closing during a transfer

If a player closed the tablet before the last reply arrived, the server could update the correct stack while the client still showed the old count. Returning the crafting inputs now also sends the player inventory through its own menu. An old window’s last packet can safely be ignored.

[TabletPairReview](../TESTING.md#two-isolated-clients) is an opt-in two-client Fabric test. Select just that client entry point in a temporary fixture for both private instances. Give each JVM the same fresh directory with `-Dpair.review=<path>`. Start the host under an offline test name and the second instance as EchoPeer with `-Dpair.peer=true`. The host makes a disposable loopback server. The peer adds 110 ms each way through a loopback relay. Never reuse a rendezvous directory.

The clients use different balances and trade in opposite directions. They make multiple requests in a tick, change filters, close with a reply in flight and reopen. Both inventories and both displayed balances must match server accounting. This reproduced the stale slot before the fix. Both players passed after the fix with 256 and 384 items respectively.
