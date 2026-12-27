package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.blueprint.Blueprint;
import io.github.jimbozoomer.jugcraft.blueprint.BlueprintItem;
import io.github.jimbozoomer.jugcraft.botany.BotanicalBrewing;
import io.github.jimbozoomer.jugcraft.concordance.KindledLanternItem;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryPaintbrush;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportFacades;
import io.github.jimbozoomer.jugcraft.gear.ScubaTankItem;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock;
import io.github.jimbozoomer.jugcraft.juganism.QioMenu;
import io.github.jimbozoomer.jugcraft.client.compat.JugcraftJeiStations;
import io.github.jimbozoomer.jugcraft.client.juganism.QioScreen;
import io.github.jimbozoomer.jugcraft.client.compat.JugcraftJeiPlugin.ViewRecipe;
import io.github.jimbozoomer.jugcraft.client.compat.JugcraftJeiPlugin.FluidViewRecipe;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.*;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferContext;
import mezz.jei.api.recipe.transfer.RecipeTransferResult;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;

/** Real JEI registration, ingredient search, catalysts, layout creation, and rendered recipe pages. */
public class JeiStationClientGameTests implements FabricClientGameTest {
    public void runTest(ClientGameTestContext c) {
        if (FabricLoader.getInstance().isModLoaded("jei")) WithJei.run(c);
        else try (var world = c.worldBuilder().create()) { c.waitTicks(20); }
    }
    // Fabric loads the test entrypoint even without JEI. Keep its verifier away from JEI API types.
    public static class WithJei {
    private static volatile IJeiRuntime runtime;
    public static class Probe implements IModPlugin {
        public Identifier getPluginUid() { return Jugcraft.id("jei_station_test"); }
        public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }
        public void onRuntimeUnavailable() { runtime = null; }
    }

