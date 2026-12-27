package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessBlock.Kind;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Read the same checked table as the JEI exporter, after all fluids are registered. */
final class GasRecipes {
    record Dose(FluidVariant fluid, long amount) {
        Dose(JsonArray pair) {
            this(FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(pair.get(0).getAsString()))),
                    pair.get(1).getAsInt() * (long)FluidNetworks.DROPLETS_PER_MB);
            if (fluid.isBlank() || amount < 1) throw new IllegalArgumentException("Invalid gas dose " + pair);
        }
    }

    // Port order is physical, even when the rotary direction is reversed.
    record Job(Kind kind, boolean condense, String feature, Dose left, Dose right, Dose product) {
        boolean active(boolean condensing) {
            return condense == condensing && JugcraftConfig.isFeatureEnabled(feature);
        }
        boolean matches(FluidVariant a, FluidVariant b) {
            return (a.isBlank() || left.fluid.equals(a)) && (b.isBlank() || right.fluid.equals(b));
        }
    }

    private static final java.util.Map<Kind, List<Job>> JOBS = load().stream().collect(
            java.util.stream.Collectors.groupingBy(Job::kind, () -> new java.util.EnumMap<>(Kind.class),
                    java.util.stream.Collectors.toUnmodifiableList()));
    static List<Job> forMachine(Kind kind) { return JOBS.get(kind); }

    private static List<Job> load() {
        List<Job> jobs = new ArrayList<>();
        try (var stream = GasRecipes.class.getResourceAsStream("/jugcraft/juganism_gases.json");
                var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var row = element.getAsJsonObject();
                var inputs = row.getAsJsonArray("fluids");
                var first = new Dose(inputs.get(0).getAsJsonArray());
                var product = new Dose(row.getAsJsonArray("fluid_results").get(0).getAsJsonArray());
                String feature = row.has("feature") ? row.get("feature").getAsString() : "machines";
                if (row.has("column")) {
                    var kind = switch (row.get("column").getAsString()) {
                        case "activating" -> Kind.ACTIVATING;
                        case "centrifuging" -> Kind.CENTRIFUGING;
                        default -> throw new IllegalArgumentException("Unknown gas column " + row);
                    };
                    jobs.add(new Job(kind, false, feature, first, product, product));
                } else if (row.has("mode")) {
                    boolean condense = row.get("mode").getAsString().equals("condense");
                    jobs.add(new Job(Kind.ROTARY, condense, feature, condense ? first : product,
                            condense ? product : first, product));
                } else {
                    var other = new Dose(inputs.get(1).getAsJsonArray());
                    if (row.has("mixer")) {
                        jobs.add(new Job(Kind.MIXING, false, feature, first, other, product));
                        jobs.add(new Job(Kind.MIXING, false, feature, other, first, product));
                    } else jobs.add(new Job(Kind.INFUSING, false, feature, first, other, product));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load JUGANISM gas processes", e);
        }
        return List.copyOf(jobs);
    }

    private GasRecipes() {}
}
