package io.github.jimbozoomer.jugcraft.guide;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** A private reading list. Advancement progress always belongs to the vanilla server. */
public final class FieldJournal {
    public static final int LIMIT = 64;
    public record Goal(String id, String title, String hint, String icon, int total) {}
    public record Path(String group, String title, String target, String intro, List<Goal> goals) {
        public Path { goals = List.copyOf(goals); }
    }

    private static final class Contents {
        static final List<Path> PATHS = load();
        static final List<Goal> GOALS = PATHS.stream().flatMap(p -> p.goals.stream()).toList();

        private static List<Path> load() {
            try (var reader = new InputStreamReader(Objects.requireNonNull(FieldJournal.class
                    .getResourceAsStream("/data/jugcraft/field_journal.json")), StandardCharsets.UTF_8)) {
                return List.of(new Gson().fromJson(reader, Path[].class));
            } catch (java.io.IOException error) {
                throw new IllegalStateException("Cannot read the Jugcraft field journal", error);
            }
        }
    }

    public static List<Path> paths() { return Contents.PATHS; }
    public static List<Goal> goals() { return Contents.GOALS; }
    public static Goal goal(String id) {
        if (id.isEmpty()) return null;
        for (Goal goal : goals()) if (goal.id.equals(id)) return goal;
        return null;
    }

    public record Notes(String pin, List<String> marks) {
        public Notes { marks = List.copyOf(marks); }
        static final Codec<Notes> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("pin").forGetter(Notes::pin),
                Codec.STRING.listOf(0, LIMIT).fieldOf("marks").forGetter(Notes::marks)
        ).apply(i, Notes::new));
    }

    private static final Notes EMPTY = new Notes("", List.of());
    private static final AttachmentType<Notes> NOTES = AttachmentRegistry.<Notes>builder()
            .persistent(Saved.versioned("field_journal", Notes.CODEC)).copyOnDeath()
            .buildAndRegister(Jugcraft.id("field_journal"));
    private static final Map<UUID, Integer> LAST = new HashMap<>();

    public record Edit(String action, String key) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(Jugcraft.id("journal_edit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(8), Edit::action, ByteBufCodecs.stringUtf8(96), Edit::key, Edit::new);
        @Override public Type<Edit> type() { return TYPE; }
    }

    // Counts follow the shipped path order. A missing or hidden advancement is unavailable (-1).
    public record Snapshot(String pin, List<String> marks, List<Integer> counts) implements CustomPacketPayload {
        public Snapshot { marks = List.copyOf(marks); counts = List.copyOf(counts); }
        public static final Type<Snapshot> TYPE = new Type<>(Jugcraft.id("journal_notes"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(96), Snapshot::pin,
                ByteBufCodecs.stringUtf8(36).apply(ByteBufCodecs.list(LIMIT)), Snapshot::marks,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(512)), Snapshot::counts, Snapshot::new);
        @Override public Type<Snapshot> type() { return TYPE; }
        public int count(Goal goal) {
            int i = goals().indexOf(goal);
            return i < 0 || i >= counts.size() ? -1 : counts.get(i);
        }
    }

    public static Notes notes(ServerPlayer player) { return player.getAttachedOrElse(NOTES, EMPTY); }

    public static void edit(ServerPlayer player, Edit edit) {
        Notes before = notes(player);
        String pin = before.pin;
        var marks = new ArrayList<>(before.marks);
        switch (edit.action) {
            case "wear" -> { JournalHonours.wear(player,edit.key); return; }
            case "pin" -> {
                if (edit.key.isEmpty() || goal(edit.key) != null) pin = edit.key;
            }
            case "save" -> {
                // An opaque, fixed-width page fingerprint cannot cause a lookup or reveal a private page.
                if (marks.size() < LIMIT && !marks.contains(edit.key)
                        && edit.key.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) marks.add(edit.key);
            }
            case "forget" -> marks.remove(edit.key);
            default -> { return; }
        }
        Notes after = new Notes(pin, marks);
        if (!after.equals(before)) player.setAttached(NOTES, after);
    }

    private static int count(ServerPlayer player, Goal goal) {
        var entry = player.level().getServer().getAdvancements().get(Jugcraft.id(goal.id));
        if (entry == null || entry.value().display().isEmpty() || entry.value().display().get().hidden()) return -1;
        var progress = player.getAdvancements().getOrStartProgress(entry);
        if (progress.isDone()) return goal.total;
        // A replacement data pack can change the required criteria. Only show partial numbers for a matching total.
        if (entry.value().requirements().size() != goal.total) return 0;
        return Math.min(goal.total - 1, Math.round(progress.getPercent() * goal.total));
    }

    public static Snapshot snapshot(ServerPlayer player) {
        Notes n = notes(player);
        Snapshot result = new Snapshot(n.pin, n.marks, goals().stream().map(g -> count(player, g)).toList());
        JournalHonours.collect(player,result);
        return result;
    }

    private static void send(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, Snapshot.TYPE)) return;
        Snapshot reply = snapshot(player);
        Goal goal = goal(reply.pin);
        if (goal == null) LAST.remove(player.getUUID());
        else LAST.put(player.getUUID(), reply.count(goal));
        ServerPlayNetworking.send(player, reply);
        if (goal != null && ServerPlayNetworking.canSend(player, QuestChecklist.TYPE))
            ServerPlayNetworking.send(player, QuestChecklist.read(player, goal.id()));
    }

    static void register() {
        JournalHonours.register();
        PayloadTypeRegistry.serverboundPlay().register(Edit.TYPE, Edit.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(QuestChecklist.TYPE, QuestChecklist.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Snapshot.TYPE, Snapshot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Edit.TYPE, (edit, context) -> {
            ServerPlayer p = context.player();
            if ("quest".equals(edit.action)) {
                if (goal(edit.key) == null || !RateGate.allow(p, "journal_quest", 4)
                        || !ServerPlayNetworking.canSend(p, QuestChecklist.TYPE)) return;
                send(p);
                if (!edit.key.equals(notes(p).pin)) ServerPlayNetworking.send(p, QuestChecklist.read(p, edit.key));
                return;
            }
            boolean reading = "read".equals(edit.action);
            if (!reading && !List.of("pin", "save", "forget", "wear").contains(edit.action)) return;
            if (!RateGate.allow(p, reading ? "journal_read" : "journal_edit", reading ? 5 : 1)) return;
            edit(p, edit);
            send(p);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!notes(handler.getPlayer()).equals(EMPTY)) send(handler.getPlayer());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 != 0) return;
            for (var p : server.getPlayerList().getPlayers()) {
                Goal goal = goal(notes(p).pin);
                if (goal != null && !Objects.equals(LAST.get(p.getUUID()), count(p, goal))) send(p);
            }
        });
        ServerPlayerEvents.LEAVE.register(p -> LAST.remove(p.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST.clear());
    }

    private FieldJournal() {}
}
