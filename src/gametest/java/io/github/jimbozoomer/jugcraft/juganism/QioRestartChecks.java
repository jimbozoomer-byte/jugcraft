package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.authlib.GameProfile;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Opt-in workshop restart review. The host and a separate ranch use the same channel number. */
final class QioRestartChecks {
    private static final BlockPos RACK = new BlockPos(4, 90, 5);
    private static final BlockPos BUS = new BlockPos(7, 90, 5);
    private static final BlockPos PIPE = BUS.south();
    private static final UUID OWNER = UUID.fromString("badc59e8-10cb-4e38-9df6-01e0dcf83278");
    private static final int CHANNEL = 13, HANDSET_SLOT = 23;
    private static final String LABEL = "East Foundry";
    private static final ItemVariant PLAIN = ItemVariant.of(Items.IRON_INGOT);
    private static final ItemVariant BATCH = batch();

    private static ItemVariant batch() {
        var stack = new ItemStack(Items.IRON_INGOT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Ranch hardware"));
        return ItemVariant.of(stack);
    }

    static void save(ServerLevel level) {
        var owner = FakePlayer.get(level, new GameProfile(OWNER, "RanchOwner"));
        level.setBlockAndUpdate(RACK, Juganism.QIO.get(Kind.ARRAY).defaultBlockState());
        level.setBlockAndUpdate(BUS, Juganism.QIO.get(Kind.EXPORT).defaultBlockState());
        var rack = (QioEntity)level.getBlockEntity(RACK);
        var bus = (QioEntity)level.getBlockEntity(BUS);
        if (!rack.assign(owner) || !bus.assign(owner)) throw new AssertionError("Assign ranch QIO devices");
        rack.tune(CHANNEL);
        bus.tune(CHANNEL);
        if (!rack.install(0, JuganismQioGameTests.drive("base"))) throw new AssertionError("Install ranch drive");
        var stock = QioStorage.get(level).open(rack.channel());
        if (stock.insert(PLAIN, 19) != 19 || stock.insert(BATCH, 101) != 101)
            throw new AssertionError("Stock plain and named iron");

        level.setBlockAndUpdate(PIPE.west(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(PIPE.east(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(PIPE, Juganism.TRANSPORTERS.getLast().defaultBlockState());
        bus.copyFilter(BATCH.toStack());
        bus.toggleRoundRobin();
        // One delivery inside a single server callback. No ticking window before the pause.
        bus.toggle();
        if (!bus.update(level)) throw new AssertionError("Ranch QIO offline");
        bus.toggle();
        nameHostChannel(level);
        verify(level, false);
    }

    private static void nameHostChannel(ServerLevel level) {
        var host = level.getServer().getPlayerList().getPlayers().getFirst();
        var inventory = host.getInventory();
        if (!inventory.getItem(HANDSET_SLOT).isEmpty()) throw new AssertionError("Host handset slot occupied");
        var previous = host.getOffhandItem();
        host.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Juganism.portableDashboard));
        try {
            Juganism.portableDashboard.use(level, host, InteractionHand.OFF_HAND);
            if (!(host.containerMenu instanceof QioMenu menu) || !menu.clickMenuButton(host, QioMenu.TUNE + CHANNEL)
                    || menu.drives() != 0 || menu.used() != 0
                    || !QioFrequencies.rename(host, new QioFrequencies.Rename(menu.containerId, CHANNEL, LABEL)))
                throw new AssertionError("Name the host's empty private channel");
        } finally {
            host.closeContainer();
            var handset = host.getOffhandItem();
            host.setItemInHand(InteractionHand.OFF_HAND, previous);
            inventory.setItem(HANDSET_SLOT, handset);
        }
    }

    static void resume(ServerLevel level) {
        verify(level, false).toggle(); // Leave delivery to normal scheduled ticks in the reopened world.
    }

    static void finish(ServerLevel level) {
        verify(level, true);
    }

    private static QioEntity verify(ServerLevel level, boolean finished) {
        var host = level.getServer().getPlayerList().getPlayers().getFirst();
        var handset = host.getInventory().getItem(HANDSET_SLOT);
        if (!handset.is(Juganism.portableDashboard) || handset.getOrDefault(Juganism.qioFrequency, 0) != CHANNEL
                || !LABEL.equals(QioFrequencies.label(host, CHANNEL))
                || QioStorage.get(level).open(new QioStorage.Channel(host.getUUID(), CHANNEL)).size() != 0)
            throw new AssertionError("Restore portable tuning, player label and private drive access");

        var channel = new QioStorage.Channel(OWNER, CHANNEL);
        if (!(level.getBlockEntity(RACK) instanceof QioEntity rack) || !channel.equals(rack.channel())
                || !(level.getBlockEntity(BUS) instanceof QioEntity bus) || !channel.equals(bus.channel())
                || !bus.roundRobin() || bus.running() != finished || !bus.filter().equals(BATCH))
            throw new AssertionError("Ranch exporter lost its private channel, sample, pause or rotation");
        var stock = QioStorage.get(level).open(channel);
        int remaining = finished ? 0 : 37;
        if (stock.size() != 1 || stock.amount(PLAIN) != 19 || stock.amount(BATCH) != remaining
                || stock.used() != 19 + remaining)
            throw new AssertionError("Ranch ledger has " + stock.used() + " items, " + stock.amount(BATCH) + " named");
        int west = delivered(level, PIPE.west()), east = delivered(level, PIPE.east());
        if (Math.max(west, east) != 64 || Math.min(west, east) != 37 - remaining)
            throw new AssertionError("Expected the next barrel after restart, got " + west + " west and " + east + " east");
        return bus;
    }

    private static int delivered(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Container barrel)) throw new AssertionError("Missing barrel at " + pos);
        int count = 0;
        for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
            var stack = barrel.getItem(slot);
            if (stack.isEmpty()) continue;
            if (!BATCH.equals(ItemVariant.of(stack))) throw new AssertionError("Unexpected cargo " + stack);
            count += stack.getCount();
        }
        return count;
    }
}
