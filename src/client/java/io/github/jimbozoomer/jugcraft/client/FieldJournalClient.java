package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.FieldJournal;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class FieldJournalClient {
    private static final FieldJournal.Snapshot EMPTY = new FieldJournal.Snapshot("", List.of(), List.of());
    private static volatile FieldJournal.Snapshot notes = EMPTY;

    static FieldJournal.Snapshot notes() { return notes; }

    static void send(String action, String key) {
        if (ClientPlayNetworking.canSend(FieldJournal.Edit.TYPE))
            ClientPlayNetworking.send(new FieldJournal.Edit(action, key));
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FieldJournal.Snapshot.TYPE, (snapshot, context) -> notes = snapshot);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> notes = EMPTY);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Jugcraft.id("pinned_goal"), (g, delta) -> {
            var snapshot = notes;
            if (snapshot.pin().isEmpty()) return;
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || mc.gui.hud.isHidden() || mc.gui.screen() != null) return;
            var goal = FieldJournal.goal(snapshot.pin());
            if (goal == null) return;
            int count = snapshot.count(goal);
            boolean done = count >= goal.total();
            String label = Component.translatable(goal.title()).getString();
            String state = done ? "Complete" : count < 0 ? "Unavailable" : count + " / " + goal.total();
            String key = EncyclopediaClient.key().getTranslatedKeyMessage().getString();
            String status = state + "    [" + key + "] Goals";
            int x = 6, y = 27, w = Math.min(174, Math.max(mc.font.width(label), mc.font.width(status)) + 34);
            int accent = done ? 0xff94e0b0 : 0xfff1c266;
            g.fill(x, y, x + w, y + 26, 0xd4181e2a);
            g.fill(x, y, x + 2, y + 26, accent);
            BookArt.icon(g, goal.icon(), x + 6, y + 5);
            g.text(mc.font, BookArt.fit(mc.font, label, w - 30), x + 26, y + 4, 0xffffefd3, false);
            g.text(mc.font, BookArt.fit(mc.font, status, w - 30), x + 26, y + 15, accent, false);
        });
    }
}
