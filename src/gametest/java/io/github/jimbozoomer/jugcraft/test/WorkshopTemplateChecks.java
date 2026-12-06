package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.workshop.WorkshopBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Read the exported example back from disk and move it to different chunks. */
final class WorkshopTemplateChecks {
    static void copy(ServerLevel l,String name,BlockPos start) {
        var manager=l.getStructureTemplateManager();
        var id=Jugcraft.id(name);
        manager.remove(id);
        var saved=manager.get(id).orElseThrow();
        var size=saved.getSize();
        var dest=start.east(80);
        for(int x=0;x<size.getX()+16;x+=16)for(int z=0;z<size.getZ()+16;z+=16)l.getChunkAt(dest.offset(x,0,z));
        if(!saved.placeInWorld(l,dest,dest,new StructurePlaceSettings(),l.getRandom(),Block.UPDATE_CLIENTS))
            throw new AssertionError("Cannot restore "+name);
        int count=0;
        for(var p:BlockPos.betweenClosed(start,start.offset(size).offset(-1,-1,-1))){
            var before=l.getBlockState(p);
            if(before.isAir())continue;
            var after=l.getBlockState(p.east(80));
            if(!after.is(before.getBlock()))throw new AssertionError(name+" lost "+before+" at "+p+", got "+after);
            if(l.getBlockEntity(p.east(80)) instanceof WorkshopBlockEntity station){
                if(station.getItem(WorkshopBlockEntity.TOOL).isEmpty())throw new AssertionError("Missing tooling at "+p);
                count++;
            }
        }
        if(name.equals("pattern_shop_review")&&count!=2)throw new AssertionError("Expected both fitted stations");
    }
}
