package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.StrippableLogBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.function.Function;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Each guild can grow, harvest and rebuild with its local timber, including off the Moon. */
enum LunarTimber {
    WILLOW("bell_willow", "chiming_seed", "tide_blossom", MapColor.COLOR_CYAN),
    PEAR("milkglass_pear", "moon_pear", "cream_star", MapColor.SAND),
    SPIRE("rift_spire", "ember_resin", "rift_saffron", MapColor.TERRACOTTA_PURPLE);

    final String id, crop, flowerName;
    private final MapColor color;
    Block log, stripped, planks, slab, stairs, fence, gate, leaves, sapling, flower, buds;
    Block ladder, shelf, workbench, mapTable;
    Item harvest;

    LunarTimber(String id, String crop, String flowerName, MapColor color) {
        this.id = id;
        this.crop = crop;
        this.flowerName = flowerName;
        this.color = color;
    }

    static LunarTimber local(LunarDistricts.Kind kind) {
        return switch (kind) {
            case BELL -> WILLOW;
            case MILK -> PEAR;
            case GATE -> SPIRE;
        };
    }

    static Block hidden(String name, BlockBehaviour.Properties p, Function<BlockBehaviour.Properties, Block> factory) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(p.setId(key)));
    }

    private BlockBehaviour.Properties like(Block b) {
        return BlockBehaviour.Properties.ofFullCopy(b).mapColor(color);
    }

    private Block piece(String suffix, Block base, Function<BlockBehaviour.Properties, Block> factory) {
        return block(id + "_" + suffix, like(base), factory);
    }

    private Block pillar(String suffix, Block base, Block inner) {
        return piece(suffix, base, p -> new StrippableLogBlock(p, "stripped_" + id + "_" + suffix) {
            @Override public Block stripped() { return inner; }
        });
    }

    void register() {
        var type = WoodTypeBuilder.copyOf(WoodType.OAK).register(Jugcraft.id(id), BlockSetType.OAK);
        stripped = block("stripped_" + id + "_log", like(Blocks.STRIPPED_OAK_LOG), RotatedPillarBlock::new);
        Block bare = block("stripped_" + id + "_wood", like(Blocks.STRIPPED_OAK_WOOD), RotatedPillarBlock::new);
        log = pillar("log", Blocks.OAK_LOG, stripped);
        Block wood = pillar("wood", Blocks.OAK_WOOD, bare);
        planks = piece("planks", Blocks.OAK_PLANKS, Block::new);
        stairs = piece("stairs", Blocks.OAK_STAIRS, p -> new StairBlock(planks.defaultBlockState(), p) {});
        slab = piece("slab", Blocks.OAK_SLAB, SlabBlock::new);
        fence = piece("fence", Blocks.OAK_FENCE, FenceBlock::new);
        gate = piece("fence_gate", Blocks.OAK_FENCE_GATE, p -> new FenceGateBlock(type, p));
        piece("door", Blocks.OAK_DOOR, p -> new DoorBlock(BlockSetType.OAK, p) {});
        piece("trapdoor", Blocks.OAK_TRAPDOOR, p -> new TrapDoorBlock(BlockSetType.OAK, p) {});
        piece("button", Blocks.OAK_BUTTON, p -> new ButtonBlock(BlockSetType.OAK, 30, p) {});
        piece("pressure_plate", Blocks.OAK_PRESSURE_PLATE, p -> new PressurePlateBlock(BlockSetType.OAK, p) {});
        ladder = piece("ladder", Blocks.LADDER, p -> new LadderBlock(p) {});
        shelf = piece("bookshelf", Blocks.BOOKSHELF, Block::new);
        workbench = piece("workbench", Blocks.CRAFTING_TABLE, LunarTimber::workbenchBlock);
        mapTable = piece("chart_table", Blocks.CARTOGRAPHY_TABLE, p -> new CartographyTableBlock(p) {
            @Override protected MenuProvider getMenuProvider(BlockState s, Level level, BlockPos pos) {
                var access = ContainerLevelAccess.create(level, pos);
                return new SimpleMenuProvider((id, inv, player) -> new CartographyTableMenu(id, inv, access) {
                    @Override public boolean stillValid(Player who) { return stillValid(access, who, s.getBlock()); }
                }, getName());
            }
        });
        signs(type);

        leaves = piece("leaves", Blocks.OAK_LEAVES, p -> new TintedParticleLeavesBlock(.01f, p));
        sapling = piece("sapling", Blocks.OAK_SAPLING, p -> new LunarGrove.Cutting(this, p.randomTicks()));
        flower = block(flowerName, like(Blocks.ALLIUM), LunarGrove.Bloom::new);
        harvest = item(crop, p -> new Item(this == PEAR
                ? p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(.4f).build()) : p));
        buds = hidden(id + "_cluster", BlockBehaviour.Properties.of().instabreak().noCollision().noOcclusion()
                .sound(SoundType.AZALEA).randomTicks().lightLevel(s -> this == SPIRE ? 4 * s.getValue(LunarGrove.AGE) : 0),
                p -> new LunarGrove.Cluster(this, p));
        var fire = FlammableBlockRegistry.getDefaultInstance();
        for (Block b : List.of(log, stripped, wood, bare)) fire.add(b, 5, 5);
        for (Block b : List.of(planks, slab, stairs, fence, gate, shelf)) fire.add(b, 5, 20);
        fire.add(leaves, 30, 60);
    }

    private void signs(WoodType type) {
        Block sign = hidden(id + "_sign", like(Blocks.OAK_SIGN), p -> new StandingSignBlock(type, p));
        Block wall = hidden(id + "_wall_sign", like(Blocks.OAK_WALL_SIGN)
                .overrideLootTable(sign.getLootTable()).overrideDescription(sign.getDescriptionId()), p -> new WallSignBlock(type, p));
        Block hanging = hidden(id + "_hanging_sign", like(Blocks.OAK_HANGING_SIGN), p -> new CeilingHangingSignBlock(type, p));
        Block bracket = hidden(id + "_wall_hanging_sign", like(Blocks.OAK_WALL_HANGING_SIGN)
                .overrideLootTable(hanging.getLootTable()).overrideDescription(hanging.getDescriptionId()), p -> new WallHangingSignBlock(type, p));
        ((FabricBlockEntityType) BlockEntityTypes.SIGN).addValidBlock(sign);
        ((FabricBlockEntityType) BlockEntityTypes.SIGN).addValidBlock(wall);
        ((FabricBlockEntityType) BlockEntityTypes.HANGING_SIGN).addValidBlock(hanging);
        ((FabricBlockEntityType) BlockEntityTypes.HANGING_SIGN).addValidBlock(bracket);
        item(id + "_sign", p -> new StandingAndWallBlockItem(sign, wall, Direction.DOWN, p.stacksTo(16).useBlockDescriptionPrefix()));
        item(id + "_hanging_sign", p -> new HangingSignItem(hanging, bracket, p.stacksTo(16).useBlockDescriptionPrefix()));
    }
    static Block workbenchBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties props) {
        // Vanilla checks for the exact vanilla block on each menu tick.
        // A vanilla table subclass would inherit the companion block entity mixin,
        // which only supplies storage for the exact vanilla table.
        return new Block(props) {
            @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
                if (!level.isClientSide()) player.openMenu(getMenuProvider(s, level, pos));
                return InteractionResult.SUCCESS;
            }
            @Override protected MenuProvider getMenuProvider(BlockState s, Level level, BlockPos pos) {
                var access = ContainerLevelAccess.create(level, pos);
                return new SimpleMenuProvider((id, inv, player) -> new CraftingMenu(id, inv, access) {
                    @Override public boolean stillValid(Player who) { return stillValid(access, who, s.getBlock()); }
                }, getName());
            }
        };
    }

}
