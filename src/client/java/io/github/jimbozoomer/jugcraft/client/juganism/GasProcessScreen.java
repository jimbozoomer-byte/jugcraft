package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.GasProcessEntity;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessMenu;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.*;
import static io.github.jimbozoomer.jugcraft.juganism.GasProcessMenu.WIDTH;

/** The gauges match the pipes when looking at the front of the block. */
public final class GasProcessScreen extends GaugeScreen<GasProcessMenu> {
    private static final int INK = 0xff37393b, MINT = 0xff70edb7, BRIGHT = 0xffe7f0ef;
    private final int[] centers;
    private Button reverse;
    private boolean previous;

    @Override int[] gaugeCenters() { return centers; }

    public GasProcessScreen(GasProcessMenu menu, Inventory player, Component title) {
        super(menu, player, title, WIDTH + 58, GasProcessMenu.HEIGHT);
        centers = menu.machine.single || menu.machine.rotary ? new int[]{36, 146} : new int[]{32, 150, 91};
    }

    @Override protected void init() {
        super.init();
        if (menu.machine.rotary) {
            reverse = addRenderableWidget(Button.builder(Component.literal("Reverse"), b -> {
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }).bounds(leftPos + 65, topPos + 66, 52, 16).build());
            previous = !menu.condense();
            updateMode();
        }
    }

    private void updateMode() {
        if (!menu.machine.rotary || previous == menu.condense()) return;
        previous = menu.condense();
        reverse.setTooltip(Tooltip.create(Component.literal(previous
                ? "Switch to vaporizing liquid. Both tanks keep their contents."
                : "Switch to condensing gas. Both tanks keep their contents.")));
    }

