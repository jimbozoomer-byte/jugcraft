package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.TownDispatchScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class CoquetteDecorReview implements FabricClientGameTest {
    private static final BlockPos TABLE = new BlockPos(16420, 126, 15234);
    private static final String LEAVES = "minecraft:spruce_leaves[persistent=true]";
    private static final String SLAB = "minecraft:spruce_slab[type=top]";
    private static final List<String> DECORATIONS = List.of("velvet_tree_bow", "pearl_swag", "ballet_stocking", "velvet_wreath",
            "rosebud_baubles", "heart_locket", "mistletoe", "angel_chimes", "bottlebrush_tree", "lace_tree_skirt", "fairy_topper",
            "porcelain_swan", "slipper_globe", "ribbon_music_box", "bow_candlesticks", "teacup_candle", "hatbox_gifts", "velvet_runner",
            "bonbon_tray", "fireside_cushion");

    @Override public void runTest(ClientGameTestContext c) {
        boolean hudWasHidden = c.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = c.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("weather clear");
            server.runCommand("time set 3500");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            server.runCommand("forceload add 16405 15219 16436 15249");
            server.runCommand("tp @p 16420 126 15232");
            server.waitFor(s -> s.overworld().isPositionEntityTicking(TABLE), 600);
            room(world);
            tree(world);
            mantel(world);
            tea(world);
            checkModels(c);
            world.getConnection().waitForChunksRender();
            c.waitTicks(70);
            photo(c, world, "coquette_cottage", .2, 4.30, -6.85, .20, 2.15, 3.70);
            photo(c, world, "coquette_tree", -5.82, 3.30, -3.0, -4.65, 3.26, 3.66);
            photo(c, world, "coquette_ornaments", -5.10, 3.22, .82, -4.72, 2.97, 2.66);
            photo(c, world, "coquette_hearth", -.75, 3.10, -.42, .6, 2.14, 4.12);
            photo(c, world, "coquette_mantel", -.30, 3.84, 2.11, .82, 3.27, 4.36);
            photo(c, world, "coquette_tea", 5.05, 2.45, -1.22, 5.25, 1.15, 2.34);
            photo(c, world, "coquette_tea_details", 4.47, 1.76, .36, 5.03, 1.25, 1.86);
            photo(c, world, "coquette_tree_base", -5.86, 1.55, -.60, -4.58, .57, 3.07);
            photo(c, world, "coquette_tree_skirt", -5.32, .70, 2.95, -4.52, .27, 4.49);
            System.out.println("COQUETTE_DECOR_PASS 20 decorations, every baked block state, inventory and hand models, nine cottage views");
        } finally {
            c.runOnClient(mc -> { if (mc.gui.hud.isHidden() != hudWasHidden) mc.gui.hud.toggle(); });
        }
    }

    private static void room(TestSingleplayerContext w) {
        fill(w, -12, -2, -14, 12, 10, 10, "minecraft:air");
        fill(w, -9, -1, -6, 9, -1, 6, "jugcraft:cottage_bow_parquet");
        fill(w, -9, 0, 6, 9, 1, 6, "jugcraft:cottage_ivory_wainscot");
        fill(w, -9, 2, 6, 9, 7, 6, "jugcraft:cottage_winter_rose_wallpaper");
        for (int side : new int[]{-9, 9}) {
            fill(w, side, 0, -6, side, 1, 5, "jugcraft:cottage_ivory_wainscot");
            fill(w, side, 2, -6, side, 7, 5, "jugcraft:cottage_blush_beadboard");
            fill(w, side, 3, -2, side, 5, 1, "jugcraft:cottage_rose_casement");
        }
        for (int x : new int[]{-8, -2, 3, 8}) fill(w, x, 0, 6, x, 7, 6, "minecraft:stripped_spruce_log");
        for (int x : new int[]{-7, 4}) {
            fill(w, x, 3, 6, x + 3, 5, 6, "jugcraft:cottage_rose_casement");
            fill(w, x, 2, 5, x + 3, 2, 5, SLAB);
            fill(w, x, 6, 5, x + 3, 6, 5, "jugcraft:cottage_lace_fascia");
        }
        fill(w, -9, 7, 4, 9, 7, 4, "minecraft:stripped_spruce_log[axis=x]");
        fill(w, -9, 7, 0, 9, 7, 0, "minecraft:stripped_spruce_log[axis=x]");
        fill(w, -9, 8, -7, 9, 8, 6, "minecraft:birch_planks");
        fill(w, -8, 1, 8, 8, 5, 8, "minecraft:pale_oak_leaves[persistent=true]");
        fill(w, -8, 6, 8, 8, 6, 8, "minecraft:snow_block");
        fill(w, -2, 0, -3, 2, 0, 1, "minecraft:pink_carpet");
        fill(w, -1, 0, -2, 1, 0, 0, "minecraft:white_carpet");
        for (int x : new int[]{-6, -2, 2, 6}) {
            put(w, x, 4, 0, "minecraft:light[level=15]");
            put(w, x, 1, -1, "minecraft:light[level=15]");
        }
        for (int x : new int[]{-7, -3, 0, 3, 6}) {
            put(w, x, 2, 0, "minecraft:light[level=15]");
            put(w, x, 5, 2, "minecraft:light[level=15]");
        }
    }

    private static void tree(TestSingleplayerContext w) {
        decor(w, -5, 0, 4, "lace_tree_skirt[center=trunk]");
        fill(w, -5, 1, 4, -5, 5, 4, "minecraft:spruce_log");
        // The broad boughs have empty pockets under their tips for the hanging ornaments.
        for (int y : new int[]{1, 3}) {
            fill(w, -7, y, 4, -3, y, 4, LEAVES);
            fill(w, -6, y, 3, -4, y, 5, LEAVES);
            if (y == 3) {
                put(w, -6, y, 2, LEAVES);
                put(w, -4, y, 2, LEAVES);
            }
        }
        for (int y : new int[]{2, 4}) {
            fill(w, -6, y, 4, -4, y, 4, LEAVES);
            fill(w, -5, y, 3, -5, y, 5, LEAVES);
        }
        put(w, -5, 5, 4, LEAVES);
        fill(w, -5, 1, 4, -5, 4, 4, "minecraft:spruce_log");
        decor(w, -5, 6, 4, "fairy_topper");
        decor(w, -5, 4, 2, "velvet_tree_bow");
        decor(w, -6, 2, 2, "rosebud_baubles");
        decor(w, -4, 2, 2, "heart_locket");
        decor(w, -7, 0, 3, "hatbox_gifts");
        decor(w, -6, 0, 2, "hatbox_gifts[facing=east]");
        decor(w, -4, 0, 2, "fireside_cushion");
        decor(w, -3, 0, 3, "hatbox_gifts[facing=west]");
    }

    private static void mantel(TestSingleplayerContext w) {
        fill(w, -1, 0, 5, 2, 4, 5, "minecraft:bricks");
        fill(w, 0, 0, 5, 1, 1, 5, "minecraft:polished_blackstone_bricks");
        for (int x : new int[]{-1, 2}) fill(w, x, 0, 4, x, 1, 4, "minecraft:polished_tuff_bricks");
        fill(w, -1, -1, 3, 2, -1, 4, "minecraft:polished_tuff");
        put(w, 0, 0, 4, "minecraft:campfire[lit=true]");
        put(w, 1, 0, 4, "minecraft:campfire[lit=true]");
        fill(w, -1, 2, 4, 2, 2, 4, "minecraft:dark_oak_planks");
        decor(w, -1, 2, 3, "ballet_stocking");
        decor(w, 0, 2, 3, "pearl_swag");
        decor(w, 1, 2, 3, "pearl_swag");
        decor(w, 2, 2, 3, "ballet_stocking");
        decor(w, -1, 3, 4, "lace_tree_skirt[center=tree]");
        decor(w, 0, 3, 4, "bow_candlesticks[lit=true]");
        decor(w, 1, 3, 4, "ribbon_music_box");
        decor(w, 2, 3, 4, "slipper_globe");
        decor(w, 1, 4, 4, "velvet_wreath");
        put(w, -2, 4, 4, "minecraft:dark_oak_planks");
        decor(w, -2, 3, 4, "mistletoe");
        put(w, 3, 4, 4, "minecraft:dark_oak_planks");
        decor(w, 3, 3, 4, "angel_chimes");
    }

    private static void tea(TestSingleplayerContext w) {
        fill(w, 3, 0, 1, 7, 0, 3, SLAB);
        for (int z : new int[]{1, 3}) {
            put(w, 3, 0, z, "minecraft:spruce_stairs[half=top,facing=west]");
            put(w, 7, 0, z, "minecraft:spruce_stairs[half=top,facing=east]");
        }
        for (int x = 4; x <= 6; x++) decor(w, x, 1, 2, "velvet_runner[facing=east]");
        decor(w, 4, 1, 1, "porcelain_swan[facing=north]");
        decor(w, 5, 1, 1, "bonbon_tray");
        decor(w, 6, 1, 1, "teacup_candle[lit=true]");
        decor(w, 3, 1, 2, "slipper_globe");
        decor(w, 7, 1, 2, "bottlebrush_tree");
        decor(w, 4, 1, 3, "hatbox_gifts");
        decor(w, 6, 1, 3, "bow_candlesticks[lit=true]");
    }

    private static void decor(TestSingleplayerContext w, int x, int y, int z, String block) {
        put(w, x, y, z, "jugcraft:coquette_" + block);
    }

    private static void checkModels(ClientGameTestContext c) {
        checkModels(c, DECORATIONS);
    }

    static void checkModels(ClientGameTestContext c, List<String> names) {
        c.runOnClient(mc -> {
            var models = mc.getModelManager().getBlockStateModelSet();
            var missing = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
            int states = 0;
            for (String name : names) {
                var id = Jugcraft.id("coquette_" + name);
                var stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
                if (stack.isEmpty()) throw new AssertionError("Missing item " + id);
                for (var mode : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                    var itemModel = new ItemStackRenderState();
                    mc.getItemModelResolver().updateForTopItem(itemModel, stack, mode, mc.level, mc.player, 0);
                    if (itemModel.isEmpty()) throw new AssertionError("Missing " + mode + " model for " + name);
                }
                for (var state : BuiltInRegistries.BLOCK.getValue(id).getStateDefinition().getPossibleStates()) {
                    var model = models.get(state);
                    if (model == models.missingModel()) throw new AssertionError("Missing model " + state);
                    var parts = new ArrayList<BlockStateModelPart>();
                    model.collectParts(RandomSource.create(1), parts);
                    int quads = 0;
                    for (var part : parts) for (int side = -1; side < 6; side++) {
                        for (var quad : part.getQuads(side == -1 ? null : Direction.values()[side])) {
                            if (quad.materialInfo().sprite() == missing) throw new AssertionError("Missing texture for " + state);
                            quads++;
                        }
                    }
                    if (quads < 4) throw new AssertionError("Expected a dimensional model for " + state);
                    states++;
                }
            }
            System.out.println("COQUETTE_MODELS " + states + " block states, " + (2 * names.size()) + " item contexts");
        });
    }

    private static void fill(TestSingleplayerContext world, int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        world.getServer().runCommand("fill %d %d %d %d %d %d %s".formatted(
                TABLE.getX()+x1, TABLE.getY()+y1, TABLE.getZ()+z1, TABLE.getX()+x2, TABLE.getY()+y2, TABLE.getZ()+z2, block));
    }

    private static void put(TestSingleplayerContext world, int x, int y, int z, String id) {
        fill(world, x,y,z, x,y,z, id);
        BlockPos pos = TABLE.offset(x,y,z);
        String expectedId = id.split("\\[",2)[0];
        boolean placed = world.getServer().computeOnServer(server ->
                BuiltInRegistries.BLOCK.getKey(server.overworld().getBlockState(pos).getBlock()).toString().equals(expectedId));
        if (!placed) throw new AssertionError("Could not place " + id);
    }

    private static void photo(ClientGameTestContext c, TestSingleplayerContext world, String name,
                              double dx, double eyeY, double dz, double tx, double ty, double tz) {
        double yaw = Math.toDegrees(Math.atan2(dx-tx,tz-dz));
        double pitch = Math.toDegrees(Math.atan2(eyeY-ty,Math.hypot(tx-dx,tz-dz)));
        double x = TABLE.getX()+dx, y = TABLE.getY()+eyeY-1.62, z = TABLE.getZ()+dz;
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.4f %.4f %.4f %.2f %.2f",x,y,z,yaw,pitch));
        c.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x,y,z)<.005,200);
        world.getConnection().waitForClientboundPackets();
        c.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(TABLE,0L),600);
        c.runOnClient(mc -> {
            if (mc.gui.screen() instanceof TownDispatchScreen d) d.onClose();
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        });
        c.waitTicks(12);
        c.takeScreenshot(name);
    }
}
