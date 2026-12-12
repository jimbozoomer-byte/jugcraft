package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import static net.minecraft.world.level.block.Blocks.*;

/** A single reserved chamber in a void dimension. The ledger goes down last as the completion marker. */
final class OfficeRoom {
    static Block LEDGER, BOOKS, RUG, GLASS;
    private final Map<BlockPos,BlockState> cells = new LinkedHashMap<>();

    static void register() {
        LEDGER = block("reapers_ledger", 10, true);
        BOOKS = block("office_folios", 0, false);
        RUG = block("office_carpet", 0, true);
        GLASS = block("office_lancet", 9, false);
    }

    private static Block block(String id, int light, boolean open) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(id));
        var properties = BlockBehaviour.Properties.of().setId(key).strength(-1, 3600000)
                .pushReaction(PushReaction.IMMOVEABLE).noLootTable().lightLevel(s -> light);
        if (open) properties.noOcclusion().noCollision();
        return Registry.register(BuiltInRegistries.BLOCK, key,
                id.equals("office_carpet") || id.equals("office_lancet") ? new Tile(properties) : new Block(properties));
    }

    static final class Tile extends Block {
        static final IntegerProperty DESIGN = IntegerProperty.create("design", 0, 8);
        Tile(Properties properties) { super(properties); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(DESIGN);
        }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return state.is(RUG) ? box(0,0,0,16,1,16) : super.getShape(state, level, pos, context);
        }
    }

    static boolean prepare(ServerLevel level) {
        if (level.dimension() != DeathsOffice.REALM) return false;
        if (level.getBlockState(DeathsOffice.BOOK).is(LEDGER)) return OfficeGate.complete(level, DeathsOffice.EXIT);
        OfficeRoom room = new OfficeRoom();
        room.plan();
        for (var entry : room.cells.entrySet()) {
            BlockState old = level.getBlockState(entry.getKey());
            if (!old.isAir() && !old.is(entry.getValue().getBlock())) return false;
        }
        for (var entry : room.cells.entrySet()) {
            if (!level.getBlockState(entry.getKey()).isAir()) continue;
            if (!level.setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
        }
        return true;
    }

    private void put(int x,int y,int z,Block block) { put(x,y,z,block.defaultBlockState()); }
    private void put(int x,int y,int z,BlockState block) { cells.put(new BlockPos(x,65+y,z),block); }
    private void fill(int x,int y,int z,int X,int Y,int Z,Block b) {
        for (int i=x;i<=X;i++) for(int j=y;j<=Y;j++) for(int k=z;k<=Z;k++) put(i,j,k,b);
    }
    private void candles(int x,int y,int z,int count) {
        put(x,y,z,CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,count).setValue(CandleBlock.LIT,true));
    }
    private void chain(int x,int from,int to,int z) {
        for (int y=from;y<=to;y++) put(x,y,z,IRON_CHAIN);
        put(x,from-1,z,SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
    }

    private void plan() {
        // Parquet stone, a violet runner with a woven three-panel skull, and a vaulted nave.
        for (int x=-10;x<=10;x++) for (int z=-9;z<=14;z++) {
            int rise = Math.min(6,10-Math.abs(x));
            int ceiling = 7+rise;
            put(x,-1,z, (Math.floorMod(x*31+z*13,9)<2) ? POLISHED_BLACKSTONE_BRICKS : POLISHED_DEEPSLATE);
            put(x,ceiling,z,DEEPSLATE_TILES);
            if (Math.abs(x)==10 || z==-9 || z==14) fill(x,0,z,x,ceiling,z,DEEPSLATE_BRICKS);
            if (Math.abs(x)<=3 && z>=2 && z<=9) {
                if (Math.abs(x)<=1 && z>=4 && z<=6) put(x,0,z,RUG.defaultBlockState()
                        .setValue(Tile.DESIGN,(z-4)*3+x+1));
                else put(x,0,z, Math.abs(x)==3 || z==2 || z==9 ? CARPET.black() : CARPET.purple());
            }
        }
        for (int z : new int[]{-8,-3,3,9,13}) {
            for (int side : new int[]{-1,1}) {
                int x=side*9;
                fill(x,0,z,x,7,z,POLISHED_BLACKSTONE_BRICKS);
                put(x,0,z,CHISELED_POLISHED_BLACKSTONE);
                put(x,6,z,GILDED_BLACKSTONE);
                for (int step=0;step<6;step++) {
                    put(side*(8-step),7+step,z,POLISHED_BLACKSTONE);
                    put(side*(8-step),8+step,z,CHISELED_DEEPSLATE);
                }
                if (z!=13) chain(side*6,6,10,z);
            }
            fill(-2,12,z,2,12,z,POLISHED_BLACKSTONE);
            put(0,12,z,GILDED_BLACKSTONE);
        }
        // Backlit triptychs behind the hood. Recessed shelves alternate with candle stands.
        for (int center : new int[]{-5,0,5}) {
            int base=center==0?5:3;
            for (int row=0;row<3;row++) for(int col=0;col<3;col++)
                put(center+col-1,base+2-row,-9,GLASS.defaultBlockState().setValue(Tile.DESIGN,row*3+col));
            fill(center-1,base-1,-8,center+1,base-1,-8,POLISHED_BLACKSTONE_BRICKS);
            for (int dx : new int[]{-2,2}) fill(center+dx,0,-8,center+dx,base+2,-8,POLISHED_BASALT);
            put(center,base+3,-8,CHISELED_POLISHED_BLACKSTONE);
        }
        for (int side : new int[]{-1,1}) {
            int x=side*9;
            for (int z=-7;z<=12;z++) {
                if (z==-3 || z==3 || z==9) continue;
                put(x,0,z,DARK_OAK_PLANKS);
                fill(x,1,z,x,4,z,BOOKS);
                put(x,5,z,DARK_OAK_SLAB);
            }
            for (int z : new int[]{-4,2,8}) {
                put(side*5,0,z,POLISHED_BLACKSTONE_BRICKS);
                put(side*5,1,z,POLISHED_BLACKSTONE_WALL);
                put(side*5,2,z,CHISELED_POLISHED_BLACKSTONE);
                candles(side*5,3,z,4);
            }
            fill(side*4,0,-6,side*4,1,-6,DARK_OAK_PLANKS);
            put(side*4,2,-6,SOUL_LANTERN);
        }
        // Sunken fireplace with an actual warm light source and a non-flammable chimney.
        fill(-9,0,-2,-8,6,2,POLISHED_BLACKSTONE_BRICKS);
        fill(-8,0,-1,-8,2,1,DEEPSLATE_TILES);
        for(int z=-1;z<=1;z++) {
            put(-8,0,z,CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE,false));
            cells.remove(new BlockPos(-8,66,z));
            cells.remove(new BlockPos(-8,67,z));
            put(-7,0,z,IRON_BARS);
        }
        fill(-7,3,-2,-7,3,2,POLISHED_BLACKSTONE_SLAB);
        // Writing desk, brass corner feet and an open ledger facing the entrance.
        for(int x=-3;x<=3;x++) {
            put(x,0,0,Math.abs(x)==3 ? GILDED_BLACKSTONE : DARK_OAK_PLANKS);
            put(x,0,-1,DARK_OAK_PLANKS);
        }
        candles(-3,1,0,3);
        candles(3,1,0,2);
        put(-2,1,-1,BOOKS);
        put(2,1,-1,DECORATED_POT);
        put(0,0,-6,CHISELED_POLISHED_BLACKSTONE);
        put(0,1,-6,SOUL_LANTERN);
        cells.putAll(OfficeGate.plan(DeathsOffice.EXIT,Direction.NORTH));
        put(0,1,0,LEDGER);
    }
}