    public static String label(Fluid fluid) {
        if (fluid == Fluids.WATER) return "Water";
        if (fluid == PetroFluids.BRINE.source()) return "Brine";
        if (fluid == PetroFluids.LITHIUM.source()) return "Lithium";
        if (fluid == PetroFluids.GASES.get("lithium_vapor").fluid()) return "Li vapor";
        if (fluid == PetroFluids.LIQUID_ETHENE.source()) return "Ethene";
        if (fluid == PetroFluids.ETHYLENE.fluid()) return "Ethylene";
        if (fluid == PetroFluids.BRINE_VAPOR.fluid()) return "Brine gas";
        if (fluid == PetroFluids.SULFURIC_ACID.source()) return "H2SO4";
        if (fluid == PetroFluids.SULFURIC_ACID_VAPOR.fluid()) return "H2SO4 gas";
        if (fluid == PetroFluids.WATER_VAPOR.fluid()) return "Vapor";
        if (fluid == PetroFluids.SULFUR_TRIOXIDE.fluid()) return "SO3";
        if (fluid == PetroFluids.SULFUR_DIOXIDE.fluid()) return "SO2";
        if (fluid == PetroFluids.HYDROGEN_CHLORIDE.fluid()) return "HCl";
        if (fluid == PetroFluids.HYDROGEN.fluid()) return "Hydrogen";
        if (fluid == PetroFluids.OXYGEN.fluid()) return "Oxygen";
        if (fluid == PetroFluids.CHLORINE.fluid()) return "Chlorine";
        var key = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid);
        if (fluid == PetroFluids.DEUTERIUM.fluid()) return "Deuterium";
        if (fluid == PetroFluids.SODIUM.fluid()) return "Sodium";
        String shortName = switch (key.getPath()) {
            case "steam" -> "Steam";
            case "superheated_sodium" -> "Hot Na";
            case "tritium" -> "Tritium";
            case "fusion_fuel" -> "D-T fuel";
            case "nuclear_waste" -> "Waste";
            case "fissile_fuel" -> "Fuel";
            case "plutonium" -> "Plutonium";
            case "polonium" -> "Polonium";
            case "hydrofluoric_acid" -> "HF gas";
            case "uranium_oxide" -> "U oxide";
            case "uranium_hexafluoride" -> "UF6";
            default -> "";
        };
        if (!shortName.isEmpty()) return shortName;
        if (key.getPath().startsWith("liquid_")) return switch (key.getPath()) {
            case "liquid_hydrogen" -> "Liq. H2";
            case "liquid_oxygen" -> "Liq. O2";
            case "liquid_deuterium" -> "Liq. D2";
            case "liquid_chlorine" -> "Liq. Cl2";
            case "liquid_hydrogen_chloride" -> "Liq. HCl";
            case "liquid_sodium" -> "Liq. Na";
            case "liquid_steam" -> "Cond.";
            case "liquid_superheated_sodium" -> "Hot liq.";
            case "liquid_tritium" -> "Liq. T";
            case "liquid_fusion_fuel" -> "Liq. D-T";
            case "liquid_hydrofluoric_acid" -> "Liq. HF";
            case "liquid_uranium_hexafluoride" -> "Liq. UF6";
            case "liquid_uranium_oxide" -> "U oxide";
            case "liquid_sulfur_dioxide" -> "Liq. SO2";
            case "liquid_sulfur_trioxide" -> "Liq. SO3";
            default -> "";
        };
        if (key.getPath().startsWith("pigment_")) {
            String color = key.getPath().substring("pigment_".length()).replace('_', ' ');
            return Character.toUpperCase(color.charAt(0)) + color.substring(1);
        }
        return "";
    }

    private static int color(Fluid fluid) {
        return fluid == Fluids.WATER ? 0xff3985dc : PetroFluids.gaugeColor(fluid);
    }

    private String port(int i) {
        if (menu.machine.single) return i == 0 ? "Gas in" : "Gas out";
        if (menu.machine.rotary) return i == 0 ? "Gas" : "Liquid";
        return switch (i) { case 0 -> "Left in"; case 1 -> "Right in"; default -> "Gas out"; };
    }

    private String tip(int i) {
        Fluid fluid = menu.fluid(i);
        String name = fluid == Fluids.EMPTY ? "" :
                Component.translatable(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid)
                        .toLanguageKey("block")).getString() + "\n";
        if (menu.machine.single)
            return name + (i == 0 ? "Input on the left or underneath." : "Output on the right or front.");
        if (menu.machine.rotary) {
            boolean in = i == 0 ? menu.condense() : !menu.condense();
            return name + (i == 0 ? "Left gas " : "Right liquid ") + (in ? "input" : "output")
                    + (i == 0 ? " (Pressurized Tube)" : " (Mechanical Pipe)");
        }
        if (menu.machine.kind == io.github.jimbozoomer.jugcraft.juganism.GasProcessBlock.Kind.MIXING)
            return name + (i == 2 ? "Pull mixed pigment from the top, bottom, front or back."
                    : "Pipe different pigments into the left and right sides.");
        return name + switch (i) {
            case 0 -> "Left input. Check the order in the recipe viewer.";
            case 1 -> "Right input. Check the order in the recipe viewer.";
            default -> "Pull gas from the top, bottom, front or back.";
        };
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        updateMode();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        String text = "";
        if (x >= WIDTH && x < imageWidth && y >= 18 && y < (menu.machine.solar ? 60 : 105) && !menu.getSlot(y < 60 ? 0 : 1).hasItem())
            text = y < 60 ? (menu.machine.large && !menu.machine.solar
                    ? "Four batches per tick. Each upgrade doubles speed and each additional module adds a parallel line."
                    : "Each Speed Upgrade doubles the maximum batches per tick")
                    : "Energy Upgrades expand storage. Each batch costs " + menu.machine.cost + " JE.";
        if (y >= 17 && y <= 97) for (int i = 0; i < centers.length; i++) {
            if (Math.abs(x - centers[i]) <= 24) text = exact(menu.amount(i), menu.machine.tankSize(i)) + tip(i);
        }
        if (y >= 101 && y <= 114 && x >= 12 && x < WIDTH - 12)
            text = menu.machine.solar ? (menu.machine.large ? "Each of the nine panels with open sky contributes in daylight."
                    : "Runs by daylight. Keep the sky above the panel clear.")
                    : String.format(java.util.Locale.ROOT, "%,d / %,d JE", menu.energy(), menu.capacity());
        if (!text.isEmpty()) g.setTooltipForNextFrame(font, Component.literal(text), mx, my);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, WIDTH, imageHeight);
        panel(g, "inner_screen", x + 7, y + 116, WIDTH - 14, 16);
        panel(g, "base", x + WIDTH, y, 58, 158);
        panel(g, "inner_screen", x + WIDTH + 5, y + 105, 48, 46);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.getSlot(i);
            if (!s.isActive()) continue;
            slot(g, "normal", x + s.x, y + s.y);
            if (i < 2 && !s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
        for (int i = 0; i < centers.length; i++) {
            gauge(g, x + centers[i], y, menu.amount(i), menu.machine.tankSize(i), menu.fluid(i));
        }
        if (menu.machine.solar) return;
        int power = Math.clamp(menu.energy() * 152L / menu.capacity(), 0, 152);
        g.fill(x + 14, y + 105, x + 168, y + 111, 0xff212727);
        if (power > 0) g.fill(x + 15, y + 106, x + 15 + power, y + 110, MINT);
    }

    static void gauge(GuiGraphicsExtractor g, int cx, int y, int volume, int capacity, Fluid fluid) {
        int ax = cx - 8;
        panel(g, "inner_screen", ax - 2, y + 26, 20, 62);
        if (volume > 0) {
            int height = Math.clamp(58L * volume / Math.max(1, capacity), 1, 58);
            g.fill(ax, y + 86 - height, ax + 16, y + 86, color(fluid));
            g.fill(ax + 1, y + 86 - height, ax + 3, y + 86, 0x55ffffff);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, texture("gauge/standard"), ax, y + 28, 0, 0, 16, 58, 16, 58);
    }

    static String volume(int amount) {
        if (amount < 100_000) return amount + " mB";
        if (amount < 1_000_000) return amount / 1000 + "k mB";
        return amount / 1_000_000 + "." + (amount / 100_000) % 10 + "M mB";
    }

    static String exact(int amount, int capacity) {
        return String.format(java.util.Locale.ROOT, "%,d / %,d mB. ", amount, capacity);
    }

    private void center(GuiGraphicsExtractor g, int x, int y, String text, int color) {
        g.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        boolean rotary = menu.machine.rotary;
        center(g, 91, 6, menu.machine.large ? title.getString() : switch (menu.machine.kind) {
            case ROTARY -> "Rotary Condensentrator";
            case INFUSING -> "Chemical Infuser";
            case MIXING -> "Pigment Mixer";
            case CENTRIFUGING -> menu.machine.tier == 0 ? "Isotopic Centrifuge" : title.getString();
            case ACTIVATING -> "Solar Neutron Activator";
        }, INK);
        for (int i = 0; i < centers.length; i++) {
            String name = label(menu.fluid(i));
            center(g, centers[i], 17, name.isEmpty() ? port(i) : name, INK);
            center(g, centers[i], 89, volume(menu.amount(i)), INK);
        }
        int tint = menu.cycles() > 0 ? 0xff187458 : 0xff65676a;
        if (menu.machine.single) {
            center(g, 91, 35, menu.machine.solar ? "Daylight" : menu.machine.tier == 0 ? "Centrifuge" : menu.machine.lanes + " lanes", INK);
            SeparatorScreen.arrow(g, 91, 54, 1, tint);
            if (menu.machine.tier > 0) center(g, 91, 74, menu.cycles() + " / tick", INK);
            if (menu.machine.solar) center(g, 91, 104, "Powered by sunlight", INK);
        } else if (rotary) {
            center(g, 91, 33, menu.condense() ? "Condense" : "Vaporize", INK);
            SeparatorScreen.arrow(g, 91, 54, menu.condense() ? 1 : -1, tint);
        } else {
            SeparatorScreen.arrow(g, 61, 56, 1, tint);
            SeparatorScreen.arrow(g, 121, 56, -1, tint);
        }
        String status = switch (menu.status()) {
            case EMPTY -> menu.machine.single ? "Add gas on left" : rotary ? (menu.condense() ? "Add gas on left" : "Add liquid on right") : "Add both gases";
            case LEFT -> "Refill left inlet";
            case RIGHT -> "Refill right inlet";
            case DRAIN -> "Drain outlet";
            case NO_POWER -> "Needs " + menu.machine.cost + " JE";
            case SHADED -> "Needs daylight";
            case RUNNING -> menu.machine.single ? (menu.machine.solar ? "Activating" : "Separating")
                    : rotary ? (menu.condense() ? "Condensing" : "Vaporizing") : menu.machine.kind == io.github.jimbozoomer.jugcraft.juganism.GasProcessBlock.Kind.MIXING ? "Mixing" : "Infusing";
            case DISABLED -> "Disabled";
        };
        g.text(font, status, 12, 120, menu.cycles() == 0 ? 0xffffce6e : MINT, false);
        String draw = menu.machine.solar ? menu.cycles() + " / tick" : (menu.cycles() * menu.machine.cost) + " JE/t";
        g.text(font, draw, WIDTH - 12 - font.width(draw), 120, BRIGHT, false);
        g.text(font, playerInventoryTitle, 10, 134, INK, false);
        int x = WIDTH + 29;
        center(g, x, 7, "Upgrades", INK);
        center(g, x, 24, "Speed", INK);
        if (!menu.machine.solar) center(g, x, 68, "Energy", INK);
        center(g, x, 111, menu.machine.batches(menu.getSlot(0).getItem()) + "x", MINT);
        center(g, x, 125, menu.machine.solar ? "0 JE" : menu.machine.cost + " JE", BRIGHT);
        center(g, x, 137, "/ batch", 0xffb4c8d2);
    }
}
