package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Menus can be hung anywhere. Only the actual residents can take payment. */
public final class TavernFittings {
    private TavernFittings() {}

    public static final class Board extends FacingDecorationBlock {
        private final boolean bakery;
        public Board(Properties p,double[] box,boolean bakery) {
            super(p,box);
            this.bakery=bakery;
        }

        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer player && RateGate.allow(player,"pub_board",10)) {
                TownShops.Shop shop=TownShops.get().shop(bakery?"bakery_counter":"tavern_supper");
                if (shop==null) return InteractionResult.PASS;
                player.sendSystemMessage(bakery
                    ? Component.translatable("kettle.jugcraft.bakery",TownRoutine.clock(shop.opens()),TownRoutine.clock(shop.closes()))
                    : Component.translatable("kettle.jugcraft.supper"));
                for (var offer:shop.sellsIn(TownDecor.theme()))
                    player.sendSystemMessage(Component.translatable("kettle.jugcraft.line",
                            offer.count(),offer.stack().getHoverName(),offer.price()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Bell extends FacingDecorationBlock {
        public Bell(Properties p,double[] box) { super(p,box); }

        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer player && !player.isSpectator() && RateGate.allow(player,"pub_bell",12))
                level.playSound(null,pos,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.55f,1.6f);
            return InteractionResult.SUCCESS;
        }
    }
}
