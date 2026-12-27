package io.github.jimbozoomer.jugcraft.agriculture;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.agriculture.ChristmasFurnishings.register;
import static io.github.jimbozoomer.jugcraft.agriculture.RoomPieces.bounds;

final class PlaidRoom {
    private PlaidRoom(){}
    static void install(){
        var wood=Blocks.DARK_OAK_PLANKS;
        register("den_section",Blocks.WOOL.brown(),PlaidSection::new,RoomPieces::hint);
        register("den_easy_chair",Blocks.WOOL.brown(),p->new RoomPieces.Stool(p,8,
            bounds(0,0,0,16,8,16),bounds(0,8,12,16,16,16),bounds(0,8,1,3,11,12),bounds(13,8,1,16,11,12)));
        for(String name:new String[]{"den_glass","den_end"})
            register(name,wood,p->new FacingDecorationBlock(p,table(16)));
        register("den_coffee",wood,Coffee::new);
        register("den_base",wood,p->new RoomPieces.Cabinet(p,bounds(0,0,1,16,16,16)));
        register("den_console",wood,Console::new);
        RoomPieces.storage("den_base");RoomPieces.storage("den_console");
        register("den_hutch",wood,Hutch::new,RoomPieces::hint);
        for(String name:new String[]{"den_tower_left","den_tower_right"})
            register(name,wood,p->new RoomPieces.Tall(p,bounds(0,0,1,16,32,16)));
        register("den_tv",wood,p->new RoomPieces.Lamp(p,7,bounds(.6,0,3,15.4,11,13),bounds(4,11,7,12,16,9)),RoomPieces::hint);
        register("den_radio",wood,Radio::new,RoomPieces::hint);
        register("den_speaker",wood,Speaker::new,RoomPieces::hint);
        register("den_piano",wood,Upright::new,RoomPieces::hint);
        register("den_stool",wood,p->new RoomPieces.Stool(p,8,bounds(1,0,2,15,8,14)));
        register("den_drapes",Blocks.WOOL.white(),p->new Drapes(p.noCollision()));
        register("den_clock",wood,Clock::new);
        register("den_fan",wood,p->new WoodlandCamp.Fan(p.lightLevel(s->s.getValue(BlockStateProperties.LIT)?13:0)),RoomPieces::hint);
        for(String name:new String[]{"den_clock","den_fan"})
            ((FabricBlockEntityType)WoodlandCamp.MECHANISM).addValidBlock(WoodlandCamp.block(name));
        register("den_swing",wood,p->new FloorLamp(p,bounds(1,0,4,9,2,12),bounds(4,2,7,6,21,9),
            bounds(5,20,7,12,24,9),bounds(6,24,3,16,31,13)));
        register("den_tall",wood,p->new FloorLamp(p,bounds(4,0,4,12,2,12),bounds(7,2,7,9,24,9),bounds(3,24,3,13,31,13)));
        register("den_side",wood,p->new RoomPieces.Lamp(p,14,bounds(4,0,4,12,2,12),bounds(7,2,7,9,8,9),bounds(3,8,3,13,15,13)));
        register("den_rug",Blocks.WOOL.green(),WoodlandRushMatBlock::new);
        register("den_palm",wood,p->new RoomPieces.Tall(p,bounds(1,0,1,15,8,15),bounds(7,8,6,11,24,10),bounds(0,20,0,16,31,16)));
        register("den_print",wood,p->new WallDecorationBlock(p,1.5,.6,15.4));
        register("den_landscape",wood,Landscape::new);
    }
    private static double[][] table(int w){
        return new double[][]{bounds(0,13,0,w,16,w),bounds(1,0,1,4,13,4),bounds(1,0,w-4,4,13,w-1),
            bounds(w-4,0,1,w-1,13,4),bounds(w-4,0,w-4,w-1,13,w-1)};
    }
    private static final class Coffee extends RoomPieces.Large {
        private static final int[][] CELLS=box(2,1,2);
        private static final IntegerProperty PART=IntegerProperty.create("part",0,3);
        Coffee(Properties p){super(p,table(32));}
        public int[][] cells(){return CELLS;}
        public IntegerProperty partProperty(){return PART;}
    }
    private static final class Console extends RoomPieces.Wide implements EntityBlock {
        Console(Properties p){
            super(p,bounds(0,0,1,32,16,16));
            registerDefaultState(defaultBlockState().setValue(KitchenCabinetBlock.OPEN,false));
        }
        @Override protected BooleanProperty lightProperty(){return KitchenCabinetBlock.OPEN;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new KitchenCabinetBlockEntity(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()&&l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)p.openMenu(drawer);
            return InteractionResult.SUCCESS;
        }
        @Override protected void tick(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos pos,RandomSource r){
            if(l.getBlockEntity(pos) instanceof KitchenCabinetBlockEntity drawer)drawer.recheckOpen();
        }
    }
    private static final class Hutch extends RoomPieces.Square {
        Hutch(Properties p){super(p.lightLevel(s->s.getValue(LIT)&&s.getValue(PART)<2?7:0),bounds(0,0,1,32,32,16));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
    private static final class Radio extends FacingDecorationBlock {
        Radio(Properties p){super(p,bounds(1.5,0,4,14.5,11,11));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()){
                int semitones=switch((int)(l.getGameTime()/10%4)){case 1->4;case 2->7;case 3->12;default->0;};
                l.playSound(null,pos,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,.7F,(float)Math.pow(2,semitones/12.0));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Speaker extends RoomPieces.Tall {
        Speaker(Properties p){super(p,bounds(2,0,2,14,2,14),bounds(7,2,7,9,11,9),bounds(2,11,5,14,23,12));}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide())l.playSound(null,pos,SoundEvents.NOTE_BLOCK_BASS.value(),SoundSource.BLOCKS,.8F,1);
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Upright extends Nightbloom.Piano {
        Upright(Properties p){super(p,false);}
    }
    private static boolean wall(LevelReader l,BlockPos pos,Direction f){
        BlockPos at=pos.relative(f.getOpposite());
        return l.getBlockState(at).isFaceSturdy(l,at,f);
    }
    private static final class Drapes extends RoomPieces.Square {
        Drapes(Properties p){super(p,bounds(0,28,12,32,32,16),bounds(1,1,13,8,28,14),bounds(24,1,13,31,28,14),
            bounds(8,19,13,13,28,14),bounds(19,19,13,24,28,14));}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            var f=s.getValue(FACING);var top=masterPos(pos,s).above();
            return wall(l,top,f)&&wall(l,top.relative(f.getCounterClockWise()),f);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return dir==s.getValue(FACING).getOpposite()&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    private static final class Landscape extends RoomPieces.Wide {
        Landscape(Properties p){super(p,bounds(.5,.6,14.5,31.5,15.4,16));}
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos pos){
            var f=s.getValue(FACING);var master=masterPos(pos,s);
            return wall(l,master,f)&&wall(l,master.relative(f.getCounterClockWise()),f);
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess t,BlockPos pos,
                Direction dir,BlockPos n,BlockState ns,RandomSource r){
            return dir==s.getValue(FACING).getOpposite()&&!canSurvive(s,l,pos)?Blocks.AIR.defaultBlockState():s;
        }
    }
    static final class Clock extends WallDecorationBlock implements EntityBlock {
        Clock(Properties p){super(p,2.5,2,14);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new WoodlandCamp.Mechanism(pos,s);}
    }
    private static final class FloorLamp extends RoomPieces.Tall {
        FloorLamp(Properties p,double[]... boxes){super(p.lightLevel(s->s.getValue(LIT)&&s.getValue(PART)==1?14:0),boxes);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return toggle(s,l,pos,p,hit);
        }
    }
}
