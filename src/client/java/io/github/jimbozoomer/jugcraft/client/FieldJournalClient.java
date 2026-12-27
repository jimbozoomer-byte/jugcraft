package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.QuestChecklist;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class FieldJournalClient {
    private static final FieldJournal.Snapshot EMPTY = new FieldJournal.Snapshot("", List.of(), List.of());
    private static volatile FieldJournal.Snapshot notes = EMPTY;

    // Keep at most the authored IDs. The pinned and open quests can be different.
    private static final java.util.Map<String, QuestChecklist> lists = new java.util.HashMap<>();
    private static Component missing;
    private static int suppliesTop = 27;
    static int suppliesTop() { return suppliesTop; }
    static QuestChecklist checklist(String id) { return lists.getOrDefault(id, QuestChecklist.EMPTY); }

    private static void receive(QuestChecklist list) {
        if (FieldJournal.goal(list.goal()) == null) return;
        lists.put(list.goal(), list);
        if (!notes.pin().equals(list.goal())) return;
        missing = list.parts().size() < 2 ? null : list.parts().stream().filter(part -> !part.done()).findFirst()
                .map(part -> net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getValue(net.minecraft.resources.Identifier.parse(part.item())).getDefaultInstance().getHoverName())
                .orElse(null);
    }

    static FieldJournal.Snapshot notes() { return notes; }

    /** A placed atlas refreshes just the Hollow portion of this player's journal. */
    static void readHollow(List<Integer> progress) {
        var entries = io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas.contents().goals();
        var counts = new java.util.ArrayList<>(notes.counts());
        while (counts.size() < FieldJournal.goals().size()) counts.add(-1);
        for (int i = 0; i < entries.size(); i++) {
            var goal = FieldJournal.goal("long_night/" + entries.get(i).goal());
            if (goal != null) counts.set(FieldJournal.goals().indexOf(goal), progress.get(i));
        }
        notes = new FieldJournal.Snapshot(notes.pin(), notes.marks(), counts);
    }

    static void send(String action, String key) {
        if (ClientPlayNetworking.canSend(FieldJournal.Edit.TYPE))
            ClientPlayNetworking.send(new FieldJournal.Edit(action, key));
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FieldJournal.Snapshot.TYPE, (snapshot, context) -> {
            if (!notes.pin().equals(snapshot.pin())) missing = null;
            notes = snapshot;
        });
        ClientPlayNetworking.registerGlobalReceiver(QuestChecklist.TYPE, (list, context) -> receive(list));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            notes = EMPTY;
            lists.clear();
            missing = null;
        });
        HudElementRegistry.attachElementAfter(Jugcraft.id("wayfarer"), Jugcraft.id("pinned_goal"), (g, delta) -> {
            suppliesTop = FlightHud.guideTop();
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
            String status = state + "    [" + key + "] Guide";
            String next = done || count < 0 || missing == null ? "" : "Find " + missing.getString();
            int h = next.isEmpty() ? 26 : 38;
            int x = 6, y = suppliesTop, w = Math.min(174, Math.max(mc.font.width(next), Math.max(mc.font.width(label), mc.font.width(status))) + 34);
            suppliesTop = y + h + 4;
            int accent = done ? 0xff94e0b0 : 0xfff1c266;
            g.fill(x, y, x + w, y + h, 0xd4181e2a);
            g.fill(x, y, x + 2, y + h, accent);
            if (!next.isEmpty()) g.text(mc.font, BookArt.fit(mc.font, next, w - 30), x + 26, y + 26, 0xffffefd3, false);
            BookArt.icon(g, goal.icon(), x + 6, y + 5);
            g.text(mc.font, BookArt.fit(mc.font, label, w - 30), x + 26, y + 4, 0xffffefd3, false);
            g.text(mc.font, BookArt.fit(mc.font, status, w - 30), x + 26, y + 15, accent, false);
        });
    }
}
