package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderEntity;
import io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderEntity.Status;
import io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.panel;
import static io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen.slot;

public final class BlueprintBuilderScreen extends AbstractContainerScreen<BlueprintBuilderMenu> {
    private static final int INK = 0xff31383b, PAPER = 0xfff5fbfa, GREEN = 0xff8ff5bc,
            AMBER = 0xffffc571, BLUE = 0xff94dfff, TRACK = 0xff203239;
    private Button action, supply, rate;
    private int lastSource, lastRate, lastBatch;
    private Status previous;

    public BlueprintBuilderScreen(BlueprintBuilderMenu menu, Inventory player, Component title) {
        super(menu, player, title, 208, 230);
    }

    @Override protected void init() {
        super.init();
        previous = null;
        action = addRenderableWidget(Button.builder(Component.empty(), button -> {
            int id = menu.status() == Status.BUILDING ? BlueprintBuilderMenu.PAUSE : BlueprintBuilderMenu.START;
            if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + 137, topPos + 65, 62, 19).build());
        lastRate = lastBatch = 0;
        rate = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BlueprintBuilderMenu.RATE);
        }).bounds(leftPos + 35, topPos + 128, 67, 16).build());
        lastSource = Integer.MIN_VALUE;
        supply = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BlueprintBuilderMenu.SOURCE);
        }).bounds(leftPos + 104, topPos + 128, 95, 16).build());
        updateButton();
    }

    private void updateButton() {
        Status status = menu.status();
        if (lastRate != menu.speed() || lastBatch != menu.batch()) {
            lastRate = menu.speed();
            lastBatch = menu.batch();
            rate.setMessage(Component.literal("Speed " + lastRate));
            rate.setTooltip(Tooltip.create(Component.literal("Up to " + lastBatch + (lastBatch == 1 ? " block" : " blocks")
                    + " every " + BlueprintBuilderEntity.interval(lastRate) + " ticks. Click to change speed.")));
        }
        if (status == previous && lastSource == menu.source()) return;
        previous = status;
        lastSource = menu.source();
        supply.active = status != Status.BUILDING;
        supply.setMessage(Component.literal(switch (lastSource) {
            case -1 -> "Slots only";
            case -2 -> "+ Chests";
            default -> "+ QIO " + (lastSource + 1);
        }));
        supply.setTooltip(Tooltip.create(Component.literal(supply.active
                ? "Use the slots first. Click to include adjacent single chests and barrels, or your linked QIO. Link with a Portable QIO Dashboard."
                : "Pause before changing the supply source.")));
        boolean active = status == Status.BUILDING;
        action.setMessage(Component.literal(switch (status) {
            case BUILDING -> "Pause";
            case IDLE, COMPLETE -> "Build";
            case PAUSED -> "Resume";
            default -> "Retry";
        }));
        action.setTooltip(Tooltip.create(Component.literal(active ? "Stop before the next placement."
                : "Scan from the bottom up. Matching blocks cost nothing.")));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        updateButton();
        extractBackground(g, mx, my, delta);
        super.extractRenderState(g, mx, my, delta);
        extractTooltip(g, mx, my);
        int x = mx - leftPos, y = my - topPos;
        if (x >= 9 && x < 33 && y >= 94 && y < 121 && !menu.getSlot(BlueprintBuilderEntity.BATTERY).hasItem())
            g.setTooltipForNextFrame(font, Component.literal("Insert a charged Energy Tablet or connect a cable."), mx, my);
        else if (x >= 9 && x < 33 && y >= 132 && y < 200) {
            boolean speed = y < 165;
            int index = speed ? BlueprintBuilderEntity.SPEED_SLOT : BlueprintBuilderEntity.ENERGY_SLOT;
            if (!menu.getSlot(index).hasItem() || y < menu.getSlot(index).y)
                g.setTooltipForNextFrame(font, Component.literal(speed
                        ? "Speed Upgrades add one block per batch. Maximum 8."
                        : "Energy Upgrades save 250 JE per block. Maximum 8."), mx, my);
        } else if (x >= 9 && x < 134 && y >= 65 && y <= 84)
            g.setTooltipForNextFrame(font, Component.literal(String.format(Locale.ROOT,
                    "%,d / %,d JE stored. %,d JE per placement.", menu.energy(), BlueprintBuilderEntity.CAPACITY, menu.cost())), mx, my);
        else if (x >= 9 && x < 199 && y >= 18 && y < 62 && !menu.requested().isEmpty())
            g.setTooltipForNextFrame(font, menu.requested().getHoverName(), mx, my);
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int w, int n, int total, int color) {
        g.fill(x, y, x + w, y + 5, TRACK);
        int width = Math.clamp((w - 2L) * n / Math.max(1, total), 0, w - 2);
        if (width > 0) g.fill(x + 1, y + 1, x + 1 + width, y + 4, color);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = leftPos, y = topPos;
        panel(g, "base", x, y, imageWidth, imageHeight);
        panel(g, "inner_screen", x + 9, y + 18, 190, 44);
        bar(g, x + 16, y + 51, 176, menu.progress(), menu.total(), BLUE);
        bar(g, x + 10, y + 78, 121, menu.energy(), BlueprintBuilderEntity.CAPACITY, GREEN);
        for (var s : menu.slots) slot(g, "normal", x + s.x, y + s.y);
        for (int i = BlueprintBuilderEntity.SPEED_SLOT; i <= BlueprintBuilderEntity.ENERGY_SLOT; i++) {
            var s = menu.getSlot(i);
            if (!s.hasItem()) slot(g, "overlay_upgrade", x + s.x, y + s.y);
        }
    }

    private String headline(Status status) {
        return switch (status) {
            case IDLE -> "Ready to survey";
            case BUILDING -> "Building";
            case PAUSED -> "Paused";
            case COMPLETE -> "Plan complete";
            case NO_STAKE -> "No Survey Stake";
            case WRONG_OWNER -> "Another owner";
            case TOO_LARGE -> "Large plan";
            case WET_PLAN -> "Plan includes liquids";
            case CHANGED -> "Stake changed";
            case AWAY -> "Out of range";
            case PROTECTED -> "Protected site";
            case UNLOADED -> "Unloaded area";
            case OCCUPIED -> "Cell occupied";
            case HAND_BUILD -> "Place by hand";
            case NEED_BLOCK -> "Need supplies";
            case NEED_POWER -> "Need power";
            case QIO_OFFLINE -> "QIO offline";
            case RESERVED -> "Cell busy";
        };
    }

    private String hint(Status status) {
        return switch (status) {
            case NO_STAKE, IDLE -> "Face a stake 1-8 blocks ahead";
            case WRONG_OWNER -> "Use a stake you placed";
            case TOO_LARGE -> "Use drones for large plans";
            case WET_PLAN -> "Choose a dry building plan";
            case CHANGED -> "Check stake and orientation";
            case AWAY -> "Stay within 64 blocks";
            case UNLOADED -> "Bring the site into view";
            case PROTECTED -> menu.requested().isEmpty() ? "Check your build permissions" : menu.target().toShortString();
            case NEED_POWER -> "Supply " + menu.cost() + " JE per block";
            case QIO_OFFLINE -> "Check linked drive arrays";
            case NEED_BLOCK -> menu.requested().getCount() + " x " + menu.requested().getHoverName().getString();
            case OCCUPIED, RESERVED, HAND_BUILD -> menu.target().toShortString();
            case BUILDING -> "Placing from the ground up";
            case PAUSED -> "Resume to check the site";
            case COMPLETE -> "Survey Stake checks the build";
        };
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, (imageWidth - font.width(title)) / 2, 6, INK, false);
        Status status = menu.status();
        int color = switch (status) {
            case IDLE, PAUSED -> BLUE;
            case BUILDING, COMPLETE -> GREEN;
            default -> AMBER;
        };
        g.text(font, headline(status), 16, 25, color, false);
        if (menu.total() > 0) {
            String text = menu.progress() + " / " + menu.total();
            g.text(font, text, 192 - font.width(text), 25, PAPER, false);
        }
        String line = hint(status);
        if (font.width(line) > 176) line = font.plainSubstrByWidth(line, 165) + "...";
        g.text(font, line, 16, 38, PAPER, false);
        g.text(font, String.format(Locale.ROOT, "%,d JE", menu.energy()), 10, 67, INK, false);
        g.text(font, "JE", 15, 89, INK, false);
        g.text(font, "SPD", 11, 133, INK, false);
        g.text(font, "ECO", 11, 169, INK, false);
    }
}
