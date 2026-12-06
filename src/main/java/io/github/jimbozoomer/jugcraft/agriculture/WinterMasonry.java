package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import static io.github.jimbozoomer.jugcraft.agriculture.GingerbreadStorefront.piece;

/** Building pieces for the Bluebell Christmas and chocolate shop palettes. */
final class WinterMasonry {
    private WinterMasonry() {}

    static void register() {
        family("bluebell_porcelain", false, true);
        family("bluebell_boards", true, false);
        family("bluebell_shingles", false, false);
        for (String name : new String[]{"bow_wallpaper","wainscot","lace","quilt","candy_stripe"})
            piece("bluebell_"+name, Properties.ofFullCopy(Blocks.CHERRY_PLANKS), Block::new);
        piece("bluebell_snow_star", stone(Blocks.BRICKS), Block::new);
        for (String kind : new String[]{"milk","dark","white"})
            family("chocolate_shop_"+kind, false, true);
        for (String kind : new String[]{"tablet","wafer","mint_filling","ganache","truffle","neapolitan","checker"})
            piece("chocolate_shop_"+kind, stone(Blocks.BRICKS), Block::new);
    }

    private static Properties stone(Block template) {
        return Properties.ofFullCopy(template).strength(1.1F,3F);
    }

    private static void family(String name, boolean timber, boolean wall) {
        var base = piece(name, timber ? Properties.ofFullCopy(Blocks.CHERRY_PLANKS) : stone(Blocks.BRICKS), Block::new);
        piece(name+"_stairs", timber ? Properties.ofFullCopy(Blocks.CHERRY_STAIRS) : stone(Blocks.BRICK_STAIRS),
                p -> new StairBlock(base.defaultBlockState(),p));
        piece(name+"_slab", timber ? Properties.ofFullCopy(Blocks.CHERRY_SLAB) : stone(Blocks.BRICK_SLAB), SlabBlock::new);
        if (wall) piece(name+"_wall", stone(Blocks.BRICK_WALL), WallBlock::new);
    }
}
