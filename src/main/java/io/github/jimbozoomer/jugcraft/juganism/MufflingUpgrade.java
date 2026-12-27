package io.github.jimbozoomer.jugcraft.juganism;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One adjustment per click. Storing the count on the block keeps idle alarms free of tickers. */
public final class MufflingUpgrade extends Item {
    public static final int LIMIT = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("muffling", 0, LIMIT);

    MufflingUpgrade(Properties properties) { super(properties); }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("Use on a running machine, Teleporter or Industrial Alarm. Four silence it."));
        tooltip.accept(Component.literal("Sneak and use with an empty hand to recover one."));
    }

    static float volume(BlockState state) {
        return (LIMIT - state.getValue(LEVEL)) / (float)LIMIT;
    }

    static InteractionResult change(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        var state = level.getBlockState(pos);
        if (player.isSpectator() || !state.hasProperty(LEVEL)
                || !Juganism.canModify(server, level, pos, Direction.UP, stack)
                || (state.is(Juganism.teleporter) && (!(level.getBlockEntity(pos) instanceof TeleporterEntity gate)
                || !gate.assign(server)))) return InteractionResult.FAIL;
        boolean take = stack.isEmpty();
        int count = state.getValue(LEVEL) + (take ? -1 : 1);
        if (count < 0 || count > LIMIT || !level.setBlock(pos, state.setValue(LEVEL, count), Block.UPDATE_CLIENTS))
            return InteractionResult.FAIL;
        if (take) player.getInventory().placeItemBackInInventory(new ItemStack(Juganism.mufflingUpgrade), net.minecraft.util.Prediction.SERVER_ONLY);
        else stack.consume(1, player);
        server.sendOverlayMessage(Component.literal(count == LIMIT ? "Silent" : "Volume " + (LIMIT - count) * 25 + "%"));
        return InteractionResult.SUCCESS;
    }

    static void drop(BlockState state, ServerLevel level, BlockPos pos) {
        int count = state.getValue(LEVEL);
        if (count > 0 && !level.getBlockState(pos).is(state.getBlock()))
            Block.popResource(level, pos, new ItemStack(Juganism.mufflingUpgrade, count));
    }
}
