package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.town.WesternDistrict;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A painted slalom pennant. A builder can change its number with an empty hand. */
public final class LanternHillFlags extends FacingDecorationBlock {
    private static final IntegerProperty NUMBER = IntegerProperty.create("number", 1, 6);

    private LanternHillFlags(Properties properties) {
        super(properties.noCollision(), new double[]{1, 0, 6, 15, 16, 10});
        registerDefaultState(defaultBlockState().setValue(NUMBER, 1));
    }

    public static void register() {
        LanternHillFittings.fitting("lantern_hill_slalom_flag", Blocks.SPRUCE_PLANKS,
                LanternHillFlags::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
        LanternHillFittings.fitting("tarred_tow_rope", Blocks.SPRUCE_PLANKS,
                TarredRope::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
    }

    /** One continuous strand can stay level or rise a half or a whole block per section. */
    private static final class TarredRope extends FacingDecorationBlock {
        static final IntegerProperty RISE=IntegerProperty.create("rise",0,3);
        static final BooleanProperty HIGH=BooleanProperty.create("high");
        TarredRope(Properties properties) {
            super(properties.noCollision(), new double[]{6,2,0,10,14,16});
            registerDefaultState(defaultBlockState().setValue(RISE,0).setValue(HIGH,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(RISE,HIGH);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit) {
            if(level instanceof ServerLevel server && player.mayBuild() && !WesternDistrict.protects(server,at)) {
                level.setBlockAndUpdate(at, player.isShiftKeyDown()?state.cycle(HIGH):state.cycle(RISE));
            }
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NUMBER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos at, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player.mayBuild() && !WesternDistrict.protects(server, at)) {
            level.setBlockAndUpdate(at, state.cycle(NUMBER));
        }
        return InteractionResult.SUCCESS;
    }
}

