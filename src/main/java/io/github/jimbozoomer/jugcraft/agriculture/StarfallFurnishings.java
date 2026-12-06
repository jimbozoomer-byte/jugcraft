package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.sign.Sign;
import io.github.jimbozoomer.jugcraft.concordance.sign.Signs;
import com.google.gson.Gson;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars;
import io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

final class StarfallFurnishings {
    private record Piece(String id,String kind,double[] box) {}
    static void register() {
        try(var reader=new InputStreamReader(Objects.requireNonNull(StarfallFurnishings.class
                .getResourceAsStream("/data/jugcraft/starfall.json")),StandardCharsets.UTF_8)) {
            for(var v:new Gson().fromJson(reader,Piece[].class)) {
                var material=switch(v.kind) {
                    case "glass" -> Blocks.GLASS;
                    case "pane" -> Blocks.GLASS_PANE;
                    case "stone","slab","stairs" -> Blocks.DEEPSLATE_BRICKS;
                    case "seat","print","wood","cabinet" -> Blocks.SPRUCE_PLANKS;
                    default -> Blocks.IRON_BLOCK;
                };
                ChristmasFurnishings.register(v.id,material,p->switch(v.kind) {
                    case "cabinet" -> new KitchenCabinetBlock(p);
                    case "basin" -> new Basin(p,v.box);
                    case "dial" -> new Dial(p,v.box);
                    case "orrery" -> new Orrery(p.lightLevel(s->12),v.box);
                    case "glass" -> new TransparentBlock(p);
                    case "pane" -> new IronBarsBlock(p);
                    case "stone" -> new Block(p);
                    case "slab" -> new SlabBlock(p);
                    case "stairs" -> new StairBlock(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),p);
                    case "seat" -> new HomeInteriors.Chair(p,8,v.box);
                    case "light" -> new FacingDecorationBlock(p.lightLevel(s->14),v.box);
                    case "print" -> new FacingDecorationBlock(p.noCollision(),v.box);
                    default -> new FacingDecorationBlock(p,v.box);
                });
                if(v.kind.equals("cabinet")) {
                    var type=(net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType)JugcraftAgriculture.KITCHEN_CABINET_ENTITY;
                    type.addValidBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id(v.id)));
                }
            }
        } catch(IOException ex) { throw new IllegalStateException("Missing starfall furnishings",ex); }
        FallingStars.register();
    }

    private static final class Basin extends FacingDecorationBlock {
        Basin(Properties p,double[] box) { super(p,box); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(p instanceof ServerPlayer player) FallingStars.show(player,pos);
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Orrery extends FacingDecorationBlock {
        Orrery(Properties p,double[] box) { super(p,box); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(p instanceof ServerPlayer player && l instanceof ServerLevel server) {
                if(player.isShiftKeyDown()) {
                    FallingStars.show(player,pos);
                } else if(!server.getBlockTicks().hasScheduledTick(pos,this)) {
                    play(server,pos,0);
                    server.scheduleTick(pos,this,6);
                }
            }
            return InteractionResult.SUCCESS;
        }
        private static final IntegerProperty NOTE=IntegerProperty.create("note",0,7);
        private static final int[] TUNE={0,4,7,11,12,9,7,12};
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(NOTE);
        }
        private void play(ServerLevel l,BlockPos pos,int i) {
            l.playSound(null,pos,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,1,(float)Math.pow(2,TUNE[i]/12.0));
            double a=i*Math.PI/4;
            Signs.show(l,net.minecraft.world.phys.Vec3.atBottomCenterOf(pos).add(Math.sin(a)*.52,1,Math.cos(a)*.52),
                    Sign.WORK,null);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            int next=s.getValue(NOTE)+1;
            if(next<8)play(l,pos,next);
            l.setBlock(pos,s.setValue(NOTE,next%8),2);
            if(next<8)l.scheduleTick(pos,this,6);
        }
    }

    /** Set one of eight nights. The dial works under a roof and sends redstone for the selected shower. */
    private static final class Dial extends FacingDecorationBlock {
        private static final IntegerProperty PHASE=IntegerProperty.create("phase",0,7);
        Dial(Properties p,double[] box) {
            super(p.lightLevel(s->s.getValue(BlockStateProperties.LIT)?11:0),box);
            registerDefaultState(defaultBlockState().setValue(PHASE,0).setValue(BlockStateProperties.LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PHASE,BlockStateProperties.LIT);
        }
        @Override protected boolean isSignalSource(BlockState s) { return true; }
        @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos pos,Direction d) {
            return s.getValue(BlockStateProperties.LIT)?15:0;
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if(!l.isClientSide()&&!old.is(this))l.scheduleTick(pos,this,1);
        }
        private void update(BlockState s,ServerLevel l,BlockPos pos,int phase) {
            long t=Sky.time(l);
            boolean lit=l.dimension()==Level.OVERWORLD && Sky.enabled() && NightLetters.night(t) && Calendar.moonPhase(t)==phase;
            var next=s.setValue(PHASE,phase).setValue(BlockStateProperties.LIT,lit);
            if(next!=s)l.setBlockAndUpdate(pos,next);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            update(s,l,pos,s.getValue(PHASE));
            l.scheduleTick(pos,this,20);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(p instanceof ServerPlayer player && l instanceof ServerLevel server) {
                int phase=s.getValue(PHASE);
                if(io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(server,player,pos)) {
                    phase=(phase+(player.isShiftKeyDown()?7:1))%8;
                    update(s,server,pos,phase);
                }
                p.sendOverlayMessage(Component.literal("Shower signal   /   "+FallingStars.Shower.values()[phase].title));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
