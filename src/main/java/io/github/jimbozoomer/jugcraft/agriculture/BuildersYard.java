package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.Gson;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ordinary building blocks keep vanilla joining, waterlogging and mining rules.
 * Only the storage pieces have a block entity. The models and shapes share tools/builders_yard.py. */
final class BuildersYard {
    private BuildersYard() {}

    private record Piece(String id, String kind, String material, double[][] boxes, int light, String base) {}

    static void register() {
        try (var reader = new InputStreamReader(Objects.requireNonNull(BuildersYard.class
                .getResourceAsStream("/data/jugcraft/builders_yard.json")), StandardCharsets.UTF_8)) {
            for (Piece piece : new Gson().fromJson(reader, Piece[].class)) register(piece);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the builders' yard", e);
        }
    }

    private static void register(Piece piece) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(piece.id));
        Block material = switch (piece.material) {
            case "metal" -> Blocks.IRON_BLOCK;
            case "wood" -> Blocks.SPRUCE_PLANKS;
            case "cloth" -> Blocks.WOOL.red();
            default -> Blocks.STONE_BRICKS;
        };
        var p = Properties.ofFullCopy(material).setId(key);
        if (piece.light > 0) p.lightLevel(s -> piece.light);
        if (!piece.kind.equals("cube")) p.noOcclusion();
        Block block = switch (piece.kind) {
            case "cube" -> new Block(p);
            case "slab" -> new SlabBlock(p);
            case "stairs" -> new StairBlock(BuiltInRegistries.BLOCK.getValue(Jugcraft.id(piece.base)).defaultBlockState(),p);
            case "wall" -> new WallBlock(p.forceSolidOn());
            case "elbow" -> new Elbow(p,piece.boxes);
            case "prop" -> new FacingDecorationBlock(p,piece.boxes);
            case "standard" -> new Standard(p.noCollision(),piece.boxes);
            case "cloth" -> new FacingDecorationBlock(p.noCollision(),piece.boxes);
            case "chair" -> new HomeInteriors.Chair(p,8,piece.boxes);
            case "skylight" -> new Sunline.Roof(p);
            case "transom" -> new Sunline.Vent(p,piece.boxes);
            case "bay" -> new Sunline.Number(p,piece.boxes);
            case "swing" -> new Sunline.Door(p.pushReaction(PushReaction.POPPED));
            case "window" -> new MillFittings.Sash(p,piece.boxes);
            case "shutter" -> new io.github.jimbozoomer.jugcraft.building.OwnerGarageDoor(p);
            case "ladder" -> new LadderBlock(p);
            case "stripe" -> new FacingDecorationBlock(p,piece.boxes);
            case "clock" -> new MillFittings.Clock(p,piece.boxes);
            case "energy","tank","stock" -> new MillFittings.Meter(p,piece.boxes,piece.kind);
            case "shift","beacon" -> new MillFittings.Signal(p,piece.boxes,piece.kind.equals("shift"));
            case "table","row" -> new Row(p,piece.boxes);
            case "shelf" -> new PantryShelfBlock(p.pushReaction(PushReaction.IMMOVEABLE),true);
            case "coffer" -> new Store(p.pushReaction(PushReaction.IMMOVEABLE),piece.boxes);
            case "gate" -> new Portcullis(p.pushReaction(PushReaction.POPPED));
            case "bell","lute","harp" -> new Instrument(p,piece);
            default -> throw new IllegalArgumentException("Unknown construction piece "+piece.id);
        };
        Registry.register(BuiltInRegistries.BLOCK,key,block);
        if (block instanceof PantryShelfBlock)
            ((FabricBlockEntityType)JugcraftAgriculture.PANTRY_SHELF_ENTITY).addValidBlock(block);
        if (block instanceof Store)
            ((FabricBlockEntityType)JugcraftAgriculture.KITCHEN_CABINET_ENTITY).addValidBlock(block);
        var itemKey = ResourceKey.create(Registries.ITEM,Jugcraft.id(piece.id));
        var item = Registry.register(BuiltInRegistries.ITEM,itemKey,
                new BlockItem(block,new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(out -> out.accept(item));
    }

    private static final class Elbow extends FacingDecorationBlock {
        private static final BooleanProperty UP=net.minecraft.world.level.block.state.properties.BlockStateProperties.UP;
        private final java.util.Map<Direction,VoxelShape> rising=new java.util.EnumMap<>(Direction.class);
        Elbow(Properties p,double[][] boxes) {
            super(p,boxes);
            var reflected=new double[boxes.length][];
            for(int i=0;i<boxes.length;i++){
                var b=boxes[i];
                reflected[i]=new double[]{b[0],16-b[4],b[2],b[3],16-b[1],b[5]};
            }
            for(var f:Direction.Plane.HORIZONTAL)rising.put(f,LongDecorationBlock.shape(reflected,f));
            registerDefaultState(defaultBlockState().setValue(UP,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UP);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var face=c.getClickedFace();
            boolean up=face==Direction.DOWN || face!=Direction.UP && c.getClickLocation().y-c.getClickedPos().getY()>.5;
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite()).setValue(UP,up);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
            return s.getValue(UP)?rising.get(s.getValue(FACING)):super.getShape(s,l,p,c);
        }
    }

    private static final class Store extends KitchenCabinetBlock {
        private final java.util.Map<Direction,VoxelShape> shapes = new java.util.EnumMap<>(Direction.class);
        Store(Properties p,double[][] boxes) {
            super(p);
            for (Direction f : Direction.Plane.HORIZONTAL) shapes.put(f,LongDecorationBlock.shape(boxes,f));
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction d) {
            return net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(pos));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }
    }

    /** Each lane uses vanilla door placement, paired halves, hand use and redstone.
     * A raised gate leaves 29.1 pixels below the rail for a standing player. */
    private static final class Portcullis extends DoorBlock {
        private static final VoxelShape NS=Block.box(0,0,6,16,16,10), EW=Block.box(6,0,0,10,16,16);
        private static final VoxelShape UP_NS=Block.box(0,13.1,6,16,16,10), UP_EW=Block.box(6,13.1,0,10,16,16);
        Portcullis(Properties p) { super(BlockSetType.SPRUCE,p); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (!(l instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (player.isSpectator() || s.getValue(POWERED)) return InteractionResult.FAIL;
            var root=s.getValue(HALF)==DoubleBlockHalf.LOWER?pos:pos.below();
            Direction along=s.getValue(FACING).getClockWise();
            var lanes=new java.util.ArrayList<BlockPos>();
            lanes.add(root);
            for (Direction side:new Direction[]{along,along.getOpposite()}) {
                for (var at=root.relative(side);l.hasChunkAt(at);at=at.relative(side)) {
                    var other=l.getBlockState(at);
                    if (!other.is(this) || other.getValue(HALF)!=DoubleBlockHalf.LOWER || other.getValue(POWERED)
                            || other.getValue(FACING).getAxis()!=s.getValue(FACING).getAxis()) break;
                    if (lanes.size()==16) return InteractionResult.FAIL;
                    lanes.add(at);
                }
            }
            // Validate the whole opening before moving any section.
            for (var lane:lanes) for (var cell:new BlockPos[]{lane,lane.above()}) {
                if (!l.getBlockState(cell).is(this) ||
                        (!Authority.mayChange(server,player,cell) && !TownProtection.allowsPublicUse(player,server,cell)))
                    return InteractionResult.FAIL;
            }
            boolean open=!s.getValue(OPEN);
            for (var lane:lanes) {
                var lower=l.getBlockState(lane);
                if (lower.is(this)) l.setBlockAndUpdate(lane,lower.setValue(OPEN,open));
            }
            l.playSound(null,root,open?SoundEvents.IRON_DOOR_OPEN:SoundEvents.IRON_DOOR_CLOSE,SoundSource.BLOCKS,.85f,.65f);
            l.gameEvent(player,open?net.minecraft.world.level.gameevent.GameEvent.BLOCK_OPEN:
                    net.minecraft.world.level.gameevent.GameEvent.BLOCK_CLOSE,root);
            return InteractionResult.SUCCESS;
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c) {
            boolean ns=s.getValue(FACING).getAxis()==Direction.Axis.Z;
            if (!s.getValue(OPEN)) return ns ? NS : EW;
            return s.getValue(HALF)==DoubleBlockHalf.LOWER ? Shapes.empty() : ns ? UP_NS : UP_EW;
        }
    }

    /** Hang a standard at any length. Only the first panel has a pole, only the last has fringe. */
    private static final class Standard extends FacingDecorationBlock {
        static final BooleanProperty UP=net.minecraft.world.level.block.state.properties.BlockStateProperties.UP,
                DOWN=net.minecraft.world.level.block.state.properties.BlockStateProperties.DOWN;
        Standard(Properties p,double[][] boxes) {
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(UP,false).setValue(DOWN,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UP,DOWN);
        }
        private boolean joins(BlockState s,Direction f) { return s.is(this) && s.getValue(FACING)==f; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var p=c.getClickedPos();
            var f=c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING,f)
                    .setValue(UP,joins(c.getLevel().getBlockState(p.above()),f))
                    .setValue(DOWN,joins(c.getLevel().getBlockState(p.below()),f));
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
                Direction d,BlockPos other,BlockState next,RandomSource r) {
            return d.getAxis()==Direction.Axis.Y ? s.setValue(d==Direction.UP?UP:DOWN,joins(next,s.getValue(FACING))) : s;
        }
    }

    /** Touch the strings from left to right for a pentatonic scale. No sound loop or ticking entity. */
    private static final class Instrument extends FacingDecorationBlock {
        private static final int[] NOTES={0,2,4,7,9,12};
        private final String voice;
        Instrument(Properties p,Piece piece) {
            super(p,piece.boxes);
            voice=piece.kind;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (level instanceof ServerLevel world) {
                if (voice.equals("bell")) {
                    world.playSound(null,pos,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,1,.8f);
                } else {
                    Direction right=s.getValue(FACING).getCounterClockWise();
                    var here=hit.getLocation().subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos));
                    double x=.5+here.x*right.getStepX()+here.z*right.getStepZ();
                    if (voice.equals("lute")) x=(x-.5)*2+.5;
                    int note=NOTES[Math.clamp((int)(x*6),0,5)];
                    var sound=voice.equals("lute") ? SoundEvents.NOTE_BLOCK_GUITAR : SoundEvents.NOTE_BLOCK_HARP;
                    world.playSound(null,pos,sound.value(),SoundSource.RECORDS,.85f,(float)Math.pow(2,(note-5)/12.0));
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Side joins are relative to the front, including after a structure mirror. */
    static class Row extends FacingDecorationBlock {
        static final BooleanProperty CW=BooleanProperty.create("clockwise"), CCW=BooleanProperty.create("counterclockwise");
        Row(Properties p,double[][] boxes) {
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(CW,false).setValue(CCW,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CW,CCW);
        }
        private boolean joins(BlockState s,Direction front) {
            return s.is(this) && s.getValue(FACING)==front;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f=c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING,f)
                    .setValue(CW,joins(c.getLevel().getBlockState(c.getClickedPos().relative(f.getClockWise())),f))
                    .setValue(CCW,joins(c.getLevel().getBlockState(c.getClickedPos().relative(f.getCounterClockWise())),f));
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader level,ScheduledTickAccess ticks,BlockPos pos,
                Direction d,BlockPos other,BlockState neighbor,RandomSource random) {
            Direction f=s.getValue(FACING);
            if (d==f.getClockWise()) return s.setValue(CW,joins(neighbor,f));
            if (d==f.getCounterClockWise()) return s.setValue(CCW,joins(neighbor,f));
            return s;
        }
        @Override protected BlockState mirror(BlockState s,Mirror mirror) {
            return mirror==Mirror.NONE?s:super.mirror(s,mirror).setValue(CW,s.getValue(CCW)).setValue(CCW,s.getValue(CW));
        }
    }
}
