package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;

/** ADDITIONS uses the pigment mixer palette, including two colors that have no vanilla dye. */
public final class Hdpe {
    private Hdpe() {}

    static final List<String> COLORS = List.of("black", "blue", "green", "cyan", "dark_red", "purple",
            "orange", "light_gray", "gray", "light_blue", "lime", "aqua", "red", "magenta", "yellow", "white",
            "brown", "pink");
    private static final Map<Block, String> TINTS = new IdentityHashMap<>();
    private static final List<Block> ORDER = new ArrayList<>();

    public static void forEachColor(BiConsumer<Block, Integer> apply) {
        TINTS.forEach((block, color) -> apply.accept(block, PetroFluids.GASES.get("pigment_" + color).color()));
    }

    static void register() {
        for (String color : COLORS) {
            var set = new Palette(color, switch (color) {
                case "aqua" -> DyeColor.LIGHT_BLUE;
                case "dark_red" -> DyeColor.RED;
                default -> DyeColor.byName(color, DyeColor.WHITE);
            });
            set.family("hdpe", false, false);
            set.add("hdpe_fence", new FenceBlock(set.properties("hdpe_fence")));
            set.add("hdpe_fence_gate", new FenceGateBlock(WoodType.OAK, set.properties("hdpe_fence_gate")));
            set.family("glowing_hdpe", true, false);
            set.family("clear_hdpe", false, true);
            set.add("reinforced_hdpe_block", new Block(set.properties("reinforced_hdpe_block").strength(50F, 1200F)));
            set.add("slick_hdpe_block", new Block(set.properties("slick_hdpe_block").friction(0.98F)));
            set.add("hdpe_road", new Road(set.properties("hdpe_road")));
            set.add("glow_panel", new GlowPanelBlock(set.properties("glow_panel").strength(1F, 6F)
                    .noOcclusion().lightLevel(state -> 15)));
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COLORED_BLOCKS)
                .register(entries -> ORDER.forEach(entries::accept));
    }

    private record Palette(String color, DyeColor dye) {
        private BlockBehaviour.Properties properties(String form) {
            return BlockBehaviour.Properties.of().mapColor(dye).strength(5F, 6F)
                    .setId(Juganism.blockKey(color + "_" + form));
        }

        private Block add(String form, Block block) {
            Juganism.register(color + "_" + form, block);
            TINTS.put(block, color);
            ORDER.add(block);
            return block;
        }

        private BlockBehaviour.Properties material(String form, boolean light, boolean clear) {
            var props = properties(form);
            if (light) props.lightLevel(state -> 10);
            if (clear) props.noOcclusion().isValidSpawn((s, l, p, e) -> false)
                    .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p, box) -> false);
            return props;
        }

        private void family(String name, boolean light, boolean clear) {
            var full = material(name + "_block", light, clear);
            var base = add(name + "_block", clear ? new Window(full) : new Block(full));
            var slab = material(name + "_slab", light, clear);
            add(name + "_slab", clear ? new WindowSlab(slab) : new SlabBlock(slab));
            add(name + "_stairs", new Steps(base.defaultBlockState(), material(name + "_stairs", light, clear), clear));
        }
    }

    // Hide only covered faces within one color. A half slab must never erase a full window.
    private static boolean covered(BlockState a, BlockState b, Direction side) {
        if (!(b.getBlock() instanceof Window || b.getBlock() instanceof WindowSlab
                || b.getBlock() instanceof Steps steps && steps.clear)) return false;
        if (!TINTS.get(a.getBlock()).equals(TINTS.get(b.getBlock()))) return false;
        if (b.getBlock() instanceof Window) return true;
        var face = a.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(side);
        if (face.isEmpty()) return false;
        var neighbor = b.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(side.getOpposite());
        return !Shapes.joinIsNotEmpty(face, neighbor, BooleanOp.ONLY_FIRST);
    }

    private static final class Window extends TransparentBlock {
        Window(Properties properties) { super(properties); }
        @Override protected boolean skipRendering(BlockState state, BlockState other, Direction direction) {
            return covered(state, other, direction);
        }
    }

    private static final class WindowSlab extends SlabBlock {
        WindowSlab(Properties properties) { super(properties); }
        @Override protected boolean skipRendering(BlockState state, BlockState other, Direction direction) {
            return covered(state, other, direction);
        }
        @Override protected boolean propagatesSkylightDown(BlockState state) { return state.getFluidState().isEmpty(); }
        @Override protected float getShadeBrightness(BlockState state, BlockGetter reader, BlockPos pos) { return 1F; }
    }

    private static final class Steps extends StairBlock {
        private final boolean clear;
        Steps(BlockState base, Properties properties, boolean clear) {
            super(base, properties);
            this.clear = clear;
        }
        @Override protected boolean skipRendering(BlockState state, BlockState other, Direction direction) {
            return clear ? covered(state, other, direction) : super.skipRendering(state, other, direction);
        }
        @Override protected boolean propagatesSkylightDown(BlockState state) {
            return clear ? state.getFluidState().isEmpty() : super.propagatesSkylightDown(state);
        }
        @Override protected float getShadeBrightness(BlockState state, BlockGetter reader, BlockPos pos) {
            return clear ? 1F : super.getShadeBrightness(state, reader, pos);
        }
    }

    private static final class Road extends Block {
        private static final double TOP_SPEED = 0.8;

        Road(Properties properties) { super(properties); }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            var velocity = entity.getDeltaMovement();
            double speed = velocity.horizontalDistance();
            if (speed < 0.01 || speed >= TOP_SPEED || entity.isShiftKeyDown()) return;
            // Preserve vertical motion and avoid moving parked entities on their own.
            double multiplier = Math.min(1.6, TOP_SPEED / speed);
            entity.setDeltaMovement(velocity.multiply(multiplier, 1, multiplier));
        }
    }
}
