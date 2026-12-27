package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** The mantel and sleigh carry removable, plain decorations. Actual log stacks use the existing rack inventory. */
public final class Fireside {
    static final String SPRAY="winterberry_mantel_spray", TRAY="walnut_serving_tray";
    static final String[] TOP={"fireside_cocoa_mug","holly_green_parcel","cranberry_parcel"};
    private static final BooleanProperty DRESSED=BooleanProperty.create("dressed");
    // 0 is bare. A tray has 1 plus bits for the mug and each parcel.
    static final IntegerProperty LOAD=IntegerProperty.create("serving",0,8);
    private static final BooleanProperty LIT=BlockStateProperties.LIT;
    private Fireside() {}

    private static void register(String name,Block material,java.util.function.Function<BlockBehaviour.Properties,Block> make) {
        ChristmasFurnishings.register(name,material,make,(block,props)->new BlockItem(block,props) {
            @Override public void appendHoverText(ItemStack stack,TooltipContext context,
                    net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> out,TooltipFlag flag){
                out.accept(Component.translatable("tooltip.jugcraft."+name).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    static Block registerRack() {
        register("brass_rail_firewood_stand",Blocks.SPRUCE_PLANKS,
                p->new FirewoodRackBlock(p.pushReaction(PushReaction.IMMOVEABLE),new double[]{.5,0,2,15.5,16,14}));
        return block("brass_rail_firewood_stand");
    }

    static void register() {
        register("winterberry_fireplace",Blocks.STONE_BRICKS,
                p->new Hearth(p.lightLevel(s->s.getValue(LIT) && s.getValue(Hearth.PART)==1?14:0)));
        register("cranberry_slatted_armchair",Blocks.SPRUCE_PLANKS,Chair::new);
        register("tartan_sled_lounger",Blocks.SPRUCE_PLANKS,Lounger::new);
        register(SPRAY,Blocks.OAK_PLANKS,p->new FacingDecorationBlock(p,new double[]{0,0,4,16,5,12}));
        register(TRAY,Blocks.SPRUCE_PLANKS,Tray::new);
        register(TOP[0],Blocks.TERRACOTTA,Mug::new);
        for(int i=1;i<3;i++) register(TOP[i],Blocks.SPRUCE_PLANKS,
                p->new FacingDecorationBlock(p,new double[]{5.5,0,5.5,10.5,6,10.5}));
        register("cranberry_carry_lantern",Blocks.IRON_BLOCK,
                p->new Lantern(p.lightLevel(s->s.getValue(LIT)?14:0)));
    }

    private static Block block(String name) { return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name)); }
    private static ItemStack item(String name) { return new ItemStack(block(name)); }
    private static boolean plain(Player p,ItemStack held,String id) {
        if(ItemStack.isSameItemSameComponents(held,item(id))) return true;
        if(!p.level().isClientSide()) p.sendOverlayMessage(Component.literal("Use a plain decoration so the display preserves it."));
        return false;
    }
    private static void give(Player player,String id) {
        var stack=item(id);
        if(!player.getInventory().add(stack)) Block.popResource(player.level(),player.blockPosition(),stack);
    }
    private static boolean change(Level level,BlockPos pos,BlockState state) {
        if(!level.setBlockAndUpdate(pos,state))return false;
        level.playSound(null,pos,SoundEvents.WOOD_PLACE,SoundSource.BLOCKS,.55F,1.15F);
        return true;
    }

    static final class Hearth extends MultiDecorationBlock {
        static final IntegerProperty PART=IntegerProperty.create("part",0,8);
        static final int[][] CELLS=box(3,3,1);
        private static final Map<Direction,VoxelShape[]> SHAPE=shapesOf(CELLS,
                new double[]{0,0,0,48,4,16},new double[]{2,4,4,13,31,16},new double[]{35,4,4,46,31,16},
                new double[]{13,4,14,35,26,16},new double[]{12,4,2,36,13,14},
                new double[]{2,26,3,46,31,16},new double[]{0,30,1,48,33,16},
                new double[]{6,33,9,42,37,16},new double[]{12,37,9,36,42,16},new double[]{17,42,9,31,46,16});
        private static final Map<Direction,VoxelShape[]> GREEN=partShapes(new double[]{0,33,1,48,38,9},CELLS);
        static {
            GREEN.forEach((f,parts)->{
                for(int i=6;i<parts.length;i++)parts[i]=Shapes.or(SHAPE.get(f)[i],parts[i]);
            });
        }
        Hearth(Properties p) {super(p);registerDefaultState(defaultBlockState().setValue(DRESSED,false));}
        @Override public int[][] cells(){return CELLS;}
        @Override public IntegerProperty partProperty(){return PART;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(DRESSED);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext ctx){
            Direction f=s.getValue(FACING);
            var shape=SHAPE.get(f)[part(s)];
            return s.getValue(DRESSED) && part(s)>=6?GREEN.get(f)[part(s)]:shape;
        }
        private InteractionResult dress(BlockState s,Level l,BlockPos pos,Player p,ItemStack held){
            if(l.isClientSide())return InteractionResult.SUCCESS;
            var base=masterPos(pos,s);
            Direction f=s.getValue(FACING);
            if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
            for(int i=0;i<9;i++) if(!isPart(l,partPos(base,f,i),i,f))return InteractionResult.FAIL;
            boolean add=!s.getValue(DRESSED);
            if(add && !plain(p,held,SPRAY))return InteractionResult.FAIL;
            for(int i=0;i<9;i++){
                BlockPos at=partPos(base,f,i);
                l.setBlockAndUpdate(at,l.getBlockState(at).setValue(DRESSED,add));
            }
            if(add)held.consume(1,p);else give(p,SPRAY);
            l.playSound(null,pos,SoundEvents.GRASS_PLACE,SoundSource.BLOCKS,.8F,1);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
            if(held.is(block(SPRAY).asItem()) && !s.getValue(DRESSED))return dress(s,l,pos,p,held);
            return held.isEmpty()?InteractionResult.TRY_WITH_EMPTY_HAND:InteractionResult.PASS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(part(s)>=6 && s.getValue(DRESSED))return dress(s,l,pos,p,ItemStack.EMPTY);
            return super.useWithoutItem(s,l,pos,p,hit);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moving){
            if(part(s)==MASTER && s.getValue(DRESSED) && !l.getBlockState(pos).is(this))popResource(l,pos,item(SPRAY));
            super.affectNeighborsAfterRemoval(s,l,pos,moving);
        }
        @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r){
            if(part(s)!=1 || !s.getValue(LIT))return;
            l.addParticle(ParticleTypes.SMALL_FLAME,pos.getX()+r.nextDouble(),pos.getY()+.68,pos.getZ()+.5,0,.014,0);
            if(r.nextInt(9)==0)l.playLocalSound(pos,SoundEvents.FIRE_AMBIENT,SoundSource.BLOCKS,.45F,1,false);
        }
    }

    private abstract static class Seated extends MultiDecorationBlock implements Seat.Sittable {
        Seated(Properties p){super(p);}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){return masterPos(pos,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(l instanceof ServerLevel server) Seat.sit(server,pos,s,p);
            return InteractionResult.SUCCESS;
        }
    }

    static final class Chair extends Seated {
        private static final IntegerProperty PART=IntegerProperty.create("part",0,1);
        private static final int[][] CELLS=box(1,2,1);
        private static final Map<Direction,VoxelShape[]> SHAPE=shapesOf(CELLS,
                new double[]{1,0,1,15,10,15},new double[]{1,10,1,3,15,15},
                new double[]{13,10,1,15,15,15},new double[]{1,10,13,15,25,16});
        Chair(Properties p){super(p);}
        @Override public int[][] cells(){return CELLS;}
        @Override public IntegerProperty partProperty(){return PART;}
        @Override public double seatHeight(BlockState s){return 10/16.;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            return SHAPE.get(s.getValue(FACING))[part(s)];
        }
    }

    static final class Lounger extends Seated {
        private static final IntegerProperty PART=IntegerProperty.create("part",0,2);
        // Foot, cushion, raised headrest. The rider sits on the second cell.
        private static final int[][] CELLS={{0,0,0},{0,0,1},{0,1,1}};
        private static final Map<Direction,VoxelShape[]> SHAPE=shapesOf(CELLS,
                new double[]{1,0,0,4,4,31},new double[]{12,0,0,15,4,31},new double[]{0,4,1,16,7,30},
                new double[]{0,7,15,16,8,30},new double[]{0,8,27,16,13,31},new double[]{0,13,29,16,20,32});
        Lounger(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(LOAD,0));}
        @Override public int[][] cells(){return CELLS;}
        @Override public IntegerProperty partProperty(){return PART;}
        private static final class Loaded {
            static final Map<Direction,VoxelShape[]> shapes=new EnumMap<>(Direction.class);
            static {
                TRAYS.forEach((f,trays)->{
                    VoxelShape[] combined=new VoxelShape[trays.length];
                    for(int i=1;i<trays.length;i++)
                        combined[i]=Shapes.or(SHAPE.get(f)[MASTER],trays[i].move(0,7/16.,0));
                    shapes.put(f,combined);
                });
            }
        }
        @Override public double seatHeight(BlockState s){return .5;}
        @Override public BlockPos seatCell(BlockGetter l,BlockPos pos,BlockState s){
            return partPos(masterPos(pos,s),s.getValue(FACING),1);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(LOAD);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){
            var base=SHAPE.get(s.getValue(FACING))[part(s)];
            return part(s)==MASTER && s.getValue(LOAD)>0?Loaded.shapes.get(s.getValue(FACING))[s.getValue(LOAD)]:base;
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
            if(part(s)!=MASTER)return held.isEmpty()?InteractionResult.TRY_WITH_EMPTY_HAND:InteractionResult.PASS;
            return insert(held,s,l,pos,p);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(part(s)==MASTER && s.getValue(LOAD)>0)return take(s,l,pos,p,hit);
            return super.useWithoutItem(s,l,pos,p,hit);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moving){
            if(part(s)==MASTER && !l.getBlockState(pos).is(this))spill(s,l,pos,true);
            super.affectNeighborsAfterRemoval(s,l,pos,moving);
        }
        @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r){
            if(part(s)==MASTER)steam(s,l,pos,r,7);
        }
    }

