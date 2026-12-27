package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.HandbookScreen;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import io.github.jimbozoomer.jugcraft.juganism.BinEntity;
import io.github.jimbozoomer.jugcraft.juganism.Infusion;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopMenu;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Follow the packaged Engineering Guide from raw materials through the first circuit and an automated glass line. */
public final class JuganismStarterReview implements FabricClientGameTest {
    private static final BlockPos TABLE = new BlockPos(6, 80, 8);
    private static final BlockPos HEAT = TABLE.east(), INFUSER = TABLE.east(2);
    private static final BlockPos BIN = INFUSER.east(2), SMELTER = BIN.above(2), CHEST = BIN.above(4);

    private static Item item(String id) {
        var value = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        if (value == null || value == Items.AIR) throw new AssertionError("Unknown ingredient " + id);
        return value;
    }

    private static int find(ServerPlayer player, Item item) {
        var bag = player.getInventory();
        for (int i = 0; i < 36; i++) if (bag.getItem(i).is(item)) return i;
        throw new AssertionError("Starter budget did not cover " + item);
    }

    private static void craft(ServerPlayer player, CraftingMenu table, Item[] recipe, Item output) {
        for (int i = 0; i < recipe.length; i++) {
            if (recipe[i] == Items.AIR) continue;
            int from = table.findSlot(player.getInventory(), find(player, recipe[i])).orElseThrow();
            table.clicked(from, 0, ContainerInput.PICKUP, player);
            table.clicked(i + 1, 1, ContainerInput.PICKUP, player);
            if (!table.getCarried().isEmpty()) table.clicked(from, 0, ContainerInput.PICKUP, player);
        }
        if (!table.getResultSlot().getItem().is(output)) throw new AssertionError("Grid for " + output);
        table.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        find(player, output);
    }

    private static Item[] furnaceGrid() {
        var grid = new Item[9];
        Arrays.fill(grid, Items.COBBLESTONE);
        grid[4] = Items.AIR;
        return grid;
    }

    private record Start(int tick, long nanos) {
        int mark(MinecraftServer server, String step) {
            int elapsed = server.getTickCount() - tick;
            Jugcraft.LOGGER.info("JUGANISM timed starter: {} at {} server ticks ({} ms elapsed)",
                    step, elapsed, (System.nanoTime() - nanos) / 1_000_000);
            return elapsed;
        }
    }

    private static void equip(ServerPlayer player, Item item) {
        if (player.getMainHandItem().is(item)) return;
        var bag = player.getInventory();
        int slot = find(player, item);
        bag.setItem(slot, bag.setSelectedItem(bag.getItem(slot)));
    }

