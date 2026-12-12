package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Prediction;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** Locally made finishes shared by the district builders. Old chunks keep their original blocks. */
final class LunarMaterials {
    private static BlockBehaviour.Properties like(Block b) { return BlockBehaviour.Properties.ofFullCopy(b); }
    private static Block stone(String name) { return block(name,like(Blocks.STONE_BRICKS),Block::new); }
    private static Block cloth(String shade) { return block(shade+"_clover_cloth",like(Blocks.WOOL.white()),Block::new); }
    private static Block glass(String shade) {
        return block(shade+"_star_glass",like(Blocks.GLASS).noOcclusion(),p->new TransparentBlock(p) {});
    }
    private static Block lamp(String name, int light) {
        return block(name,like(Blocks.LANTERN).lightLevel(s->light),LanternBlock::new);
    }

    static final Block CUT = stone("cut_lunar_basalt"), BRICK = stone("lunar_basalt_bricks"),
            REGOLITH = stone("fired_regolith_bricks"), TILE = stone("tide_roof_tiles"),
            MOSAIC = stone("seep_mosaic"), BRASS = stone("sunmetal_panels"), PATINA = stone("seep_patina");
    static final Block WALL = block("lunar_basalt_brick_wall",like(Blocks.POLISHED_BLACKSTONE_BRICK_WALL),WallBlock::new);
    static final Block TILE_SLAB = block("tide_roof_slab",like(Blocks.STONE_SLAB),SlabBlock::new);
    static final Block TILE_STAIRS = stair("tide_roof_stairs",TILE);
    static final Block CHALK_STAIRS = stair("moon_chalk_stairs",GuildDecor.CHALK);
    static final Block CHALK_SLAB = block("moon_chalk_slab",like(Blocks.STONE_SLAB),SlabBlock::new);
    static final Block BRICK_STAIRS = stair("lunar_basalt_brick_stairs",BRICK);
    static final Block BRICK_SLAB = block("lunar_basalt_brick_slab",like(Blocks.STONE_SLAB),SlabBlock::new);
    static final Block CLEAR = glass("clear"), TEAL = glass("lagoon"), AMBER = glass("honey"),
            RED = glass("ember"), BLACK = glass("smoked");
    static final Block SEA = cloth("lagoon"), HONEY = cloth("honey"), OCHRE = cloth("ochre"),
            CRIMSON = cloth("ember"), ASH = cloth("ash"), PEARL = cloth("pearl"), VIOLET = cloth("violet");
    static final Block RUNNER = block("lagoon_clover_runner",like(Blocks.CARPET.cyan()),CarpetBlock::new);
    static final Block CHAIN = block("sunmetal_chain",like(Blocks.IRON_CHAIN),ChainBlock::new);
    static final Block GRILLE = block("sunmetal_grille",like(Blocks.IRON_BARS),p->new IronBarsBlock(p) {});
    static final Block LAMP = lamp("selenite_lantern",15), BLUE_LAMP = lamp("dusk_selenite_lantern",10);
    static final Block FINIAL = block("sunmetal_finial",like(Blocks.LIGHTNING_ROD.waxed().unaffected()),LightningRodBlock::new);
    static final Block POT = block("regolith_pot",like(Blocks.FLOWER_POT),p->new Pot(null,p));
    private static final Map<Block,Block> POTS = new LinkedHashMap<>();

    private static Block stair(String name, Block base) {
        return block(name,like(Blocks.STONE_STAIRS),p->new StairBlock(base.defaultBlockState(),p) {});
    }

    static void register() {
        for (var tree : LunarTimber.values()) {
            for (Block plant : List.of(tree.sapling,tree.flower)) {
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(plant).getPath();
                POTS.put(plant,LunarTimber.hidden("regolith_pot_"+id,like(Blocks.FLOWER_POT),p->new Pot(plant,p)));
            }
        }
    }

    static Block potted(Block plant) { return Objects.requireNonNull(POTS.get(plant)); }

    /** Keep the same lunar vessel when the cutting is removed. The vanilla flower pot
     * has a global plant-to-block map and always empties to an Earth pot. */
    private static final class Pot extends MoonDairy.Tabletop {
        private static final VoxelShape VESSEL = box(5,0,5,11,6,11);
        private static final VoxelShape FILLED = Shapes.or(VESSEL,box(4,6,4,12,14,12));
        private final Block plant;
        Pot(Block plant, Properties p) { super(p); this.plant=plant; }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx) {
            return plant==null ? VESSEL : FILLED;
        }
        private boolean change(ServerLevel w,ServerPlayer p,BlockPos pos,Block next) {
            if (p.isSpectator() || !w.getBlockState(pos).is(this) || !Authority.mayChange(w,p,pos)
                    || !w.setBlockAndUpdate(pos,next.defaultBlockState())) return false;
            w.playSound(null,pos,SoundEvents.STONE_PLACE,SoundSource.BLOCKS,.75f,1.05f);
            return true;
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level level,BlockPos pos,
                Player player,InteractionHand hand,BlockHitResult hit) {
            if (plant!=null || !(stack.getItem() instanceof BlockItem item) || !POTS.containsKey(item.getBlock()))
                return super.useItemOn(stack,s,level,pos,player,hand,hit);
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && change(w,p,pos,potted(item.getBlock())))
                stack.consume(1,p);
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (plant==null) return InteractionResult.PASS;
            if (level instanceof ServerLevel w && player instanceof ServerPlayer p && change(w,p,pos,POT))
                p.getInventory().placeItemBackInInventory(new ItemStack(plant),Prediction.SERVER_ONLY);
            return InteractionResult.SUCCESS;
        }
    }
}
