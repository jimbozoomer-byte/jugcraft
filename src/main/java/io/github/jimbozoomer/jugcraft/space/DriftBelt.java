package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Materials from the rocky belt and the Drift Harbor growing galleries. */
public final class DriftBelt {
    public static final Block BRECCIA=block("drift_breccia",stone(MapColor.COLOR_GRAY),Block::new);
    public static final Block SEAM=block("ice_seamed_breccia",stone(MapColor.COLOR_LIGHT_BLUE),Block::new);
    public static final Block BRINE=block("drift_brine_ice",BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)
            .mapColor(MapColor.ICE).strength(.75f).sound(SoundType.GLASS).lightLevel(s->5),Block::new);
    public static final Block SHINGLES=block("harbor_shell_shingles",stone(MapColor.TERRACOTTA_YELLOW),Block::new);
    public static final Block DECK=block("salvager_walkplate",stone(MapColor.TERRACOTTA_BLUE),Block::new);
    public static final Block BEACON=block("amber_mooring_lamp",stone(MapColor.COLOR_ORANGE).lightLevel(s->14),Block::new);
    public static final Item DOWN=item("grip_down",Item::new);
    public static final Block LADDER=block("gripfelt_ladder",BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER)
            .sound(SoundType.WOOL).strength(.5f),GripfeltLadder::new,GripfeltLadder.Roll::new);
    public static final Item PLATE=item("grazer_molt",Item::new);
    public static final Item ROOT=item("tether_root",p->new Item(p.food(new net.minecraft.world.food.FoodProperties.Builder()
            .nutrition(3).saturationModifier(.4f).build())));
    public static final Block GARDEN=block("hanging_root_sling",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
            .strength(.7f).noOcclusion().randomTicks(),RootSling::new);
    public static final Block PIE=MoonDairy.serving("drift_root_pasty",8,.75f);

    public static final Item CHART=item("drift_harbor_chart",HarborSalvager.Chart::new);
    public static final Item TALLY=item("wreck_tally",Item::new);
    public static final Block LOCKER=block("salvage_cache",stone(MapColor.TERRACOTTA_CYAN),WreckLocker::new);

    private static BlockBehaviour.Properties stone(MapColor map) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(map).strength(1.6f,5);
    }
    static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("drift_harbor"),DriftHarbor.CODEC);
        HarborFittings.register();
        MineralBeds.register();
        DriftCrew.register();
    }
    private DriftBelt() {}
}
