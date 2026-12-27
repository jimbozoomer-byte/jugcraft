package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/** Shaped upgrades carry stored JE, bin items, tank contents or wing wear across the crafting grid. */
public final class EnergyCubeRecipe extends ShapedRecipe {
    private static RecipeSerializer<ShapedRecipe> serializer, binUpgrade, tankUpgrade, emptyParts, wings, gear, meka, forge, pump, charger, miner, teleporter, clock, tools;
    private enum Carry { ENERGY, ITEMS, FLUID, EMPTY, WINGS, GEAR, MEKA, FORGE, PUMP, CHARGER, MINER, TELEPORTER, CLOCK, TOOLS }
    private final Carry carry;
    private final ShapedRecipePattern pattern;
    private final ItemStackTemplate output;

    private EnergyCubeRecipe(Carry carry, CommonInfo common, CraftingBookInfo book, ShapedRecipePattern pattern,
                             ItemStackTemplate output) {
        super(common, book, pattern, output);
        this.carry = carry;
        this.pattern = pattern;
        this.output = output;
    }

    static void register() {
        tools = register("tool_assembly", Carry.TOOLS);
        clock = register("overclocker_upgrade", Carry.CLOCK);
        teleporter = register("teleporter_upgrade", Carry.TELEPORTER);
        miner = register("miner_upgrade", Carry.MINER);
        charger = register("quantum_charger", Carry.CHARGER);
        pump = register("pump_upgrade", Carry.PUMP);
        forge = register("forge_upgrade", Carry.FORGE);
        serializer = register("energy_cube", Carry.ENERGY);
        binUpgrade = register("bin_upgrade", Carry.ITEMS);
        tankUpgrade = register("tank_upgrade", Carry.FLUID);
        emptyParts = register("empty_parts", Carry.EMPTY);
        gear = register("workshop_gear", Carry.GEAR);
        meka = register("meka_equipment", Carry.MEKA);
        wings = register("wing_upgrade", Carry.WINGS);
    }

