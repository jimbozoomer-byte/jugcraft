# The stud farm

Carry the Astrawand into a stable. Horses, donkeys, mules, llamas, trader llamas and camels can now carry a line and use the Star Manger. Existing mounts get their ordinary low starting grades on load. Their inherited movement, jump and health values stay intact. A high Vigour grade adds the same reversible speed and health bonuses as other Star Husbandry animals. Jump stays unchanged. Vanilla still decides which animals can have offspring. A mule inherits both parents' lines and remains sterile.

## Try a stall

1. Search **Stud Farm Ledger**. Craft one with a book and quill, leather, feather and gold nugget. Put it near the gate and use it with an empty hand.
2. Read the nearest three mounts within six blocks. Each entry distinguishes current attributes from inherited base values. The numbers use Minecraft attribute units. A countdown shows growth or rest. Move the ledger closer if the wrong animals appear.
3. For hidden family traits, use the [Astrawand and Star Manger](star-manger.md). A single copy of Silk Down can pass to offspring. Two copies let you collect silk as an adult.
4. Crouch and use a vanilla brush. A ready coat gives one string, two at Yield 6 or three at Yield 9. Grooming costs one brush durability in survival. The down grows back in 24,000 game ticks. The ledger shows when it is ready. Owned mounts require their owner and normal local permissions.
5. For an easy room, start with painted stall fronts and leave a two-gate opening. Put grilles above the end panels, then a plaque against a post. Mount the lamp with the horseshoe against a wall. Leave space for a ridden animal overhead.

## What the 42 pieces do

* The brass tack locker, oat bin, blanket chest and groom's workbench each have real cabinet storage. The ledger only looks for animals when used. The stable lamp gives light. The two-step mounting block has two usable heights.
* Midnight Star, Clover Diamond and Parade Chevron each come on a fringed blanket rail and in a strapped bedroll. The three fabrics have their own woven patterns.
* The bay, donkey, llama and camel portraits, rosettes, cup, halter, reins, saddle display, panniers and boots dress the tack wall. Place wall pieces with a solid surface behind them.
* The combing basket, distaff, winding reel, brush set, caddy, oil, treats, oats, pail, hay net, rack, salt lick, post, schooling rail, horseshoe and loose straw dress the rest of the yard. These are decorative. Keep actual feed, leads, saddles and brushes handy for animal care.

All pieces have ordinary crafting recipes. No generated farm or change to existing stables is required.

## Maintenance

Edit tools/home_stable.py for shapes, cloth and recipes. HomeInteriors and StableFurnishings register the blocks. StableCare reads the nearest mounts and handles brushing. The line uses the existing persistent clipping timestamp. The ledger reveals no hidden copies, makes no changes to the mount and keeps no chunk loaded. LineageGameTests covers a horse and donkey producing a mule, preservation of the base stats and repeated grooming. StableClientTests assembles a sample barn with actual storage blocks.

December 3 artwork and implementation by OpenAI Codex (GPT-6).
