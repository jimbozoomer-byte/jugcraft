package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import static io.github.jimbozoomer.jugcraft.space.StationFittings.FACE;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Portable herds and a closed glass growing bed, usable away from the Moon. */
public final class Milkglass {
    public static final Item CLOVER=item("silver_clover",Item::new);
    public static final Block BED=block("silver_clover_bed",metal().noOcclusion().randomTicks()
        .lightLevel(s->2+s.getValue(AGE)),Bed::new);
    public static final Block TILE=block("milkglass_tile",BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS),Block::new);
    public static final Block CALF_TILE=block("milkglass_calf_tile",BlockBehaviour.Properties.ofFullCopy(TILE),Block::new);
    public static final Block TIN=prop("moon_milk_can",Block.box(3,0,3,13,14,13));
    public static final Block MILK=prop("filled_moon_milk_can",Block.box(3,0,3,13,14,13));
    public static final Block CULTURE=prop("milkglass_culture",Block.box(4,0,4,12,10,12));
    public static final Block BUNDLE=prop("drained_moon_curds",Block.box(2,0,2,14,9,14));
    public static final Block PLUSH=prop("moon_calf_plush",Block.box(2,0,1,14,12,15));
    public static final Item CARRIER=item("moon_calf_carrier",p->new MoonCow.Carrier(p.stacksTo(1)));
    public static final Block VAT=machine("milkglass_vat",Creamery.Kind.VAT);
    public static final Block PRESS=machine("lunar_cheese_press",Creamery.Kind.PRESS);
    public static final Block RACK=machine("lunar_aging_rack",Creamery.Kind.RACK);
    public static final Block CLOTH=block("milkglass_cheesecloth",BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.white())
        .strength(.4f).noOcclusion().pushReaction(PushReaction.IMMOVEABLE),Creamery.HangingCloth::new);
    public static final Block CLOUD=serving("milkglass_cloud_cheese",5,.55f);
    public static final Block TOAST=serving("honey_pear_toast",9,.8f);
    static BlockEntityType<Creamery> TYPE;
    static void register(){
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("creamery"),
            FabricBlockEntityTypeBuilder.create(Creamery::new,VAT,PRESS,RACK,CLOTH).build());
        MoonCow.register();
    }
    private static Block prop(String id,VoxelShape shape){
        return block(id,BlockBehaviour.Properties.of().strength(.5f).noOcclusion(),p->new Jar(p,shape));
    }
    private static Block machine(String id,Creamery.Kind kind){
        return block(id,metal().noOcclusion().pushReaction(PushReaction.IMMOVEABLE),
            p->kind==Creamery.Kind.RACK ? new AgingRack(p) : new Creamery.StationBlock(p,kind));
    }
    static void hint(Player p,String key,Object...args){
        p.sendOverlayMessage(Component.translatable("dairy.jugcraft."+key,args));
    }
    static void give(ServerPlayer p,ItemStack stack){
        p.getInventory().placeItemBackInInventory(stack,Prediction.SERVER_ONLY);
    }

    private static final class Jar extends Tabletop {
        private final VoxelShape alongZ,alongX;
        Jar(Properties props,VoxelShape shape){
            super(props);
            registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
            alongZ=shape;
            var b=shape.bounds();
            alongX=Shapes.box(b.minZ,b.minY,b.minX,b.maxZ,b.maxY,b.maxX);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
        @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACE)));}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){
            return s.getValue(FACE).getAxis()==Direction.Axis.Z ? alongZ : alongX;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                    && Authority.mayChange(w,p,pos) && w.removeBlock(pos,false))give(p,new ItemStack(this));
            return InteractionResult.SUCCESS;
        }
    }

    static final class Bed extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(0,0,0,16,5,16),box(1,5,1,15,15,15));
        Bed(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(AGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx){return SHAPE;}
        @Override protected boolean isRandomlyTicking(BlockState s){return s.getValue(AGE)<3;}
        @Override protected void randomTick(BlockState state,ServerLevel w,BlockPos at,RandomSource random){
            if(isRandomlyTicking(state) && w.getRawBrightness(at,0)>=9)w.setBlockAndUpdate(at,state.cycle(AGE));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(level instanceof ServerLevel w && player instanceof ServerPlayer p){
                if(state.getValue(AGE)<3)hint(p,w.getRawBrightness(at,0)<9 ? "dark" : "sprouting",state.getValue(AGE)+1);
                else if(!p.isSpectator() && Authority.mayChange(w,p,at) && w.setBlockAndUpdate(at,state.setValue(AGE,0))){
                    give(p,new ItemStack(CLOVER,3));
                    w.playSound(null,at,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,1,.9f);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
}
