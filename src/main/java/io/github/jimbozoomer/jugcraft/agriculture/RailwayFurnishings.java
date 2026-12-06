package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.Gson;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.train.FreightTransfer;
import io.github.jimbozoomer.jugcraft.train.Railway;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

final class RailwayFurnishings {
    private record Piece(String id,String kind,double[] box) {}
    static void register() {
        try(var reader=new InputStreamReader(Objects.requireNonNull(RailwayFurnishings.class
                .getResourceAsStream("/data/jugcraft/railway.json")),StandardCharsets.UTF_8)) {
            for(var piece:new Gson().fromJson(reader,Piece[].class)) {
                Block base=switch(piece.kind) {
                    case "station","loader","unloader","indicator","iron","clock","light" -> Blocks.IRON_BLOCK;
                    case "paving" -> Blocks.STONE_BRICKS;
                    default -> Blocks.SPRUCE_PLANKS;
                };
                ChristmasFurnishings.register(piece.id,base,p->switch(piece.kind) {
                    case "station" -> new Railway.Bed(p);
                    case "indicator" -> new Railway.Indicator(p,piece.box);
                    case "loader","unloader" -> new FreightTransfer(p,piece.box,piece.kind.equals("unloader"));
                    case "bench" -> new Bench(p);
                    case "counter_bell" -> new CounterBell(p,piece.box);
                    case "clock" -> new Clock(p,piece.box);
                    case "light" -> new FacingDecorationBlock(p.lightLevel(s->14),piece.box);
                    case "sign" -> new FacingDecorationBlock(p.noCollision(),piece.box);
                    case "tile" -> new Block(p);
                    default -> new FacingDecorationBlock(p,piece.box);
                });
            }
        } catch(java.io.IOException e) {
            throw new IllegalStateException("Cannot read station furnishings",e);
        }
        Railway.register();
    }

    private static final class CounterBell extends FacingDecorationBlock {
        CounterBell(Properties p,double[] box) { super(p,box); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(l instanceof ServerLevel server && p instanceof net.minecraft.server.level.ServerPlayer visitor
                    && io.github.jimbozoomer.jugcraft.concordance.RateGate.allow(visitor,"ticket_bell",6)) {
                server.playSound(null,pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(),
                        net.minecraft.sounds.SoundSource.BLOCKS,.72f,1.65f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Bench extends HomeInteriors.Chair {
        private static final BooleanProperty CW=BooleanProperty.create("clockwise");
        private static final BooleanProperty CCW=BooleanProperty.create("counterclockwise");
        Bench(Properties p) {
            super(p,8,new double[]{0,0,2,16,8,15},new double[]{0,8,12,16,16,15});
            registerDefaultState(defaultBlockState().setValue(CW,false).setValue(CCW,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CW,CCW);
        }
        private boolean joins(BlockState other,Direction front) {
            return other.is(this) && other.getValue(FACING)==front;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f=c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING,f)
                    .setValue(CW,joins(c.getLevel().getBlockState(c.getClickedPos().relative(f.getClockWise())),f))
                    .setValue(CCW,joins(c.getLevel().getBlockState(c.getClickedPos().relative(f.getCounterClockWise())),f));
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
                Direction d,BlockPos other,BlockState neighbor,RandomSource random) {
            Direction f=s.getValue(FACING);
            if(d==f.getClockWise()) return s.setValue(CW,joins(neighbor,f));
            if(d==f.getCounterClockWise()) return s.setValue(CCW,joins(neighbor,f));
            return s;
        }
        @Override protected BlockState mirror(BlockState s,Mirror mirror) {
            return mirror==Mirror.NONE?s:super.mirror(s,mirror).setValue(CW,s.getValue(CCW)).setValue(CCW,s.getValue(CW));
        }
    }

    private static final class Clock extends FacingDecorationBlock {
        private static final IntegerProperty FACE=IntegerProperty.create("quarter",0,47);
        Clock(Properties p,double[] box) { super(p,box); registerDefaultState(defaultBlockState().setValue(FACE,24)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(FACE);
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if(!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            int face=(int)(Math.floorMod(Sky.time(l)+6000,12000L)/250);
            if(s.getValue(FACE)!=face) l.setBlock(pos,s.setValue(FACE,face),2);
            l.scheduleTick(pos,this,20);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(l instanceof ServerLevel server) p.sendSystemMessage(Component.literal("Railway time   "+Railway.clock(Sky.time(server))));
            return InteractionResult.SUCCESS;
        }
    }
}
