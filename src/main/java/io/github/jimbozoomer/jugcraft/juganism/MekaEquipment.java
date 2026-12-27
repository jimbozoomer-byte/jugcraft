package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.mixin.OwnerItemTargetAccess;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Modular personal equipment. Units travel with the item, including across a world save. */
public final class MekaEquipment {
    private MekaEquipment() {}

    private static DataComponentType<Long> modules, extraModules, armorModules;
    static Gear helmet, chest, pants, boots, tool;
    private static Item base;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public enum Upgrade {
        ENERGY(0, "energy", "Energy", 8, null, "Doubles JE storage each time."),
        EXCAVATE(1, "excavation_escalation", "Excavation", 5, EquipmentSlot.MAINHAND, "Mine faster at a higher JE cost."),
        SILK(2, "silk_touch", "Silk Touch", 1, EquipmentSlot.MAINHAND, "Harvest intact blocks. Excludes Fortune."),
        FORTUNE(3, "fortune", "Fortune", 3, EquipmentSlot.MAINHAND, "Improves ore drops. Excludes Silk Touch."),
        VISION(4, "vision_enhancement", "Night vision", 1, EquipmentSlot.HEAD, "Provides vision in darkness for 500 JE/t."),
        OXYGEN(5, "electrolytic_breathing", "Breathing", 1, EquipmentSlot.HEAD, "Restores air underwater."),
        MAGNET(6, "magnetic_attraction", "Attraction", 4, EquipmentSlot.LEGS, "Pulls nearby loose items. Sneak to pause."),
        DISTRIBUTE(7, "charge_distribution", "Distribution", 1, EquipmentSlot.CHEST, "Charges equipment and inventory from the suit."),
        SOLAR(8, "solar_recharging", "Solar", 8, EquipmentSlot.HEAD, "Each adds 500 JE/t in sunlight, 100 in rain."),
        GEOTHERMAL(9, "geothermal_generator", "Geothermal", 8, EquipmentSlot.LEGS,
                "Each converts heat into JE and reduces fire damage by 10%."),
        SPRINT(10, "locomotive_boosting", "Sprint", 4, EquipmentSlot.LEGS, "Boosts running while sprinting."),
        HYDRAULIC(11, "hydraulic_propulsion", "Hydraulics", 4, EquipmentSlot.FEET,
                "Steps higher and powers jumps. Sneak for normal movement."),
        ATTACK(12, "attack_amplification", "Attack", 5, EquipmentSlot.MAINHAND,
                "Stronger hits. Each four extra damage costs 2,000 JE."),
        FARMING(13, "farming", "Farming", 4, EquipmentSlot.MAINHAND,
                "Till soil, strip logs or sneak to make paths. Costs 10 JE per block."),
        SHEARING(14, "shearing", "Shearing", 1, EquipmentSlot.MAINHAND,
                "Use on sheep and other shearable animals for 10 JE."),
        BLASTING(15, "blasting", "Blasting", 4, EquipmentSlot.MAINHAND,
                "Mine a flat patch of matching terrain. Sneak for one block."),
        VEIN(16, "vein_mining", "Vein mining", 4, EquipmentSlot.MAINHAND,
                "Follow connected ore of one kind. Sneak for one block."),
        TELEPORT(17, "teleportation", "Teleport", 1, EquipmentSlot.MAINHAND,
                "Sneak and use at a ledge. 100 JE per squared block, 500 on the Tana."),
        GYRO(18, "gyroscopic_stabilization", "Gyroscope", 1, EquipmentSlot.LEGS,
                "Mine in midair at ground speed."),
        HYDRO(19, "hydrostatic_repulsor", "Repulsor", 4, EquipmentSlot.LEGS,
                "Move through water. The fourth powers fast swimming for 500 JE/t."),
        SERVO(20, "motorized_servo", "Servo", 5, EquipmentSlot.LEGS,
                "Adds 15 percentage points to sneaking speed."),
        SOUL(21, "soul_surfer", "Soul Surfer", 3, EquipmentSlot.FEET,
                "Adds Soul Speed and improves footing on slow blocks."),
        FROST(22, "frost_walker", "Frost Walker", 2, EquipmentSlot.FEET,
                "Walk over still water on a temporary ice path."),
        NUTRITION(23, "nutritional_injection", "Nutrition", 1, EquipmentSlot.HEAD,
                "Fill in a Liquifier. Each hunger point costs 50 mB and 20,000 JE."),
        JETPACK(24, "jetpack", "Jetpack", 4, EquipmentSlot.CHEST,
                "Refill with hydrogen. Shift-use in air for flight modes."),
        GRAVITY(25, "gravitational_modulating", "Gravity", 1, EquipmentSlot.CHEST,
                "Double-tap jump for flight. Costs 1,000 JE/t while flying."),
        ELYTRA(26, "elytra", "Elytra", 1, EquipmentSlot.CHEST,
                "Glide for 32,000 JE per second. Sneak to fold the wings."),
        SHIELDING(27, "radiation_shielding", "Shielding", 1, null,
                "Protects one armor slot against radiation."),
        GEIGER(28, "geiger", "Geiger", 1, EquipmentSlot.CHEST,
                "Hear the counter and see the radiation meter."),
        DOSIMETER(29, "dosimeter", "Dosimeter", 1, EquipmentSlot.CHEST,
                "Shows your accumulated dose without counter clicks."),
        PURIFY(30, "inhalation_purification", "Purification", 1, EquipmentSlot.HEAD,
                "Shortens harmful effects. Uses 40,000 JE per effect tick."),
        COLOR(31, "color_modulation", "Color", 1, null,
                "Right-click a fitted piece with dye in your inventory."),
        DISSIPATION(32, "laser_dissipation", "Dissipation", 1, null,
                "Each piece deflects 25% of Guardian and Meka-Gun beams."),
        ENERGY_ARROWS(33, "arrowenergy", "Energy arrow", 1, EquipmentSlot.MAINHAND,
                "Make arrows from 625,000 extra JE. No ammo needed."),
        AUTO_FIRE(34, "autofire", "Auto fire", 1, EquipmentSlot.MAINHAND,
                "Hold use to fire on each full draw for 125,000 extra JE."),
        DRAW_SPEED(35, "drawspeed", "Draw speed", 3, EquipmentSlot.MAINHAND,
                "Each saves five ticks per draw for 125,000 extra JE."),
        GRAVITY_DAMPENER(36, "gravitydampener", "Gravity", 1, EquipmentSlot.MAINHAND,
                "Fully drawn arrows fly straight for 125,000 extra JE."),
        ARROW_VELOCITY(37, "arrowvelocity", "Velocity", 1, EquipmentSlot.MAINHAND,
                "Arrows fly 25% faster without raising impact damage."),
        ADVANCED_ATTACK(38, "attackamplification", "Amplifier", 4, EquipmentSlot.MAINHAND,
                "Adds 16 damage per level against creatures. Higher levels use more JE."),
        LOOTING(39, "looting", "Looting", 5, EquipmentSlot.MAINHAND,
                "Adds Looting. Costs 125,000 extra JE per use."),
        SWEEPING(40, "sweeping", "Sweeping", 1, EquipmentSlot.MAINHAND,
                "Ground strikes sweep nearby enemies for 125,000 extra JE.");

        /** 4 bits per module. The slot number is persistent and independent of enum order. */
        private final int bank;
        private final int shift;
        public final int limit;
        private final String id;
        private final EquipmentSlot slot;
        public final String label, hint;
        private Item item;
        private DataComponentType<Integer> radiusSetting;

        Upgrade(int index, String id, String label, int limit, EquipmentSlot slot, String hint) {
            if (index < 0 || index >= 48 || limit > 15) throw new IllegalArgumentException(id);
            this.bank = index / 16;
            this.shift = 4 * (index % 16);
            this.id = "module_" + id + "_unit";
            this.label = label;
            this.limit = limit;
            this.slot = slot;
            this.hint = hint;
        }

        private DataComponentType<Long> storage() {
            return switch (bank) {
                case 0 -> modules;
                case 1 -> extraModules;
                default -> armorModules;
            };
        }
        public Item item() { return item; }
        public int count(ItemStack stack) {
            if (!(stack.getItem() instanceof Gear gear) || !fits(gear)) return 0;
            return Math.min(limit, (int)(stack.getOrDefault(storage(), 0L) >>> shift) & 15);
        }
        private void registerArea(String id) {
            radiusSetting = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id(id),
                    DataComponentType.<Integer>builder().persistent(Codec.intRange(0, limit))
                            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
        }

        // Unconfigured tools follow their installed tier. An explicit zero leaves the units fitted but inactive.
        int radius(ItemStack stack) {
            int installed = count(stack);
            if (installed == 0 || radiusSetting == null) return 0;
            return Math.clamp(stack.getOrDefault(radiusSetting, installed), 0, installed);
        }

        public String area(ItemStack stack) {
            int radius = radius(stack);
            if (radius == 0) return "Off";
            int width = 2 * radius + 1;
            return width + "x" + width;
        }

        boolean cycleArea(ItemStack stack) {
            if (radiusSetting == null || !stack.is(tool) || stack.getCount() != 1) return false;
            int installed = count(stack);
            if (installed == 0) return false;
            int next = (radius(stack) + 1) % (installed + 1);
            if (next == installed) stack.remove(radiusSetting);
            else stack.set(radiusSetting, next);
            return true;
        }

        boolean isWeaponUnit() {
            return switch (this) {
                case ENERGY_ARROWS, AUTO_FIRE, DRAW_SPEED, GRAVITY_DAMPENER, ARROW_VELOCITY,
                        ADVANCED_ATTACK, LOOTING, SWEEPING -> true;
                default -> false;
            };
        }
        private boolean fits(Gear gear) {
            if (gear instanceof MekaWeapons.Device device) return device.accepts(this);
            if (isWeaponUnit()) return false;
            if (slot == null) return this == ENERGY || gear.slot != EquipmentSlot.MAINHAND;
            return gear.slot == slot || this == MAGNET && gear.slot == EquipmentSlot.FEET;
        }
        public boolean fits(ItemStack stack) { return stack.getItem() instanceof Gear gear && fits(gear); }

        private net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> enchantment() {
            return switch (this) {
                case LOOTING -> Enchantments.LOOTING;
                case SOUL -> Enchantments.SOUL_SPEED;
                case SILK -> Enchantments.SILK_TOUCH;
                case FORTUNE -> Enchantments.FORTUNE;
                default -> null;
            };
        }

        private static int level(ItemStack stack, Upgrade type) {
            var key = type.enchantment();
            var list = stack.getEnchantments();
            for (var entry : list.keySet()) if (entry.is(key)) return list.getLevel(entry);
            return 0;
        }

        public String problem(ItemStack gear, boolean install) {
            if (!fits(gear)) return "Wrong equipment";
            int count = count(gear);
            if (enchantment() != null) {
                // A grindstone can strip the effect. Recover the units without overwriting outside enchants.
                int actual = level(gear, this);
                if (actual != 0 && actual != count) return "Grindstone first";
            }
            if (install) {
                if (count >= limit) return "At limit";
                if (this == GRAVITY && JETPACK.count(gear) > 0) return "Remove Jetpack";
                if (this == JETPACK && GRAVITY.count(gear) > 0) return "Remove Gravity";
                if (this == FORTUNE && (SILK.count(gear) != 0 || level(gear, SILK) > 0)) return "Remove Silk Touch";
                if (this == SILK && (FORTUNE.count(gear) != 0 || level(gear, FORTUNE) > 0)) return "Remove Fortune";
            } else {
                if (count == 0) return "Not installed";
                if (this == ENERGY && Chargeable.energy(gear) > Chargeable.capacity(gear) / 2) return "Discharge first";
            }
            return "";
        }

        boolean change(ServerLevel world, ItemStack stack, boolean add) {
            if (!problem(stack, add).isEmpty()) return false;
            int amount = count(stack) + (add ? 1 : -1);
            if (enchantment() != null) {
                var key = enchantment();
                var enchantment = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
                EnchantmentHelper.updateEnchantments(stack, list -> list.set(enchantment, amount));
            }
            long bits = stack.getOrDefault(storage(), 0L);
            bits = (bits & ~(15L << shift)) | ((long)amount << shift);
            if (bits == 0) stack.remove(storage());
            else stack.set(storage(), bits);
            if (!add && radiusSetting != null) {
                if (amount == 0) stack.remove(radiusSetting);
                else if (stack.getOrDefault(radiusSetting, 0) > amount) stack.set(radiusSetting, amount);
            }
            if (this == COLOR && !add) stack.remove(DataComponents.DYED_COLOR);
            if (this == ELYTRA && !add) stack.remove(DataComponents.GLIDER);
            return true;
        }

        public String target() {
            if (this == MAGNET) return "MekaSuit Boots or Pants";
            if (this == ENERGY) return "MekaSuit, Meka-Tool or Meka weapons";
            if (this == COLOR) return "MekaSuit, Meka weapons or Magnetizer";
            if (this == TELEPORT) return "Meka-Tool or Meka-Tana";
            if (this == SWEEPING) return "Meka-Tana";
            if (this == ADVANCED_ATTACK || this == LOOTING) return "Meka-Bow, Meka-Tana or Meka-Gun";
            if (isWeaponUnit()) return "Meka-Bow";
            if (slot == null) return "Any MekaSuit armor piece";
            return switch (slot) {
                case HEAD -> "MekaSuit Helmet";
                case CHEST -> "MekaSuit Bodyarmor";
                case LEGS -> "MekaSuit Pants";
                case FEET -> "MekaSuit Boots";
                default -> "Meka-Tool";
            };
        }

        @Override public String toString() { return label; }
    }

