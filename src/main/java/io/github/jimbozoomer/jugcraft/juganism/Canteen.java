package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A serving restores only missing hunger. A partial serving stays in the bottle. */
public final class Canteen extends Item {
    public static final int CAPACITY_MB = 64_000, SERVING_MB = 50;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final long SERVING = SERVING_MB * MB;
    static final int HELMET_MB = 128_000;
    private static final long FOOD_JE = 20_000;

    Canteen(Properties properties) { super(properties.stacksTo(1)); }

    private static boolean enabled() {
        return JugcraftConfig.isFeatureEnabled("machines") && JugcraftConfig.isFeatureEnabled("tin");
    }

    static boolean accepts(ItemStack stack) {
        return stack.getCount() == 1 && (stack.is(Juganism.canteen)
                || MekaEquipment.Upgrade.NUTRITION.count(stack) > 0);
    }

    private static long capacity(ItemStack stack) {
        return (stack.getItem() == MekaEquipment.helmet ? HELMET_MB : CAPACITY_MB) * MB;
    }

    static long contents(ItemStack stack) {
        var stored = stack.get(JugcraftFluids.STORED_FLUID);
        if (stored == null) return 0;
        if (stored.variant().getFluid() != PetroFluids.NUTRITIONAL_PASTE.source()
                || stored.amount() < 0 || stored.amount() > capacity(stack)) return -1;
        return stored.amount();
    }

    private static void set(ItemStack stack, long amount) {
        if (amount == 0) stack.remove(JugcraftFluids.STORED_FLUID);
        else stack.set(JugcraftFluids.STORED_FLUID,
                new StoredFluid(FluidVariant.of(PetroFluids.NUTRITIONAL_PASTE.source()), amount));
    }

    static long fill(ItemStack stack, long available) {
        if (!accepts(stack) || !enabled()) return 0;
        long held = contents(stack);
        long capacity = capacity(stack);
        if (held < 0 || held >= capacity || available <= 0) return 0;
        long rate = stack.is(Juganism.canteen) ? 128 : 256;
        long add = Math.min(Math.min(available, capacity - held), rate * MB);
        set(stack, held + add);
        return add;
    }

    static void feed(Player player, ItemStack helmet) {
        var hunger = player.getFoodData();
        if (!player.canEat(false) || !enabled()) return;
        long held = contents(helmet);
        int portions = (int)Math.min(20 - hunger.getFoodLevel(),
                Math.min(held / SERVING, Chargeable.energy(helmet) / FOOD_JE));
        if (portions <= 0 || !Chargeable.drain(helmet, portions * FOOD_JE)) return;
        set(helmet, held - portions * SERVING);
        hunger.eat(portions, 0.8f);
    }

    static void helmetTip(ItemStack helmet, Consumer<Component> tooltip) {
        long held = Math.max(0, contents(helmet));
        if (held > 0 || MekaEquipment.Upgrade.NUTRITION.count(helmet) > 0)
            tooltip.accept(Component.literal(held / MB + " / " + HELMET_MB + " mB   Nutritional Paste"));
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!enabled() || !player.canEat(false) || contents(player.getItemInHand(hand)) < SERVING)
            return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 32; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.DRINK; }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player && enabled() && stack.getCount() == 1) {
            var hunger = player.getFoodData();
            long held = contents(stack);
            int portions = Math.min(20 - hunger.getFoodLevel(), (int)(held / SERVING));
            if (portions > 0) {
                hunger.eat(portions, 0.8f);
                if (!player.isCreative()) set(stack, held - portions * SERVING);
            }
        }
        return stack;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return contents(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(13.0 * contents(stack) / capacity(stack)), 1, 13);
    }
    @Override public int getBarColor(ItemStack stack) { return 0xe8ac6e; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        long amount = contents(stack);
        tooltip.accept(Component.literal(Math.max(0, amount) / MB + " / 64000 mB   Nutritional Paste"));
        tooltip.accept(Component.literal("Fill in a Nutritional Liquifier. Drink to restore missing hunger."));
        tooltip.accept(Component.literal(Math.max(0, amount) / SERVING + " hunger points available"));
    }
}
