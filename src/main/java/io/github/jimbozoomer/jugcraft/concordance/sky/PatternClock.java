package io.github.jimbozoomer.jugcraft.concordance.sky;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A mechanical ephemeris. A spyglass switches the escapement to observing conditions.
 * Consumers read the stored output. Only a change of level updates neighbors. */
public final class PatternClock extends FacingDecorationBlock {
    public static final BooleanProperty OPTICAL=BooleanProperty.create("optical");
    private final String pattern;
    public PatternClock(Properties props,double[] box,String pattern) {
        super(props.lightLevel(s->s.getValue(LIT)?10:0),box);
        this.pattern="jugcraft:"+pattern;
        registerDefaultState(defaultBlockState().setValue(LIT,false).setValue(OPTICAL,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(OPTICAL,LIT);
    }
    @Override protected boolean isSignalSource(BlockState s) { return true; }
    @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos p,Direction side) {
        return s.getValue(LIT)?15:0;
    }
    @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moved) {
        if (!l.isClientSide() && !old.is(this)) l.scheduleTick(p,this,1);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random) {
        read(s,l,p,null,true);
    }
    private static Component msg(String key,Object... args) {
        return Component.translatable("dome.jugcraft."+key,args);
    }
    private void read(BlockState s,ServerLevel l,BlockPos p,ServerPlayer viewer,boolean schedule) {
        var target=Sky.catalog().pattern(pattern);
        long t=Sky.time(l);
        boolean optical=s.getValue(OPTICAL);
        String reason;
        int next=20;
        Component window=null;
        if (target==null) reason="missing";
        else if (!Level.OVERWORLD.equals(l.dimension())) reason="elsewhere";
        else {
            var w=Calendar.next(target,t);
            long edge=w.open(t)?w.end():w.start();
            next=(int)Math.clamp(edge-t,1L,20L);
            if (viewer!=null) window=msg(w.open(t)?"end":"start",Calendar.day(edge),Sky.clock(edge));
            if (!w.open(t)) reason="down";
            else if (!Sky.inSeason(target,t)) reason="season";
            else reason=optical?Sky.obscured(l,p,target):null;
        }
        boolean active=reason==null;
        if (s.getValue(LIT)!=active) l.setBlockAndUpdate(p,s.setValue(LIT,active));
        if (schedule) l.scheduleTick(p,this,next);
        if (viewer!=null) {
            viewer.sendSystemMessage(msg("reading",Sky.patternName(pattern),msg(optical?"optical":"calendar"),msg(active?"up":reason)));
            if (window!=null) viewer.sendSystemMessage(window);
            viewer.sendSystemMessage(msg("tip"));
        }
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player who,BlockHitResult hit) {
        if (who instanceof ServerPlayer viewer) read(s,(ServerLevel)l,p,viewer,false);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player who,
                                                    InteractionHand hand,BlockHitResult hit) {
        if (!stack.is(Items.SPYGLASS)) return super.useItemOn(stack,s,l,p,who,hand,hit);
        if (who instanceof ServerPlayer viewer && !viewer.isSpectator() && Authority.mayChange(l,viewer,p)) {
            var changed=s.cycle(OPTICAL);
            l.setBlockAndUpdate(p,changed);
            read(changed,(ServerLevel)l,p,viewer,false);
        }
        return InteractionResult.SUCCESS;
    }
}
