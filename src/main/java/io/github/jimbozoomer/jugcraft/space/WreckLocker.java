package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A copy of the lost tow manifest for each visiting pilot. */
final class WreckLocker extends Block {
    WreckLocker(Properties p){super(p);}
    static BlockPos site(BlockPos c){return c.offset(-47,1,3);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                && Authority.mayChange(w,p,pos)){
            var c=DriftHarbor.center(w.getSeed(),pos);
            if(!w.dimension().equals(Spaceflight.BELT) || !site(c).equals(pos)){
                p.sendOverlayMessage(Component.translatable("drift.jugcraft.replica"));
            }else{
                var ledger=GuildLedger.of(w);
                String key="tow_manifest/"+c.asLong()+"/"+p.getUUID();
                if(ledger.flags(key)==0){
                    ledger.add(key,1);
                    Milkglass.give(p,new ItemStack(DriftBelt.TALLY));
                    p.sendSystemMessage(Component.translatable("drift.jugcraft.found"));
                }else p.sendOverlayMessage(Component.translatable("drift.jugcraft.logged"));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
