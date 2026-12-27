package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Explicit setting types only. Never serialize a block entity or copy inventory, power, progress or locks. */
final class ConfigurationCard extends Item {
    ConfigurationCard(Properties properties) { super(properties.stacksTo(1)); }

    record Settings(String kind, List<Identifier> filters, List<Integer> values, int flags,
                    List<SorterEntity.TagFilter> tags) {
        static final Codec<Settings> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.string(1, 32).fieldOf("kind").forGetter(Settings::kind),
                Identifier.CODEC.listOf(0, SorterEntity.SIZE).fieldOf("filters").forGetter(Settings::filters),
                Codec.intRange(-1, HeaterEntity.MAX_RATE).listOf(0, SorterEntity.SIZE + 1)
                        .fieldOf("values").forGetter(Settings::values),
                Codec.intRange(0, 7).fieldOf("flags").forGetter(Settings::flags),
                SorterEntity.TagFilter.CODEC.listOf(0, SorterEntity.SIZE).optionalFieldOf("sorter_tags", List.of())
                        .forGetter(Settings::tags)).apply(i, Settings::new));

        Settings(String kind, List<Identifier> filters, List<Integer> values, int flags) {
            this(kind, filters, values, flags, List.of());
        }

        Settings {
            filters = List.copyOf(filters);
            values = List.copyOf(values);
            tags = List.copyOf(tags);
        }
        boolean matches(Juganism.Station station) {
            return filters.size() == 1 && filters.getFirst().equals(Jugcraft.id(station.id));
        }
        String summary() {
            return switch (kind) {
                case "sorter" -> "Logistical Sorter";
                case "diversion" -> "Diversion Transporter";
                case "heater" -> "Resistive Heater";
                case "factory" -> "Factory sorting";
                case "sides" -> {
                    String name = "Workshop";
                    for (var station : Juganism.Station.values()) {
                        if (matches(station)) name = station.block.getName().getString();
                    }
                    yield name + " sides";
                }
                default -> "Unknown settings";
            };
        }
    }

    private static @Nullable Settings read(BlockEntity target) {
        if (target instanceof SorterEntity sorter) return sorter.settings();
        if (target instanceof DiversionEntity valve)
            return new Settings("diversion", List.of(), valve.settings(), 0);
        if (target instanceof HeaterEntity heater && heater.electric())
            return new Settings("heater", List.of(), List.of(heater.setting()), 0);
        if (target instanceof WorkshopEntity machine) {
            int flags = machine.workshop.lanes == 1 ? 0 : machine.autoSort() ? 3 : 2;
            return new Settings("sides", List.of(Jugcraft.id(machine.workshop.station.id)),
                    machine.ports.snapshot(), flags);
        }
        return null;
    }

    private static boolean apply(BlockEntity target, Settings settings) {
        if (target instanceof SorterEntity sorter && settings.kind.equals("sorter"))
            return sorter.applySettings(settings);
        if (target instanceof DiversionEntity valve && settings.kind.equals("diversion"))
            return valve.applySettings(settings.values);
        if (target instanceof HeaterEntity heater && heater.electric() && settings.kind.equals("heater")
                && settings.values.size() == 1 && settings.values.getFirst() >= 0) {
            heater.setRate(settings.values.getFirst());
            return true;
        }
        if (target instanceof WorkshopEntity machine && settings.kind.equals("sides")) {
            if (!settings.matches(machine.workshop.station) || !machine.ports.apply(settings.values)) return false;
            if (machine.workshop.lanes > 1 && (settings.flags & 2) != 0 && machine.autoSort() != ((settings.flags & 1) != 0))
                machine.toggleSort();
            return true;
        }
        // Existing cards saved before side settings contain only the sorting switch.
        if (target instanceof WorkshopEntity factory && factory.workshop.lanes > 1 && settings.kind.equals("factory")) {
            if (factory.autoSort() != (settings.flags == 1)) factory.toggleSort();
            return true;
        }
        return false;
    }

    static String configure(ItemStack stack, @Nullable BlockEntity target, boolean copy) {
        if (target == null) return "Choose a sorter, diversion line, electric heater or workshop machine.";
        if (copy) {
            var snapshot = read(target);
            if (snapshot == null) return "No compatible settings here.";
            stack.set(Juganism.configData, snapshot);
            return "Copied " + snapshot.summary();
        }
        var settings = stack.get(Juganism.configData);
        if (settings == null) return "Sneak-use a machine to copy its settings first.";
        return apply(target, settings) ? "Applied " + settings.summary() : "Requires " + settings.summary();
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        var settings = stack.get(Juganism.configData);
        if (settings != null) tooltip.accept(Component.literal(settings.summary()));
        tooltip.accept(Component.literal("Sneak-use to copy settings. Use to apply."));
        tooltip.accept(Component.literal("Sorters, Diversion Transporters, Resistive Heaters and workshop machines."));
    }
}
