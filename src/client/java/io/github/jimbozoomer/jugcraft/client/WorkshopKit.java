package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Supplies to carry to an existing line before spending anything. The two books share the same lists. */
record WorkshopKit(String title, Item icon, List<Part> parts) implements BuildListScreen.SupplyPin {
    record Part(String id, Item item, int need) {
        int have(Map<Item,Long> bag) { return (int)Math.min(need, WorkshopPlan.countForKit(bag, item)); }
        String shortLabel() {
            return switch (id) {
                case "jugcraft:basic_circuit" -> "Circuit";
                case "minecraft:iron_ingot" -> "Iron ingot";
                case "jugcraft:osmium_ingot" -> "Osmium";
                case "minecraft:redstone" -> "Redstone";
                case "minecraft:cobblestone" -> "Cobble";
                default -> label();
            };
        }
        String label() { return item == Items.OAK_PLANKS ? "Planks" : WorkshopPlan.name(item); }
    }

    static WorkshopKit read(JsonObject page) {
        if (!page.has("packing")) return null;
        var parts = new ArrayList<Part>();
        for (var row : page.getAsJsonObject("packing").entrySet()) {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(row.getKey()));
            parts.add(new Part(row.getKey(), item, row.getValue().getAsInt()));
        }
        return new WorkshopKit(page.get("title").getAsString(),
                BuiltInRegistries.ITEM.getValue(Identifier.parse(page.get("icon").getAsString())), List.copyOf(parts));
    }

    @Override public BuildListScreen.Note update(Minecraft mc) {
        var bag = WorkshopPlan.inventory(mc.player);
        var lines = new ArrayList<BuildListScreen.Supply>(3);
        int missing = 0;
        for (var part : parts) {
            int remaining = part.need() - part.have(bag);
            if (remaining <= 0) continue;
            missing++;
            if (missing <= 3) {
                lines.add(new BuildListScreen.Supply(part.item().getDefaultInstance(), remaining + " × " + part.label()));
            }
        }
        return new BuildListScreen.Note(icon.getDefaultInstance(), title, "Ready to build", missing, lines);
    }
}
