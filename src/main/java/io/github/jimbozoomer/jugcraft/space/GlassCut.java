package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.Lunaryan.sell;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** The Cut lies diagonally opposite the studio on the same survey grid.
 * Its narrow north/south extent leaves both neighbors' skirts intact even
 * at twelve chunks, including the first town's special landing offset. */
public final class GlassCut {
    static final int FLOOR=78;
    static BlockPos nearest(CanalSites grid,BlockPos from){
        int s=grid.spacing()*16,x=110+s+s/2,z=38+s+s/2;
        return new BlockPos(x+2*s*Math.floorDiv(from.getX()-x+s,2*s),FLOOR,
                z+2*s*Math.floorDiv(from.getZ()-z+s,2*s));
    }
    static boolean overlaps(BlockPos c,BlockPos middle){
        return Math.abs(c.getX()-middle.getX())<=68 && Math.abs(c.getZ()-middle.getZ())<=31;
    }
    static BlockPos landing(BlockPos c){return c.offset(32,1,-6);}
    static BlockPos shop(BlockPos c){return c.offset(30,1,-12);}
    private static Block glass(String name){
        return block(name,BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(1.5f,12)
                .noOcclusion(),p->new TransparentBlock(p){});
    }
    public static final Block GLASS=glass("pressure_glass"),FAN=glass("sunburst_glass");
    static final Block RIB=block("verdigris_faience",rock(MapColor.COLOR_CYAN),Block::new);
    static final Block KILN=block("honey_kiln_bricks",rock(MapColor.TERRACOTTA_YELLOW),Block::new);
    static final Block COALS=block("glassworks_embers",rock(MapColor.COLOR_ORANGE).lightLevel(s->15),Block::new);
    static final Block PIPE=block("reed_carillon",BlockBehaviour.Properties.ofFullCopy(Blocks.NOTE_BLOCK)
            .noOcclusion(),ReedCarillon::new);
    static final Block YARD_GATE=block("glassyard_gate",rock(MapColor.TERRACOTTA_YELLOW).noOcclusion(),
            p->new FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.ACACIA,p));
    static final Item CHART=Spaceflight.item("glassway_chart",p->MarsDestination.CUT.new Chart(p));

    static MerchantOffers wares(){
        var out=new MerchantOffers();
        sell(out,GRAIN,2,GLASS,16);
        sell(out,GRAIN,1,WindPalm.DATE,2);
        sell(out,FIG,1,FAN,8);
        sell(out,OCHRE,12,KILN,12);
        sell(out,CHALK,8,RIB,8);
        sell(out,LOAF,1,COALS,4);
        sell(out,MirrorBasin.FRUIT,1,PIPE,1);
        sell(out,CHALK,3,RedArchive.PEARL,16);
        sell(out,CHALK,4,RedArchive.SHELL,12);
        sell(out,OCHRE,4,RedArchive.INK,12);
        sell(out,GRAIN,1,RedArchive.CREST,12);
        sell(out,CHALK,1,RedArchive.BED,8);
        sell(out,GRAIN,1,RedArchive.VALVE,1);
        sell(out,FIG,1,RedArchive.VOICE,1);
        return out;
    }
    static void register(){WindPalm.register();DateSquares.register();ShellDen.register();RedArchive.register();MarketPrize.register();Sailback.register();}
}
