package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import net.minecraft.core.*;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Six playable door chimes. A player entering the clump rings it and makes a short pulse.
 * Staying in the same clump holds the contact down without repeating the note. */
final class ChoirChime extends FacingDecorationBlock {
    private static final int[] KEYS={-12,-9,-5,0,3,7};
    private final int voice;
    ChoirChime(Properties p,int voice) {
        super(p.noCollision().lightLevel(s->s.getValue(BlockStateProperties.POWERED)?14:6),
                new double[]{1,0,1,15,13,15});
        this.voice=voice;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.POWERED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(BlockStateProperties.POWERED);
    }
    private static Holder<SoundEvent> sound(int voice) {
        return switch(voice) {
            case 0->SoundEvents.NOTE_BLOCK_BASS;
            case 1->SoundEvents.NOTE_BLOCK_FLUTE;
            case 2->SoundEvents.NOTE_BLOCK_HARP;
            case 3->SoundEvents.NOTE_BLOCK_CHIME;
            case 4->SoundEvents.NOTE_BLOCK_BELL;
            default->SoundEvents.NOTE_BLOCK_PLING;
        };
    }
    private static float pitch(int voice) { return (float)Math.pow(2,KEYS[voice]/12.0); }
    static void listen(ServerPlayer p,int voice) {
        p.connection.send(new ClientboundSoundPacket(sound(voice),SoundSource.BLOCKS,p.getX(),p.getEyeY(),p.getZ(),
                .8F,pitch(voice),p.getRandom().nextLong()));
    }
    private void ring(BlockState s,Level l,BlockPos pos) {
        if (!(l instanceof ServerLevel level) || s.getValue(BlockStateProperties.POWERED)) return;
        level.playSound(null,pos,sound(voice).value(),SoundSource.BLOCKS,.7F,pitch(voice));
        level.setBlockAndUpdate(pos,s.setValue(BlockStateProperties.POWERED,true));
        level.scheduleTick(pos,this,8);
    }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getEntityInsideCollisionShape(
            BlockState s,BlockGetter l,BlockPos pos,Entity e) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }
    @Override protected void entityInside(BlockState s,Level l,BlockPos pos,Entity e,InsideBlockEffectApplier effects,boolean moving) {
        if (e instanceof Player p && !p.isSpectator() && !p.isShiftKeyDown()) ring(s,l,pos);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
        if (!p.isSpectator()) ring(s,l,pos);
        return InteractionResult.SUCCESS;
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
        if (!s.getValue(BlockStateProperties.POWERED)) return;
        if (!l.getEntitiesOfClass(Player.class,new net.minecraft.world.phys.AABB(pos),
                p->!p.isSpectator() && !p.isShiftKeyDown()).isEmpty()) l.scheduleTick(pos,this,8);
        else l.setBlockAndUpdate(pos,s.setValue(BlockStateProperties.POWERED,false));
    }
    @Override protected boolean isSignalSource(BlockState s) { return true; }
    @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos p,Direction d) {
        return s.getValue(BlockStateProperties.POWERED)?15:0;
    }
}
