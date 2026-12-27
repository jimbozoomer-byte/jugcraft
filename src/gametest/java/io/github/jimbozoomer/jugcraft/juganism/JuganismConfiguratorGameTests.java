package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Face;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Role;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.ConfiguratorMenu.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.place;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismConfiguratorGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static ConfiguratorMenu open(GameTestHelper h, ServerPlayer player, WorkshopEntity machine) {
        var pos = machine.getBlockPos();
        player.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        player.setItemInHand(MAIN_HAND, item("configurator"));
        var at = machine.workshop.station == Station.PLANTER ? pos.above() : pos;
        var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false);
        h.assertTrue(UseBlockCallback.EVENT.invoker().interact(player, h.getLevel(), MAIN_HAND, hit)
                == InteractionResult.SUCCESS && player.containerMenu instanceof ConfiguratorMenu, "Configurator opens");
        return (ConfiguratorMenu)player.containerMenu;
    }

    @GameTest(structure = ROOM)
    public void redstoneStopsPaidWorkIncludingOverclock(GameTestHelper h) {
        var machine = place(h, Station.SMELTER, 1);
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        machine.energy().setAmount(10000);
        machine.setItem(0, new ItemStack(Items.SAND));
        machine.tick(level, machine.getBlockState());
        int paid = machine.progress();
        long left = machine.energy().getAmount();
        h.assertTrue(paid > 0 && menu.clickMenuButton(player, SIGNAL) && menu.signal() == 1
                && machine.accelerate(level, 300) == 0, "Power loss before the next regular tick");
        machine.tick(level, machine.getBlockState());
        h.assertTrue(machine.status() == WorkshopEntity.Status.PAUSED && machine.progress() == paid
                && machine.energy().getAmount() == left, "Pause without spending or resetting");
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        machine.tick(level, machine.getBlockState());
        h.assertTrue(machine.progress() == paid + 1 && machine.energy().getAmount() < left, "Resume on high");
        menu.clickMenuButton(player, SIGNAL);
        machine.tick(level, machine.getBlockState());
        h.assertTrue(machine.status() == WorkshopEntity.Status.PAUSED && machine.progress() == paid + 1, "Stop on high");
        level.removeBlock(pos.east(), false);
        machine.tick(level, machine.getBlockState());
        h.assertTrue(machine.progress() == paid + 2, "Resume on low");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 90)
    public void ejectsOnAlternatingSidesAndHonorsTheNetworkRate(GameTestHelper h) {
        var machine = place(h, Station.SMELTER, 0);
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        level.setBlockAndUpdate(pos.south(), Juganism.TRANSPORTERS.getFirst().defaultBlockState());
        level.setBlockAndUpdate(pos.south(2), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
        var chest = (BarrelBlockEntity)level.getBlockEntity(pos.south(2));
        var below = (BarrelBlockEntity)level.getBlockEntity(pos.below());
        for (int i = 0; i < below.getContainerSize(); i++) below.setItem(i, new ItemStack(Items.DIRT, 64));
        machine.setItem(1, new ItemStack(Items.GLASS, 8));
        level.setBlockAndUpdate(pos.west(2).below(), Blocks.STONE.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(pos.west(2)));
        h.assertTrue(menu.clickMenuButton(player, ITEMS) && menu.role(Face.FRONT) == Role.OUTPUT,
                "New output in addition to the bottom");
        h.runAfterDelay(12, () -> {
            h.assertTrue(machine.getItem(1).getCount() == 8, "Manual by default");
            h.assertTrue(menu.clickMenuButton(player, EJECT) && menu.clickMenuButton(player, SIGNAL), "Eject on high");
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(machine.getItem(1).getCount() == 8, "Redstone pauses delivery too");
            level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(chest.getItem(0).getCount() == 1 && machine.getItem(1).getCount() == 7,
                    "One attempt per half second, one item per basic transporter, blocked side retains stock");
            below.clearContent();
        });
        h.runAfterDelay(68, () -> {
            h.assertTrue(machine.getItem(1).isEmpty() && below.getItem(0).getCount() == 6
                    && chest.getItem(0).getCount() == 2, "Remaining stack sent exactly once");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void everyStationRetainsItsOriginalDefaults(GameTestHelper h) {
        for (var block : Juganism.WORKSHOPS) {
            var machine = new WorkshopEntity(h.absolutePos(net.minecraft.core.BlockPos.ZERO), block.defaultBlockState());
            for (var face : WorkshopPorts.FACES) {
                var side = face.world(Direction.NORTH);
                var slots = machine.getSlotsForFace(side);
                h.assertTrue(machine.ports.energy(side) && machine.ports.pipe(side), "Open by default");
                if (side == Direction.DOWN) h.assertTrue(slots == block.outputs, "Bottom output");
                else if (side == Direction.UP || !block.station.usesFeed()) h.assertTrue(slots == block.inputs, "Main slots");
                else h.assertTrue(slots.length == (block.station == Station.PRESSER ? 2 : 1)
                        && slots[0] == WorkshopEntity.FEED, "Supplementary feed");
                for (var front : Direction.Plane.HORIZONTAL)
                    h.assertTrue(Face.relative(face.world(front), front) == face, "Relative orientation");
                machine.ports.cycle(face);
                h.assertTrue(machine.getSlotsForFace(side) != slots, "Role changes access");
            }
            machine.ports.load(0);
            h.assertTrue(machine.ports.save() == 0, "Unconfigured save");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void actualItemTransferAndRotation(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var machine = place(h, Station.SMELTER, 0);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        var ore = ItemVariant.of(Items.RAW_IRON);
        var iron = ItemVariant.of(Items.IRON_INGOT);
        var side = Direction.WEST;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(ItemStorage.SIDED.find(level, pos, side).insert(ore, 3, tx) == 3, "Side accepts ore");
            tx.commit();
        }
        machine.setItem(1, new ItemStack(Items.IRON_INGOT, 5));
        machine.energy().setAmount(800);
        var left = Face.LEFT.ordinal();
        h.assertTrue(menu.clickMenuButton(player, left) && menu.role(Face.LEFT) == Role.OUTPUT, "Input to output");
        try (var tx = Transaction.openOuter()) {
            var output = ItemStorage.SIDED.find(level, pos, side);
            h.assertTrue(output.insert(ore, 1, tx) == 0 && output.extract(ore, 1, tx) == 0
                    && output.extract(iron, 2, tx) == 2, "Extract results only");
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, left) && machine.getSlotsForFace(side).length == 0, "Off");
        h.assertTrue(menu.clickMenuButton(player, POWER + left) && EnergyStorage.SIDED.find(level, pos, side) == null,
                "No JE at this face");
        h.assertTrue(menu.clickMenuButton(player, ROTATE) && menu.front() == Direction.WEST, "Rotate");
        h.assertTrue(EnergyStorage.SIDED.find(level, pos, Direction.NORTH) == null
                && EnergyStorage.SIDED.find(level, pos, side) != null && machine.getSlotsForFace(Direction.NORTH).length == 0,
                "Both settings follow the front");
        h.assertTrue(menu.clickMenuButton(player, RESET) && machine.ports.save() == 0 && menu.front() == Direction.WEST
                && machine.energy().getAmount() == 800 && machine.getItem(0).getCount() == 3
                && machine.getItem(1).getCount() == 3, "Reset only the connections");
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 22)
                && !menu.clickMenuButton(player, PIPE), "Reject invalid and unsupported actions");
        player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!menu.clickMenuButton(player, POWER) && machine.ports.save() == 0, "Held tool required");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sawmillSeparatesBothProductsOnEveryLane(GameTestHelper h) {
        var machine = place(h, Station.SAWMILL, 4);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        int left = ITEMS + Face.LEFT.ordinal(), bottom = ITEMS + Face.BOTTOM.ordinal();
        h.assertTrue(menu.clickMenuButton(player, left) && menu.role(Face.LEFT) == Role.OUTPUT,
                "Existing combined output stays available");
        var previous = ItemStorage.SIDED.find(level, pos, Direction.WEST);
        h.assertTrue(menu.clickMenuButton(player, left) && menu.role(Face.LEFT) == Role.PRIMARY
                && menu.clickMenuButton(player, bottom) && menu.clickMenuButton(player, bottom)
                && menu.role(Face.BOTTOM) == Role.BYPRODUCT, "Choose separate exits");
        var main = ItemStorage.SIDED.find(level, pos, Direction.WEST);
        var extra = ItemStorage.SIDED.find(level, pos, Direction.DOWN);
        int lanes = machine.workshop.lanes;
        for (int i = 0; i < lanes; i++) {
            int slot = machine.outputSlot(i);
            machine.setItem(slot, new ItemStack(Items.OAK_PLANKS, 2));
            machine.setItem(slot + 1, new ItemStack(Items.STICK));
            h.assertTrue(machine.getSlotsForFace(Direction.WEST)[i] == slot
                    && machine.getSlotsForFace(Direction.DOWN)[i] == slot + 1, "Route the correct slots on lane " + i);
        }
        var sticks = ItemVariant.of(Items.STICK);
        var planks = ItemVariant.of(Items.OAK_PLANKS);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(previous.extract(sticks, 64, tx) == 0 && main.extract(sticks, 64, tx) == 0
                    && extra.extract(planks, 64, tx) == 0, "Restrict previously fetched ports as well as new ones");
            h.assertTrue(main.extract(planks, 64, tx) == lanes * 2 && extra.extract(sticks, 64, tx) == lanes,
                    "Collect each product across all nine lanes");
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, ROTATE) && machine.ports.role(Direction.NORTH) == Role.PRIMARY
                && machine.ports.role(Direction.DOWN) == Role.BYPRODUCT, "Main exit rotates with its relative side");
        var card = item("configuration_card");
        ConfigurationCard.configure(card, machine, true);
        var otherPos = pos.east(2);
        level.setBlockAndUpdate(otherPos, Station.SAWMILL.block.defaultBlockState());
        var other = (WorkshopEntity)level.getBlockEntity(otherPos);
        ConfigurationCard.configure(card, other, false);
        h.assertTrue(other.ports.role(Direction.EAST) == Role.PRIMARY && other.getSlotsForFace(Direction.EAST).length == 1
                && other.ports.role(Direction.DOWN) == Role.BYPRODUCT && other.getSlotsForFace(Direction.DOWN)[0] == 2,
                "Card keeps relative exits on a differently oriented, single-lane sawmill");
        int packed = machine.ports.save();
        h.assertTrue(menu.clickMenuButton(player, RESET) && machine.getSlotsForFace(Direction.DOWN).length == 2 * lanes,
                "Defaults restore the original combined bottom");
        machine.ports.load(packed);
        h.assertTrue(machine.ports.role(Direction.NORTH) == Role.PRIMARY && machine.ports.role(Direction.DOWN) == Role.BYPRODUCT,
                "Packed settings restore both exits");
        machine.ports.load(6 << (5 * Face.BOTTOM.ordinal()));
        h.assertTrue(machine.ports.role(Direction.DOWN) == Role.CLOSED, "Legacy closed face remains closed");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 65)
    public void planterSeparatesRoofHarvestFromSeedReturn(GameTestHelper h) {
        var machine = place(h, Station.PLANTER, 4);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        level.setBlockAndUpdate(pos.above(2), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
        var crops = (BarrelBlockEntity)level.getBlockEntity(pos.above(2));
        var seeds = (BarrelBlockEntity)level.getBlockEntity(pos.below());
        for (int i = 0; i < seeds.getContainerSize(); i++) seeds.setItem(i, new ItemStack(Items.DIRT, 64));
        int top = ITEMS + Face.TOP.ordinal(), bottom = ITEMS + Face.BOTTOM.ordinal();
        h.assertTrue(menu.clickMenuButton(player, top) && menu.clickMenuButton(player, top)
                && menu.role(Face.TOP) == Role.PRIMARY && menu.clickMenuButton(player, bottom)
                && menu.clickMenuButton(player, bottom) && menu.role(Face.BOTTOM) == Role.BYPRODUCT
                && menu.clickMenuButton(player, EJECT), "Send crops up and seeds down");
        int output = machine.outputSlot(machine.workshop.lanes - 1);
        machine.setItem(output, new ItemStack(Items.WHEAT, 7));
        machine.setItem(output + 1, new ItemStack(Items.WHEAT_SEEDS, 11));
        h.runAfterDelay(23, () -> {
            h.assertTrue(crops.countItem(Items.WHEAT) == 7 && crops.countItem(Items.WHEAT_SEEDS) == 0
                    && machine.getItem(output).isEmpty() && machine.getItem(output + 1).getCount() == 11,
                    "Full seed storage keeps seeds inside without contaminating the harvest");
            seeds.clearContent();
        });
        h.runAfterDelay(46, () -> {
            h.assertTrue(seeds.countItem(Items.WHEAT_SEEDS) == 11 && seeds.countItem(Items.WHEAT) == 0
                    && machine.getItem(output + 1).isEmpty() && crops.countItem(Items.WHEAT) == 7,
                    "Return seeds exactly once when the lower barrel accepts them");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void generatorAndPipeRespectDisabledSides(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var machine = place(h, Station.BIO, 0);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        var side = Direction.SOUTH;
        level.setBlockAndUpdate(pos.south(), Station.SMELTER.block.defaultBlockState());
        var receiver = (WorkshopEntity)level.getBlockEntity(pos.south());
        machine.energy().setAmount(450);
        h.assertTrue(FluidStorage.SIDED.find(level, pos, side) != null && menu.clickMenuButton(player, PIPE)
                && FluidStorage.SIDED.find(level, pos, side) == null, "Close fuel");
        h.assertTrue(menu.clickMenuButton(player, POWER), "Stop JE");
        machine.tick(level, machine.getBlockState());
        h.assertTrue(receiver.energy().getAmount() == 0 && machine.energy().getAmount() == 450, "No active push");
        h.assertTrue(menu.clickMenuButton(player, ROTATE) && !menu.pipe(Face.FRONT)
                && FluidStorage.SIDED.find(level, pos, side) != null, "Changed pipe direction");
        machine.tick(level, machine.getBlockState());
        h.assertTrue(receiver.energy().getAmount() == 450 && machine.energy().getAmount() == 0, "Push on open side");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void planterEjectsAboveItsRoof(GameTestHelper h) {
        var machine = place(h, Station.PLANTER, 1);
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var target = machine.getBlockPos().above(2);
        level.setBlockAndUpdate(target, Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity)level.getBlockEntity(target);
        for (int i = 0; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.DIRT, 64));
        int output = machine.workshop.outputs[0];
        machine.setItem(output, new ItemStack(Items.WHEAT, 7));
        h.assertTrue(menu.clickMenuButton(player, ITEMS + Face.TOP.ordinal()) && menu.role(Face.TOP) == Role.OUTPUT
                && menu.clickMenuButton(player, EJECT), "Enable automatic output through the roof");
        h.runAfterDelay(22, () -> {
            h.assertTrue(machine.getItem(output).getCount() == 7, "A full barrel leaves the harvest in the planter");
            barrel.clearContent();
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(machine.getItem(output).isEmpty() && barrel.countItem(Items.WHEAT) == 7,
                    "Produce moves once from the base to the barrel above the roof");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void planterRoofCanSetLowerPorts(GameTestHelper h) {
        var machine = place(h, Station.PLANTER, 1);
        var player = TestPlayers.survivor(h);
        var menu = open(h, player, machine);
        var level = h.getLevel();
        var pos = machine.getBlockPos();
        h.assertTrue(menu.clickMenuButton(player, PIPE) && menu.clickMenuButton(player, ROTATE)
                && FluidStorage.SIDED.find(level, pos, Direction.WEST) == null
                && FluidStorage.SIDED.find(level, pos, Direction.NORTH) != null, "Gas feed follows rotation");
        h.assertTrue(level.getBlockState(pos.above()).getValue(HORIZONTAL_FACING) == Direction.WEST
                && level.getBlockEntity(pos) == machine && level.getBlockEntity(pos.above()) == null,
                "Matching roof, no second inventory");
        player.snapTo(Vec3.atBottomCenterOf(pos.south(14)));
        h.assertTrue(!menu.clickMenuButton(player, RESET), "Range check");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void cardsAndTierInstallersKeepRelativeRoles(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var machine = place(h, Station.PRESSER, 0);
        var menu = open(h, player, machine);
        var pos = machine.getBlockPos();
        h.assertTrue(menu.clickMenuButton(player, 0) && menu.clickMenuButton(player, 1)
                && menu.clickMenuButton(player, 1) && menu.clickMenuButton(player, POWER + Face.TOP.ordinal()),
                "Split two auxiliary feeds");
        h.assertTrue(machine.getSlotsForFace(Direction.SOUTH)[0] == 2 && machine.getSlotsForFace(Direction.WEST)[0] == 3,
                "Only selected ingredient");
        menu.clickMenuButton(player, EJECT);
        menu.clickMenuButton(player, SIGNAL);
        var level = h.getLevel();
        var kit = (TierInstaller)Juganism.INSTALLERS.getFirst();
        h.assertTrue(kit.install(new ItemStack(kit), player, level, pos, Direction.UP) == InteractionResult.SUCCESS,
                "Upgrade to three lanes");
        var factory = (WorkshopEntity)level.getBlockEntity(pos);
        h.assertTrue(!menu.clickMenuButton(player, RESET) && factory.ports.save() != 0
                && factory.ports.controls() == 5 && !factory.ports.energy(Direction.UP) && factory.getSlotsForFace(Direction.WEST)[0] == 3,
                "Upgrade preserves ports, old menu loses access");
        factory.toggleSort();
        factory.setItem(0, new ItemStack(Items.REDSTONE, 7));
        factory.energy().setAmount(9999);
        var card = item("configuration_card");
        ConfigurationCard.configure(card, factory, true);
        level.setBlockAndUpdate(pos.east(), Station.PRESSER.tier(4).defaultBlockState());
        var other = (WorkshopEntity)level.getBlockEntity(pos.east());
        ConfigurationCard.configure(card, other, false);
        h.assertTrue(!other.autoSort() && other.ports.controls() == 5 && other.ports.save() == factory.ports.save()
                && other.getSlotsForFace(Direction.EAST)[0] == 3 && other.getItem(0).isEmpty()
                && other.energy().getAmount() == 0, "Only settings cross tiers");
        var wrong = place(h, Station.CHAMBER, 1);
        ConfigurationCard.configure(card, wrong, false);
        h.assertTrue(wrong.ports.save() == 0 && wrong.autoSort(), "No mutation on incompatible target");
        h.assertTrue(!wrong.ports.apply(List.of(1, 0, 0, 0, 0, 7, 0))
                && !wrong.ports.apply(List.of(1, 0, 0, 0, 0, 3, 0)) && wrong.ports.save() == 0, "Invalid card is atomic");
        card.set(Juganism.configData, new ConfigurationCard.Settings("factory", List.of(), List.of(), 1));
        ConfigurationCard.configure(card, other, false);
        h.assertTrue(other.autoSort() && other.ports.save() != 0, "Legacy cards only set sorting");
        h.succeed();
    }
}
