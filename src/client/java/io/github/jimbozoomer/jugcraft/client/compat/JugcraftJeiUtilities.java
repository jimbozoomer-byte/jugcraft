package io.github.jimbozoomer.jugcraft.client.compat;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.SolarHeatEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopOperations;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** USERINTERFACE and MM operating views. JEI alone loads this class, once per resource reload. */
final class JugcraftJeiUtilities implements IRecipeCategory<JugcraftJeiUtilities.Operation> {
    private static final Identifier FUEL = Jugcraft.id("textures/gui/juganism/fuel_icons.png");
    private static final Identifier PUMP = Jugcraft.id("textures/gui/juganism/pump.png");

    record Dose(Fluid fluid, int mb) {}
    record Operation(ItemStack solid, List<Dose> inputs, @Nullable Dose output, String top, String middle, String bottom) {}

    final Item block;
    final List<Operation> recipes;
    private final IRecipeType<Operation> type;
    private final IDrawable icon;
    private final Component title;
    private final long bucket;
    private final boolean pump;

    private JugcraftJeiUtilities(IGuiHelper gui, long bucket, Item block, String key, String title, List<Operation> rows) {
        this.bucket = bucket;
        this.block = block;
        this.type = IRecipeType.create(Jugcraft.id("juganism_" + key), Operation.class);
        this.title = Component.literal(title);
        this.icon = gui.createDrawableItemLike(block);
        this.recipes = List.copyOf(rows);
        this.pump = block == Juganism.pump.asItem();
    }

