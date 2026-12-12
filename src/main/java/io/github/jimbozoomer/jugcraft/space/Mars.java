package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** The red beds of the old Martian sea. A pinch of surface dust doubles as a survey map. */
public final class Mars {
    static Properties rock(MapColor tint) {
        return Properties.ofFullCopy(Blocks.SANDSTONE).mapColor(tint).strength(1.5f,5);
    }
    private static Block stone(String key, MapColor tint) {
        return block(key,rock(tint),Block::new);
    }
    public static final Block OCHRE=block("martian_ochre",Properties.ofFullCopy(Blocks.CLAY)
            .mapColor(MapColor.COLOR_ORANGE).sound(SoundType.SAND),Block::new,Survey::new);
    public static final Block SCARP=stone("martian_scarp",MapColor.TERRACOTTA_RED);
    public static final Block CHALK=stone("martian_saltstone",MapColor.SAND);
    public static final Block SHALE=stone("martian_shale",MapColor.TERRACOTTA_BROWN);
    public static final Block ADOBE=stone("canal_adobe",MapColor.TERRACOTTA_ORANGE);
    public static final Block BRICK=stone("scarp_bricks",MapColor.TERRACOTTA_RED);
    public static final Block ASHLAR=stone("saltstone_ashlar",MapColor.SAND);
    public static final Block PAVER=stone("shale_pavers",MapColor.TERRACOTTA_BROWN);
    public static final Block WAVE=stone("canal_wave_tile",MapColor.COLOR_CYAN);
    public static final Block SUN=stone("martian_sun_tile",MapColor.GOLD);
    public static final Block LOTUS=stone("canal_lotus_border",MapColor.COLOR_CYAN);
    public static final Block FLUTE=stone("fluted_saltstone",MapColor.SAND);
    public static final Block LAMP=block("tide_lamp",rock(MapColor.COLOR_CYAN).lightLevel(s->15),Block::new);
    public static final Block STRIPE=block("madder_sailcloth",Properties.ofFullCopy(Blocks.WOOL.red()),Block::new);
    public static final Block INDIGO=block("indigo_sailcloth",Properties.ofFullCopy(Blocks.WOOL.blue()),Block::new);

    public static final Block STEP=block("saltstone_stairs",rock(MapColor.SAND),
            p->new net.minecraft.world.level.block.StairBlock(ASHLAR.defaultBlockState(),p){});
    public static final Block HALF=block("saltstone_slab",rock(MapColor.SAND),net.minecraft.world.level.block.SlabBlock::new);

    static void tell(Player p,String key,Object... args){
        p.sendSystemMessage(Component.translatable("mars.jugcraft."+key,args));
    }

    private static void jobs(ServerPlayer p,CanalSites grid){
        var here=p.blockPosition();
        var sites=grid.jobs(p.level(),here);
        boolean any=false;
        for(int k=0;k<sites.length;k++){
            var c=sites[k];
            if(c==null)continue;
            if(!any)tell(p,"jobs");
            any=true;
            double dx=c.getX()-here.getX(),dz=c.getZ()-here.getZ();
            int octant=Math.floorMod((int)Math.round(Math.atan2(dx,-dz)*4/Math.PI),8);
            var bearing=Component.translatable("mars.jugcraft.bearing_"+(dx==0 && dz==0 ? "here" : octant));
            tell(p,"job_"+k,bearing,Math.round(Math.hypot(dx,dz)),c.getX(),c.getZ());
        }
        if(!any)tell(p,"no_jobs");
    }

    private static final class Survey extends BlockItem {
        Survey(Block block,Item.Properties props){super(block,props);}
        @Override public InteractionResult use(Level w,Player player,InteractionHand hand){
            if(!w.dimension().equals(Spaceflight.MARS))return InteractionResult.PASS;
            if(player instanceof ServerPlayer p){
                var grid=CanalSites.of(p.level());
                if(!grid.enabled())tell(p,"disabled");
                else if(p.isShiftKeyDown())jobs(p,grid);
                else {
                    var at=grid.nearest(p.level().getSeed(),p.blockPosition());
                    tell(p,"bearing",at.getX(),at.getZ(),Math.round(Math.sqrt(at.distSqr(p.blockPosition().atY(at.getY())))));
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
    static void register(){
        PortHistory.register();
        TempleCraft.register();
        CanalFarm.register();
        FarmLetters.register();
        QuayWare.register();
        RiverMarket.register();
        CanalLoom.register();
        WindString.register();
        SunsetGlass.register();
        CanalChicken.register();
        MirrorBasin.register();
        GlassCut.register();
        Martian.register();
        TideArchive.register();
        ShoreReply.register();
        ZeroWorks.register();
        DustFront.register();
        OrbitalSurvey.register();
        PortKeepsakes.register();
        StudioTram.register();
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("canal_sites"),CanalSites.CODEC);
    }
    private Mars(){}
}
