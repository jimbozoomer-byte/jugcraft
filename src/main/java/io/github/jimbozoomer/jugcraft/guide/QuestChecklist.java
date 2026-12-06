package io.github.jimbozoomer.jugcraft.guide;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.InventoryChangeTrigger.TriggerInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Expose plain collection requirements from the loaded visible advancement only.
 * Complex criteria retain their authored hint. Never accept client progress or reveal raw predicates. */
public record QuestChecklist(String goal, List<Part> parts) implements CustomPacketPayload {
    public record Part(String item, boolean done) {
        static final StreamCodec<RegistryFriendlyByteBuf, Part> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(160), Part::item, ByteBufCodecs.BOOL, Part::done, Part::new);
    }
    public static final QuestChecklist EMPTY = new QuestChecklist("", List.of());
    public static final Type<QuestChecklist> TYPE = new Type<>(Jugcraft.id("quest_checklist"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuestChecklist> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(96), QuestChecklist::goal,
            Part.CODEC.apply(ByteBufCodecs.list(16)), QuestChecklist::parts, QuestChecklist::new);
    public QuestChecklist { parts = List.copyOf(parts); }
    @Override public Type<QuestChecklist> type() { return TYPE; }

    public static QuestChecklist read(ServerPlayer player, String id) {
        var goal = FieldJournal.goal(id);
        if (goal == null) return EMPTY;
        var holder = player.level().getServer().getAdvancements().get(Jugcraft.id(id));
        if (holder == null || holder.value().display().isEmpty() || holder.value().display().get().hidden()) return new QuestChecklist(id, List.of());
        var unknown = new QuestChecklist(id, List.of());
        var advancement = holder.value();
        var groups = advancement.requirements().requirements();
        if (groups.size() != goal.total() || groups.size() > 16) return unknown;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        var parts = new ArrayList<Part>();
        for (var group : groups) {
            if (group.size() != 1) return unknown;
            String key = group.getFirst();
            var criterion = advancement.criteria().get(key);
            if (criterion == null || !(criterion.triggerInstance() instanceof TriggerInstance trigger)
                    || trigger.player().isPresent() || !trigger.slots().equals(TriggerInstance.Slots.ANY)
                    || trigger.items().size() != 1) return unknown;
            var wanted = trigger.items().getFirst();
            var choices = wanted.items().orElse(null);
            if (choices == null || choices.size() != 1 || !wanted.count().equals(MinMaxBounds.Ints.ANY)
                    || !wanted.components().isEmpty()) return unknown;
            var item = BuiltInRegistries.ITEM.getKey(choices.get(0).value()).toString();
            if (item.length() > 160) return unknown;
            var part = progress.getCriterion(key);
            parts.add(new Part(item, part != null && part.isDone()));
        }
        return new QuestChecklist(id, parts);
    }
}