    static List<JugcraftJeiUtilities> load(IGuiHelper gui, long bucket) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) return List.of();
        var pages = new ArrayList<JugcraftJeiUtilities>();
        pages.add(new JugcraftJeiUtilities(gui, bucket, Station.BIO.block.asItem(), "bio_fuel", "Bio Generator", fuels(Station.BIO)));
        pages.add(new JugcraftJeiUtilities(gui, bucket, Station.GAS.block.asItem(), "gas_burning", "Gas-Burning Generator", fuels(Station.GAS)));

        pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.largeGas.asItem(), "large_gas", "Large Gas Burner",
                WorkshopOperations.largeGas().stream().map(fuel ->
                        new Operation(ItemStack.EMPTY, List.of(new Dose(fuel.fluid(), 1)), null,
                                fuel.name() + " (full)", number(fuel.peak()) + " JE/t max", number(fuel.energy()) + " JE per mB")).toList()));
        pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.largeHeat.asItem(), "large_heat", "Large Heat Generator",
                List.of(new Operation(ItemStack.EMPTY, List.of(new Dose(Fluids.LAVA, 1)), null,
                                "Pipe into rear", number(WorkshopOperations.LAVA_MAX) + " JE/t max", WorkshopOperations.LAVA_JE + " JE per mB"),
                        new Operation(new ItemStack(net.minecraft.world.item.Items.COAL), List.of(), null,
                                "Furnace fuel", "1,000 JE/t", "8,000 JE per coal"),
                        new Operation(new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET), List.of(), null,
                                "Lava outside", "350 JE/t per face", "+750 in Nether"))));
        if (JugcraftConfig.isFeatureEnabled("salt") && JugcraftConfig.isFeatureEnabled("silver"))
            pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.solarHeat.asItem(), "solar_heat", "Solar Heat Generator",
                    List.of(new Operation(new ItemStack(Juganism.reflector),
                            List.of(gas("sodium", 1), new Dose(Fluids.WATER, SolarHeatEntity.WATER)), gas("superheated_sodium", 1),
                            "Above " + number(SolarHeatEntity.TARGET) + " K", "Variable Na flow", SolarHeatEntity.WATER + " mB water/t"))));
        if (JugcraftConfig.isFeatureEnabled("lithium"))
            pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.largeWind.asItem(), "large_wind", "Large Wind Generator",
                    List.of(new Operation(ItemStack.EMPTY, List.of(), null, "7 x 7 foundation",
                            "35 wide, 51 high", "Up to 3,750,000 JE/t"))));

        var pumps = new ArrayList<Operation>();
        pumps.add(extract(Fluids.WATER, new Dose(Fluids.WATER, 1_000), "Water source stays"));
        pumps.add(extract(Fluids.LAVA, new Dose(Fluids.LAVA, 1_000), "Takes lava source"));
        if (JugcraftConfig.isFeatureEnabled("tin"))
            pumps.add(extract(Fluids.WATER, new Dose(PetroFluids.HEAVY_WATER.source(), WorkshopOperations.FILTERED_MB), "Filter upgrade"));
        pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.pump.asItem(), "pump_output", "Electric Pump", pumps));

        int blades = WorkshopOperations.MAX_BLADES;
        pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.turbineValve.asItem(), "turbine_steam", "Industrial Turbine",
                List.of(new Operation(ItemStack.EMPTY, List.of(new Dose(PetroFluids.STEAM.fluid(), blades)), null,
                        blades + " mB of steam", WorkshopOperations.PER_COIL + " blades per coil",
                        WorkshopOperations.STEAM_YIELD + " JE per active blade"))));

        if (JugcraftConfig.isFeatureEnabled("uranium"))
            pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.wasteBarrel.asItem(), "radioactive_gas", "Waste Barrel",
                    List.of(new Operation(ItemStack.EMPTY, List.of(gas("nuclear_waste", 1)), null,
                            "Nuclear waste", "Stored without decay", "Feed an activator"),
                            new Operation(ItemStack.EMPTY, List.of(gas("spent_nuclear_waste", 1)), null,
                                    "Spent nuclear waste", "Decays while loaded",
                                    "1 mB per " + WorkshopOperations.DECAY_TICKS / 20 + " seconds"))));

        if (JugcraftConfig.isFeatureEnabled("uranium") && JugcraftConfig.isFeatureEnabled("lithium"))
            pages.add(new JugcraftJeiUtilities(gui, bucket, Juganism.fusionController.asItem(), "fusion_fuels", "Fusion Reactor",
                    List.of(fusion("2 mB of D-T fuel", gas("fusion_fuel", 2)),
                            fusion("1 mB of each gas", gas("deuterium", 1), gas("tritium", 1)))));
        return List.copyOf(pages);
    }

    private static Dose gas(String name, int mb) {
        return new Dose(PetroFluids.GASES.get(name).fluid(), mb);
    }

    private static Operation extract(Fluid source, Dose output, String note) {
        boolean filtered = output.fluid() != source;
        return new Operation(filtered ? new ItemStack(WorkshopOperations.filter()) : ItemStack.EMPTY,
                List.of(new Dose(source, 1_000)), output, note, number(output.mb()) + " mB per cycle",
                number(WorkshopOperations.PUMP_COST) + " JE / " + WorkshopOperations.PUMP_TICKS + " ticks");
    }

    private static Operation fusion(String feed, Dose... gases) {
        return new Operation(ItemStack.EMPTY, List.of(gases), null, feed,
                number(WorkshopOperations.IGNITION) + " JE start", number(WorkshopOperations.FUSION_PAIR) + " JE / pair");
    }

    private static List<Operation> fuels(Station station) {
        var rows = new ArrayList<Operation>();
        if (station == Station.BIO) for (var fuel : WorkshopOperations.bio())
            rows.add(new Operation(new ItemStack(fuel.item()), List.of(), null, fuel.ticks() / 20 + " seconds",
                    number(fuel.rate()) + " JE/t", number(fuel.ticks() * fuel.rate()) + " JE total"));
        for (var fuel : WorkshopOperations.fuels(station)) {
            boolean ramps = fuel.peak() != fuel.rate();
            rows.add(new Operation(ItemStack.EMPTY, List.of(new Dose(fuel.fluid(), 1)), null,
                    ramps ? "Scales with fill" : "Steady output",
                    (ramps ? "Up to " : "") + number(fuel.peak()) + " JE/t", number(fuel.energy()) + " JE per mB"));
        }
        return rows;
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }

    @Override public IRecipeType<Operation> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 168; }
    @Override public int getHeight() { return 58; }

    private void slot(IRecipeLayoutBuilder builder, Dose dose, int x, int y, boolean output) {
        long amount = bucket * dose.mb() / 1_000;
        var slot = output ? builder.addOutputSlot(x, y) : builder.addInputSlot(x, y);
        slot.setStandardSlotBackground().setFluidRenderer(amount, false, 16, 16).add(dose.fluid(), amount);
    }

    @Override public void setRecipe(IRecipeLayoutBuilder b, Operation row, IFocusGroup focuses) {
        if (row.output() != null) {
            slot(b, row.inputs().getFirst(), 6, 37, false);
            slot(b, row.output(), 6, 4, true);
            if (row.inputs().size() == 2) slot(b, row.inputs().get(1), 29, 37, false);
            if (!row.solid().isEmpty())
                b.addSlot(RecipeIngredientRole.CRAFTING_STATION, 29, row.inputs().size() == 2 ? 4 : 21)
                        .setStandardSlotBackground().add(row.solid());
        } else if (block == Juganism.largeWind.asItem()) {
            b.addSlot(RecipeIngredientRole.CRAFTING_STATION, 10, 21).setStandardSlotBackground().add(new ItemStack(block));
        } else if (!row.solid().isEmpty()) {
            b.addInputSlot(10, 21).setStandardSlotBackground().add(row.solid());
        } else {
            int y = row.inputs().size() == 1 ? 21 : 9;
            for (Dose dose : row.inputs()) {
                slot(b, dose, 10, y, false);
                y += 23;
            }
        }
    }

    @Override public void draw(Operation row, IRecipeSlotsView slots, GuiGraphicsExtractor g, double x, double y) {
        var font = Minecraft.getInstance().font;
        boolean flow = pump || block == Juganism.solarHeat.asItem();
        int start = flow ? 49 : 34;
        if (flow) g.blit(RenderPipelines.GUI_TEXTURED, PUMP, 9, 22, 0, 0, 10, 13, 22, 26, 22, 54);
        g.fill(start, 3, 167, 55, 0xff353b40);
        String[] lines = {row.top(), row.middle(), row.bottom()};
        for (int i = 0; i < lines.length; i++) {
            int top = 8 + i * 17;
            if (i > 0) g.fill(start + 4, top - 5, 163, top - 4, 0xff495155);
            if (!flow) g.blit(RenderPipelines.GUI_TEXTURED, FUEL, start + 4, top - 1, 20, i * 11, 11, 10, 96, 32);
            g.text(font, lines[i], start + (flow ? 5 : 18), top, i == 2 ? 0xff9ff6d0 : 0xfff1f2f4, false);
        }
    }
}
