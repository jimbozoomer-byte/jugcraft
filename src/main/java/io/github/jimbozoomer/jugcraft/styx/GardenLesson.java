package io.github.jimbozoomer.jugcraft.styx;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.spirits.StolasRegard;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.MentorOpenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Field work shares the existing gift, plant growth rules and personal observation record. */
public final class GardenLesson {
    private GardenLesson() {}

    static void open(ServerPlayer player) {
        if (!RateGate.allow(player,"town_mentor",10)) return;
        StolasRegard.hint(player).forEach(player::sendSystemMessage);
        if (ServerPlayNetworking.canSend(player,MentorOpenPayload.TYPE))
            ServerPlayNetworking.send(player,new MentorOpenPayload("night_garden"));
    }

    public static final class Lectern extends FacingDecorationBlock {
        public Lectern(Properties p,double[] box) { super(p,box); }

        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer player) open(player);
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Reader extends FacingDecorationBlock {
        public Reader(Properties p,double[] box) { super(p,box); }

        public static Component read(Level world,BlockPos pos,BlockState reader) {
            BlockPos plant=pos.relative(reader.getValue(FACING).getOpposite());
            if (world.hasChunkAt(plant)) {
                BlockState s=world.getBlockState(plant);
                if (s.getBlock() instanceof StyxFlowerBlock) {
                    int stage=s.getValue(StyxFlowerBlock.AGE);
                    int light=world.getRawBrightness(plant,0);
                    Component name=s.getBlock().getName();
                    return stage<2
                        ? Component.translatable("vesper.jugcraft.growing",name,stage+1,light)
                        : Component.translatable("vesper.jugcraft.mature",name,light);
                }
                if (s.is(JugcraftStyx.FLOWERS.get("ravenquill_lupine")))
                    return Component.translatable("vesper.jugcraft.tall");
            }
            return Component.translatable("vesper.jugcraft.behind");
        }

        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer player) player.sendSystemMessage(read(world,pos,s));
            return InteractionResult.SUCCESS;
        }
    }
}