    private static RecipeSerializer<ShapedRecipe> register(String name, Carry carry) {
        var codec = RecordCodecBuilder.<ShapedRecipe>mapCodec(i -> i.group(
                CommonInfo.MAP_CODEC.forGetter(r -> ((EnergyCubeRecipe) r).commonInfo),
                CraftingBookInfo.MAP_CODEC.forGetter(r -> ((EnergyCubeRecipe) r).bookInfo),
                ShapedRecipePattern.MAP_CODEC.forGetter(r -> ((EnergyCubeRecipe) r).pattern),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> ((EnergyCubeRecipe) r).output)
        ).apply(i, (common, book, shape, out) -> new EnergyCubeRecipe(carry, common, book, shape, out)));
        var stream = StreamCodec.<RegistryFriendlyByteBuf, ShapedRecipe, CommonInfo, CraftingBookInfo,
                ShapedRecipePattern, ItemStackTemplate>composite(
                CommonInfo.STREAM_CODEC, r -> ((EnergyCubeRecipe) r).commonInfo,
                CraftingBookInfo.STREAM_CODEC, r -> ((EnergyCubeRecipe) r).bookInfo,
                ShapedRecipePattern.STREAM_CODEC, r -> ((EnergyCubeRecipe) r).pattern,
                ItemStackTemplate.STREAM_CODEC, r -> ((EnergyCubeRecipe) r).output, (common, book, shape, out) -> new EnergyCubeRecipe(carry, common, book, shape, out));
        return Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Jugcraft.id(name),
                new RecipeSerializer<>(codec, stream));
    }

    @Override public RecipeSerializer<ShapedRecipe> getSerializer() {
        return switch (carry) {
            case ENERGY -> serializer;
            case ITEMS -> binUpgrade;
            case FLUID -> tankUpgrade;
            case EMPTY -> emptyParts;
            case WINGS -> wings;
            case GEAR -> gear;
            case MEKA -> meka;
            case FORGE -> forge;
            case MINER -> miner;
            case TELEPORTER -> teleporter;
            case CLOCK -> clock;
            case TOOLS -> tools;
            case PUMP -> pump;
            case CHARGER -> charger;
        };
    }

    /** MM's size upgrade consumes two tanks. Never overwrite the first tank with the second. */
    private static ItemStack mergeTanks(CraftingInput input, ItemStack result) {
        if (!(net.minecraft.world.level.block.Block.byItem(result.getItem()) instanceof TankBlock target)) return ItemStack.EMPTY;
        io.github.jimbozoomer.jugcraft.fluid.StoredFluid total = null;
        for (ItemStack part : input.items()) {
            var fluid = part.get(JugcraftFluids.STORED_FLUID);
            if (fluid == null) continue;
            if (!(net.minecraft.world.level.block.Block.byItem(part.getItem()) instanceof TankBlock source)
                    || source.gas != target.gas || fluid.amount() <= 0 || fluid.amount() > source.capacity
                    || fluid.variant().isBlank()
                    || (fluid.variant().getFluid() instanceof io.github.jimbozoomer.jugcraft.chemistry.GasFluid) != target.gas
                    || total != null && !total.variant().equals(fluid.variant())) return ItemStack.EMPTY;
            long prior = total == null ? 0 : total.amount();
            if (fluid.amount() > target.capacity - prior) return ItemStack.EMPTY;
            total = new io.github.jimbozoomer.jugcraft.fluid.StoredFluid(fluid.variant(), prior + fluid.amount());
        }
        if (total != null) result.set(JugcraftFluids.STORED_FLUID, total);
        return result;
    }

    @Override public boolean matches(CraftingInput input, net.minecraft.world.level.Level level) {
        if (!super.matches(input, level)) return false;
        if (carry == Carry.FLUID) return !mergeTanks(input, super.assemble(input)).isEmpty();
        if (carry == Carry.CLOCK) return !OverclockCraft.upgrade(input, super.assemble(input)).isEmpty();
        if (carry == Carry.MINER) return PackedMiner.accepts(input);
        if (carry == Carry.TELEPORTER) return JumpItem.accepts(input);
        if (carry == Carry.CHARGER) return QuantumCharger.initialEnergy(input) <= QuantumCharger.RESERVE;
        if (carry == Carry.PUMP) return PumpCrafting.accepts(input, super.assemble(input));
        if (carry == Carry.GEAR) return WorkshopGear.accepts(input, super.assemble(input));
        if (carry == Carry.MEKA) return MekaEquipment.accepts(input);
        if (carry == Carry.ENERGY) {
            var machine = net.minecraft.world.level.block.Block.byItem(super.assemble(input).getItem());
            if (machine instanceof LargeGeneratorBlock || machine instanceof SolarHeatBlock)
                return !LargeGeneratorBlock.assembled(input, super.assemble(input)).isEmpty();
            if (super.assemble(input).getItem() instanceof WirelessBlock.Portable)
                return !WirelessEntity.assembled(input, super.assemble(input)).isEmpty();
            // Robits and Tractor Beams consume an empty personal store. Do not destroy a lock or cargo.
            for (var part : input.items()) {
                if (part.getItem() instanceof PersonalStorageBlock.Portable && (part.has(Juganism.personalOwner)
                        || part.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER,
                            net.minecraft.world.item.component.ItemContainerContents.EMPTY).nonEmptyItemCopyStream().findAny().isPresent()))
                    return false;
            }
        }
        if (carry == Carry.EMPTY) {
            var result = super.assemble(input).getItem();
            var resultBlock = net.minecraft.world.level.block.Block.byItem(result);
            boolean plainParts = result instanceof MekaWeapons.Device
                    || result instanceof MekaEquipment.UnitItem module && module.upgrade.isWeaponUnit()
                    || resultBlock instanceof RefineryBlock || resultBlock instanceof CrafterBlock
                    || resultBlock instanceof WorkshopBlock workshop && workshop.station == Juganism.Station.LATHE;
            for (var part : input.items()) {
                if (plainParts && !part.isEmpty() && !part.getComponentsPatch().isEmpty()) return false;
                if (part.getItem() instanceof IndustrialPumpBlock.Portable && !PumpCrafting.empty(part)) return false;
                if (part.getItem() instanceof PetrogenicBlock.Portable &&
                        (Chargeable.energy(part) > 0 || PetrogenicEntity.hasContents(part))) return false;
                if (part.has(JugcraftFluids.STORED_FLUID) || part.has(Juganism.binContents) || part.has(Juganism.qioSerial)
                        || !part.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER,
                                net.minecraft.world.item.component.ItemContainerContents.EMPTY).equals(
                                        net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                        || (part.getItem() instanceof EnergyItems.Reservoir && Chargeable.energy(part) > 0)) return false;
            }
        }
        return true;
    }

    @Override public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var rest = super.getRemainingItems(input);
        if (carry == Carry.CLOCK) OverclockCraft.returnItems(input, rest);
        if (carry == Carry.PUMP) PumpCrafting.returnItems(input, super.assemble(input), rest);
        return rest;
    }

    @Override public ItemStack assemble(CraftingInput input) {
        if (carry == Carry.EMPTY) return super.assemble(input);
        ItemStack result = super.assemble(input);
        if (carry == Carry.TOOLS) return WorkshopTools.assemble(input, result);
        if (carry == Carry.CLOCK) return OverclockCraft.upgrade(input, result);
        if (carry == Carry.MINER) return PackedMiner.upgrade(input, result);
        if (carry == Carry.TELEPORTER) return JumpItem.upgrade(input, result);
        if (carry == Carry.CHARGER) return QuantumCharger.upgrade(input, result);
        if (carry == Carry.PUMP) return PumpCrafting.upgrade(input, result);
        if (carry == Carry.FORGE) return EngineeringForge.upgrade(input, result);
        if (carry == Carry.GEAR) return WorkshopGear.assemble(input, result);
        if (carry == Carry.MEKA) return MekaEquipment.assemble(input, result);
        if (carry == Carry.WINGS) {
            for (ItemStack donor : input.items()) {
                if (!donor.is(Items.ELYTRA) || donor.getMaxDamage() <= 0) continue;
                // Keep the fraction of durability spent. A grounded pair still needs an anvil.
                int wear = donor.nextDamageWillBreak() ? result.getMaxDamage() - 1
                        : (int)Math.ceil((double) donor.getDamageValue() * result.getMaxDamage() / donor.getMaxDamage());
                result.setDamageValue(wear);
                result.copyFrom(DataComponents.ENCHANTMENTS, donor);
                result.copyFrom(DataComponents.CUSTOM_NAME, donor);
                result.copyFrom(DataComponents.REPAIR_COST, donor);
                return result;
            }
            return ItemStack.EMPTY;
        }
        var machine = net.minecraft.world.level.block.Block.byItem(result.getItem());
        if (carry == Carry.ENERGY && (machine instanceof LargeGeneratorBlock || machine instanceof SolarHeatBlock))
            return LargeGeneratorBlock.assembled(input, result);
        if (result.getItem() instanceof WirelessBlock.Portable) return WirelessEntity.assembled(input, result);
        if (carry == Carry.FLUID) return mergeTanks(input, result);
        if (carry == Carry.ITEMS) {
            for (ItemStack ingredient : input.items()) {
                if (ingredient.getItem() instanceof BinBlock.Portable && ingredient.has(Juganism.binContents))
                    result.set(Juganism.binContents, ingredient.get(Juganism.binContents));
            }
            return result;
        }
        long stored = 0;
        for (ItemStack ingredient : input.items()) {
            if (ingredient.getItem() instanceof EnergyItems.Reservoir reservoir)
                stored += Math.clamp(Chargeable.energy(ingredient), 0L, reservoir.baseCapacity());
        }
        // Readers and Robits keep any surplus from Energy Tablets until spent.
        if (stored > 0 && (result.getItem() instanceof SeismicBlock.Reader || result.is(Juganism.robit)))
            result.set(io.github.jimbozoomer.jugcraft.tools.JugcraftTools.ENERGY, stored);
        else if (stored > 0) Chargeable.setEnergy(result, stored);
        return result;
    }
}
