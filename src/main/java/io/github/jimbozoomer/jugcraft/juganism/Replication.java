package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** MM's item prices are tags. Resolve live membership on both the server and the recipe viewer. */
public final class Replication {
    public static final int POWER = 102_400;
    public static final int CAPACITY = 102_400_000;
    public static final int TICKS = 200;
    private static final Map<TagKey<Item>, Integer> PRICES = prices();

    private Replication() {}

    private static Map<TagKey<Item>, Integer> prices() {
        var prices = new HashMap<TagKey<Item>, Integer>();
        try (var stream = Replication.class.getResourceAsStream("/jugcraft/juganism_replication.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var row : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                int cost = row.getValue().getAsInt();
                if (cost <= 0 || cost > 10_000) throw new IllegalArgumentException("Invalid UU price " + row);
                prices.put(TagKey.create(Registries.ITEM, Identifier.parse(row.getKey())), cost);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read replication prices", e);
        }
        return Map.copyOf(prices);
    }

    /** A named, damaged, painted or packed sample never copies its attached data. */
    public static int price(ItemStack stack) {
        if (stack.isEmpty() || !stack.isStackable() || !stack.getComponentsPatch().isEmpty()) return 0;
        int cost = 0;
        for (var row : PRICES.entrySet()) {
            if (stack.is(row.getKey())) cost = Math.max(cost, row.getValue());
        }
        return cost;
    }
}