    private static void use(ServerPlayer player, BlockPos pos, Direction face) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
        var result = player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (!result.consumesAction()) throw new AssertionError("Interaction failed at " + pos + " " + result);
    }

    private static void placeFromBag(ServerPlayer player, BlockPos pos, Block block) {
        equip(player, block.asItem());
        use(player, pos.below(), Direction.UP);
        if (!player.level().getBlockState(pos).is(block)) throw new AssertionError("Placement failed at " + pos);
    }

    private static void shift(ServerPlayer player, Item item) {
        var menu = player.containerMenu;
        int from = menu.findSlot(player.getInventory(), find(player, item)).orElseThrow();
        menu.clicked(from, 0, ContainerInput.QUICK_MOVE, player);
    }

    /** Opt in with -Djugcraft.timedStarter=true. All elapsed time comes from the running server.
     * A table and a stone pick are tools. Everything consumed comes from the live Power list. */
    private static void timedCircuit(ClientGameTestContext test, TestServerContext server, Map<String, Item[]> grids) {
        var kiln = TABLE.west();
        server.runCommand("tp @p 5.5 80 9.4 180 42");
        test.waitTicks(8);
        var start = server.computeOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            if (p.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) throw new AssertionError("Expected survival");
            var bag = p.getInventory();
            bag.clearContent();
            bag.add(new ItemStack(Items.STONE_PICKAXE));
            var kit = FirstBuilds.price(FirstBuilds.Path.POWER, Map.of(), Set.of());
            if (kit.smelts() != 12 || kit.fuel().get("minecraft:furnace") != 2 || kit.fuel().get("heat_generator") != 1)
                throw new AssertionError("Unexpected first circuit plan " + kit);
            kit.missing().forEach((id, count) -> {
                if (!bag.add(new ItemStack(FirstBuilds.item(id), count))) throw new AssertionError("Could not supply " + id);
            });
            Jugcraft.LOGGER.info("JUGANISM timed starter: supplied {}", kit.missing());
            return new Start(s.getTickCount(), System.nanoTime());
        });
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            use(p, TABLE, Direction.SOUTH);
            var recipe = furnaceGrid();
            for (int i = 0; i < 3; i++) craft(p, (CraftingMenu)p.containerMenu, recipe, Items.FURNACE);
            p.closeContainer();
            start.mark(s, "three furnaces crafted");
            placeFromBag(p, kiln, Blocks.FURNACE);
            equip(p, Items.STONE_PICKAXE);
            use(p, kiln, Direction.SOUTH);
            var menu = (FurnaceMenu)p.containerMenu;
            int coal = menu.findSlot(p.getInventory(), find(p, Items.COAL)).orElseThrow();
            menu.clicked(coal, 0, ContainerInput.PICKUP, p);
            for (int i = 0; i < 2; i++) menu.clicked(1, 1, ContainerInput.PICKUP, p);
            menu.clicked(coal, 0, ContainerInput.PICKUP, p);
            shift(p, Items.RAW_IRON);
            start.mark(s, "iron started on two coal");
        });
        test.waitTicks(30);
        test.takeScreenshot("timed_furnace");
        var inputs = List.of(Items.RAW_IRON, Items.RAW_COPPER, item("jugcraft:raw_osmium"));
        var outputs = List.of(Items.IRON_INGOT, Items.COPPER_INGOT, item("jugcraft:osmium_ingot"));
        int[] amounts = {7, 2, 3};
        for (int i = 0; i < amounts.length; i++) {
            int batch = i;
            server.waitFor(s -> s.overworld().getBlockEntity(kiln) instanceof AbstractFurnaceBlockEntity furnace
                    && furnace.getItem(2).getCount() == amounts[batch], amounts[batch] * 200 + 200);
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var menu = (FurnaceMenu)p.containerMenu;
                menu.clicked(2, 0, ContainerInput.QUICK_MOVE, p);
                if (p.getInventory().countItem(outputs.get(batch)) != amounts[batch])
                    throw new AssertionError("Unexpected furnace output " + outputs.get(batch));
                start.mark(s, "smelted " + amounts[batch] + " " + inputs.get(batch));
                if (batch + 1 < inputs.size()) shift(p, inputs.get(batch + 1));
            });
        }
        int finishMining = server.computeOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.closeContainer();
            equip(p, Items.STONE_PICKAXE);
            var level = p.level();
            float progress = level.getBlockState(kiln).getDestroyProgress(p, level, kiln);
            if (!(progress > 0)) throw new AssertionError("Cannot mine furnace");
            p.gameMode.handleBlockBreakAction(kiln, Action.START_DESTROY_BLOCK, Direction.SOUTH, level.getMaxY(), 0);
            return s.getTickCount() + (int)Math.ceil(1 / progress);
        });
        server.waitFor(s -> s.getTickCount() >= finishMining, 120);
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.gameMode.handleBlockBreakAction(kiln, Action.STOP_DESTROY_BLOCK, Direction.SOUTH, p.level().getMaxY(), 0);
        });
        server.waitFor(s -> s.overworld().isEmptyBlock(kiln), 60);
        server.waitFor(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            // A drop may bounce away from the player standing next to the furnace. Respect its pickup delay.
            for (var drop : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(kiln).inflate(1.5)))
                if (drop.getItem().is(Items.FURNACE)) drop.playerTouch(p);
            return p.getInventory().countItem(Items.FURNACE) == 3;
        }, 60);
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            if (p.getInventory().countItem(Items.COAL) != 1 || p.getMainHandItem().getDamageValue() != 1)
                throw new AssertionError("Expected one remaining coal and one use of the pick");
            start.mark(s, "recovered furnace");
            use(p, TABLE, Direction.SOUTH);
            var heat = Juganism.Station.HEAT.block;
            var infuser = Juganism.Station.INFUSER.block;
            craft(p, (CraftingMenu)p.containerMenu, grids.get("Your First Power"), heat.asItem());
            craft(p, (CraftingMenu)p.containerMenu, grids.get("Your First Circuit"), infuser.asItem());
            p.closeContainer();
            placeFromBag(p, HEAT, heat);
            placeFromBag(p, INFUSER, infuser);
            start.mark(s, "both machines crafted and placed");
            use(p, HEAT, Direction.SOUTH);
            shift(p, Items.COAL);
            p.closeContainer();
            use(p, INFUSER, Direction.SOUTH);
            shift(p, item("jugcraft:osmium_ingot"));
            shift(p, Items.REDSTONE);
            start.mark(s, "one coal and circuit ingredients loaded");
        });
        test.waitTicks(80);
        test.takeScreenshot("timed_infusing");
        server.waitFor(s -> s.overworld().getBlockEntity(INFUSER) instanceof WorkshopEntity machine
                && machine.getItem(WorkshopEntity.OUTPUT).is(item("jugcraft:basic_circuit")), 300);
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            var heat = (WorkshopEntity)s.overworld().getBlockEntity(HEAT);
            var infuser = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
            var menu = (WorkshopMenu)p.containerMenu;
            menu.clicked(WorkshopEntity.OUTPUT, 0, ContainerInput.QUICK_MOVE, p);
            long balance = heat.energy().getAmount() + infuser.energy().getAmount();
            int ticks = start.mark(s, "circuit collected, " + balance + " JE left");
            if (ticks < 12 * 200 + 200 || balance != 6_000 || !heat.isEmpty() || !infuser.isEmpty()
                    || p.getInventory().countItem(item("jugcraft:basic_circuit")) != 1)
                throw new AssertionError("Unexpected circuit result after " + ticks + " ticks");
        });
        test.waitTicks(6);
        test.takeScreenshot("timed_circuit");
        test.runOnClient(mc -> mc.gui.screen().onClose());
    }

    private static void smeltMetals(ServerPlayer player, Item osmium) {
        var level = player.level();
        var inv = player.getInventory();
        var pos = TABLE.west();
        var placed = inv.removeItem(find(player, Items.FURNACE), 1);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        var furnace = (AbstractFurnaceBlockEntity)level.getBlockEntity(pos);
        furnace.setItem(1, inv.removeItem(find(player, Items.COAL), 2));
        // Advance only the furnace, swapping metals as soon as each batch completes.
        // No invented outputs, extra fuel or two-minute wait on the client.
        int ticks = 0;
        var products = new Item[]{Items.IRON_INGOT, Items.COPPER_INGOT, osmium};
        for (int i = 0; i < products.length; i++) {
            int slot = i + 2;
            var raw = inv.removeItemNoUpdate(slot);
            int expected = raw.getCount();
            furnace.setItem(0, raw);
            while (!furnace.getItem(0).isEmpty() && ticks < 3200) {
                AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
                ticks++;
            }
            var smelted = furnace.removeItemNoUpdate(2);
            if (!smelted.is(products[i]) || smelted.getCount() != expected)
                throw new AssertionError("Two coal did not cover " + expected + " of " + products[i] + " at tick " + ticks);
            inv.setItem(slot, smelted);
        }
        if (!furnace.isEmpty() || inv.getItem(find(player, Items.COAL)).getCount() != 1)
            throw new AssertionError("Keep one coal for heat");
        level.removeBlock(pos, false);
        if (!inv.add(placed)) throw new AssertionError("Recover the furnace");
    }

    private static final BlockPos CABLE = HEAT.south(), CHAMBER = INFUSER.south();

    private static ItemStack take(ServerPlayer player, Item item, int count) {
        var stack = player.getInventory().removeItem(find(player, item), count);
        if (!stack.is(item) || stack.getCount() != count) throw new AssertionError("Missing " + count + " " + item);
        return stack;
    }

    private static void collect(ServerPlayer player, WorkshopEntity machine, Item product, int count) {
        var stack = machine.removeItemNoUpdate(WorkshopEntity.OUTPUT);
        if (!stack.is(product) || stack.getCount() != count || !player.getInventory().add(stack))
            throw new AssertionError("Expected " + count + " " + product + " from " + machine.getBlockPos()
                    + " at " + machine.status());
        machine.setChanged();
    }

    // Advance only the two machines during the long ingredient batches. Use their normal tickers,
    // transfer limits and stored energy. The final automatic delivery runs on real server ticks.
    private static void batch(ServerPlayer player, WorkshopEntity heat, WorkshopEntity infuser,
                              Item input, Item result, int count) {
        var level = player.level();
        infuser.setItem(WorkshopEntity.INPUT, take(player, input, count));
        var source = heat.getBlockState().getTicker(level, Juganism.entityType);
        var processor = infuser.getBlockState().getTicker(level, Juganism.entityType);
        for (int i = 0; i < count * 200 + 10; i++) {
            source.tick(level, HEAT, heat.getBlockState(), heat);
            processor.tick(level, INFUSER, infuser.getBlockState(), infuser);
        }
        collect(player, infuser, result, count);
    }

    private static void smeltSteel(ServerPlayer player, int count) {
        var level = player.level();
        var pos = TABLE.west();
        var kiln = (AbstractFurnaceBlockEntity)level.getBlockEntity(pos);
        kiln.setItem(0, take(player, item("jugcraft:steel_dust"), count));
        kiln.setItem(1, take(player, Items.COAL, 1));
        for (int tick = 0; tick < 1600 && !kiln.getItem(0).isEmpty(); tick++)
            AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), kiln);
        var ingots = kiln.removeItemNoUpdate(2);
        if (!ingots.is(item("jugcraft:steel_ingot")) || ingots.getCount() != count || !player.getInventory().add(ingots))
            throw new AssertionError("Expected " + count + " steel from one coal");
        kiln.setChanged();
    }

    private record Guide(Map<String, Item[]> grids, Map<String, Map<Item, Integer>> kits) {
        void stock(ServerPlayer player, String page) {
            var bag = player.getInventory();
            var circuit = item("jugcraft:basic_circuit");
            var kit = kits.get(page);
            if (kit == null || kit.getOrDefault(circuit, 0) != bag.countItem(circuit))
                throw new AssertionError("Reuse the previous circuit output for " + page);
            kit.forEach((part, count) -> {
                if (part != circuit && !bag.add(new ItemStack(part, count)))
                    throw new AssertionError("Could not pack " + part);
            });
        }
    }

    private static void extendWorkshop(ServerPlayer player, Guide book) {
        var grids = book.grids();
        var level = player.level();
        var bag = player.getInventory();
        var heat = (WorkshopEntity)level.getBlockEntity(HEAT);
        var infuser = (WorkshopEntity)level.getBlockEntity(INFUSER);
        var circuit = item("jugcraft:basic_circuit");
        var osmium = item("jugcraft:osmium_ingot");
        var steelDust = item("jugcraft:steel_dust");
        var enriched = item("jugcraft:enriched_iron");
        var wrench = item("jugcraft:configurator");
        collect(player, infuser, circuit, 1);
        book.stock(player, "Four more circuits");
        heat.setItem(WorkshopEntity.INPUT, take(player, Items.COAL, 14));
        infuser.setItem(WorkshopEntity.FEED, take(player, Items.REDSTONE, 2));
        batch(player, heat, infuser, osmium, circuit, 1);
        infuser.setItem(WorkshopEntity.FEED, take(player, Items.COAL, 14));
        batch(player, heat, infuser, Items.IRON_INGOT, enriched, 7);
        batch(player, heat, infuser, enriched, steelDust, 7);

        var menu = new CraftingMenu(0, bag, ContainerLevelAccess.create(level, TABLE));
        craft(player, menu, furnaceGrid(), Items.FURNACE);
        var pos = TABLE.west();
        take(player, Items.FURNACE, 1);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        smeltSteel(player, 7);

        var chamber = Juganism.Station.CHAMBER.block;
        var cable = Juganism.universalCable;
        craft(player, menu, grids.get("Infusing Steel"), item("jugcraft:steel_casing"));
        craft(player, menu, grids.get("Basic Universal Cable"), cable.asItem());
        craft(player, menu, grids.get("Enrichment Chamber"), chamber.asItem());
        craft(player, menu, grids.get("Start a line"), wrench);
        menu.removed(player);
        take(player, cable.asItem(), 1);
        take(player, chamber.asItem(), 1);
        level.setBlockAndUpdate(CABLE, cable.defaultBlockState());
        level.setBlockAndUpdate(CHAMBER, chamber.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var hand = InteractionHand.MAIN_HAND;
        int slot = find(player, wrench);
        bag.setItem(slot, bag.setSelectedItem(bag.getItem(slot)));
        var hit = new BlockHitResult(Vec3.atCenterOf(CHAMBER), Direction.SOUTH, CHAMBER, false);
        if (UseBlockCallback.EVENT.invoker().interact(player, level, hand, hit) != InteractionResult.SUCCESS)
            throw new AssertionError("Open Configurator on chamber");
    }

    private static void fourMore(ClientGameTestContext test, TestServerContext server, Guide book) {
        server.runOnServer(s -> extendWorkshop(s.getPlayerList().getPlayers().getFirst(), book));
        test.waitTicks(10);
        test.clickScreenButton("Back items Input");
        test.clickScreenButton("Bottom items Output");
        test.clickScreenButton("Auto-eject off");
        test.waitTicks(8);
        test.takeScreenshot("feed_from_chamber");
        test.runOnClient(mc -> mc.gui.screen().onClose());
        test.waitTicks(4);
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            var infuser = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
            var chamber = (WorkshopEntity)s.overworld().getBlockEntity(CHAMBER);
            infuser.setItem(WorkshopEntity.INPUT, take(player, item("jugcraft:osmium_ingot"), 4));
            chamber.setItem(WorkshopEntity.INPUT, take(player, Items.REDSTONE, 1));
        });
        server.runCommand("fill 7 80 11 9 81 12 minecraft:polished_deepslate");
        server.runCommand("tp @p 9.65 82 11.35 145 47");
        test.waitTicks(36);
        test.takeScreenshot("circuit_square");
        test.waitTicks(220);
        server.runOnServer(s -> {
            var infuser = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
            if (infuser.status() != WorkshopEntity.Status.RUNNING) throw new AssertionError("Automatic feed " + infuser.status());
            s.getPlayerList().getPlayers().getFirst().openMenu(infuser);
        });
        test.waitTicks(800);
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            var heat = (WorkshopEntity)s.overworld().getBlockEntity(HEAT);
            var infuser = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
            var chamber = (WorkshopEntity)s.overworld().getBlockEntity(CHAMBER);
            var output = infuser.getItem(WorkshopEntity.OUTPUT);
            long remaining = heat.energy().getAmount() + infuser.energy().getAmount() + chamber.energy().getAmount();
            if (!output.is(item("jugcraft:basic_circuit")) || output.getCount() != 4 || remaining != 30_000L
                    || !chamber.isEmpty() || !heat.isEmpty() || !infuser.getItem(WorkshopEntity.FEED).isEmpty()
                    || !infuser.getItem(WorkshopEntity.INPUT).isEmpty())
                throw new AssertionError("Four circuits for 200,000 JE, got " + output + " with " + remaining + " JE left");
            var bag = player.getInventory();
            if (bag.getItem(find(player, Juganism.universalCable.asItem())).getCount() != 7)
                throw new AssertionError("Seven cables remain");
        });
        test.takeScreenshot("four_circuits");
        test.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,
                WorkshopEntity.OUTPUT, 0, ContainerInput.QUICK_MOVE, mc.player));
        test.waitTicks(6);
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            var infuser = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
            if (!infuser.isEmpty() || player.getInventory().countItem(item("jugcraft:basic_circuit")) != 4)
                throw new AssertionError("Collect the finished batch in one shift-click");
        });
        test.runOnClient(mc -> mc.gui.screen().onClose());
    }

    private static void place(ServerPlayer player, BlockPos pos, Block block) {
        var level = player.level();
        if (!level.isEmptyBlock(pos)) throw new AssertionError("Occupied glass line position " + pos);
        take(player, block.asItem(), 1);
        var state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
    }

    private static void buildGlassLine(ServerPlayer player, Map<String, Item[]> grids) {
        var level = player.level();
        var bag = player.getInventory();
        var infuser = (WorkshopEntity)level.getBlockEntity(INFUSER);
        var heat = (WorkshopEntity)level.getBlockEntity(HEAT);
        var feed = infuser.getItem(WorkshopEntity.FEED);
        if (!feed.is(item("jugcraft:enriched_carbon")) || feed.getCount() != 2)
            throw new AssertionError("The existing chamber should have sent two Enriched Carbon, got " + feed);
        var enriched = item("jugcraft:enriched_iron");
        batch(player, heat, infuser, Items.IRON_INGOT, enriched, 6);
        batch(player, heat, infuser, enriched, item("jugcraft:steel_dust"), 6);
        if (infuser.stored(Infusion.CARBON) != 40) throw new AssertionError("Six steel should leave 40 carbon");
        smeltSteel(player, 6);

        var menu = new CraftingMenu(0, bag, ContainerLevelAccess.create(level, TABLE));
        var chest = new Item[9];
        Arrays.fill(chest, Items.OAK_PLANKS);
        chest[4] = Items.AIR;
        craft(player, menu, chest, Items.CHEST);
        var smelter = Juganism.Station.SMELTER.block;
        var line = Juganism.TRANSPORTERS.getFirst();
        var bin = Juganism.BINS.getFirst();
        craft(player, menu, grids.get("Infusing Steel"), item("jugcraft:steel_casing"));
        craft(player, menu, grids.get("Energized Smelter"), smelter.asItem());
        craft(player, menu, grids.get("Logistical Transporter"), line.asItem());
        craft(player, menu, grids.get("Bins"), bin.asItem());
        menu.removed(player);
        place(player, BIN, bin);
        place(player, SMELTER.below(), line);
        place(player, SMELTER, smelter);
        place(player, SMELTER.above(), line);
        place(player, CHEST, Blocks.CHEST);
        // Behind the original Heat Generator, rise two blocks and run east to the back of the Smelter.
        for (int y = 0; y <= 2; y++) place(player, HEAT.north().above(y), Juganism.universalCable);
        for (int x = 1; x <= 3; x++) place(player, HEAT.north().above(2).east(x), Juganism.universalCable);
        if (bag.countItem(line.asItem()) != 6 || bag.countItem(Juganism.universalCable.asItem()) != 1
                || bag.countItem(item("jugcraft:basic_circuit")) != 0 || bag.countItem(Items.GLASS) != 0
                || bag.countItem(Items.COAL) != 0)
            throw new AssertionError("Expected six spare transporters and one cable after spending all four circuits");

        int slot = find(player, item("jugcraft:configurator"));
        bag.setItem(slot, bag.setSelectedItem(bag.getItem(slot)));
        for (var pos : List.of(SMELTER.above(), SMELTER.below())) {
            // Hit the upper arm from the side. Neither end face is exposed in a vertical stack.
            var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .375, .125), Direction.SOUTH, pos, false);
            var result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            if (!result.consumesAction()) throw new AssertionError("Configure pull from above at " + pos);
        }
        player.openMenu((ChestBlockEntity)level.getBlockEntity(CHEST));
    }

    private static void glassLine(ClientGameTestContext test, TestServerContext server, Guide book) {
        test.waitTicks(5);
        server.runCommand("tp @p 10.5 80 10.75 180 -10");
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            book.stock(player, "Stock the glass line");
            var heat = (WorkshopEntity)s.overworld().getBlockEntity(HEAT);
            var chamber = (WorkshopEntity)s.overworld().getBlockEntity(CHAMBER);
            heat.setItem(WorkshopEntity.INPUT, take(player, Items.COAL, 11));
            chamber.setItem(WorkshopEntity.INPUT, take(player, Items.COAL, 2));
        });
        test.waitTicks(430);
        server.runOnServer(s -> buildGlassLine(s.getPlayerList().getPlayers().getFirst(), book.grids()));
        test.waitTicks(10);
        test.runOnClient(mc -> {
            var menu = mc.player.containerMenu;
            int slot = menu.findSlot(mc.player.getInventory(), mc.player.getInventory().findSlotMatchingItem(
                    new ItemStack(Items.SAND))).orElseThrow();
            mc.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player);
        });
        test.waitTicks(6);
        test.runOnClient(mc -> mc.gui.screen().onClose());
        server.runCommand("fill 7 80 11 9 81 12 minecraft:air");
        server.runCommand("tp @p 11.7 80 14.95 159 -8");
        test.waitTicks(250);
        server.runOnServer(s -> {
            var level = s.overworld();
            var smelter = (WorkshopEntity)level.getBlockEntity(SMELTER);
            var bin = (BinEntity)level.getBlockEntity(BIN);
            if (!((ChestBlockEntity)level.getBlockEntity(CHEST)).isEmpty() || smelter.status() != WorkshopEntity.Status.RUNNING
                    || bin.count() != 1 || !bin.sample().is(Items.GLASS))
                throw new AssertionError("One glass delivered while the second smelts, got " + bin.count() + " and " + smelter.status());
        });
        test.takeScreenshot("glass_line");
        // Show how the spare cables reach the back of the smelter while the second glass is cooking.
        server.runCommand("fill -4 80 6 24 84 6 minecraft:air");
        server.runCommand("fill -4 80 11 24 84 11 minecraft:stone_bricks");
        server.runCommand("fill -4 81 11 24 81 11 minecraft:cut_copper");
        server.runCommand("fill 4 80 1 7 81 3 minecraft:polished_deepslate");
        server.runCommand("tp @p 6.25 82 2.15 -25 18");
        test.waitTicks(36);
        test.takeScreenshot("glass_power");
        test.waitTicks(154);
        server.runOnServer(s -> {
            var level = s.overworld();
            var bin = (BinEntity)level.getBlockEntity(BIN);
            long remaining = 0;
            for (var pos : List.of(HEAT, INFUSER, CHAMBER, SMELTER)) {
                var workshop = (WorkshopEntity)level.getBlockEntity(pos);
                if (!workshop.isEmpty()) throw new AssertionError("Leftover stock at " + pos);
                remaining += workshop.energy().getAmount();
            }
            // 30,000 retained + 11 coal at 16,000 less 2 enrichment, 12 infusion and 2 smelting jobs at 10,000.
            if (remaining != 46_000L || bin.count() != 2 || !bin.sample().is(Items.GLASS))
                throw new AssertionError("Expected two glass and 46,000 JE, got " + bin.count() + " and " + remaining);
        });
        test.runOnClient(mc -> {
            var bin = (BinEntity)mc.level.getBlockEntity(BIN);
            if (bin.count() != 2 || !bin.sample().is(Items.GLASS)) throw new AssertionError("Bin display did not sync");
        });
    }

    private static void type(ClientGameTestContext test, String text) {
        test.runOnClient(mc -> {
            var guide = (HandbookScreen)mc.gui.screen();
            guide.keyPressed(new KeyEvent(InputConstants.KEY_F, InputConstants.KEYCODE_F, InputConstants.MOD_CONTROL));
            if (!(guide.getFocused() instanceof EditBox field)) throw new AssertionError("Search shortcut");
            for (int i = 0; i < text.length(); i++) guide.charTyped(new CharacterEvent(text.charAt(i)));
            if (!field.getValue().equals(text)) throw new AssertionError("Typed " + field.getValue());
        });
        test.waitTicks(4);
    }

    @Override public void runTest(ClientGameTestContext test) {
        boolean timed = Boolean.getBoolean("jugcraft.timedStarter");
        try (var world = test.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            if (timed) s.setSeed("10311012");
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 6 24 84 6 minecraft:stone_bricks");
            server.runCommand("fill -4 81 6 24 81 6 minecraft:cut_copper");
            server.runCommand("setblock 6 80 8 minecraft:crafting_table");
            server.runCommand("tp @p 6.5 80 11.5 180 17");
            test.waitTicks(16);
            server.runCommand("gamemode survival @p");
            test.runOnClient(mc -> mc.gui.setScreen(HandbookScreen.engineering()));
            test.waitTicks(6);
            type(test, "first circuit");
            test.takeScreenshot("guide_circuit");
            type(test, "backfill");
            test.takeScreenshot("guide_backfill");
            type(test, "zzz_no_such_machine");
            test.runOnClient(mc -> {
                var guide = (HandbookScreen)mc.gui.screen();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0));
                if (mc.gui.screen() != guide || guide.getFocused() != null) throw new AssertionError("Clear before closing");
                mc.gui.setScreen(new HandbookScreen());
            });
            test.waitTicks(6);
            type(test, "osmium_ingot");
            test.takeScreenshot("handbook_osmium");
            type(test, "quantum miner");
            test.runOnClient(mc -> {
                var guide = mc.gui.screen();
                String first = guide.getNarrationMessage().getString();
                guide.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0));
                if (first.equals(guide.getNarrationMessage().getString())) throw new AssertionError("Next result");
                guide.keyPressed(new KeyEvent(InputConstants.KEY_UP, 0, 0));
                if (!first.equals(guide.getNarrationMessage().getString())) throw new AssertionError("Previous result");
                guide.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0));
            });
            test.waitTicks(4);
            test.takeScreenshot("handbook_miner");
            var book = test.computeOnClient(mc -> {
                var titles = List.of("Your First Power", "Your First Circuit", "Infusing Steel", "Basic Universal Cable",
                        "Enrichment Chamber", "Start a line", "Energized Smelter", "Logistical Transporter", "Bins");
                var found = new HashMap<String, Item[]>();
                var kits = new HashMap<String, Map<Item, Integer>>();
                var resource = mc.getResourceManager().getResource(Jugcraft.id("handbook/en_us.json")).orElseThrow();
                try (var reader = resource.openAsReader()) {
                    var chapters = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("engineering");
                    for (var chapter : chapters) {
                        for (var node : chapter.getAsJsonObject().getAsJsonArray("pages")) {
                            var page = node.getAsJsonObject();
                            var title = page.get("title").getAsString();
                            if (page.has("packing")) {
                                var kit = new java.util.LinkedHashMap<Item, Integer>();
                                page.getAsJsonObject("packing").entrySet().forEach(row ->
                                        kit.put(item(row.getKey()), row.getValue().getAsInt()));
                                var first = kits.putIfAbsent(title, kit);
                                if (first != null && !first.equals(kit)) throw new AssertionError("Conflicting lists for " + title);
                            }
                            if (!titles.contains(title) || found.containsKey(title)) continue;
                            var grid = page.getAsJsonObject("craft").getAsJsonArray("grid");
                            var ingredients = new Item[9];
                            for (int i = 0; i < 9; i++) ingredients[i] = grid.get(i).isJsonNull()
                                    ? Items.AIR : item(grid.get(i).getAsString());
                            found.put(title, ingredients);
                        }
                    }
                    for (var title : titles) if (!found.containsKey(title)) throw new AssertionError("Missing grid " + title);
                } catch (java.io.IOException error) { throw new AssertionError(error); }
                mc.gui.screen().onClose();
                return new Guide(found, kits);
            });
            var grids = book.grids();
            test.waitTicks(4);
            if (timed) {
                timedCircuit(test, server, grids);
                return;
            }
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var inv = player.getInventory();
                inv.clearContent();
                var osmium = item("jugcraft:osmium_ingot");
                inv.setItem(0, new ItemStack(Items.COBBLESTONE, 24));
                inv.setItem(1, new ItemStack(Items.OAK_PLANKS, 2));
                inv.setItem(2, new ItemStack(Items.RAW_IRON, 7));
                inv.setItem(3, new ItemStack(Items.RAW_COPPER, 2));
                inv.setItem(4, new ItemStack(item("jugcraft:raw_osmium"), 3));
                inv.setItem(5, new ItemStack(Items.REDSTONE, 4));
                inv.setItem(6, new ItemStack(Items.COAL, 3));
                var menu = new CraftingMenu(0, inv, ContainerLevelAccess.create(player.level(), TABLE));
                var furnace = furnaceGrid();
                for (int i = 0; i < 3; i++) craft(player, menu, furnace, Items.FURNACE);
                smeltMetals(player, osmium);
                var heat = Juganism.Station.HEAT.block;
                var infuser = Juganism.Station.INFUSER.block;
                craft(player, menu, grids.get("Your First Power"), heat.asItem());
                craft(player, menu, grids.get("Your First Circuit"), infuser.asItem());
                menu.removed(player);
                inv.removeItem(find(player, heat.asItem()), 1);
                inv.removeItem(find(player, infuser.asItem()), 1);
                player.level().setBlockAndUpdate(HEAT, heat.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                player.level().setBlockAndUpdate(INFUSER, infuser.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                var producer = (WorkshopEntity)player.level().getBlockEntity(HEAT);
                producer.setItem(0, inv.removeItem(find(player, Items.COAL), 1));
                player.openMenu((WorkshopEntity)player.level().getBlockEntity(INFUSER));
            });
            test.waitTicks(12);
            test.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                var menu = (WorkshopMenu)mc.player.containerMenu;
                for (int i : new int[]{4, 5}) mc.gameMode.handleContainerInput(menu.containerId,
                        menu.findSlot(mc.player.getInventory(), i).orElseThrow(), 0, ContainerInput.QUICK_MOVE, mc.player);
            });
            test.waitTicks(90);
            test.takeScreenshot("first_circuit_work");
            test.waitTicks(130);
            server.runOnServer(s -> {
                var producer = (WorkshopEntity)s.overworld().getBlockEntity(HEAT);
                var machine = (WorkshopEntity)s.overworld().getBlockEntity(INFUSER);
                long balance = machine.energy().getAmount() + producer.energy().getAmount();
                if (!machine.getItem(1).is(item("jugcraft:basic_circuit")) || machine.getItem(1).getCount() != 1
                        || balance != 6000) throw new AssertionError("First circuit and power balance " + balance);
            });
            test.takeScreenshot("first_circuit_result");
            test.runOnClient(mc -> mc.gui.screen().onClose());
            test.waitTicks(5);
            fourMore(test, server, book);
            glassLine(test, server, book);
        }
    }
}
