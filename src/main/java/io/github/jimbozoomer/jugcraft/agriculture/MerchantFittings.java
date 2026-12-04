package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.Blocks;

/** Fixed models shared by player shops and the public pavilion. */
public final class MerchantFittings {
    private MerchantFittings() {}

    static void register() {
        piece("yard_bread_sign",0,1,6,16,16,16);
        piece("yard_bread_counter",0,0,0,16,16,16);
        piece("yard_buns",1,0,2,15,4,14);
        piece("yard_cake",1,0,1,15,11,15);
        piece("yard_flour",1,0,1,15,15,15);
        piece("yard_sail_sign",0,1,6,16,16,16);
        piece("yard_sail_counter",0,0,0,16,16,16);
        piece("yard_clipper",1,0,5,15,16,11);
        piece("yard_line",1,0,0,15,6,15);
        piece("yard_buoy",3,0,3,13,13,13);
        piece("yard_thread_sign",0,1,6,16,16,16);
        piece("yard_thread_counter",0,0,0,16,16,16);
        piece("yard_form",3,0,3,13,16,13);
        piece("yard_cloth",1,0,3,15,7,13);
        piece("yard_spools",1,0,2,15,9,13);
        piece("yard_clock_sign",0,1,6,16,16,16);
        piece("yard_clock_counter",0,0,0,16,16,16);
        piece("yard_mantel",1,0,4,15,12,12);
        piece("yard_gears",1,0,4,15,12,12);
        piece("yard_timer",3,0,3,13,14,13);
        piece("yard_exchange_sign",0,1,6,16,16,16);
        piece("yard_bell",3,0,3,13,7,13);
        piece("yard_light",3,0,3,13,16,13);
        piece("yard_board",0,0,4,16,15,12);
    }

    private static void piece(String id, double... box) {
        boolean wall=id.endsWith("_sign");
        var mount=wall ? CoquetteDecor.Mount.WALL : CoquetteDecor.Mount.SURFACE;
        ChristmasFurnishings.register(id,Blocks.SPRUCE_PLANKS,p->{
            if (id.equals("yard_light")) p.lightLevel(s->14);
            if (wall) p.noCollision();
            return new CoquetteDecor.Piece(p,mount,box);
        });
    }
}