    private static IRecipeLayoutDrawable<RecipeHolder<CraftingRecipe>> craftingLayout(Identifier id) {
        check(runtime != null, "JEI is not ready for QIO recipe transfer");
        var manager = runtime.getRecipeManager();
        var holder = manager.createRecipeLookup(RecipeTypes.CRAFTING).includeHidden().get()
                .filter(h -> h.id().identifier().equals(id)).findFirst().orElseThrow(
                        () -> new AssertionError("Missing JEI crafting recipe " + id));
        return manager.createRecipeLayoutDrawable(manager.getRecipeCategory(RecipeTypes.CRAFTING), holder,
                runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
    }

    // Exercise the public context API used by JEI's transfer button, without depending on JEI internals.
    private record Transfer(QioScreen screen, IRecipeLayoutDrawable<RecipeHolder<CraftingRecipe>> layout,
                            boolean maximum) implements IRecipeTransferContext<RecipeHolder<CraftingRecipe>, QioMenu> {
        @Override public int getTransferId() { return 1; }
        @Override public void completeRecipeTransfer(RecipeTransferResult result) {}
        @Override public RecipeHolder<CraftingRecipe> getRecipe() { return layout.getRecipe(); }
        @Override public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() { return RecipeTypes.CRAFTING; }
        @Override public QioMenu getContainer() { return screen.getMenu(); }
        @Override public QioScreen getScreen() { return screen; }
        @Override public IRecipeSlotsView getRecipeSlots() { return layout.getRecipeSlotsView(); }
        @Override public Player getPlayer() { return Minecraft.getInstance().player; }
        @Override public boolean isMaxTransfer() { return maximum; }
    }

    /** Exercise the registered JEI handler on the client thread with an open dashboard. */
    public static void transferQio(QioMenu menu, Identifier recipe, boolean maxTransfer) {
        var layout = craftingLayout(recipe);
        var client = Minecraft.getInstance();
        check(client.player.containerMenu == menu && client.gui.screen() instanceof QioScreen, "QIO dashboard must still be open");
        var handler = runtime.getRecipeTransferManager().getRecipeTransferHandler(menu, layout.getRecipeCategory())
                .orElseThrow(() -> new AssertionError("Missing JEI transfer handler for QIO"));
        var context = new Transfer((QioScreen)client.gui.screen(), layout, maxTransfer);
        var hint = handler.transferRecipe(context, false);
        check(hint != null && hint.getType().allowsTransfer, "JEI disabled QIO transfer of " + recipe);
        check(handler.transferRecipe(context, true) == null, "JEI rejected QIO transfer of " + recipe);
    }

    private static void qioPreview() {
        var stations = runtime.getRecipeManager().createCraftingStationLookup(RecipeTypes.CRAFTING)
                .includeHidden().getItemStack().toList();
        check(stations.stream().anyMatch(s -> s.is(Juganism.QIO.get(QioBlock.Kind.DASHBOARD).asItem()))
                && stations.stream().anyMatch(s -> s.is(Juganism.portableDashboard))
                && stations.stream().noneMatch(s -> s.is(Juganism.QIO.get(QioBlock.Kind.ARRAY).asItem())),
                "Show both QIO dashboards as crafting stations and omit the drive array");
        var layout = craftingLayout(Identifier.withDefaultNamespace("oak_planks"));
        var inventory = Minecraft.getInstance().player.getInventory();
        var menu = Juganism.qioMenu.create(42, inventory, QioBlock.Kind.DASHBOARD.ordinal());
        var handler = runtime.getRecipeTransferManager().getRecipeTransferHandler(menu, layout.getRecipeCategory())
                .orElseThrow(() -> new AssertionError("Missing JEI transfer handler for QIO"));
        var preview = new Transfer(new QioScreen(menu, inventory, Component.empty()), layout, false);
        var hint = handler.transferRecipe(preview, false);
        check(hint != null && hint.getType() == IRecipeTransferError.Type.COSMETIC && hint.getType().allowsTransfer
                && !menu.getSlot(QioMenu.GRID).hasItem(), "Show the destination without moving items");
        menu.setCarried(new ItemStack(Items.OAK_LOG));
        var busy = handler.transferRecipe(preview, false);
        check(busy != null && busy.getType() == IRecipeTransferError.Type.USER_FACING, "Explain a busy cursor");
        var array = Juganism.qioMenu.create(43, inventory, QioBlock.Kind.ARRAY.ordinal());
        var hidden = handler.transferRecipe(new Transfer(new QioScreen(array, inventory, Component.empty()), layout, false), false);
        check(hidden != null && hidden.getType() == IRecipeTransferError.Type.INTERNAL, "Hide transfers on drive arrays");
    }

    // Opt-in because a full ingredient list can have hundreds of pages. The log
    // ties each photo to the exact visible item IDs, even when pack order changes.
    private static void photographPages(ClientGameTestContext c) {
        c.runOnClient(client -> {
            client.options.guiScale().set(Integer.getInteger("jugcraft.jeiScale", 3));
            client.resizeGui();
            client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
            runtime.getIngredientFilter().setFilterText(System.getProperty("jugcraft.jeiSearch", ""));
        });
        c.waitTicks(12);
        var first = visible(c);
        check(!first.isEmpty(), "No visible JEI items");
        for (int page = 1; page <= 500; page++) {
            var ids = visible(c);
            System.out.println("JEI_PAGE " + page + " " + String.join(" ", ids));
            c.takeScreenshot(String.format(Locale.ROOT, "jei_page_%03d", page));
            // JEI receives the wheel through Fabric's input event, outside Screen.
            var delta = c.computeOnClient(client -> new double[] {
                client.getWindow().getWidth() - 45 * client.getWindow().getGuiScale() - client.mouseHandler.xpos(),
                client.getWindow().getHeight() / 2.0 - client.mouseHandler.ypos()
            });
            c.getInput().moveCursor(delta[0], delta[1]);
            c.getInput().scroll(-1);
            c.getInput().moveCursor(-delta[0], -delta[1]);
            c.waitTicks(2);
            var next = visible(c);
            if (next.equals(first) || next.equals(ids)) {
                if (System.getProperty("jugcraft.jeiSearch", "").isEmpty())
                    check(page >= 109, "List stopped before the reported pages at " + page);
                c.runOnClient(client -> client.gui.setScreen(null));
                return;
            }
        }
        throw new AssertionError("JEI never returned to its first page");
    }

    private static List<String> visible(ClientGameTestContext c) {
        return c.computeOnClient(client -> runtime.getIngredientListOverlay()
            .getVisibleIngredients(VanillaTypes.ITEM_STACK).stream()
            .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList());
    }

    private static <T> void workshop(mezz.jei.api.recipe.types.IRecipeType<T> type,
                                     io.github.jimbozoomer.jugcraft.juganism.Juganism.Station station,
                                     String output) {
        var manager = runtime.getRecipeManager();
        var focuses = runtime.getJeiHelpers().getFocusFactory();
        var product = new ItemStack(BuiltInRegistries.ITEM.getValue(output.contains(":")
                ? net.minecraft.resources.Identifier.parse(output) : Jugcraft.id(output)));
        var focus = focuses.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, product);
        var recipe = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().findFirst().orElseThrow(
                () -> new AssertionError("JEI missing JUGANISM output " + output));
        var category = manager.getRecipeCategory(type);
        check(manager.createRecipeLayoutDrawable(category, recipe, focuses.getEmptyFocusGroup()).isPresent(),
                "JEI cannot draw " + output);
        var catalysts = manager.createCraftingStationLookup(type).includeHidden().getItemStack().toList();
        for (int i = 0; i <= 4; i++) {
            var block = station.tier(i);
            check(catalysts.stream().anyMatch(stack -> stack.is(block.asItem())), "Missing factory " + block);
        }
    }

    private static <T> void operatingPage(mezz.jei.api.recipe.types.IRecipeType<T> type, int count) {
        var manager = runtime.getRecipeManager();
        var rows = manager.createRecipeLookup(type).includeHidden().get().toList();
        check(rows.size() == count, "Unexpected number of recipes on " + type + " (" + rows.size() + ")");
        check(manager.createCraftingStationLookup(type).includeHidden().getItemStack().count() > 0,
                "Missing machine for " + type);
        var focuses = runtime.getJeiHelpers().getFocusFactory();
        for (T row : rows)
            check(manager.createRecipeLayoutDrawable(manager.getRecipeCategory(type), row, focuses.getEmptyFocusGroup()).isPresent(),
                    "Failed to lay out " + type);
    }

