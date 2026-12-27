package io.github.jimbozoomer.jugcraft.juganism;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** CORE's eight-step upgrade curves, shared by the server and its menu. */
public final class WorkshopUpgrades {
    public static final int LIMIT = 8;
    private static final double[] CHEMICAL = new double[2 * LIMIT + 1];
    private static final Rates[][] TABLE = new Rates[LIMIT + 1][LIMIT + 1];

    static {
        for (int i = -LIMIT; i <= LIMIT; i++) CHEMICAL[i + LIMIT] = Math.pow(10, i / (double)LIMIT);
        for (int speed = 0; speed <= LIMIT; speed++) {
            for (int energy = 0; energy <= LIMIT; energy++) {
                double cost = Math.pow(10, (2.0 * speed - energy) / LIMIT);
                TABLE[speed][energy] = new Rates(Math.pow(10, -speed / (double) LIMIT),
                        Math.pow(10, energy / (double) LIMIT), cost);
            }
        }
    }

    private WorkshopUpgrades() {}

    public record Rates(double duration, double storage, double power) {
        public int usage(int base) { return (int) Math.ceil(base * power); }
        public int ticks(int baseTicks) { return Math.max(1, (int) (baseTicks * duration)); }
        public int capacity(int base) { return (int) (base * storage); }
    }

    public static Rates rates(ItemStack speed, ItemStack energy) {
        int s = speed.is(Juganism.speedUpgrade) ? Math.min(speed.getCount(), LIMIT) : 0;
        int e = energy.is(Juganism.energyUpgrade) ? Math.min(energy.getCount(), LIMIT) : 0;
        return TABLE[s][e];
    }

    /** Supplied deterministic batch usage. Equal levels cancel, including in factories. */
    public static int required(int base, ItemStack speed, ItemStack chemical) {
        int s = speed.is(Juganism.speedUpgrade) ? Math.min(speed.getCount(), LIMIT) : 0;
        int c = chemical.is(Juganism.chemicalUpgrade) ? Math.min(chemical.getCount(), LIMIT) : 0;
        return (int)Math.max(1L, Math.round(base * CHEMICAL[LIMIT + s - c]));
    }

    static final class Single extends Item {
        private final String hint;
        Single(Properties properties, String hint) {
            super(properties.stacksTo(1));
            this.hint = hint;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal(hint));
        }
    }

    static final class Chemical extends Item {
        Chemical(Properties properties) { super(properties.stacksTo(LIMIT)); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal("Reduces chemical use in Purifiers, Injectors and Osmium Compressors."));
            tooltip.accept(Component.literal("One per Speed Upgrade restores normal use. Fit up to eight."));
        }
    }

    static final class Module extends Item {
        private final boolean speed;

        Module(Properties properties, boolean speed) {
            super(properties.stacksTo(LIMIT));
            this.speed = speed;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal(speed ? "Faster work at higher JE cost. Pair with Energy Upgrades."
                    : "Lower JE cost and a larger energy buffer."));
            tooltip.accept(Component.literal("Up to 8 per JUGANISM processor or factory. Applies to every lane."));
        }
    }
}
