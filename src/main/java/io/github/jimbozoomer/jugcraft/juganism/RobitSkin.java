package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The saved key is independent of display order. Only the server can approve an unlocked finish. */
public enum RobitSkin {
    ROBIT(2), PRIDE(6), ACE(4), AGENDER(6), ARO(5), BI(5), ENBY(4),
    GAY(7), GENDERFLUID(5), LESBIAN(8), PAN(6), TRANS(4), ALLAY(2);

    public static final List<RobitSkin> STYLES = List.of(values());
    static final Identifier DELIVERY = Identifier.withDefaultNamespace("husbandry/allay_deliver_item_to_player");
    final String key;
    private final Identifier[] models;

    RobitSkin(int count) {
        key = name().toLowerCase(Locale.ROOT);
        String path = key.equals("robit") ? key : "robit/" + key;
        models = new Identifier[count];
        for (int i = 0; i < count; i++) models[i] = Jugcraft.id(path + (i == 0 ? "" : i + 1));
    }

    public int frames() { return models.length; }
    public Component label() { return Component.translatable("robit_skin.jugcraft." + key); }
    public ItemStack preview(int frame) {
        var stack = new ItemStack(Juganism.robit);
        if (this != ROBIT || frame != 0) stack.set(DataComponents.ITEM_MODEL, models[frame]);
        return stack;
    }

    static RobitSkin read(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        for (var skin : STYLES) if (skin.models[0].equals(model)) return skin;
        return ROBIT;
    }

    static RobitSkin named(String key) {
        for (var skin : STYLES) if (skin.key.equals(key)) return skin;
        return ROBIT;
    }

    public static RobitSkin byId(int index) {
        return index >= 0 && index < STYLES.size() ? STYLES.get(index) : ROBIT;
    }

    boolean unlocked(ServerPlayer player) {
        if (this != ALLAY) return true;
        var goal = player.level().getServer().getAdvancements().get(DELIVERY);
        return goal != null && player.getAdvancements().getOrStartProgress(goal).isDone();
    }
}
