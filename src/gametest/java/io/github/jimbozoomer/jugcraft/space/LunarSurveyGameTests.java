package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import static io.github.jimbozoomer.jugcraft.space.FieldPlates.*;
import static io.github.jimbozoomer.jugcraft.space.MarsSoundingGameTests.go;

public final class LunarSurveyGameTests {
    static final BlockPos[] LENS={new BlockPos(0,2,-1),new BlockPos(-1,1,-1),new BlockPos(0,-6,-3)};
    static final BlockPos[] ENTRY={new BlockPos(0,1,5),new BlockPos(-1,1,4),new BlockPos(-3,1,6)};
    static BlockPos find(ServerLevel w,int k){
        var origin=new BlockPos(12720,0,13544);
        for(int farther=0;farther<PAGES;farther++){
            for(var m:SurveyField.nearest(w,origin,farther)){
                if(m.kind()!=k)continue;
                var q=m.center().offset(LENS[k]);
                w.getChunkAt(q);
                int top=w.getHeight(Heightmap.Types.WORLD_SURFACE,q.getX(),q.getZ());
                for(int y=top;y>=top-24;y--)if(w.getBlockState(q.atY(y)).is(CAMERAS[k]))
                    return q.atY(y).subtract(LENS[k]);
            }
        }
        throw new AssertionError("Neither bearing reached survey "+k);
    }
    private static void use(ServerPlayer p,ExpeditionPath path,BlockPos at){
        var hit=path.reach(at);
        if(!p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit).consumesAction())
            throw new AssertionError("Cannot reach "+at);
    }
    @GameTest public void surveyOnFoot(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var p=TestPlayers.survivor(h);
        var home=p.level();var back=p.blockPosition();
        try{
            go(p,w,find(w,0).above(8));
            var book=new ItemStack(NOTES);
            p.setItemInHand(InteractionHand.MAIN_HAND,book);
            var seen=new java.util.HashSet<BlockPos>();
            for(int page=0;page<PAGES;page++){
                p.setShiftKeyDown(page!=0);
                NOTES.use(w,p,InteractionHand.MAIN_HAND);
                h.assertTrue(FieldPlates.page(book)==page,"Advance the held field book");
                var marks=SurveyField.nearest(w,p.blockPosition(),page);
                h.assertTrue(marks.size()==3,"One of each site on each page");
                for(var mark:marks)h.assertTrue(seen.add(mark.center()),"Show fresh bearings");
            }
            p.setShiftKeyDown(false);
            NOTES.use(w,p,InteractionHand.MAIN_HAND);
            h.assertTrue(FieldPlates.page(book)==0,"Reading normally returns to nearby sites");
            for(int i=0;i<3;i++){
                var c=find(w,i);
                var entry=c.offset(ENTRY[i]);
                go(p,w,entry);
                var path=new ExpeditionPath(p);
                var camera=c.offset(LENS[i]);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER,2));
                use(p,path,camera);
                h.assertTrue(p.getMainHandItem().getCount()==1 && p.getInventory().countItem(PRINTS[i].asItem())==1,
                        "One sheet per copy at "+i);
                h.assertTrue(w.getBlockState(camera).is(CAMERAS[i]),"Leave the negative for other visitors");
                if(i==2){
                    var nest=c.offset(4,-4,0);
                    p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    use(p,path,nest);
                    h.assertTrue(p.getInventory().countItem(Items.STRING)==4 && p.getInventory().countItem(COCOON)==1,
                            "Collect native silk and brood");
                    use(p,path,nest);
                    h.assertTrue(p.getInventory().countItem(COCOON)==1,"One brood per harvest");
                    for(int j=0;j<2;j++)w.getBlockState(nest).randomTick(w,nest,w.getRandom());
                    h.assertTrue(w.getBlockState(nest).getValue(SILK)==2,"Regrow beside willow leaves");
                }
                path.walk(entry,v->BlockPos.containing(v).equals(entry));
            }
        }finally{go(p,home,back);}
        h.succeed();
    }
    @GameTest public void preserveOccupiedSite(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var c=find(w,0).offset(96,45,0);
        // A whole flat patch of valid regolith except for one player block
        // inside the proposed shed. Even the far side must stay untouched.
        for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)
            w.setBlockAndUpdate(c.offset(x,0,z),Spaceflight.DUST.defaultBlockState());
        var mark=c.offset(7,1,-2);
        w.setBlockAndUpdate(mark,Blocks.DIAMOND_BLOCK.defaultBlockState());
        h.assertTrue(!SurveyField.placeAt(w,c,0,Heightmap.Types.WORLD_SURFACE) && w.getBlockState(mark).is(Blocks.DIAMOND_BLOCK)
                && w.isEmptyBlock(c.offset(LENS[0])) && w.getBlockState(c).is(Spaceflight.DUST),"Abort the entire site");
        w.removeBlock(mark,false);
        h.assertTrue(SurveyField.placeAt(w,c,0,Heightmap.Types.WORLD_SURFACE),"Unobstructed control");
        h.succeed();
    }
    @GameTest public void printAndSpinAtHome(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var q=h.absolutePos(new BlockPos(2,1,2));
        go(p,w,q.south(2));
        w.setBlockAndUpdate(q,PRINTS[0].defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER));
        use(p,new ExpeditionPath(p),q);
        h.assertTrue(p.getInventory().countItem(PRINTS[0].asItem())==1,"Copy a hanging picture away from the Moon");
        w.setBlockAndUpdate(q,ROOST.defaultBlockState());
        w.getBlockState(q).randomTick(w,q,w.getRandom());
        h.assertTrue(w.getBlockState(q).getValue(SILK)==0,"No spinning on bare ground");
        w.setBlockAndUpdate(q.below(),LunarTimber.PEAR.leaves.defaultBlockState());
        w.getBlockState(q).randomTick(w,q,w.getRandom());
        h.assertTrue(w.getBlockState(q).getValue(SILK)==1,"Pear leaves feed a transplanted roost");
        h.succeed();
    }
}
