package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.BlockGetter;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Architectural finishes. Builders can change a tile or display at home.
 * None of these settings controls admission, payment or another block. */
final class TempleCraft {
    static final BooleanProperty LIT=BooleanProperty.create("lit");
    static final IntegerProperty TURN=IntegerProperty.create("turn",0,3);
    static final IntegerProperty PORTRAIT=IntegerProperty.create("portrait",0,5);
    static final IntegerProperty PANEL=IntegerProperty.create("panel",0,8);
    static final IntegerProperty STAR=IntegerProperty.create("star",0,48);
    static final IntegerProperty KEY=IntegerProperty.create("key",0,2);

    static final Block BRINE=block("flood_line",rock(MapColor.COLOR_CYAN),Block::new);
    static final Block RILL=block("sun_channel",rock(MapColor.GOLD),Block::new);
    static final Block PLINTH=block("funerary_basalt",rock(MapColor.COLOR_BLUE),Block::new);
    static final Block HEM=block("sail_selvedge",BlockBehaviour.Properties.ofFullCopy(INDIGO),Block::new);
    static final Block SOURCE=block("well_of_light",rock(MapColor.GOLD).lightLevel(s->14).noOcclusion(),Instrument::new);
    static final Block MIRROR=block("cistern_mirror",rock(MapColor.GOLD).noOcclusion(),Dial::new);
    static final Block CUP=block("dry_chalice",rock(MapColor.GOLD).lightLevel(s->s.getValue(LIT)?15:0).noOcclusion(),Chalice::new);
    static final Block BIER=block("hollow_bier",rock(MapColor.GOLD),Block::new);
    static final Block HOUR=block("shadow_clock",rock(MapColor.GOLD).lightLevel(s->8).noOcclusion(),Dial::new);
    static final Block[] CARVINGS={
        block("ibis_carving",rock(MapColor.GOLD),Block::new),
        block("barque_carving",rock(MapColor.GOLD),Block::new),
        block("lotus_carving",rock(MapColor.GOLD),Block::new)
    };
    static final Block FACE=block("watcher_relief",rock(MapColor.GOLD),Portrait::new);
    static final Block SKY=block("star_pavement",rock(MapColor.COLOR_BLUE).lightLevel(s->5),Sky::new);
    static final Block CHART=block("harp_bearing",rock(MapColor.COLOR_BLUE).lightLevel(s->s.getValue(LIT)?13:0),Chart::new);
    static void register(){
        BridgeSail.register();
        RiverWork.register();
        TempleOrrery.register();
    }
    static void replacements(net.minecraft.world.item.trading.MerchantOffers out){
        for(var block:List.of(BRINE,RILL,PLINTH,HEM,BridgeSail.CLOTH))Lunaryan.sell(out,OCHRE,10,block,8);
        for(var block:List.of(SOURCE,MIRROR,CUP,BIER,HOUR,CHART))Lunaryan.sell(out,CanalFarm.FIG,3,block,1);
        for(var block:CARVINGS)Lunaryan.sell(out,CanalFarm.FIG,2,block,1);
        Lunaryan.sell(out,CanalFarm.GRAIN,3,FACE,3);
        Lunaryan.sell(out,CanalFarm.GRAIN,3,SKY,8);
        RiverWork.stock(out);
    }
    static class Control extends Block {
        Control(Properties p){super(p);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player user,BlockHitResult hit){
            if(user instanceof ServerPlayer p && !p.isSpectator())activate(p,pos,state);
            return InteractionResult.SUCCESS;
        }
    }
    private static class Instrument extends Control {
        private static final VoxelShape OUTLINE=Block.box(1,0,1,15,16,15);
        Instrument(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){return OUTLINE;}
    }
    private static final class Chalice extends Instrument {
        Chalice(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(LIT,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LIT);}
    }
    private static final class Dial extends Instrument {
        Dial(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(TURN);}
    }
    private static final class Portrait extends Control {
        Portrait(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PORTRAIT,PANEL);}
    }
    private static final class Sky extends Control {
        Sky(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(STAR,TURN);}
    }
    private static final class Chart extends Control {
        Chart(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(LIT,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(KEY,LIT);}
    }
    static BlockState mask(int frame,int panel){return FACE.defaultBlockState().setValue(PORTRAIT,frame).setValue(PANEL,panel);}
    static BlockState guide(int i){return CHART.defaultBlockState().setValue(KEY,i);}
    static BlockState floor(int x,int z){
        return SKY.defaultBlockState().setValue(STAR,(z+3)*7+x+3);
    }
    private static void activate(ServerPlayer p,BlockPos pos,BlockState state){
        var w=p.level();
        boolean shift=p.isShiftKeyDown();
        // Read a public mural without scrambling it for everyone else.
        // A builder who replaces a missing panel can restore its paint.
        var c=RiverWork.nearestPort(w,pos);
        var original=c==null ? null : RiverWork.planned(w,c,pos);
        if(original!=null && original.is(state.getBlock())){
            if(shift && state!=original && Authority.mayChange(w,p,pos))w.setBlockAndUpdate(pos,original);
            if(original.is(FACE))tell(p,"portrait_"+original.getValue(PORTRAIT));
            else {
                int k=CanalSites.variant(w.getSeed(),c);
                var at=c.offset(EchoRooms.ENTRY[k]);
                tell(p,"work_"+k,at.getX(),at.getY(),at.getZ());
            }
            return;
        }
        if(!Authority.mayChange(w,p,pos))return;
        var next=state.is(FACE) ? (shift?state.cycle(PORTRAIT):state.cycle(PANEL))
                : state.is(SKY) ? (shift?state.cycle(TURN):state.cycle(STAR))
                : state.is(CHART) ? (shift?state.cycle(LIT):state.cycle(KEY))
                : state.is(CUP) ? state.cycle(LIT) : state.cycle(TURN);
        w.setBlockAndUpdate(pos,next);
    }
}
