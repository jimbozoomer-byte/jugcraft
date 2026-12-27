package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Supplied workshop machines already synchronize RUNNING via LIT. Keep their volume
 * on the block so it follows tier upgrades without another menu, ticker or packet. */
public final class WorkshopMotor extends WorkshopBlock {
    private static final EnumMap<Station, SoundEvent> SOUNDS = new EnumMap<>(Station.class);
    public final SoundEvent loop;

    static WorkshopBlock create(Properties settings, Station station, int tier) {
        return switch (station) {
            case HEAT, BIO, GAS, INFUSER, CHAMBER, SMELTER, CRUSHER, PURIFIER, COMPRESSOR, INJECTOR, COMBINER, SAWMILL ->
                    new WorkshopMotor(settings, station, tier);
            case PLANTER -> new PlantingBlock(settings, tier);
            default -> new WorkshopBlock(settings, station, tier);
        };
    }

    private WorkshopMotor(Properties settings, Station station, int tier) {
        super(settings, station, tier);
        loop = SOUNDS.computeIfAbsent(station, key -> {
            var id = Jugcraft.id("juganism." + key.id);
            return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, 10));
        });
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MufflingUpgrade.LEVEL);
    }

    public static float volume(BlockState state) { return MufflingUpgrade.volume(state); }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Juganism.mufflingUpgrade)) return adjust(level, pos, player, stack);
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && state.getValue(MufflingUpgrade.LEVEL) > 0)
            return adjust(level, pos, player, ItemStack.EMPTY);
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    private static InteractionResult adjust(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (level instanceof ServerLevel && (!(level.getBlockEntity(pos) instanceof WorkshopEntity node)
                || !node.stillValid(player) || !node.canOpen(player))) return InteractionResult.FAIL;
        return MufflingUpgrade.change(level, pos, player, stack);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        // A Tier Installer copies all shared properties to the replacement factory.
        if (!(level.getBlockState(pos).getBlock() instanceof WorkshopMotor next && next.station == station))
            MufflingUpgrade.drop(state, level, pos);
    }
}
