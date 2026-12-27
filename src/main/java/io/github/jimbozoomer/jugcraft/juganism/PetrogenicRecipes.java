package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The menu, server and recipe viewer all use the supplied sort order and base costs. */
public final class PetrogenicRecipes {
    static final int STEP = 12_000;
    private PetrogenicRecipes() {}

    public record Rock(Item item, int water, int lava, int ticks, int power) {
        int total() { return ticks * STEP; }
        int liquid(int tank, boolean plant, WorkshopUpgrades.Rates rates) {
            int cost = tank == 0 ? water : lava;
            return plant ? cost : (int)Math.round(cost / rates.duration());
        }
        int energy(boolean plant, WorkshopUpgrades.Rates rates) {
            // The plant runs twice as fast for 1.6x the per-tick draw of a single machine.
            return (int)Math.ceil(power * ticks * (plant ? .8 : 1) / (rates.duration() * rates.storage()) - 1e-9);
        }
    }

    public static final List<Rock> ALL = load();

    private static List<Rock> load() {
        var rocks = new ArrayList<Rock>();
        var seen = new HashSet<Item>();
        try (var stream = PetrogenicRecipes.class.getResourceAsStream("/jugcraft/juganism_petrogenic.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonArray()) {
                var data = entry.getAsJsonObject();
                Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(data.get("result").getAsString()));
                var rock = new Rock(item, data.get("water").getAsInt(), data.get("lava").getAsInt(),
                        data.get("ticks").getAsInt(), data.get("power").getAsInt());
                if (item == Items.AIR || !seen.add(item) || rock.water < 1 || rock.lava < 1
                        || rock.ticks < 10 || rock.ticks > 1000 || rock.power < 1)
                    throw new IllegalArgumentException("Invalid stone recipe for " + item);
                rocks.add(rock);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load stone recipes", e);
        }
        return List.copyOf(rocks);
    }
}
