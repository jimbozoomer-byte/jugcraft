package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismLargeGameTests.place;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.factory;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.gas;

/** Partially powered jobs in the optional two-process workshop review. */
public final class WorkshopRestartFixture {
    private static final BlockPos LOCKER = new BlockPos(6, 80, 12);
    private static final BlockPos RACK = new BlockPos(10, 80, 11);
    private static final BlockPos CRYSTALS = new BlockPos(10, 80, 6);
    private static final BlockPos SYNTHESIS = new BlockPos(13, 80, 6);
    private static final int FREQUENCY = 3;

    private WorkshopRestartFixture() {}

    /** Include non-default side roles and equipment data in the two-process save. */
    public static void storeKit(ServerLevel level, WorkshopEntity factory) {
        var ports = factory.ports;
        ports.cycle(WorkshopPorts.Face.TOP);
        ports.power(WorkshopPorts.Face.TOP);
        ports.togglePipe(WorkshopPorts.Face.BOTTOM);
        ports.cycleSignal();
        ports.cycleSignal();
        ports.toggleEject();

        level.setBlockAndUpdate(LOCKER, Blocks.BARREL.defaultBlockState());
        var locker = (Container)level.getBlockEntity(LOCKER);
        var radio = item("walkie_talkie");
        WalkieTalkie.tune(radio, 9, true);
        var bow = item("meka_bow");
        if (!MekaEquipment.Upgrade.ARROW_VELOCITY.change(level, bow, true))
            throw new AssertionError("Fit the velocity unit before storage");
        Chargeable.setEnergy(bow, 1_234_567);
        var card = item("configuration_card");
        ConfigurationCard.configure(card, factory, true);
        locker.setItem(0, radio);
        locker.setItem(1, bow);
        locker.setItem(2, RobitSkin.BI.preview(0));
        locker.setItem(3, card);
        checkKit(level, factory);
    }

    public static void checkKit(ServerLevel level, WorkshopEntity factory) {
        if (!(level.getBlockEntity(LOCKER) instanceof Container locker)) throw new AssertionError("Missing locker");
        var radio = locker.getItem(0);
        var bow = locker.getItem(1);
        var robot = locker.getItem(2);
        if (!WalkieTalkie.powered(radio) || WalkieTalkie.channel(radio) != 9)
            throw new AssertionError("Lost radio channel or power");
        if (!bow.is(item("meka_bow").getItem()) || MekaEquipment.Upgrade.ARROW_VELOCITY.count(bow) != 1
                || Chargeable.energy(bow) != 1_234_567)
            throw new AssertionError("Lost bow charge or velocity upgrade");
        if (!robot.is(Juganism.robit) || RobitSkin.read(robot) != RobitSkin.BI)
            throw new AssertionError("Lost Robit finish");
        var ports = factory.ports;
        if (ports.controls() != 6 || ports.energy(Direction.UP) || ports.pipe(Direction.DOWN)
                || ports.role(Direction.UP) != WorkshopPorts.Role.OUTPUT)
            throw new AssertionError("Lost factory side or redstone settings");
        var copy = new WorkshopEntity(factory.getBlockPos(), factory.getBlockState());
        ConfigurationCard.configure(locker.getItem(3), copy, false);
        if (copy.ports.controls() != ports.controls() || copy.ports.save() != ports.save())
            throw new AssertionError("Saved Configuration Card no longer matches the factory");
    }

