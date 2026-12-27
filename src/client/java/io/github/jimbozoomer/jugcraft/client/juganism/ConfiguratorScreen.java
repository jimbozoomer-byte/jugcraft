package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.ConfiguratorMenu;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Face;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopPorts.Role;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.juganism.ConfiguratorMenu.*;

public final class ConfiguratorScreen extends AbstractContainerScreen<ConfiguratorMenu> {
    private static final int INK = 0xff303239, MINT = 0xff8df0da, MUTED = 0xffbed1d9;
    private Button eject, signal;
    private final List<Port> cells = new ArrayList<>();
    private final ItemStack machine;
    private final int itemWidth, powerX;

    public ConfiguratorScreen(ConfiguratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 262, 213);
        machine = new ItemStack(menu.block);
        itemWidth = menu.hasPipe() ? 69 : 97;
        powerX = 102 + itemWidth;
    }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private Button button(int x, int y, int width, int action, String label, String hint) {
        var b = Button.builder(Component.literal(label), ignored -> send(action))
                .bounds(leftPos + x, topPos + y, width, 18).build();
        b.setTooltip(Tooltip.create(Component.literal(hint)));
        return addRenderableWidget(b);
    }

    @Override protected void init() {
        super.init();
        cells.clear();
        button(197, 14, 54, ROTATE, "Rotate", "Turn clockwise. Connections stay on the same machine faces.");
        for (Face face : WorkshopPorts.FACES) {
            cells.add(addRenderableWidget(new Port(face, ITEMS, 99, itemWidth)));
            cells.add(addRenderableWidget(new Port(face, POWER, powerX, menu.hasPipe() ? 39 : 52)));
            if (menu.hasPipe()) cells.add(addRenderableWidget(new Port(face, PIPE, 213, 38)));
        }
        eject = button(10, 186, 82, EJECT, "Auto-eject off",
                "Send finished items to chests or transporters on Output sides. Tries one side every half second.");
        signal = button(95, 186, 92, SIGNAL, "Run always",
                menu.block.station.generator() ? "High needs a signal. Low needs no signal. Both control power and automatic output."
                        : "High needs a signal. Low needs no signal. Pulse starts one job per loaded lane on a rising signal. Auto-eject can still empty it.");
        button(190, 186, 62, RESET, "Defaults", "Restore standard connections, continuous work and manual output. Keep contents and facing.");
    }

    private static String direction(Direction dir) {
        return switch (dir) {
            case NORTH -> "North";
            case WEST -> "West";
            case SOUTH -> "South";
            case EAST -> "East";
            case UP -> "Up";
            case DOWN -> "Down";
        };
    }

    private final class Port extends Button {
        private final Face face;
        private final int type;
        private String value = "";
        private int color;

        Port(Face face, int type, int x, int width) {
            super(leftPos + x, topPos + 61 + face.ordinal() * 20, width, 18, Component.empty(),
                    ignored -> send(type + face.ordinal()), DEFAULT_NARRATION);
            this.face = face;
            this.type = type;
            update();
        }

        void update() {
            Role role = menu.role(face);
            boolean open = type == POWER ? menu.power(face) : menu.pipe(face);
            String next = type == ITEMS ? role.label : open ? "On" : "Off";
            if (value.equals(next)) return;
            value = next;
            color = type == ITEMS ? switch (role) {
                case INPUT -> 0xff9bcaff;
                case OUTPUT, PRIMARY -> 0xffffaf78;
                case BYPRODUCT -> 0xffc8a5ff;
                case FEED, SECOND, THIRD -> 0xffffde88;
                case CLOSED -> 0xff9fa8ae;
            } : open ? MINT : 0xff9fa8ae;
            String kind = type == ITEMS ? "items" : type == POWER ? "power" : "pipe";
            setMessage(Component.literal(face.label + " " + kind + " " + value));
            String hint = switch (type) {
                case POWER -> menu.block.station.generator() ? "Allow JE output on this side." : "Allow JE input on this side.";
                case PIPE -> "Allow pipe or tube input on this side.";
                default -> switch (role) {
                    case INPUT -> "Feed the main slots.";
                    case OUTPUT -> menu.block.station.twoOutputs() ? "Collect both products and byproducts." : "Collect finished items.";
                    case PRIMARY -> "Collect only the main product from each lane.";
                    case BYPRODUCT -> "Collect only the byproduct from each lane.";
                    case FEED -> "Feed the extra ingredient slots.";
                    case SECOND -> "Feed only the second ingredient.";
                    case THIRD -> "Feed only the third ingredient.";
                    case CLOSED -> "Block item transfers.";
                };
            };
            setTooltip(Tooltip.create(Component.literal(hint + (type == ITEMS ? " Click to cycle." : " Click to toggle."))));
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int x = getX(), y = getY(), w = getWidth();
            boolean over = isHoveredOrFocused();
            g.fill(x, y, x + w, y + 18, over ? 0xffffffff : 0xff60686d);
            g.fill(x + 1, y + 1, x + w - 1, y + 17, over ? 0xff455662 : 0xff273039);
            g.fill(x + 1, y + 1, x + 3, y + 17, color);
            g.text(font, value, x + (w - font.width(value)) / 2 + 1, y + 5, color, false);
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        String mode = switch (menu.signal()) {
            case 1 -> "Run on high";
            case 2 -> "Run on low";
            case 3 -> "Run on pulse";
            default -> "Run always";
        };
        String output = menu.ejecting() ? "Auto-eject on" : "Auto-eject off";
        if (!signal.getMessage().getString().equals(mode)) signal.setMessage(Component.literal(mode));
        if (!eject.getMessage().getString().equals(output)) eject.setMessage(Component.literal(output));
        for (Port cell : cells) cell.update();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 7, y + 6, 248, 35);
        panel(g, "inner_screen", x + 8, y + 60, 88, 120);
        g.pose().pushMatrix();
        g.pose().translate(x + 11, y + 10);
        g.pose().scale(1.65f, 1.65f);
        g.item(machine, 0, 0);
        g.pose().popMatrix();
    }

    private void heading(GuiGraphicsExtractor g, String text, int center) {
        g.text(font, text, center - font.width(text) / 2, 47, INK, false);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, font.plainSubstrByWidth(title.getString(), 151), 41, 13, MINT, false);
        g.text(font, menu.block.station.generator() ? "Sides  /  Power output" : "Sides  /  Power input", 41, 26, MUTED, false);
        g.text(font, "Face", 14, 47, INK, false);
        heading(g, "Items", 99 + itemWidth / 2);
        heading(g, "Power", powerX + (menu.hasPipe() ? 20 : 26));
        if (menu.hasPipe()) heading(g, menu.block.station.fluidFuel() ? "Fuel" : "Tube", 232);
        for (Face face : WorkshopPorts.FACES) {
            int y = 66 + face.ordinal() * 20;
            var world = direction(face.world(menu.front()));
            g.text(font, face.label, 14, y, 0xffffffff, false);
            g.text(font, world, 90 - font.width(world), y, MUTED, false);
        }
    }
}
