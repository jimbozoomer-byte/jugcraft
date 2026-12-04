package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;

/** A little canvas lean-to between the large halls. Never place half a camp on a cliff.
 * This is scenery and supplies. Real patrols still obey the normal hostile cap.
 */
final class PatrolCamp {
    private static final ResourceKey<LootTable> CACHE=ResourceKey.create(Registries.LOOT_TABLE,Jugcraft.id("chests/cinder_camp"));
    private final BlockPos center;
    private final Direction front;
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();

    private PatrolCamp(BlockPos center,Direction front) {
        this.center=center;
        this.front=front;
    }

    private BlockPos at(int x,int y,int z) {
        return center.relative(front.getClockWise(),x).relative(front,-z).above(y);
    }

    private void prop(int x,int y,int z,String key) {
        var state=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("krampus_"+key)).defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING,front);
        if (state.hasProperty(BlockStateProperties.LIT)) state=state.setValue(BlockStateProperties.LIT,true);
        blocks.put(at(x,y,z),state);
    }

    static boolean place(WorldGenLevel world,BlockPos origin,Direction front,RandomSource random) {
        if (Math.abs(origin.getX())<32 && Math.abs(origin.getZ())<32) return false;
        var camp=new PatrolCamp(origin,front);
        return camp.build(world,random);
    }

    private boolean build(WorldGenLevel w,RandomSource random) {
        var wood=Krampus.block("mourning_planks").defaultBlockState();
        var leg=Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int x=-3;x<=3;x++) for (int z=-3;z<=2;z++) {
            for (int y=0;y<=6;y++) {
                var pos=at(x,y,z);
                if (!w.ensureCanWrite(pos) || !w.isEmptyBlock(pos)) return false;
            }
            // The porch bridges small dips. Reject buried entrances and exposed foundations.
            boolean supported=false;
            for (int y=-1;y>=-3;y--) {
                var pos=at(x,y,z);
                if (!w.ensureCanWrite(pos)) return false;
                if (CrookedGrove.ground(w.getBlockState(pos))) { supported=true; break; }
                if (!w.isEmptyBlock(pos)) return false;
                blocks.put(pos,Blocks.COARSE_DIRT.defaultBlockState());
            }
            if (!supported) return false;
            if (Math.abs(x)<=2 && z>=-1) blocks.put(at(x,-1,z),wood);
        }
        boolean post=random.nextBoolean();
        var cloth=(post?Blocks.WOOL.red():Blocks.WOOL.green()).defaultBlockState();
        var trim=Krampus.block("ash_mint").defaultBlockState();
        for (int x=-2;x<=2;x++) {
            for (int z=-1;z<=2;z++) {
                int y=4-Math.abs(x);
                blocks.put(at(x,y,z),z==0?trim:cloth);
                if (z==-1) blocks.put(at(x,y,-2),x%2==0?cloth:trim);
                if (z==1 && x==0) blocks.put(at(x,y+1,z),Blocks.SNOW.defaultBlockState());
                if (z==2) for (int i=0;i<y;i++) blocks.put(at(x,i,z),cloth);
            }
        }
        var fence=Blocks.DARK_OAK_FENCE.defaultBlockState();
        var brass=Krampus.block("clockwork_brass").defaultBlockState();
        for (int side:new int[]{-2,2}) {
            for (int z:new int[]{-1,2}) {
                blocks.put(at(side,0,z),leg);
                blocks.put(at(side,1,z),fence);
                blocks.put(at(side,2,z),brass);
            }
            for (int z=-2;z<=2;z++) blocks.put(at(side,3,z),Blocks.SNOW.defaultBlockState());
            blocks.put(at(side,0,-2),wood);
            blocks.put(at(side,1,-2),Blocks.LANTERN.defaultBlockState());
        }
        for (int z=-3;z<=-2;z++) for (int x=-1;x<=1;x++)
            blocks.put(at(x,-1,z),Krampus.block(x==0?"cloven_tiles":"mourning_planks").defaultBlockState());
        blocks.put(at(0,1,2),Krampus.block("ember_glass").defaultBlockState());
        blocks.put(at(0,2,2),brass);
        for (int y=3;y<=5;y++) blocks.put(at(-2,y,-1),Blocks.SPRUCE_FENCE.defaultBlockState());
        blocks.put(at(-2,6,-1),Krampus.block("ember_glass").defaultBlockState());
        blocks.put(at(-3,5,-1),cloth);
        blocks.put(at(-3,4,-1),trim);
        blocks.put(at(0,3,-1),Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        prop(-1,0,1,"bedroll");
        prop(-2,0,0,"pack");
        prop(1,0,-2,"fire");
        prop(-1,0,-2,post?"sled":"soup");
        prop(2,0,0,"standard");
        var cache=at(1,0,1);
        prop(1,1,1,post?"post_slot":"purse");
        blocks.put(cache,Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING,front));
        blocks.forEach((pos,state)->w.setBlock(pos,state,2));
        RandomizableContainer.setBlockEntityLootTable(w,random,cache,CACHE);
        return true;
    }
}
