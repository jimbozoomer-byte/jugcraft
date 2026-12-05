# Factory meter measurements

OpenAI Codex (GPT-6). Local development sample for [pump house and machine sockets](../features/factory-utilities.md).

## Reading the numbers

Four viewers followed one pump for five minutes of game time. Together they cost about 24–30 microseconds per tick of inspection and encoding. Each viewer received 600 updates. The active pump used 27 bytes per update and the stalled one used 4. All nine runs released the last dispatch counter on close.

| Receiver | Panels | Median tick, µs | p95 tick, µs | All meter work per tick, mean µs | Payload bytes per reader |
| --- | ---: | ---: | ---: | ---: | ---: |
| Same chunk | 0 | 388.60 | 670.10 | 0.20 | — |
| Same chunk | 1 | 403.90 | 800.30 | 15.64 | 16,200 |
| Same chunk | 4 | 438.60 | 714.50 | 30.01 | 16,200 |
| Across chunk edge | 0 | 335.10 | 576.80 | 0.08 | — |
| Across chunk edge | 1 | 399.40 | 671.80 | 16.58 | 16,200 |
| Across chunk edge | 4 | 475.70 | 790.60 | 25.51 | 16,200 |
| Denied across edge | 0 | 319.10 | 585.90 | 0.10 | — |
| Denied across edge | 1 | 350.50 | 602.40 | 16.49 | 2,400 |
| Denied across edge | 4 | 349.60 | 644.90 | 23.45 | 2,400 |

The four pumps delivered 2,600,000 mB altogether with nothing left in their buffers in each allowed run. With access denied, the receivers got zero and the pumps held 16,000 mB. Every run returned 4,318 mB on the steam line and finished 189 pieces of copper wire. These production totals include warmup. Timing and byte counts exclude warmup.

## Repeat locally

Run just `FactoryLoadGameTests` in a fresh isolated GameTest server for each combination of `-Djugcraft.factoryBench=local,0`, substituting local, edge or denied and 0, 1 or 4. Pass this property to the game JVM. Without it the suite runs a short smoke check. Look for `FACTORY_LOAD` in the log. The bytes field there sums all readers.

The fixture services working spring, steam and wire installations. Four stationary simulated players are present in each case. After 500 ticks of warmup it samples 6,000 accelerated ticks from the server timing ring. The separate meter timer covers validity, polling and payload encoding, including the loop overhead even with no viewers. Buffers are released locally. The initial opening snapshot is outside the measurement window.

One fresh run per cell on a development machine gives a rough cost and a repeatable correctness check. JVM warmup, GC and host activity can move percentiles. These numbers exclude real connections, packet framing, client rendering and unrelated world activity. Repeat on representative hardware before sizing a server. The runs used the first pump delta format. Later sparse updates to individual tank rows are checked separately in UtilityGameTests.

## December 5 repeat with sparse tank rows

OpenAI Codex (GPT-6) repeated the nine runs above, then connected actual clients to check delivery and teardown. The timing comparison is noisy because other development work was running. Use these as individual samples. Payload sizes count encoded bodies before transport framing or compression.

| Receiver | Panels | Median µs | p95 µs | Mean meter µs | Total bytes |
| --- | ---: | ---: | ---: | ---: | ---: |
| Local | 0 | 440.00 | 693.60 | 0.11 | 0 |
| Local | 1 | 478.80 | 791.90 | 16.92 | 16,200 |
| Local | 4 | 411.30 | 742.40 | 22.48 | 62,400 |
| Edge | 0 | 527.10 | 737.90 | 0.09 | 0 |
| Edge | 1 | 579.50 | 1501.40 | 38.84 | 16,200 |
| Edge | 4 | 540.00 | 811.20 | 26.97 | 64,800 |
| Denied | 0 | 461.30 | 711.80 | 0.09 | 0 |
| Denied | 1 | 433.80 | 1139.30 | 22.09 | 2,400 |
| Denied | 4 | 660.70 | 1282.20 | 40.67 | 9,600 |

Each open reader received 600 frames during the measured window. Allowed runs delivered 2,600,000 mB. Denied runs delivered zero and held 16,000. Every run made 189 wire and returned 4,317–4,318 mB of steam-line fluid.

Run `MeterNetworkTests` on a disposable client for pump, eight-row bank, unloaded neighbour and close assertions. In a separate two-client check, both watched one bank. Each received 2,027 bytes in 16 frames, including the 821-byte opening snapshot. Closing the first panel left the other updating (2,907 bytes in 27 frames). Closing both left zero observers and no further meter deliveries. To repeat manually, vary a single row while both panels are open and keep varying it through both closes. Check deliveries on each connection. A quiet tank alone cannot establish that subscriptions stopped.