    private static final EnumMap<Direction,VoxelShape[]> TRAYS=new EnumMap<>(Direction.class);
    static {
        for(Direction f:Direction.Plane.HORIZONTAL){
            var shapes=new VoxelShape[9];
            for(int n=1;n<=8;n++){
                List<double[]> boxes=new ArrayList<>();
                boxes.add(new double[]{.5,0,2,15.5,2.5,14});
                if(has(n,0))boxes.add(new double[]{7,1,6,14,8,12});
                if(has(n,1))boxes.add(new double[]{2,1,3,7,7,8});
                if(has(n,2))boxes.add(new double[]{2,1,8,7,7,13});
                shapes[n]=LongDecorationBlock.shape(boxes.toArray(double[][]::new),f);
            }
            TRAYS.put(f,shapes);
        }
    }
    private static VoxelShape servingShape(BlockState s){
        return TRAYS.get(s.getValue(HorizontalDirectionalBlock.FACING))[Math.max(1,s.getValue(LOAD))];
    }
    static final class Tray extends FacingDecorationBlock {
        Tray(Properties p){super(p,new double[]{.5,0,2,15.5,2.5,14});registerDefaultState(defaultBlockState().setValue(LOAD,1));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(LOAD);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return servingShape(s);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
            return insert(held,s,l,pos,p);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            return take(s,l,pos,p,hit);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel l,BlockPos pos,boolean moving){
            super.affectNeighborsAfterRemoval(s,l,pos,moving);
            if(!l.getBlockState(pos).is(this))spill(s,l,pos,false);
        }
        @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r){steam(s,l,pos,r,0);}
    }
    private static boolean has(int load,int slot){return load>0 && ((load-1)&(1<<slot))!=0;}
    private static InteractionResult insert(ItemStack held,BlockState s,Level l,BlockPos pos,Player p){
        if(held.isEmpty())return InteractionResult.TRY_WITH_EMPTY_HAND;
        int load=s.getValue(LOAD),next=0;
        String id=TRAY;
        if(load==0 && held.is(block(TRAY).asItem())) next=1;
        else if(load>0)for(int i=0;i<TOP.length;i++)if(held.is(block(TOP[i]).asItem())){
            if(has(load,i))return InteractionResult.FAIL;
            id=TOP[i];next=load+(1<<i);break;
        }
        if(next==0)return InteractionResult.PASS;
        if(!l.isClientSide()){
            if(!Authority.mayChange(l,p,pos)||!plain(p,held,id))return InteractionResult.FAIL;
            if(!change(l,pos,s.setValue(LOAD,next)))return InteractionResult.FAIL;
            held.consume(1,p);
        }
        return InteractionResult.SUCCESS;
    }
    private static InteractionResult take(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
        int load=s.getValue(LOAD);
        if(load<=1 && !(s.getBlock() instanceof Lounger))return InteractionResult.PASS;
        if(l.isClientSide())return InteractionResult.SUCCESS;
        if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
        if(load==1){
            if(!change(l,pos,s.setValue(LOAD,0)))return InteractionResult.FAIL;
            give(p,TRAY);
        }else{
            Direction f=s.getValue(HorizontalDirectionalBlock.FACING);
            var delta=hit.getLocation().subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos));
            double side=delta.x*f.getClockWise().getStepX()+delta.z*f.getClockWise().getStepZ();
            double front=delta.x*f.getStepX()+delta.z*f.getStepZ();
            int i=side>0?0:front>0?1:2;
            if(!has(load,i))i=Integer.numberOfTrailingZeros(load-1);
            if(!change(l,pos,s.setValue(LOAD,load-(1<<i))))return InteractionResult.FAIL;
            give(p,TOP[i]);
        }
        return InteractionResult.SUCCESS;
    }
    private static void spill(BlockState s,ServerLevel l,BlockPos pos,boolean includeTray){
        int load=s.getValue(LOAD);
        if(includeTray && load>0)Block.popResource(l,pos,item(TRAY));
        for(int i=0;i<TOP.length;i++)if(has(load,i))Block.popResource(l,pos,item(TOP[i]));
    }
    private static void steam(BlockState s,Level l,BlockPos pos,RandomSource r,int rise){
        if(!has(s.getValue(LOAD),0)||r.nextInt(3)!=0)return;
        Direction f=s.getValue(HorizontalDirectionalBlock.FACING);
        Direction side=f.getClockWise();
        l.addParticle(ParticleTypes.CLOUD,pos.getX()+.5+(2.5*side.getStepX()-f.getStepX())/16,
                pos.getY()+(rise+8)/16.,pos.getZ()+.5+(2.5*side.getStepZ()-f.getStepZ())/16,0,.008,0);
    }
    private static final class Mug extends FacingDecorationBlock {
        Mug(Properties p){super(p,new double[][]{{5,0,5,11,7,11},{11,1,7,13,6,9}});}
        @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r){
            if(r.nextInt(3)==0)l.addParticle(ParticleTypes.CLOUD,pos.getX()+.5,pos.getY()+.48,pos.getZ()+.5,0,.008,0);
        }
    }
    private static final class Lantern extends FacingDecorationBlock {
        Lantern(Properties p){
            super(p,new double[][]{{4,0,4,12,10,12},{5,10,7,11,15,9}});
            registerDefaultState(defaultBlockState().setValue(LIT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            super.createBlockStateDefinition(b);b.add(LIT);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide()){
                if(!Authority.mayChange(l,p,pos))return InteractionResult.FAIL;
                if(!change(l,pos,s.cycle(LIT)))return InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS;
        }
    }
}
