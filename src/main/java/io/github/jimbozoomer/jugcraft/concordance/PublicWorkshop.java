package io.github.jimbozoomer.jugcraft.concordance;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.MentorOpenPayload;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.ticks.LevelChunkTicks;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Optional teaching instruments around the existing crank, dynamo and Ley Pylon. */
public final class PublicWorkshop {
    private PublicWorkshop() {}

    private static Component msg(String id,Object... args) {
        return Component.translatable("works.jugcraft."+id,args);
    }

    public static final class Lesson extends FacingDecorationBlock {
        private final String page;
        public Lesson(Properties p,double[] box,String page) {
            super(p,box);
            this.page=page;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer player && RateGate.allow(player,"town_mentor",10)) {
                player.sendSystemMessage(msg("lesson"));
                if (ServerPlayNetworking.canSend(player,MentorOpenPayload.TYPE))
                    ServerPlayNetworking.send(player,new MentorOpenPayload(page));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Read the one pylon directly behind the dial. No chunk loads, network graph scans or energy transfers. */
    public static final class Meter extends FacingDecorationBlock {
        public static final IntegerProperty BAND=IntegerProperty.create("band",0,5);

        public Meter(Properties p,double[] box) {
            super(p.lightLevel(s->s.getValue(BAND)*2),box);
            registerDefaultState(defaultBlockState().setValue(BAND,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(BAND);
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if (!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            sample(s,l,pos,null);
            l.scheduleTick(pos,this,20);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction from) {
            return s.getValue(BAND)*3;
        }
        private void sample(BlockState s,ServerLevel l,BlockPos pos,ServerPlayer viewer) {
            BlockPos rear=pos.relative(s.getValue(FACING).getOpposite());
            int band=0;
            if(l.hasChunkAt(rear) && l.getBlockEntity(rear) instanceof LeyPylonBlockEntity pylon) {
                long amount=pylon.ley();
                int capacity=LeyPylonBlockEntity.CAPACITY;
                // First segment on first charge, last only when full.
                band=amount==0?0:1+(int)(4*amount/capacity);
                if(viewer!=null) viewer.sendSystemMessage(msg("reading",amount,capacity,pylon.energy.getAmount(),LeyPylonBlockEntity.JE_PER_LEY));
            } else if(viewer!=null) viewer.sendSystemMessage(msg("behind"));
            if(s.getValue(BAND)!=band) l.setBlockAndUpdate(pos,s.setValue(BAND,band));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            if(who instanceof ServerPlayer player) sample(s,(ServerLevel)l,pos,player);
            return InteractionResult.SUCCESS;
        }
    }

    /** A deliberate one-charge load. Looking at it is free. No idle drain or automatic refill. */
    public static final class InspectionLamp extends FacingDecorationBlock {
        public static final int DURATION=5*60*20;
        public InspectionLamp(Properties p,double[] box) {
            super(p.lightLevel(s->s.getValue(LIT)?15:0),box);
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            if(s.getValue(LIT)) l.setBlockAndUpdate(pos,s.setValue(LIT,false));
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            if(!(who instanceof ServerPlayer player) || !(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos below=pos.below();
            if(s.getValue(LIT)) player.sendSystemMessage(msg("lit"));
            else if(!(level.getBlockEntity(below) instanceof LeyPylonBlockEntity pylon)) player.sendSystemMessage(msg("below"));
            else if(!player.isShiftKeyDown()) player.sendSystemMessage(msg("tip",pylon.ley()));
            else if(!pylon.lends(List.of(player.getUUID())) || !Authority.mayChange(level,player,pos)
                    || !Authority.mayChange(level,player,below)) player.sendSystemMessage(msg("private"));
            else if(!pylon.draw(level,1)) player.sendSystemMessage(msg("empty"));
            else {
                level.setBlockAndUpdate(pos,s.setValue(LIT,true));
                // Breaking a lit lamp leaves its old expiry in the chunk. A new lamp
                // bought a full interval. Retire only this exact stale callback.
                if (level.getBlockTicks().hasScheduledTick(pos,this)
                        && level.getChunkAt(pos).getBlockTicks() instanceof LevelChunkTicks<Block> ticks)
                    ticks.removeIf(t -> t.type()==this && t.pos().equals(pos));
                level.scheduleTick(pos,this,DURATION);
                level.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.75F,1.2F);
                player.sendSystemMessage(msg("lit"));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
