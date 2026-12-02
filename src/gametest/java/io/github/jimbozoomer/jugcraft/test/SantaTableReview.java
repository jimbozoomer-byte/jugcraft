package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.CandyBowlBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.ShowcaseBlockEntity;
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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Check the food models at the player's table and beside the dishes used to establish Jugcraft's food art rules. */
public final class SantaTableReview implements FabricClientGameTest {
    private static final String PLATE = "jugcraft:santa_cookie_plate";
    private static final String GLASS = "jugcraft:santa_milk_glass";
    private static final String ASSORTED = "jugcraft:assorted_cookie_plate";
    private static final String[] REFERENCE_DISHES = {
            "shepherds_pie", "gleaming_salad", "nachos", "steak_and_potatoes", "roasted_mutton_chops",
            "bacon_and_eggs", "cornbread_stuffing", "pasta_with_meatballs", "squid_ink_pasta", "vegetable_noodles", "tomato_sauce"
    };
    private static final BlockPos TABLE = new BlockPos(16420, 126, 15234);

    @Override public void runTest(ClientGameTestContext c) {
        boolean hudWasHidden = c.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = c.worldBuilder().create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("weather clear");
            server.runCommand("time set 4000");
            server.runCommand("forceload add 16410 15220 16439 15249");
            server.runCommand("tp @p 16420 126 15232");
            server.waitFor(s -> s.overworld().isPositionEntityTicking(TABLE), 600);
            fill(world, -4, -3, -4, 14, 7, 8, "minecraft:air");
            fill(world, -4, -3, -4, 6, -3, 6, "jugcraft:cottage_bow_parquet");
            fill(world, -4, -2, 5, 6, -1, 5, "jugcraft:cottage_ivory_wainscot");
            fill(world, -4, 0, 5, 6, 4, 5, "jugcraft:cottage_winter_rose_wallpaper");
            fill(world, -3, 0, 5, -1, 2, 5, "jugcraft:cottage_rose_casement");
            fill(world, -4, -2, -3, -4, 3, 4, "minecraft:stripped_spruce_wood");
            fill(world, 6, -2, -3, 6, 4, 4, "minecraft:stripped_spruce_wood");
            put(world, 0, 1, -1, "minecraft:light[level=15]");
            fill(world, -1, -1, 0, 2, -1, 1, "minecraft:spruce_slab[type=top]");
            for (int dx : new int[]{-1,2}) for (int dz : new int[]{0,1})
                put(world, dx, -2, dz, "minecraft:spruce_fence");
            put(world, 2, 0, 1, "jugcraft:ribboned_table_fir");
            put(world, -1, 0, 1, "minecraft:candle[candles=3,lit=true]");
            put(world, 0, 0, 0, PLATE + "[facing=north,with_milk=true]");
            checkModels(c);
            world.getConnection().waitForChunksRender();
            c.waitTicks(65);
            photo(c, world, "santa_table_across_room", -1.8, 1.48, -3.7, .48, .2, .63);
            put(world, 0, -1, 0, "minecraft:glass");
            put(world, 0, 0, 0, PLATE + "[facing=north,with_milk=true]");
            photo(c, world, "santa_table_below", .32, -1.32, .12, .5, .02, .5);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                put(world, 0, 0, 0, PLATE + "[with_milk=true,facing=" + dir.getName() + "]");
                photo(c, world, "santa_table_" + dir.getName(), .88, 1.12, -1.28, .52, .12, .52);
            }
            fill(world, 7, -1, 0, 10, -1, 2, "minecraft:spruce_planks");
            for (int i = 0; i < REFERENCE_DISHES.length; i++)
                put(world, 7 + i % 4, 0, i / 4, "jugcraft:" + REFERENCE_DISHES[i]);
            put(world, 10, 0, 2, PLATE + "[facing=south,with_milk=true]");
            photo(c, world, "santa_table_food_scale", 9.34, 3.45, 5.55, 8.95, .12, 1.6);
            put(world, 0, -1, 0, "minecraft:spruce_slab[type=top]");
            put(world, 0, 0, 0, PLATE + "[facing=north,with_milk=false]");
            put(world, 1, 0, 0, GLASS);
            photo(c, world, "santa_table_separate", .9, 1.02, -1.66, .96, .13, .51);
            put(world, 1, 0, 0, "minecraft:air");
            put(world, 0, 0, 0, PLATE + "[facing=north,with_milk=true]");
            photo(c, world, "santa_table", .18, .82, -.70, .5, .15, .51);
            photographCookieSelection(c, world);
            photographCandyBowls(c, world);
            System.out.println("SANTA_TABLE_PASS paired, separate, cookies, candy bowls, four facings, glass underside, reference feasts and inventory");
        } finally {
            c.runOnClient(mc -> { if (mc.gui.hud.isHidden() != hudWasHidden) mc.gui.hud.toggle(); });
        }
    }

    private static void photographCookieSelection(ClientGameTestContext c, TestSingleplayerContext world) {
        // Reference plate, all-chocolate plate and hand-built assortment, all at the same scale.
        put(world, -1, 0, 0, PLATE + "[facing=north]");
        arrange(c, world, 0, false, "minecraft:cookie", "minecraft:cookie", "minecraft:cookie");
        arrange(c, world, 1, true, "jugcraft:honey_cookie", "jugcraft:sweet_berry_cookie", "jugcraft:gingerbread_cookie");
        photo(c, world, "christmas_cookie_plates", .32, 1.50, -1.65, .5, .16, .53);
        put(world, -1, 0, 0, "minecraft:air");
        put(world, 1, 0, 0, "minecraft:air");
        photo(c, world, "christmas_chocolate_chip_plate", .32, .69, -.13, .5, .10, .52);
        arrange(c, world, 0, true, "jugcraft:pocket_holiday_cookie", "jugcraft:gingerbread_cookie", "jugcraft:jugtania_mana_cookie");
        photo(c, world, "christmas_assorted_setting", .31, .72, -.20, .50, .15, .51);
        // Verify eight cookie varieties reach the client and can be distinguished in the same lighting.
        arrange(c, world, -1, false, "minecraft:cookie", "jugcraft:honey_cookie", "jugcraft:sweet_berry_cookie");
        arrange(c, world, 0, false, "jugcraft:bat_wing_cookie", "jugcraft:gingerbread_cookie", "jugcraft:ecology_maple_cookie");
        arrange(c, world, 1, false, "jugcraft:pocket_holiday_cookie", "jugcraft:jugtania_mana_cookie");
        photo(c, world, "christmas_cookie_varieties", .40, 1.80, -1.24, .50, .12, .5);
    }

    private static void arrange(ClientGameTestContext c, TestSingleplayerContext world, int x, boolean milk, String... flavors) {
        BlockPos pos = TABLE.offset(x, 0, 0);
        put(world, x, 0, 0, "minecraft:air");
        put(world, x, 0, 0, ASSORTED + "[facing=north,with_milk=" + milk + "]");
        boolean filled = world.getServer().computeOnServer(server -> {
            var plate = (ShowcaseBlockEntity) server.overworld().getBlockEntity(pos);
            if (plate == null || plate.places() != 3) return false;
            for (int i = 0; i < flavors.length; i++) {
                var stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(flavors[i])));
                if (!plate.put(i, stack)) return false;
            }
            return true;
        });
        if (!filled) throw new AssertionError("Could not arrange the cookies at " + pos);
        c.waitFor(mc -> {
            if (!(mc.level.getBlockEntity(pos) instanceof ShowcaseBlockEntity plate) || plate.count() != flavors.length) return false;
            for (int i = 0; i < flavors.length; i++)
                if (!plate.get(i).is(BuiltInRegistries.ITEM.getValue(Identifier.parse(flavors[i])))) return false;
            return true;
        }, 200);
    }

    private static void photographCandyBowls(ClientGameTestContext c, TestSingleplayerContext world) {
        for (int x = -1; x <= 1; x++) put(world, x, 0, 0, "jugcraft:candy_bowl[facing=north]");
        stockBowl(world, -1, "minecraft:cookie", 48);
        stockBowl(world, 0, "jugcraft:peppermint_pinwheel", 18);
        stockBowl(world, 0, "jugcraft:holidayworks_candy_cane", 16);
        stockBowl(world, 0, "jugcraft:cavern_jelly_bean", 16);
        stockBowl(world, 1, "jugcraft:peppermint_pinwheel", 16);
        c.waitFor(mc -> {
            var state = mc.level.getBlockState(TABLE);
            var sweets = state.getBlock().getStateDefinition().getProperty("sweets");
            return sweets instanceof IntegerProperty kinds && state.getValue(kinds) == 7;
        }, 200);
        photo(c, world, "christmas_candy_bowls", .33, 1.30, -1.69, .52, .22, .50);
        put(world, -1, 0, 0, "minecraft:air");
        put(world, 1, 0, 0, "minecraft:air");
        photo(c, world, "christmas_peppermint_bowl", .32, .65, -.08, .5, .23, .5);
    }

    private static void stockBowl(TestSingleplayerContext world, int x, String id, int amount) {
        var pos = TABLE.offset(x, 0, 0);
        int added = world.getServer().computeOnServer(server -> {
            var bowl = (CandyBowlBlockEntity) server.overworld().getBlockEntity(pos);
            return bowl.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), amount));
        });
        if (added != amount) throw new AssertionError("Bowl received " + added + " of " + amount + " " + id);
    }

    private static void checkModels(ClientGameTestContext c) {
        c.runOnClient(mc -> {
            var models = mc.getModelManager().getBlockStateModelSet();
            var missing = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
            for (String flavor : List.of("chocolate_chip", "honey", "sweet_berry", "bat_wing", "gingerbread", "maple", "holiday", "mana")) {
                var cookie = new ItemStack(Items.COOKIE);
                cookie.set(DataComponents.ITEM_MODEL, Jugcraft.id("plated_cookie/" + flavor));
                var render = new ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(render, cookie, ItemDisplayContext.NONE, mc.level, mc.player, 0);
                var bounds = render.getModelBoundingBox();
                if (render.isEmpty() || !(bounds.getYsize() > .02 && bounds.getYsize() < Math.min(bounds.getXsize(), bounds.getZsize())
                        && Math.max(bounds.getXsize(), bounds.getZsize()) < .65)) {
                    throw new AssertionError("Expected a horizontal, three-dimensional plated " + flavor + " cookie: " + bounds);
                }
            }
            for (String id : List.of("santa_cookie_plate", "santa_milk_glass", "chocolate_chip_cookie_plate", "candy_bowl", "peppermint_pinwheel")) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)));
                if (stack.isEmpty()) throw new AssertionError("Missing serving item " + id);
                for (var mode : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                    var state = new ItemStackRenderState();
                    mc.getItemModelResolver().updateForTopItem(state, stack, mode, mc.level, mc.player, 0);
                    if (state.isEmpty()) throw new AssertionError("Empty " + mode + " model for " + id);
                }
            }
            for (String id : List.of("santa_cookie_plate", "santa_milk_glass", "assorted_cookie_plate", "candy_bowl")) {
                var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
                for (var state : block.getStateDefinition().getPossibleStates()) {
                    var model = models.get(state);
                    if (model == models.missingModel()) throw new AssertionError("Missing model for " + state);
                    var parts = new ArrayList<BlockStateModelPart>();
                    model.collectParts(RandomSource.create(1), parts);
                    int quads = 0;
                    for (var part : parts) for (int face = -1; face < 6; face++)
                        for (var quad : part.getQuads(face == -1 ? null : Direction.values()[face])) {
                            quads++;
                            if (quad.materialInfo().sprite() == missing) throw new AssertionError("Missing texture for " + state);
                        }
                    if (quads == 0) throw new AssertionError("Invisible serving " + state);
                }
            }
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
        if (!placed) throw new AssertionError("Could not set the table with " + id);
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