    public static void save(ServerLevel level) {
        var owner = level.getServer().getPlayerList().getPlayers().getFirst();
        var array = Juganism.QIO.get(QioBlock.Kind.ARRAY);
        level.setBlockAndUpdate(RACK, array.defaultBlockState());
        level.setBlockAndUpdate(RACK.east(), Juganism.crafter.defaultBlockState());
        var rack = (QioEntity)level.getBlockEntity(RACK);
        var crafter = (CrafterEntity)level.getBlockEntity(RACK.east());
        CrafterCatalog.get(level).advance(level, Integer.MAX_VALUE);
        if (!rack.assign(owner)) throw new AssertionError("Cannot assign private array");
        rack.tune(FREQUENCY);
        if (!rack.install(0, JuganismQioGameTests.drive("base"))
                || QioStorage.get(level).open(rack.channel()).insert(ItemVariant.of(Items.OAK_LOG), 2) != 2
                || !crafter.assign(owner) || !crafter.bind(owner, FREQUENCY)
                || !crafter.enqueue(owner, Items.WOODEN_PICKAXE, 1))
            throw new AssertionError("Cannot start private order");
        crafter.energy.setAmount(8 * 400 + 13);

        var crystals = (SlurryEntity)place(level, CRYSTALS, factory(Juganism.crystallizer, 4), Direction.NORTH);
        crystals.energy().setAmount(9 * 5 * 400 + 19);
        if (insert(crystals.gauge(0), gas("clean_iron_slurry"), 1800) != 1800)
            throw new AssertionError("Supply all nine lanes");

        var synth = (SlurryEntity)place(level, SYNTHESIS, Juganism.largeSynthesizer, Direction.NORTH);
        synth.energy().setAmount(999L * 800_000 + 17);
        insert(synth.gauge(0), gas("antimatter"), 256);
        synth.setItem(2, new ItemStack(Items.COAL, 8));
        synth.tick(level, synth.getBlockState());
        if (synth.accelerate(level, 998) != 998) throw new AssertionError("Prime eight conversions");
    }

    public static void resume(ServerLevel level) {
        var owner = level.getServer().getPlayerList().getPlayers().getFirst();
        var rack = (QioEntity)level.getBlockEntity(RACK);
        var crafter = (CrafterEntity)level.getBlockEntity(RACK.east());
        var order = crafter.active();
        if (!crafter.permits(owner) || crafter.frequency != FREQUENCY || order == null || order.paid() != 8
                || crafter.energy.getAmount() != 13
                || QioStorage.get(level).open(rack.channel()).amount(ItemVariant.of(Items.OAK_LOG)) != 2)
            throw new AssertionError("Expected eight paid ticks and two unspent logs, found " + order);
        CrafterCatalog.get(level).advance(level, Integer.MAX_VALUE);
        crafter.energy.setAmount(29 * 400 + 13);

        var crystals = (SlurryEntity)level.getBlockEntity(CRYSTALS);
        if (crystals.energy().getAmount() != 19) throw new AssertionError("Five ticks per lane");
        crystals.energy().setAmount(9 * 195 * 400 + 19);

        var synth = (SlurryEntity)level.getBlockEntity(SYNTHESIS);
        if (synth.energy().getAmount() != 17 || synth.getItem(2).getCount() != 8 || !synth.getItem(3).isEmpty()
                || !level.getBlockState(SYNTHESIS.above(2).west()).is(Juganism.largeSynthesizer))
            throw new AssertionError("Partial batch or housing lost");
        synth.setItem(2, new ItemStack(Items.COAL, 64));
        synth.energy().setAmount(800_000 + 17);
    }

    public static void finish(ServerLevel level) {
        var rack = (QioEntity)level.getBlockEntity(RACK);
        var crafter = (CrafterEntity)level.getBlockEntity(RACK.east());
        var stock = QioStorage.get(level).open(rack.channel());
        if (crafter.active() != null || crafter.queue.getFirst().status() != CrafterEntity.Status.DONE
                || crafter.energy.getAmount() != 13 || stock.used() != 6
                || stock.amount(ItemVariant.of(Items.WOODEN_PICKAXE)) != 1
                || stock.amount(ItemVariant.of(Items.OAK_PLANKS)) != 3 || stock.amount(ItemVariant.of(Items.STICK)) != 2)
            throw new AssertionError("Expected one pickaxe, three planks and two sticks after 37 ticks. " + crafter.queue);

        var crystals = (SlurryEntity)level.getBlockEntity(CRYSTALS);
        var crystal = JuganismGearGameTests.item("iron_crystal").getItem();
        if (crystals.energy().getAmount() != 19) throw new AssertionError("Wrong nine-lane cost");
        for (int lane = 0; lane < 9; lane++) {
            var output = crystals.getItem(factory(Juganism.crystallizer, 4).output(lane));
            if (!output.is(crystal) || output.getCount() != 1) throw new AssertionError("Crystal lane " + lane);
        }
        var synth = (SlurryEntity)level.getBlockEntity(SYNTHESIS);
        if (synth.energy().getAmount() != 17 || synth.getItem(2).getCount() != 56
                || !synth.getItem(3).is(Items.DIAMOND) || synth.getItem(3).getCount() != 8)
            throw new AssertionError("Only the original eight coal can use paid work");
    }
}
