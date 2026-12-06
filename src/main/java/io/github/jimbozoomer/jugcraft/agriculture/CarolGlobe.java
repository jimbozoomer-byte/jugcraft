package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Four original eight-note phrases. The concert answers each one, then lights the whole group. */
public final class CarolGlobe extends CoquetteDecor.Piece {
    private static final IntegerProperty BEAT=IntegerProperty.create("beat",0,16);
    private enum Song {
        SLEIGH("sleigh",new int[]{4,7,4,7,9,7,4,0},new int[]{4,4,4,4,7,3,6,8}),
        VILLAGE("village",new int[]{0,7,12,11,9,4,2,0},new int[]{10,5,10,5,10,5,5,10}),
        MAIL("airship",new int[]{2,4,7,11,14,11,7,9},new int[]{4,4,6,4,9,4,5,9}),
        FAIR("fair",new int[]{9,12,9,7,11,7,4,9},new int[]{6,6,6,6,6,6,6,12}),
        CONCERT("aurora",new int[]{4,7,4,7,0,7,12,11,2,4,7,11,9,7,4,12},
            new int[]{5,5,5,9,9,5,10,7,5,5,5,8,6,6,6,16});
        final String id;
        final int[] notes,beats;
        Song(String id,int[] notes,int[] beats) { this.id=id;this.notes=notes;this.beats=beats; }
    }
    private final Song song;

    static void register() {
        for (Song s:Song.values()) ChristmasFurnishings.register("krampus_"+s.id+"_globe",Blocks.GLASS,
            p->new CarolGlobe(p.noOcclusion().lightLevel(state->state.getValue(BEAT)>0?14:7),s));
        model("stocking_boot",4.5,15);
        model("parcel_sack",6,14);
        model("deer_bust",6.3,14);
        model("frost_lodge",6.8,13);
        model("skates",6.5,12.1);
        model("ice_garden",6,14.5);
        model("balloon_model",4.8,15.5);
        model("letters",5.5,6.6);
        model("postal_rook",5.6,13.2);
        model("pony",6.3,15.2);
        model("tickets",6.5,5);
        model("pavilion",6.8,15.3);
    }

    private static void model(String key,double radius,double height) {
        ChristmasFurnishings.register("krampus_"+key,Blocks.SPRUCE_PLANKS,
            p->new CoquetteDecor.Piece(p,CoquetteDecor.Mount.SURFACE,8-radius,0,8-radius,8+radius,height,8+radius));
    }

    private CarolGlobe(Properties props,Song song) {
        super(props,CoquetteDecor.Mount.SURFACE,1.5,0,1.5,14.5,15.6,14.5);
        this.song=song;
        registerDefaultState(defaultBlockState().setValue(BEAT,0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BEAT);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && state.getValue(BEAT)==0) play(state,server,pos,0);
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
        int beat=state.getValue(BEAT);
        if (beat>0) play(state,level,pos,beat);
    }

    private void play(BlockState state,ServerLevel level,BlockPos pos,int index) {
        Vec3 c=Vec3.atCenterOf(pos);
        boolean concert=song==Song.CONCERT;
        if (index>=song.notes.length) {
            level.setBlock(pos,state.setValue(BEAT,0),Block.UPDATE_CLIENTS);
            if (concert && index==song.notes.length) finish(level,c);
            return;
        }
        float pitch=(float)Math.pow(2,(song.notes[index]-3)/12.0);
        var voice=switch(song) {
            case VILLAGE -> SoundEvents.NOTE_BLOCK_HARP;
            case MAIL -> SoundEvents.NOTE_BLOCK_FLUTE;
            case FAIR -> SoundEvents.NOTE_BLOCK_XYLOPHONE;
            default -> SoundEvents.NOTE_BLOCK_CHIME;
        };
        level.playSound(null,pos,voice.value(),SoundSource.BLOCKS,.56f,pitch);
        if (concert && index%2==0) level.playSound(null,pos,SoundEvents.NOTE_BLOCK_HARP.value(),SoundSource.BLOCKS,.47f,pitch*.5f);
        double t=index*Math.PI/4;
        level.sendParticles(ParticleTypes.SNOWFLAKE,c.x+.36*Math.cos(t),c.y+.6,c.z+.36*Math.sin(t),4,.16,.18,.16,.008);
        if (concert) level.sendParticles(ParticleTypes.END_ROD,c.x+.8*Math.cos(t),c.y+1,c.z+.8*Math.sin(t),5,.12,.22,.12,.013);
        level.setBlock(pos,state.setValue(BEAT,index+1),Block.UPDATE_CLIENTS);
        level.scheduleTick(pos,this,song.beats[index]);
    }

    private static void finish(ServerLevel level,Vec3 c) {
        level.sendParticles(ParticleTypes.END_ROD,c.x,c.y+1,c.z,56,.9,.45,.9,.05);
        for (var p:level.getEntitiesOfClass(Player.class,new AABB(c,c).inflate(12),
                p->p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(c)<=144)) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,6000,0,true,false,true));
            p.addEffect(new MobEffectInstance(MobEffects.HASTE,6000,1,true,false,true));
            p.addEffect(new MobEffectInstance(MobEffects.SPEED,6000,0,true,false,true));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,240,0,true,false,true));
            p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.jugcraft.krampus.encore"));
        }
    }
}
