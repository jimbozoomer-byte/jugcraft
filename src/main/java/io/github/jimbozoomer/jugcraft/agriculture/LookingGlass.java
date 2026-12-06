package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Painted mirrors and matching sconces. These share wall placement, never the break curse. */
final class LookingGlass {
    private LookingGlass() {}

    static void register() {
        pair("gilt",2,0,12,14,15,3,6);
        pair("lily",1,1,12,15,15,2,5);
        pair("ribbon",2,0,12,14,13,4,3);
        pair("rime",1,1,12,15,14,5,5);
        pair("tide",1,1,12,15,13,5,4);
        pair("abbey",2,1,12,14,15,3,6);
        pair("walnut",0,1,9,16,15,5,4);
        pair("holly",0,1,12,16,15,2,5);
    }

    private static void pair(String id,int left,int bottom,int front,int right,int top,int lampLeft,int lampFront) {
        String prefix="vanity_"+id;
        ChristmasFurnishings.register(prefix+"_mirror",Blocks.SPRUCE_PLANKS,p->
            new CoquetteDecor.Piece(p.noCollision(),CoquetteDecor.Mount.WALL,left,bottom,front,right,top,16));
        ChristmasFurnishings.register(prefix+"_sconce",Blocks.SPRUCE_PLANKS,p->
            new CoquetteDecor.Piece(p.noCollision().lightLevel(s->13),CoquetteDecor.Mount.WALL,
                lampLeft,3,lampFront,16-lampLeft,15,16));
    }
}
