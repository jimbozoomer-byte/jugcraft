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
