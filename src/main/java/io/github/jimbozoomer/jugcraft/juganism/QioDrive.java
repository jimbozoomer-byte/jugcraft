package io.github.jimbozoomer.jugcraft.juganism;

import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class QioDrive extends Item {
    public enum Tier {
        BASE(16_000, 128), HYPER_DENSE(128_000, 256),
        TIME_DILATING(1_048_000, 1024), SUPERMASSIVE(16_000_000_000L, 8192);

        public final long capacity;
        public final int types;

        Tier(long capacity, int types) {
            this.capacity = capacity;
            this.types = types;
        }
    }

    public final Tier tier;

    QioDrive(Properties properties, Tier tier) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    @Override public boolean canFitInsideContainerItems() { return false; }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> text, TooltipFlag flag) {
        text.accept(Component.literal(String.format(Locale.ROOT, "%,d items  /  %,d types", tier.capacity, tier.types)));
        if (stack.has(Juganism.qioSerial)) text.accept(Component.literal("Linked drive. Return it to your QIO Drive Array."));
        else text.accept(Component.literal("Install in a QIO Drive Array."));
    }
}