    private static Map<String, Integer> utilityPages() {
        var pages = new LinkedHashMap<String, Integer>();
        if (!JugcraftConfig.isFeatureEnabled("machines")) return pages;
        pages.put("juganism_bio_fuel", 5);
        pages.put("juganism_gas_burning", 3);
        pages.put("juganism_large_gas", 3);
        pages.put("juganism_large_heat", 3);
        if (JugcraftConfig.isFeatureEnabled("silver") && JugcraftConfig.isFeatureEnabled("salt"))
            pages.put("juganism_solar_heat", 1);
        if (JugcraftConfig.isFeatureEnabled("lithium")) pages.put("juganism_large_wind", 1);
        pages.put("juganism_pump_output", JugcraftConfig.isFeatureEnabled("tin") ? 3 : 2);
        pages.put("juganism_turbine_steam", 1);
        if (JugcraftConfig.isFeatureEnabled("uranium")) {
            pages.put("juganism_radioactive_gas", 2);
            if (JugcraftConfig.isFeatureEnabled("lithium")) pages.put("juganism_fusion_fuels", 2);
        }
        return pages;
    }

    private static Set<String> search(String words) {
        var filter = runtime.getIngredientFilter();
        filter.setFilterText(words);
        var paths = new HashSet<String>();
        for (var stack : filter.getFilteredIngredients(VanillaTypes.ITEM_STACK)) {
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id != null && id.getNamespace().equals(Jugcraft.MOD_ID)) paths.add(id.getPath());
        }
        return paths;
    }

    private static boolean sameListing(ItemStack observed, ItemStack expected) {
        if (ItemStack.isSameItemSameComponents(observed, expected)) return true;
        // JEI 31.8 builds grindstone previews from its own ingredient stacks. Depending on
        // load order the sample already has 75% wear. Compare every other component exactly.
        if (!observed.isDamageableItem() || observed.getDamageValue() != observed.getMaxDamage() * 3 / 4)
            return false;
        var preview = expected.copy();
        preview.setDamageValue(observed.getDamageValue());
        return ItemStack.isSameItemSameComponents(observed, preview);
    }

    private static void listingSubtypes() {
        var helper = runtime.getJeiHelpers().getStackHelper();
        var ingredients = runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK);
        for (String id : List.of("free_runners", "scuba_tank", "power_bow", "power_katana", "ronin_katana",
                "exosuit_boots", "exosuit_leggings", "exosuit_chestplate", "exosuit_helmet",
                "ronin_exosuit_boots", "ronin_exosuit_leggings", "ronin_exosuit_chestplate", "ronin_exosuit_helmet",
                "rocket_pack", "mining_drill", "chainsaw", "kindled_lantern")) {
            var item = BuiltInRegistries.ITEM.getValue(Jugcraft.id(id));
            var forms = ingredients.stream().filter(stack -> stack.is(item)).toList();
            var empty = new ItemStack(item);
            var partial = empty.copy();
            var full = empty.copy();
            if (item instanceof ScubaTankItem) {
                ScubaTankItem.setOxygen(partial, ScubaTankItem.CAPACITY / 2);
                ScubaTankItem.setOxygen(full, ScubaTankItem.CAPACITY);
            } else if (item instanceof KindledLanternItem) {
                KindledLanternItem.set(partial, KindledLanternItem.CAPACITY / 2, 1234L, true);
                KindledLanternItem.set(full, KindledLanternItem.CAPACITY, 0L, false);
            } else {
                Chargeable.setEnergy(partial, Chargeable.capacity(empty) / 2);
                Chargeable.setEnergy(full, Chargeable.capacity(empty));
            }
            check(forms.size() == 2 && forms.stream().anyMatch(stack -> sameListing(stack, empty) && helper.isEquivalent(stack, empty, UidContext.Ingredient))
                    && forms.stream().anyMatch(stack -> sameListing(stack, full) && helper.isEquivalent(stack, full, UidContext.Ingredient)),
                    "Expected empty and full JEI forms of " + id + ", got "
                            + forms.stream().map(stack -> stack.getComponentsPatch().toString()).toList()
                            + " vs " + empty.getComponentsPatch() + " and " + full.getComponentsPatch());
            check(!helper.isEquivalent(empty, full, UidContext.Ingredient)
                    && helper.isEquivalent(partial, full, UidContext.Ingredient), "Unbounded or missing JEI forms of " + id);
            check(helper.isEquivalent(empty, full, UidContext.Recipe)
                    && helper.isEquivalent(empty, partial, UidContext.Recipe), "JEI recipe depends on fill of " + id);
            if (JugcraftConfig.isFeatureEnabled("machines") && (id.equals("power_bow") || id.equals("free_runners"))) {
                boolean input = id.equals("free_runners");
                var role = input ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT;
                for (var stack : List.of(empty, partial, full)) {
                    checkCraftingFocus(stack, role, input ? "exosuit_boots" : "power_bow");
                }
            }
        }

        int brews = BotanicalBrewing.BREWS.size();
        int infused = (int) BotanicalBrewing.BREWS.keySet().stream().filter(BotanicalBrewing::canInfuseEquipment).count();
        var counts = Map.of("blueprint", Blueprint.BUILT_IN.size(), "jimta_paintbrush", 17,
                "jimta_pipe_facade_hollow", 3, "jimta_pipe_facade_solid", 3,
                "jugtania_brew_vial", brews, "jugtania_brew_flask", brews, "jugtania_incense_stick", 1 + infused);
        counts.forEach((id, count) -> {
            var item = BuiltInRegistries.ITEM.getValue(Jugcraft.id(id));
            var forms = ingredients.stream().filter(stack -> stack.is(item)).toList();
            check(forms.size() == count, "Expected " + count + " JEI variants of " + id + ", got " + forms.size());
            var base = new ItemStack(item);
            check(forms.stream().allMatch(stack -> helper.isEquivalent(base, stack, UidContext.Recipe)),
                    "JEI crafting lookup must ignore the selected " + id + " variant");
        });
        check(helper.isEquivalent(BlueprintItem.stack("custom_a"), BlueprintItem.stack("custom_b"), UidContext.Ingredient),
                "Player blueprint IDs leaked into JEI");
        var paint = new ItemStack(FactoryPaintbrush.BRUSH);
        FactoryPaintbrush.set(paint, 14, FactoryPaintbrush.LOAD);
        var used = paint.copy();
        FactoryPaintbrush.set(used, 14, 1);
        check(helper.isEquivalent(paint, used, UidContext.Ingredient), "Paint uses changed the brush identity");
        checkCraftingFocus(used, RecipeIngredientRole.OUTPUT, "jimtafacts_factory/paintbrush");
        var panel = TransportFacades.stack(Blocks.STONE.defaultBlockState(), TransportFacades.OPEN);
        var relay = panel.copy();
        relay.set(TransportFacades.PHASE, new TransportFacades.Phase(Blocks.BRICKS.defaultBlockState(), 3));
        check(helper.isEquivalent(panel, relay, UidContext.Ingredient), "Relay channels changed the facade identity");
        var flask = BotanicalBrewing.filled("speed", true);
        var sip = flask.copy();
        sip.set(BotanicalBrewing.DOSES, 1);
        check(helper.isEquivalent(flask, sip, UidContext.Ingredient), "Dose count changed the brew identity");
        var incense = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("jugtania_incense_stick")));
        incense.set(BotanicalBrewing.BREW, "speed");
        checkCraftingFocus(incense, RecipeIngredientRole.OUTPUT, "jugtania/incense_stick");
    }

    private static void checkCraftingFocus(ItemStack stack, RecipeIngredientRole role, String path) {
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack);
        var recipe = Jugcraft.id(path);
        check(runtime.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING).limitFocus(List.of(focus))
                .get().anyMatch(holder -> holder.id().identifier().equals(recipe)),
                "JEI lost " + recipe + " for " + stack);
    }

    private static void categories() {
        var filter = runtime.getIngredientFilter();
        String previous = filter.getFilterText();
        try {
            var aircraft = search("aeronautic");
            check(aircraft.contains("aircraft_biplane") && aircraft.contains("aircraft_hull")
                    && aircraft.contains("aircraft_gyroscope") && !aircraft.contains("basic_circuit"),
                    "Aircraft search " + aircraft);
            for (var id : BuiltInRegistries.ITEM.keySet()) {
                if (id.getNamespace().equals(Jugcraft.MOD_ID) && id.getPath().startsWith("aircraft_"))
                    check(aircraft.contains(id.getPath()), "Missing aircraft part " + id);
            }
            check(search("juganism").containsAll(List.of("metallurgic_infuser", "basic_circuit", "boiler_casing")),
                    "Workshop search including shared parts");
            check(search("basic control circuit").contains("basic_circuit"), "Find the supplied circuit name");
            check(search("chunk loader").containsAll(List.of("juganism_anchor_upgrade", "dimensional_stabilizer")),
                    "Find both station and machine-sized loading options");
            check(search("crafting pattern").contains("crafting_formula"), "Find the card by function");
            check(search("qio crafting terminal").containsAll(List.of("portable_qio_dashboard", "qio_dashboard")),
                    "Both wireless storage crafting screens");
            check(search("electric furnace").contains("energized_smelter"), "Search for the new smelter by its former name");
            check(search("circuit assembler").containsAll(List.of("metallurgic_infuser", "jimta_assembly_table",
                    "jimta_integration_table")), "Find starter and advanced circuits from older instructions");
            check(search("crusher").containsAll(List.of("juganism_crusher", "pulverizer")), "Find both current crushing routes");
            check(search("acid concentrator").contains("brine_concentrator"), "Shared acid concentration");
            check(search("biogas cleaner").contains("gas_cleaning_rack"), "Shared gas cleaning");
            check(search("digestate separator").contains("aluminate_filter_press"), "Shared digestate filtering");
            check(search("chloride drying oven").contains("alumina_calciner")
                    && search("ptfe sintering oven").contains("alumina_calciner"), "Both former oven names");
            check(search("quantum item orchestration").contains("qio_autocrafter")
                    && search("qio auto crafter").contains("qio_autocrafter"), "Find the QIO Autocrafter");
            check(search("jugfactory").containsAll(List.of("basic_circuit", "aircraft_biplane", "turbine_valve")),
                    "Factory umbrella");
            check(search("jugbuild").contains("homeworks_oak_sofa"), "Building category");
            check(search("furniture").containsAll(List.of("homeworks_oak_sofa", "vesper_bench")), "Furniture across packs");
            check(!search("christmas").contains("college_armillary"), "Faculty furniture is not seasonal");
            check(search("transmutation").contains("philosophers_stone"), "Alchemy tools");
            check(search("jugmagic").contains("jugtania_mana_pool"), "Magic category");
            check(search("juglife").contains("astrawand"), "Livestock category");
            check(search("jugadventure").contains("meridian_vesper_box"), "Meridian category");
            check(search("aeronautic biplane").contains("aircraft_biplane"), "Alias plus display name");
        } finally {
            filter.setFilterText(previous);
        }
    }

    static void run(ClientGameTestContext c) {
        try (var world = c.worldBuilder().create()) {
            for (int i = 0; i < 120 && runtime == null; i++) c.waitTicks(10);
            check(runtime != null, "JEI did not start");
            c.runOnClient(client -> listingSubtypes());
            if (Boolean.getBoolean("jugcraft.jeiPages")) {
                photographPages(c);
                return;
            }
            c.runOnClient(client -> {
                categories();
                if (JugcraftConfig.isFeatureEnabled("machines")) qioPreview();
                var manager = runtime.getRecipeManager();
                var focusFactory = runtime.getJeiHelpers().getFocusFactory();
                var rocks = manager.getRecipeType(Jugcraft.id("petrogenic")).orElseThrow();
                check(manager.createRecipeLookup(rocks).includeHidden().get().count() == 13, "Missing synthesized rocks");
                var rockStations = manager.createCraftingStationLookup(rocks).includeHidden().getItemStack().toList();
                for (var machine : List.of(io.github.jimbozoomer.jugcraft.juganism.Juganism.rockSynthesizer,
                        io.github.jimbozoomer.jugcraft.juganism.Juganism.synthesisPlant))
                    check(rockStations.stream().anyMatch(stack -> stack.is(machine.asItem())), "Missing stone maker");
                for (String family : List.of("alloy", "circuit")) {
                    var type = manager.getRecipeType(Jugcraft.id(family + "_forging")).orElseThrow();
                    check(manager.createRecipeLookup(type).includeHidden().get().count() == (family.equals("alloy") ? 9 : 8),
                            "Missing forge routes for " + family);
                    var stations = manager.createCraftingStationLookup(type).includeHidden().getItemStack().toList();
                    for (var forge : io.github.jimbozoomer.jugcraft.juganism.Juganism.FORGES)
                        if (forge.circuit == family.equals("circuit"))
                            check(stations.stream().anyMatch(stack -> stack.is(forge.asItem())), "Missing forge tier");
                }
                workshop(manager.getRecipeType(Jugcraft.id("metallurgic_infusing")).orElseThrow(),
                        Station.INFUSER, "basic_circuit");
                workshop(manager.getRecipeType(Jugcraft.id("enriching")).orElseThrow(),
                        Station.CHAMBER, "enriched_redstone");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_crushing")).orElseThrow(),
                        Station.CRUSHER, "obsidian_dust");
                workshop(manager.getRecipeType(Jugcraft.id("purifying")).orElseThrow(),
                        Station.PURIFIER, "iron_clump");
                workshop(manager.getRecipeType(Jugcraft.id("compressing")).orElseThrow(),
                        Station.COMPRESSOR, "refined_glowstone_ingot");
                workshop(manager.getRecipeType(Jugcraft.id("injecting")).orElseThrow(),
                        Station.INJECTOR, "iron_shard");
                workshop(manager.getRecipeType(Jugcraft.id("combining")).orElseThrow(),
                        Station.COMBINER, "osmium_ore");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_sawing")).orElseThrow(),
                        Station.SAWMILL, "sawdust");
                var copies = manager.getRecipeType(Jugcraft.id("juganism_replicating"), ViewRecipe.class).orElseThrow();
                workshop(copies, Station.REPLICATOR, "minecraft:iron_ingot");
                check(manager.createRecipeLookup(copies).includeHidden().get().anyMatch(row ->
                        row.output().is(net.minecraft.world.item.Items.IRON_INGOT) && row.gasMb() == 5
                        && row.inputs().getFirst().getFirst().is(net.minecraft.world.item.Items.IRON_INGOT)),
                        "Missing retained sample or wrong UU price");
                var crops = manager.getRecipeType(Jugcraft.id("juganism_planting"), ViewRecipe.class).orElseThrow();
                var scrap = manager.getRecipeType(Jugcraft.id("juganism_recycling"), ViewRecipe.class).orElseThrow();
                workshop(crops, Station.PLANTER, "minecraft:wheat");
                workshop(scrap, Station.RECYCLER, "scrap");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_lathing")).orElseThrow(), Station.LATHE, "rebar");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_rolling_mill")).orElseThrow(), Station.ROLLING_MILL, "copper_wire");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_stamping")).orElseThrow(), Station.STAMPER, "steel_plate");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_crushing")).orElseThrow(),
                        Station.CRUSHER, "jimta_certus_quartz_dust");
                workshop(manager.getRecipeType(Jugcraft.id("juganism_stamping")).orElseThrow(),
                        Station.STAMPER, "jimta_printed_calculation_processor");
                if (JugcraftConfig.isFeatureEnabled("silicon")) {
                    workshop(manager.getRecipeType(Jugcraft.id("juganism_pressing")).orElseThrow(),
                            Station.PRESSER, "jimta_calculation_processor");
                    workshop(manager.getRecipeType(Jugcraft.id("enriching")).orElseThrow(), Station.CHAMBER, "silicon");
                }
                if (JugcraftConfig.isFeatureEnabled("agriculture")) {
                    workshop(crops, Station.PLANTER, "tomato");
                    workshop(manager.getRecipeType(Jugcraft.id("juganism_sawing")).orElseThrow(), Station.SAWMILL, "chicken_cuts");
                }
                if (JugcraftConfig.isFeatureEnabled("concordance"))
                    workshop(crops, Station.PLANTER, "nouveau_blue_archwood_log");
                if (JugcraftConfig.isFeatureEnabled("silver"))
                    workshop(manager.getRecipeType(Jugcraft.id("juganism_pressing")).orElseThrow(), Station.PRESSER, "reflector");
                check(manager.createRecipeLookup(crops).includeHidden().get().anyMatch(row ->
                        row.output().is(net.minecraft.world.item.Items.WHEAT) && row.output().getCount() == 5
                        && row.gasMb() == 200 && row.chances().equals(List.of(.8f))), "Missing seed and nutrient terms");
                check(manager.createRecipeLookup(scrap).includeHidden().get().anyMatch(row -> row.outputChance() == .17f),
                        "Scrap should show its actual chance");
                utilityPages().forEach((key, count) ->
                        operatingPage(manager.getRecipeType(Jugcraft.id(key)).orElseThrow(), count));
                var injection = manager.getRecipeType(Jugcraft.id("injecting")).orElseThrow();
                var chemistry = manager.getRecipeType(Jugcraft.id("juganism_chemical_infusing")).orElseThrow();
                var rotary = manager.getRecipeType(Jugcraft.id("rotary")).orElseThrow();
                var assembly = manager.getRecipeType(Jugcraft.id("circuit_assembly")).orElseThrow();
                var tableCatalysts = manager.createCraftingStationLookup(assembly).includeHidden().getItemStack().toList();
                for (String id : List.of("jimta_assembly_table", "jimta_integration_table"))
                    check(tableCatalysts.stream().anyMatch(stack -> stack.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)))),
                            "Missing electronics table " + id);
                check(tableCatalysts.stream().noneMatch(stack -> stack.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("circuit_assembler")))),
                        "A new electronics line should use a buildable table");
                var smelters = manager.createCraftingStationLookup(mezz.jei.api.constants.RecipeTypes.SMELTING)
                        .includeHidden().getItemStack().toList();
                check(smelters.stream().noneMatch(stack -> stack.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("electric_furnace")))),
                        "Do not recommend the retired Electric Furnace");
                for (int tier = 0; tier <= 4; tier++) {
                    var machine = Station.SMELTER.tier(tier).asItem();
                    check(smelters.stream().anyMatch(stack -> stack.is(machine)), "Missing Energized Smelter tier " + tier);
                }
                for (String id : List.of("crushing", "chemical_infuser", "chemical_oxidizer", "biogas_cleaner")) {
                    var legacy = manager.getRecipeType(Jugcraft.id(id)).orElseThrow();
                    check(manager.getRecipeCategory(legacy).getTitle().getString().startsWith("Legacy "),
                            "Label saved-machine pages clearly " + id);
                    check(manager.createRecipeLookup(legacy).includeHidden().get().findAny().isPresent(), "Keep saved jobs " + id);
                }
                boolean uranium = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium");
                boolean fluorite = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("fluorite");
                boolean salt = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("salt");
                boolean lithium = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("lithium");
                if (salt) {
                    var evaporation = manager.getRecipeType(Jugcraft.id("juganism_evaporating")).orElseThrow();
                    check(manager.createRecipeLookup(evaporation).includeHidden().get().count() == (lithium ? 2 : 1), "Tower fluids");
                }
                boolean tin = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("tin");
                boolean sulfur = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("sulfur");
                check(manager.createRecipeLookup(chemistry).includeHidden().get().count()
                        == 3 + (uranium ? 1 : 0) + (lithium ? 1 : 0), "Chemical Infuser mixtures");
                var activator = manager.getRecipeType(Jugcraft.id("juganism_activating")).orElseThrow();
                var centrifuge = manager.getRecipeType(Jugcraft.id("juganism_centrifuging")).orElseThrow();
                var synthesizer = manager.getRecipeType(Jugcraft.id("juganism_nucleosynthesizing")).orElseThrow();
                check(manager.createRecipeLookup(activator).includeHidden().get().count()
                        == (uranium ? 1 : 0) + (lithium ? 1 : 0), "Daylight activator filters");
                check(manager.createRecipeLookup(centrifuge).includeHidden().get().count()
                        == (uranium ? 2 : 0), "Centrifuge filters");
                check(manager.createRecipeLookup(synthesizer).includeHidden().get().count()
                        == (uranium ? 20 + (tin ? 1 : 0) + (lithium ? 1 : 0) : 0), "Antimatter conversions");
                var splitting = manager.getRecipeType(Jugcraft.id("separating")).orElseThrow();
                check(manager.createRecipeLookup(splitting).includeHidden().get().count()
                        == 1 + (salt ? 1 : 0) + (tin ? 1 : 0), "Water, brine and heavy water");
                // Nutritional paste and its vapor are reversible on the base machines switch.
                int reversible = 8 + (salt ? 5 : 0) + (lithium ? 3 : 0) + (tin ? 1 : 0) + (sulfur ? 1 : 0)
                        + (fluorite ? 1 : 0) + (uranium ? 2 : 0);
                check(manager.createRecipeLookup(rotary).includeHidden().get().count() == 2 * reversible,
                        "Rotary conversions must follow both directions of each feature");
                int metals = uranium ? 5 : 4;
                for (String extra : List.of("tin", "lead", "silver"))
                    if (io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled(extra)) metals++;
                var refining = manager.getRecipeType(Jugcraft.id("juganism_refining")).orElseThrow();
                // Three inputs per metal, no furnace row for raw blocks or fluorite.
                long expectedRefinery = metals * 14L + 30 + (fluorite ? 4 : 0);
                long shown = manager.createRecipeLookup(refining).includeHidden().get().count();
                check(shown == expectedRefinery, "Refinery JEI rows " + shown + " expected " + expectedRefinery);
                for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.LARGE_PROCESSORS) {
                    String page = switch (machine.kind) {
                        case MIXING -> "juganism_pigment_mixing";
                        case INFUSING -> "juganism_chemical_infusing";
                        case ROTARY -> "rotary";
                        case ACTIVATING -> "juganism_activating";
                        default -> throw new AssertionError(machine.kind);
                    };
                    var type = manager.getRecipeType(Jugcraft.id(page)).orElseThrow();
                    check(manager.createCraftingStationLookup(type).includeHidden().getItemStack()
                            .anyMatch(stack -> stack.is(machine.asItem())), "Missing large machine " + page);
                }
                check(manager.createCraftingStationLookup(splitting).includeHidden().getItemStack()
                        .anyMatch(stack -> stack.is(io.github.jimbozoomer.jugcraft.juganism.Juganism.largeSeparator.asItem())),
                        "Missing large separator");
                check(manager.createCraftingStationLookup(synthesizer).includeHidden().getItemStack()
                        .anyMatch(stack -> stack.is(io.github.jimbozoomer.jugcraft.juganism.Juganism.largeSynthesizer.asItem())),
                        "Missing large synthesis");
                for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.PROCESS_FACTORIES) {
                    var key = "juganism_" + machine.step.name().toLowerCase(Locale.ROOT);
                    var type = manager.getRecipeType(Jugcraft.id(key)).orElseThrow();
                    check(manager.createCraftingStationLookup(type).includeHidden().getItemStack()
                            .anyMatch(stack -> stack.is(machine.asItem())), "Unlisted factory " + machine);
                }
                for (String step : List.of("dissolving", "washing", "crystallizing")) {
                    var type = manager.getRecipeType(Jugcraft.id("juganism_" + step)).orElseThrow();
                    int expected = switch (step) {
                        case "dissolving" -> 3 * metals + (fluorite ? 2 : 0) + 2; // Bio Fuel and block
                        case "crystallizing" -> metals + (lithium ? 1 : 0) + (uranium ? 1 : 0) + (salt ? 1 : 0);
                        default -> metals;
                    };
                    check(manager.createRecipeLookup(type).includeHidden().get().count() == expected, "Bad metal filter in " + step);
                }
                // ADDITIONS brings 12 extraction and 16 painting recipes per pigment, including balloons.
                var colors = java.util.Map.of("extracting", 178 + 12 * 18, "pigment_mixing", 16, "painting", 176 + 16 * 18);
                for (var row : colors.entrySet()) {
                    var type = manager.getRecipeType(Jugcraft.id("juganism_" + row.getKey())).orElseThrow();
                    long count = manager.createRecipeLookup(type).includeHidden().get().count();
                    check(count == row.getValue(), "Pigment recipe count for " + row.getKey()
                            + " expected " + row.getValue() + ", got " + count);
                }
                var food = manager.getRecipeType(Jugcraft.id("juganism_liquifying")).orElseThrow();
                for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.LIQUIFIERS)
                    check(manager.createCraftingStationLookup(food).includeHidden().getItemStack()
                            .anyMatch(stack -> stack.is(machine.asItem())), "Unlisted food machine " + machine);
                for (var machine : io.github.jimbozoomer.jugcraft.juganism.Juganism.CENTRIFUGES)
                    check(manager.createCraftingStationLookup(centrifuge).includeHidden().getItemStack()
                            .anyMatch(stack -> stack.is(machine.asItem())), "Unlisted centrifuge " + machine);
                check(manager.createRecipeLookup(food).includeHidden().get().count() >= 8, "Food values grouped in JEI");
                var reacting = manager.getRecipeType(Jugcraft.id("juganism_reacting")).orElseThrow();
                check(manager.createRecipeLookup(reacting).includeHidden().get().count()
                        == (sulfur ? 12 : 9) + (uranium ? 2 : 0) + (uranium && lithium ? 1 : 0),
                        "Reaction chamber filters");
                var oxidation = manager.getRecipeType(Jugcraft.id("juganism_oxidizing")).orElseThrow();
                for (var kind : List.of("juganism_replicate_liquid", "juganism_replicate_gas")) {
                    var type = manager.getRecipeType(Jugcraft.id(kind), FluidViewRecipe.class).orElseThrow();
                    var rows = manager.createRecipeLookup(type).includeHidden().get().toList();
                    check(rows.size() == (kind.endsWith("gas") && !uranium ? 0 : 2), "MM sample count " + kind);
                    for (var row : rows)
                        check(row.retainedInputs().equals(List.of(1)) && row.energyPerTick() == 102_400
                                && row.fluids().get(1).fluid() == row.fluidResults().getFirst().fluid(), "MM sample " + kind);
                }
                int active = (lithium ? 19 : 18) + (uranium ? 3 : 0);
                for (String extra : List.of("tin", "tin", "sulfur", "salt"))
                    if (io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled(extra)) active++;
                check(manager.createRecipeLookup(oxidation).includeHidden().get().count() == active, "Oxidizer filters");
                var combining = manager.getRecipeType(Jugcraft.id("combining")).orElseThrow();
                for (String metal : List.of("tin", "lead", "uranium", "silver", "fluorite")) {
                    var ore = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(metal + "_ore")));
                    var filter = focusFactory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, ore);
                    check(manager.createRecipeLookup(combining).limitFocus(List.of(filter)).get().findAny().isPresent()
                            == io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled(metal),
                            "Combiner recipes must respect the " + metal + " feature");
                }
                for (String metal : List.of("tin", "lead", "uranium", "silver")) {
                    var item = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(metal + "_shard")));
                    var focus = focusFactory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, item);
                    boolean visible = manager.createRecipeLookup(injection).limitFocus(List.of(focus)).get().findAny().isPresent();
                    check(visible == io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled(metal),
                            "Injection recipes must respect the " + metal + " feature");
                }
                var stations = JugcraftJeiStations.load();
                try (var reader = client.getResourceManager().getResource(Jugcraft.id("recipe_view.json")).orElseThrow().openAsReader()) {
                    var catalog = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for (var group : catalog.getAsJsonArray("stations")) {
                        var data = group.getAsJsonObject();
                        var type = manager.getRecipeType(Jugcraft.id("station/" + data.get("type").getAsString()), JugcraftJeiStations.Recipe.class).orElseThrow();
                        check(manager.createRecipeLookup(type).includeHidden().get().count() == data.getAsJsonArray("recipes").size(), "JEI dropped a bundled recipe in " + type);
                    }
                } catch (java.io.IOException error) { throw new AssertionError(error); }
                for (var station : stations) {
                    var category = manager.getRecipeCategory(station.type());
                    check(category != null, "Missing category " + station.type().getUid());
                    var recipes = manager.createRecipeLookup(station.type()).includeHidden().get().toList();
                    check(recipes.size() == station.recipes().size() && !recipes.isEmpty(), "Missing recipes " + station.type().getUid());
                    var catalysts = manager.createCraftingStationLookup(station.type()).includeHidden().getItemStack().toList();
                    for (var item : station.catalysts()) check(catalysts.stream().anyMatch(s -> s.is(item)), "Missing station " + item);
                    for (var recipe : recipes) {
                        check(recipe.inputs().stream().allMatch(s -> !s.isEmpty()), "Empty ingredient alternatives");
                        check(recipe.outputs().stream().noneMatch(ItemStack::isEmpty), "Empty recipe output");
                        check(manager.createRecipeLayoutDrawable(category, recipe, focusFactory.getEmptyFocusGroup()).isPresent(), "Recipe layout rejected");
                    }
                }
                for (var pair : List.of(new String[]{"pot_cooking", "tomato_soup"}, new String[]{"cutting", "bacon"},
                        new String[]{"hearth_oven", "apple_pie"}, new String[]{"cider_barrel", "aged_cider"})) {
                    var type = manager.getRecipeType(Jugcraft.id("station/" + pair[0]), JugcraftJeiStations.Recipe.class).orElseThrow();
                    var item = new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(pair[1])));
                    var focus = focusFactory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, item);
                    check(manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().findAny().isPresent(), "JEI recipe search failed for " + pair[1]);
                }
                for (String kind : List.of("enrichment", "fuel_fabrication")) check(manager.getRecipeType(Jugcraft.id(kind)).isPresent(), "Missing fuel processor " + kind);
            });
            var workshopPages = new ArrayList<>(utilityPages().keySet());
            workshopPages.addAll(List.of("juganism_replicating", "juganism_replicate_liquid", "juganism_replicate_gas",
                    "juganism_planting", "juganism_recycling", "juganism_refining", "petrogenic", "alloy_forging", "circuit_forging", "metallurgic_infusing", "enriching", "juganism_crushing", "purifying", "compressing", "injecting", "combining", "juganism_sawing", "separating", "juganism_chemical_infusing", "rotary", "juganism_dissolving", "juganism_washing", "juganism_crystallizing", "juganism_oxidizing", "juganism_liquifying", "juganism_reacting", "juganism_extracting", "juganism_pigment_mixing", "juganism_painting", "juganism_evaporating",
                    "juganism_activating", "juganism_centrifuging", "juganism_nucleosynthesizing", "circuit_assembly"));
            workshopPages.addAll(List.of("juganism_lathing", "juganism_rolling_mill", "juganism_stamping"));
            if (JugcraftConfig.isFeatureEnabled("silver")) workshopPages.add("juganism_pressing");
            for (String kind : workshopPages) {
                if ((kind.equals("juganism_centrifuging") || kind.equals("juganism_nucleosynthesizing") || kind.equals("juganism_replicate_gas"))
                        && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium")) continue;
                if (kind.equals("juganism_activating") && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium")
                        && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("lithium")) continue;
                if (kind.equals("juganism_evaporating") && !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("salt")) continue;
                c.runOnClient(client -> runtime.getRecipesGui().showTypes(List.of(
                        runtime.getRecipeManager().getRecipeType(Jugcraft.id(kind)).orElseThrow())));
                c.waitTicks(8);
                c.takeScreenshot("jugcraft_jei_" + kind);
                c.runOnClient(client -> client.gui.setScreen(null));
            }
            for (String kind : List.of("pot_cooking", "cutting", "household_construction", "candy_kettle", "nouveau_imbuement_chamber")) {
                c.runOnClient(client -> runtime.getRecipesGui().showTypes(List.of(runtime.getRecipeManager().getRecipeType(Jugcraft.id("station/" + kind)).orElseThrow())));
                c.waitTicks(8); c.takeScreenshot("jugcraft_jei_" + kind);
                c.runOnClient(client -> client.gui.setScreen(null));
            }
        }
    }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
