package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Face;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Role;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;

/** A live view. The client chooses a control, never a position, replacement block or inventory. */
public final class ConfiguratorMenu extends AbstractContainerMenu {
    public static ExtendedMenuType<ConfiguratorMenu, Integer> TYPE;
    public static final int ITEMS = 0, POWER = 6, PIPE = 12, ROTATE = 18, RESET = 19, EJECT = 20, SIGNAL = 21;
    public final WorkshopBlock block;
    private final SimpleContainerData data = new SimpleContainerData(8);
    private final @Nullable WorkshopEntity machine;
    private final Player user;
    private final InteractionHand hand;
    private final ItemStack held;
    private final Direction side;

    static void register() {
        TYPE = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("configurator"),
                new ExtendedMenuType<>((id, inv, type) -> new ConfiguratorMenu(id, inv,
                        Juganism.WORKSHOPS.get(type), null, InteractionHand.MAIN_HAND, Direction.UP),
                        ByteBufCodecs.VAR_INT.cast()));
    }

    static void open(ServerPlayer player, InteractionHand hand, WorkshopEntity machine, Direction side) {
        player.openMenu(new ExtendedMenuProvider<Integer>() {
            @Override public Component getDisplayName() { return machine.getDisplayName(); }
            @Override public Integer getScreenOpeningData(ServerPlayer p) { return Juganism.WORKSHOPS.indexOf(machine.workshop); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return new ConfiguratorMenu(id, inventory, machine.workshop, machine, hand, side);
            }
        });
    }

    private ConfiguratorMenu(int id, Inventory inventory, WorkshopBlock block, @Nullable WorkshopEntity machine,
                             InteractionHand hand, Direction side) {
        super(TYPE, id);
        this.machine = machine;
        this.block = block;
        this.side = side;
        this.hand = hand;
        user = inventory.player;
        held = user.getItemInHand(hand);
        addDataSlots(data);
        refresh();
    }

    private void refresh() {
        if (machine == null) return;
        for (Face face : WorkshopPorts.FACES) data.set(face.ordinal(), machine.ports.get(face));
        data.set(7, machine.ports.controls());
        data.set(6, machine.getBlockState().getValue(HORIZONTAL_FACING).get3DDataValue());
    }

    public int signal() { return data.get(7) & 3; }
    public boolean ejecting() { return (data.get(7) & 4) != 0; }
    public Direction front() { return Direction.from3DDataValue(data.get(6)); }
    public Role role(Face face) { return WorkshopPorts.role(block.station, face, data.get(face.ordinal())); }
    public boolean power(Face face) { return (data.get(face.ordinal()) & WorkshopPorts.POWER_OFF) == 0; }
    public boolean pipe(Face face) { return (data.get(face.ordinal()) & WorkshopPorts.PIPE_OFF) == 0; }
    public boolean hasPipe() { return WorkshopPorts.hasPipe(block.station); }

    @Override public boolean stillValid(Player actor) {
        if (machine == null) return actor.level().isClientSide();
        var pos = machine.getBlockPos();
        return actor == user && actor instanceof ServerPlayer server && !server.hasDisconnected()
                && actor.isAlive() && !actor.isSpectator() && actor.level() == machine.getLevel()
                && actor.getItemInHand(hand) == held && held.getItem() instanceof Transport.Configurator
                && !machine.isRemoved() && actor.level().hasChunkAt(pos) && machine.stillValid(actor)
                && actor.isWithinBlockInteractionRange(pos, 1) && machine.canOpen(actor)
                && Juganism.canModify(actor, actor.level(), pos, side, held);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player actor, int id) {
        if (!(actor instanceof ServerPlayer server) || machine == null || id < ITEMS || id > SIGNAL
                || !stillValid(server)) return false;
        if (id == EJECT) machine.ports.toggleEject();
        else if (id == SIGNAL) machine.ports.cycleSignal();
        else if (id == RESET) machine.ports.reset();
        else if (id == ROTATE) {
            if (!rotate(server.level(), machine)) return false;
        } else {
            var face = WorkshopPorts.FACES.get(id % 6);
            if (id < POWER) machine.ports.cycle(face);
            else if (id < PIPE) machine.ports.power(face);
            else if (hasPipe()) machine.ports.togglePipe(face);
            else return false;
        }
        broadcastChanges();
        return true;
    }

    private boolean rotate(ServerLevel level, WorkshopEntity machine) {
        var pos = machine.getBlockPos();
        var before = machine.getBlockState();
        var after = before.rotate(Rotation.CLOCKWISE_90);
        if (block instanceof PlantingBlock) {
            var top = pos.above();
            var roof = level.getBlockState(top);
            if (!roof.is(block) || roof.getValue(DOUBLE_BLOCK_HALF) != UPPER
                    || roof.getValue(HORIZONTAL_FACING) != before.getValue(HORIZONTAL_FACING)
                    || !ClaimTransfers.allowed(level, pos, top)
                    || !Juganism.canModify(user, level, top, Direction.UP, held)) return false;
            // Keep the two halves in sync before notifying neighbors.
            if (!level.setBlock(top, roof.rotate(Rotation.CLOCKWISE_90), Block.UPDATE_CLIENTS)) return false;
            if (!level.setBlock(pos, after, Block.UPDATE_CLIENTS)) {
                level.setBlock(top, roof, Block.UPDATE_CLIENTS);
                return false;
            }
            level.updateNeighborsAt(top, block);
        } else if (!level.setBlock(pos, after, Block.UPDATE_CLIENTS)) return false;
        machine.ports.invalidate();
        return true;
    }
}
