package io.github.jimbozoomer.jugcraft.space;

import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.Kind;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

final class GuildDecor {
    private static final Block[] WINDOWS=new Block[3],AWNINGS=new Block[3];
    static final IntegerProperty PANEL=IntegerProperty.create("panel",0,24);
    static final Block BAND=block("guild_filleting",stone(),Block::new);
    static final Block CHALK=block("moon_chalk",stone(),Block::new);
    static final Block SLATE=block("tide_slate",stone(),Block::new);
    static final Block MAP=block("chart_keepers_desk_set",wood(),p->new Display(p,Shapes.or(
        Block.box(1,0,1,15,2,15),Block.box(9,2,7,14,7,13))));
    static final Block AIR_RACK=block("porters_cylinder_rack",wood(),p->new Display(p,Block.box(1,0,3,15,12,13)));
    private static BlockBehaviour.Properties stone(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS);
    }
    private static BlockBehaviour.Properties wood(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion();
    }
    static void register(){
        for(Kind kind:Kind.values()){
            WINDOWS[kind.ordinal()]=block(kind.id+"_rose_glass",stone().lightLevel(s->10),Rose::new);
            AWNINGS[kind.ordinal()]=block(kind.id+"_awning",wood(),p->new Display(p,Shapes.or(
                Block.box(0,1,0,16,9,2),Block.box(0,6,2,16,11,8),Block.box(0,10,8,16,15,16))));
        }
    }
    static Block window(Kind k){return WINDOWS[k.ordinal()];}
    static Block awning(Kind k){return AWNINGS[k.ordinal()];}
    static BlockState facing(Block b,Direction d){return b.defaultBlockState().setValue(StationFittings.FACE,d);}
    private static final class Rose extends LunarArchive.Panel {
        Rose(Properties p){super(p);}
        @Override IntegerProperty tile(){return PANEL;}
        @Override int size(){return 5;}
    }
    private static final class Display extends StationFittings.Facing {
        private final Map<Direction,VoxelShape> shapes;
        Display(Properties p,VoxelShape shape){super(p);shapes=Shapes.rotateHorizontal(shape);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
            return shapes.get(s.getValue(StationFittings.FACE));
        }
    }
}
