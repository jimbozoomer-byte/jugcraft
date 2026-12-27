package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import io.github.jimbozoomer.jugcraft.gear.ScubaTankItem;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import io.github.jimbozoomer.jugcraft.tools.Jetpack;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;

public final class WorkshopGear {
    private WorkshopGear() {}
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;

    public static final class Runners extends Item implements EnergyItems.Reservoir {
        public Runners(Properties properties, ArmorMaterial armor) {
            super(properties.humanoidArmor(armor, ArmorType.BOOTS)
                    .attributes(armor.createAttributes(ArmorType.BOOTS).withModifierAdded(Attributes.STEP_HEIGHT,
                            new AttributeModifier(Jugcraft.id("free_runners_step"), JugcraftGear.RUNNERS_STEP_HEIGHT,
                                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)));
        }

        @Override public long baseCapacity() { return 64_000; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Step up one block. Spend 100 JE per heart of fall damage prevented."));
        }
    }

    public enum Flight {
        NORMAL("Normal"), HOVER("Hover"), VECTOR("Vector"), OFF("Off");
        public final String label;
        Flight(String label) { this.label = label; }
    }

    public interface HydrogenJet extends Jetpack {
        default int thrust(ItemStack stack) { return 1; }
        @Override default boolean isJetpack(ItemStack stack) {
            return thrust(stack) > 0 && Pack.mode(stack) != Flight.OFF;
        }
        @Override default boolean hasThrustFuel(ItemStack stack) { return isJetpack(stack) && Pack.fuel(stack) > 0; }
        @Override default boolean payThrust(ItemStack stack) {
            if (!hasThrustFuel(stack)) return false;
            Pack.fill(stack, Pack.fuel(stack) - 1);
            return true;
        }
    }

    public static final class Pack extends Item implements HydrogenJet {
        public static final int CAPACITY = 24_000;
        private static final Flight[] MODES = Flight.values();

        Pack(Properties properties, ArmorMaterial armor) {
            super(properties.humanoidArmor(armor, ArmorType.CHESTPLATE));
        }

        public static Flight mode(ItemStack stack) {
            return MODES[Math.floorMod(EquipmentSettings.number(stack, "flight_mode", 0), MODES.length)];
        }

        public static int fuel(ItemStack stack) {
            var stored = stack.get(JugcraftFluids.STORED_FLUID);
            return stored == null || !stored.variant().equals(FluidVariant.of(PetroFluids.HYDROGEN.fluid()))
                    ? 0 : Math.clamp(stored.amount() / MB, 0, CAPACITY);
        }

        public static void fill(ItemStack stack, int amount) {
            if (amount <= 0) stack.remove(JugcraftFluids.STORED_FLUID);
            else stack.set(JugcraftFluids.STORED_FLUID, new StoredFluid(FluidVariant.of(PetroFluids.HYDROGEN.fluid()),
                    MB * Math.min(amount, CAPACITY)));
        }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!player.isShiftKeyDown()) return super.use(level, player, hand);
            return cycle(level, player, player.getItemInHand(hand));
        }

        static InteractionResult cycle(Level level, Player player, ItemStack stack) {
            if (!level.isClientSide()) {
                int next = (mode(stack).ordinal() + 1) % MODES.length;
                EquipmentSettings.setNumber(stack, "flight_mode", next);
                player.sendOverlayMessage(Component.literal("Jetpack · " + MODES[next].label));
            }
            return InteractionResult.SUCCESS;
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            return refill(context, false);
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tip(stack, tooltip);
        }

        static void tip(ItemStack stack, Consumer<Component> tooltip) {
            tooltip.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d mB hydrogen", fuel(stack), CAPACITY)));
            tooltip.accept(Component.literal(mode(stack).label + " · Shift-use in air to change mode."));
            tooltip.accept(Component.literal("Use on a hydrogen tank to fill. Hold jump in flight."));
        }
    }

    /** Equipment takes only the selected gas and leave fractional mB in the tank. */
    public static InteractionResult refill(UseOnContext ctx, boolean scuba) {
        var stack = ctx.getItemInHand();
        int current = scuba ? ScubaTankItem.oxygen(stack) : Pack.fuel(stack);
        int room = (scuba ? ScubaTankItem.CAPACITY : Pack.CAPACITY) - current;
        if (room <= 0) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        var pos = ctx.getClickedPos();
        var side = ctx.getClickedFace();
        if (ctx.getPlayer() == null || !Juganism.canModify(ctx.getPlayer(), world, pos, side, stack)) return InteractionResult.FAIL;
        var storage = FluidStorage.SIDED.find(world, pos, side);
        if (storage == null) return InteractionResult.PASS;
        var gas = FluidVariant.of((scuba ? PetroFluids.OXYGEN : PetroFluids.HYDROGEN).fluid());
        int moved;
        try (var tx = Transaction.openOuter()) {
            try (var probe = tx.openNested()) {
                moved = (int)(storage.extract(gas, room * MB, probe) / MB);
            }
            if (moved <= 0 || storage.extract(gas, moved * MB, tx) != moved * MB) return InteractionResult.PASS;
            tx.commit();
        }
        if (scuba) ScubaTankItem.setOxygen(stack, current + moved);
        else Pack.fill(stack, current + moved);
        world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, .6F, 1.4F);
        return InteractionResult.SUCCESS;
    }

    static boolean accepts(CraftingInput grid, ItemStack result) {
        for (var stack : grid.items()) {
            var contents = stack.get(JugcraftFluids.STORED_FLUID);
            if (contents == null) continue;
            boolean scuba = result.getItem() instanceof ScubaTankItem;
            if (!scuba && !(result.getItem() instanceof Pack || result.getItem() instanceof Flamethrower)) return false;
            var gas = scuba ? PetroFluids.OXYGEN : PetroFluids.HYDROGEN;
            if (!contents.variant().equals(FluidVariant.of(gas.fluid())) || contents.amount() < 0
                    || contents.amount() % MB != 0 || contents.amount() > MB * (scuba ? ScubaTankItem.CAPACITY : Pack.CAPACITY))
                return false;
        }
        return true;
    }

    static ItemStack assemble(CraftingInput grid, ItemStack result) {
        if (!accepts(grid, result)) return ItemStack.EMPTY;
        long charge = 0;
        for (var donor : grid.items()) {
            if (donor.getItem() instanceof EnergyItems.Reservoir) charge += Math.max(0, Chargeable.energy(donor));
            var contents = donor.get(JugcraftFluids.STORED_FLUID);
            if (contents != null) {
                if (result.getItem() instanceof ScubaTankItem) ScubaTankItem.setOxygen(result, (int)(contents.amount() / MB));
                else result.set(JugcraftFluids.STORED_FLUID, contents);
            }
            if (donor.getItem() instanceof Pack || donor.getItem() instanceof Runners) {
                result.copyFrom(DataComponents.ENCHANTMENTS, donor);
                result.copyFrom(DataComponents.CUSTOM_NAME, donor);
                result.copyFrom(DataComponents.REPAIR_COST, donor);
                if (donor.getItem() instanceof Pack) EquipmentSettings.setNumber(result, "flight_mode", Pack.mode(donor).ordinal());
                int wear = (int)Math.ceil((double)donor.getDamageValue() * result.getMaxDamage() / donor.getMaxDamage());
                result.setDamageValue(Math.min(result.getMaxDamage() - 1, wear));
            }
        }
        // Tablets can contain more than the gear holds. Keep that credit until spent.
        if (result.getItem() instanceof Runners || result.getItem() instanceof ElectricBow) result.set(JugcraftTools.ENERGY, charge);
        return result;
    }
}
