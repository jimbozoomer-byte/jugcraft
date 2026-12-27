package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/** A tag is stored by name. A data pack reload must never silently pick a different tag. */
record PumpSettings(int radius, int low, int high, boolean inverse, List<Rule> rules, boolean exporting,
                    int route, int frequency, int powerLink) {
    static final int FILTERS = 4, MAX_RADIUS = 32;
    static final Codec<PumpSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, MAX_RADIUS).fieldOf("radius").forGetter(PumpSettings::radius),
            Codec.INT.fieldOf("min_y").forGetter(PumpSettings::low),
            Codec.INT.fieldOf("max_y").forGetter(PumpSettings::high),
            Codec.BOOL.fieldOf("inverse").forGetter(PumpSettings::inverse),
            Rule.CODEC.listOf(0, FILTERS).fieldOf("filters").forGetter(PumpSettings::rules),
            Codec.BOOL.fieldOf("export").forGetter(PumpSettings::exporting),
            Codec.intRange(0, 5).fieldOf("ports").forGetter(PumpSettings::route),
            Codec.intRange(-1, 15).fieldOf("channel").forGetter(PumpSettings::frequency),
            Codec.intRange(-1, 15).optionalFieldOf("power", -1).forGetter(PumpSettings::powerLink)
    ).apply(i, PumpSettings::new));

    record Rule(Fluid sample, String selection) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("sample").forGetter(Rule::sample),
                Codec.STRING.fieldOf("selection").forGetter(Rule::selection)
        ).apply(i, Rule::new));

        boolean matches(Fluid type) {
            if (selection.equals("exact")) return type == sample;
            if (selection.equals("mod")) return BuiltInRegistries.FLUID.getKey(type).getNamespace()
                    .equals(BuiltInRegistries.FLUID.getKey(sample).getNamespace());
            var id = Identifier.tryParse(selection);
            return id != null && type.is(TagKey.create(Registries.FLUID, id));
        }

        static List<String> tags(Fluid type) {
            return type.builtInRegistryHolder().tags().map(tag -> tag.location().toString()).sorted().toList();
        }
        int index() {
            if (selection.equals("exact")) return 0;
            if (selection.equals("mod")) return 1;
            int tag = tags(sample).indexOf(selection);
            return tag < 0 ? -1 : tag + 2;
        }
        Rule next() {
            var tags = tags(sample);
            int next = index() + 1;
            if (next == 0) return new Rule(sample, "exact");
            return new Rule(sample, next == 1 ? "mod" : next - 2 < tags.size() ? tags.get(next - 2) : "exact");
        }
    }
}