    private static final Upgrade[] TYPES = Upgrade.values();

    static final class UnitItem extends Item {
        final Upgrade upgrade;
        UnitItem(Properties props, Upgrade upgrade) { super(props); this.upgrade = upgrade; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal(upgrade.target() + " · Limit " + upgrade.limit));
            tooltip.accept(Component.literal(upgrade.hint));
            tooltip.accept(Component.literal("Fit at a powered Modification Station."));
        }
    }

    /** Keep dark dyes legible on the brushed metal. Visors and lamps retain their own colors. */
    public static int plateTint(ItemStack stack) {
        var dye = stack.get(DataComponents.DYED_COLOR);
        if (dye == null || Upgrade.COLOR.count(stack) == 0) return 0xFFFFFFFF;
        int rgb = dye.rgb();
        return 0xFF000000 | (polish(rgb >>> 16) << 16) | (polish(rgb >>> 8) << 8) | polish(rgb);
    }

    private static int polish(int channel) {
        return 60 + (channel & 255) * 195 / 255;
    }

    static class Gear extends Item implements Chargeable {
        final EquipmentSlot slot;
        Gear(Properties props, EquipmentSlot slot) { super(props); this.slot = slot; }

        @Override public boolean acceptsCapacityModules() { return false; }
        @Override public long baseCapacity() { return 16_000_000; }
        @Override public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot,
                                                           ClickAction action, Player player, SlotAccess access) {
            if (action != ClickAction.SECONDARY || other.isEmpty() || slot.container != player.getInventory()
                    || !slot.allowModification(player) || !slot.mayPickup(player) || Upgrade.COLOR.count(stack) == 0)
                return false;
            var dye = other.get(DataComponents.DYE);
            if (dye == null) return false;
            var color = new DyedItemColor(dye.getTextureDiffuseColor() & 0xFFFFFF);
            if (!color.equals(stack.get(DataComponents.DYED_COLOR))) {
                stack.set(DataComponents.DYED_COLOR, color);
                other.consume(1, player);
                slot.setChanged();
            }
            return true;
        }
        @Override public long capacityFor(ItemStack stack) { return baseCapacity() << Upgrade.ENERGY.count(stack); }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) {
            return Math.clamp(Math.round(13.0 * Chargeable.energy(stack) / capacityFor(stack)), 0, 13);
        }
        @Override public int getBarColor(ItemStack stack) { return 0x62e0dd; }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            if (capacityFor(stack) > 0) tooltip.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE", Chargeable.energy(stack),
                    capacityFor(stack))));
            for (var type : TYPES) {
                int n = type.count(stack);
                if (n > 0) tooltip.accept(Component.literal(type.label + "  " + n + "/" + type.limit
                        + (type.radiusSetting == null ? "" : "  " + type.area(stack))));
            }
            if (Upgrade.COLOR.count(stack) > 0)
                tooltip.accept(Component.literal("Right-click with dye to recolor plates."));
            if (slot == EquipmentSlot.HEAD) Canteen.helmetTip(stack, tooltip);
            tooltip.accept(Component.literal(stack.is(tool) ? "Fit units and set areas at a Modification Station."
                    : "Fit units at a Modification Station."));
        }
    }

    static final class MiningTool extends Gear {
        MiningTool(Properties props) {
            super(props.stacksTo(1).attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build()), EquipmentSlot.MAINHAND);
        }
        @Override public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
            var weapon = source.getWeaponItem();
            return weapon != null && weapon.is(this) ? MekaToolActions.attackBonus(weapon) : 0;
        }
        @Override public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (!attacker.level().isClientSide()) Chargeable.drain(stack, MekaToolActions.attackBonus(stack) * 500L);
        }
        @Override public InteractionResult useOn(UseOnContext context) {
            return MekaToolActions.farm(context);
        }
        @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
            return MekaToolActions.shear(stack, player, entity, hand);
        }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return MekaToolActions.teleport(player, hand);
        }
        private int speed(ItemStack stack) { return 4 << Upgrade.EXCAVATE.count(stack); }
        private long cost(ItemStack stack) { return (Upgrade.SILK.count(stack) == 0 ? 10L : 100L) * speed(stack); }
        private boolean powered(ItemStack stack) { return Chargeable.energy(stack) >= cost(stack); }

        @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
            return powered(stack) ? speed(stack) : 1;
        }
        @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return powered(stack) && !state.is(BlockTags.INCORRECT_FOR_NETHERITE_TOOL);
        }
        @Override public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity miner) {
            return powered(stack) && super.canDestroyBlock(stack, state, level, pos, miner);
        }
        @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
            if (level.isClientSide()) return true;
            long cost = cost(stack);
            if (!Chargeable.drain(stack, cost)) return false;
            if (miner instanceof ServerPlayer player) MekaToolActions.mine(player, stack, pos, state, cost);
            return true;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, display, tooltip, flag);
            tooltip.accept(Component.literal("Speed " + speed(stack) + " · " + cost(stack) + " JE per block"));
        }
    }

    private static Gear armor(String name, ArmorType type, EquipmentSlot slot) {
        return (Gear)JugcraftRegistry.item("mekasuit_" + name, props -> new Gear(props
                .humanoidArmor(JugcraftGear.MEKASUIT, type).component(DataComponents.UNBREAKABLE, Unit.INSTANCE), slot));
    }

    static void register() {
        modules = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("mekasuit_units"),
                DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
        // Retain the original component and offsets so old equipment loads unchanged.
        extraModules = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("mekasuit_extra_units"),
                DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
        armorModules = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("mekasuit_armor_units"),
                DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
        Upgrade.BLASTING.registerArea("meka_tool_blast_radius");
        Upgrade.FARMING.registerArea("meka_tool_farming_radius");
        helmet = armor("helmet", ArmorType.HELMET, EquipmentSlot.HEAD);
        chest = (Gear)JugcraftRegistry.item("mekasuit_bodyarmor", MekaBodyarmor::new);
        pants = armor("pants", ArmorType.LEGGINGS, EquipmentSlot.LEGS);
        boots = armor("boots", ArmorType.BOOTS, EquipmentSlot.FEET);
        tool = (Gear)JugcraftRegistry.item("meka_tool", MiningTool::new);
        base = JugcraftRegistry.item("module_base");
        WorkshopProtection.register();
        MekaWeapons.register();
        for (var type : TYPES) type.item = JugcraftRegistry.item(type.id, p -> new UnitItem(p, type));
    }

    static void creative(Consumer<Item> add) {
        MekaWeapons.creative(add);
        if (JugcraftConfig.isFeatureEnabled("lead")) WorkshopProtection.creative(add);
        if (JugcraftConfig.isFeatureEnabled("tin")) add.accept(base);
        if (!JugcraftConfig.isFeatureEnabled("uranium")) return;
        add.accept(helmet);
        add.accept(chest);
        add.accept(pants);
        add.accept(boots);
        add.accept(tool);
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            for (var type : TYPES) {
                if ((type == Upgrade.SHIELDING || type == Upgrade.GEIGER || type == Upgrade.DOSIMETER
                        || type == Upgrade.PURIFY || type == Upgrade.ADVANCED_ATTACK) && !JugcraftConfig.isFeatureEnabled("lead")) continue;
                add.accept(type.item);
            }
        }
    }

    static boolean accepts(CraftingInput grid) {
        for (var donor : grid.items()) {
            if (donor.isEmpty()) continue;
            if ((donor.getItem() instanceof EnergyItems.Cell || donor.getItem() instanceof EnergyItems.Tablet
                    || donor.getItem() instanceof WorkshopGear.Runners) && Chargeable.energy(donor) != 0) return false;
            if (donor.getItem() instanceof Canteen && !donor.getComponentsPatch().isEmpty()) return false;
            if (donor.has(DataComponents.EQUIPPABLE) && !donor.getComponentsPatch().isEmpty()) return false;
            if (donor.getItem() instanceof AtomicDisassembler && (donor.isEnchanted()
                    || donor.has(DataComponents.CUSTOM_NAME) || Chargeable.energy(donor) > 16_000_000)) return false;
        }
        return true;
    }

    static ItemStack assemble(CraftingInput grid, ItemStack result) {
        if (!accepts(grid)) return ItemStack.EMPTY;
        for (var donor : grid.items()) {
            if (donor.getItem() instanceof AtomicDisassembler) Chargeable.charge(result, Chargeable.energy(donor));
        }
        return result;
    }

    public static boolean vision(ItemStack stack) {
        return Upgrade.VISION.count(stack) > 0;
    }

    static float deflect(LivingEntity target, float damage) {
        int pieces = 0;
        for (var slot : ARMOR) {
            var piece = target.getItemBySlot(slot);
            if (piece.getItem() instanceof Gear gear && gear.slot == slot) pieces += Upgrade.DISSIPATION.count(piece);
        }
        return damage * (4 - pieces) / 4F;
    }

    public static float absorb(ServerPlayer player, DamageSource source, float damage) {
        // Boots use the existing Jugcraft landing price. Environmental bypass damage stays outside the suit.
        if (source.is(DamageTypes.FALL)) {
            var feet = player.getItemBySlot(EquipmentSlot.FEET);
            return feet.getItem() == boots ? damage - cover(feet, damage, 50) : damage;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return damage;
        // The Guardian attack has a magic ray and a second physical hit. Thorns are separate.
        if (source.getEntity() instanceof net.minecraft.world.entity.monster.Guardian guardian
                && (source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.MOB_ATTACK) && guardian.getActiveAttackTarget() == player)) {
            damage = deflect(player, damage);
            if (damage <= 0) return 0;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            int count = Upgrade.GEOTHERMAL.count(player.getItemBySlot(EquipmentSlot.LEGS));
            damage *= (10 - count) / 10f;
        }
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return damage;
        float paid = 0;
        for (var slot : ARMOR) {
            var piece = player.getItemBySlot(slot);
            if (!(piece.getItem() instanceof Gear gear) || gear.slot != slot) continue;
            float share = switch (slot) {
                case HEAD, FEET -> .15F;
                case CHEST -> .4F;
                case LEGS -> .3F;
                default -> 0;
            };
            paid += cover(piece, damage * share, 100_000);
        }
        return Math.max(0, damage - paid);
    }

    private static float cover(ItemStack piece, float amount, int rate) {
        long available = Chargeable.energy(piece);
        long debit = Math.min(available, (long)Math.ceil(amount * rate));
        return debit > 0 && Chargeable.drain(piece, debit) ? Math.min(amount, debit / (float)rate) : 0;
    }

    // Vanilla's replace_disk effect does not consult Jugcraft plot permissions.
    public static void freezeStep(ServerPlayer player, ItemStack boots) {
        int level = Upgrade.FROST.count(boots);
        if (level == 0 || !player.onGround() || player.isPassenger()) return;
        var world = player.level();
        int radius = 2 + level;
        var center = player.blockPosition().below();
        var ice = net.minecraft.world.level.block.Blocks.FROSTED_ICE;
        for (var pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (pos.distSqr(center) >= radius * radius || !world.hasChunkAt(pos)
                    || !world.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WATER)
                    || !world.getFluidState(pos).isSource() || !world.isEmptyBlock(pos.above())
                    || !Juganism.canModify(player, world, pos, Direction.UP, boots)
                    || !world.isUnobstructed(ice.defaultBlockState(), pos,
                            net.minecraft.world.phys.shapes.CollisionContext.empty())) continue;
            if (world.setBlockAndUpdate(pos, ice.defaultBlockState()))
                world.scheduleTick(pos.immutable(), ice, 60 + player.getRandom().nextInt(61));
        }
    }

    public static void tick(ServerPlayer player) {
        var world = player.level();
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() == helmet) {
            if (Upgrade.NUTRITION.count(head) > 0) Canteen.feed(player, head);
            if (Upgrade.PURIFY.count(head) > 0) WorkshopProtection.purify(player, head);
            int solar = Upgrade.SOLAR.count(head);
            if (solar > 0 && Chargeable.energy(head) < Chargeable.capacity(head)
                    && world.dimensionType().hasSkyLight() && world.isBrightOutside()
                    && world.canSeeSky(player.blockPosition().above()))
                Chargeable.charge(head, solar * (world.isRainingAt(player.blockPosition().above()) ? 100L : 500L));
            if (Upgrade.OXYGEN.count(head) > 0 && player.isUnderWater()
                    && player.getAirSupply() < player.getMaxAirSupply() && Chargeable.drain(head, 1_000)) {
                player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 4));
            }
        }
        var legs = player.getItemBySlot(EquipmentSlot.LEGS);
        int geothermal = Upgrade.GEOTHERMAL.count(legs);
        // 10 JE per degree over 300 K. Lava and burning use the higher temperature, never both.
        if (geothermal > 0 && Chargeable.energy(legs) < Chargeable.capacity(legs)) {
            int heat = player.isInLava() ? 1_000 : player.isOnFire() ? 200 : 0;
            if (heat > 0) Chargeable.charge(legs, 10L * geothermal * heat);
        }
        var armor = player.getItemBySlot(EquipmentSlot.CHEST);
        if (armor.getItem() == chest) MekaBodyarmor.flight(player, armor);
        if (player.tickCount % 5 != 0) return;
        if (armor.getItem() == chest && Upgrade.DISTRIBUTE.count(armor) > 0 && Chargeable.energy(armor) > 0) {
            long budget = Math.min(50_000, Chargeable.energy(armor));
            for (int i = 0; i < player.getInventory().getContainerSize() && budget > 0; i++) {
                var candidate = player.getInventory().getItem(i);
                if (!(candidate.getItem() instanceof Chargeable) || candidate.getItem() == chest) continue;
                long sent = Chargeable.charge(candidate, budget);
                if (sent > 0) {
                    Chargeable.drain(armor, sent);
                    budget -= sent;
                }
            }
        }
        if (player.isShiftKeyDown()) return;
        var feet = player.getItemBySlot(EquipmentSlot.FEET);
        int footRange = Upgrade.MAGNET.count(feet);
        int legRange = Upgrade.MAGNET.count(legs);
        if (footRange == 0 && legRange == 0) return;
        // Prefer the supplied boots slot on a tie. Previous worlds also supported magnets in pants.
        if (footRange != 0 && Chargeable.energy(feet) < 250) footRange = 0;
        if (legRange != 0 && Chargeable.energy(legs) < 250) legRange = 0;
        int magnet = Math.max(footRange, legRange);
        if (magnet == 0) return;
        var magnetSource = footRange >= legRange ? feet : legs;
        int moved = 0;
        for (var drop : world.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(1 + magnet))) {
            if (drop.hasPickUpDelay() || !drop.isAlive() || drop.distanceToSqr(player) < 1) continue;
            var target = ((OwnerItemTargetAccess)drop).jugcraft$pickupTarget();
            if (target != null && !target.equals(player.getUUID()) || drop.getOwner() != null && drop.getOwner() != player)
                continue;
            if (!ClaimTransfers.allowed(world, player.blockPosition(), drop.blockPosition())
                    || !Juganism.canModify(player, world, drop.blockPosition(), Direction.UP, ItemStack.EMPTY)
                    || !player.hasLineOfSight(drop)) continue;
            if (!Chargeable.drain(magnetSource, 250)) break;
            drop.setDeltaMovement(player.position().add(0, .4, 0).subtract(drop.position()).normalize().scale(.4));
            if (++moved == 8) break;
        }
    }
}
