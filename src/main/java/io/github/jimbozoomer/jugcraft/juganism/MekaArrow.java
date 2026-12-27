package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** The conjured arrow has its own appearance and never produces a collectible item. */
public final class MekaArrow extends AbstractArrow {
    public static EntityType<MekaArrow> TYPE;

    static void register() {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("meka_arrow"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<MekaArrow>of(MekaArrow::new, MobCategory.MISC)
                        .sized(.5F, .5F).clientTrackingRange(8).updateInterval(1).noLootTable().build(key));
    }

    private MekaArrow(EntityType<? extends MekaArrow> type, Level level) { super(type, level); }

    MekaArrow(Level level, LivingEntity owner, ItemStack bow) {
        super(TYPE, owner, level, new ItemStack(Items.ARROW), bow);
        pickup = Pickup.DISALLOWED;
    }

    @Override protected boolean tryPickup(net.minecraft.world.entity.player.Player player) { return false; }

    @Override protected ItemStack getDefaultPickupItem() { return new ItemStack(Items.ARROW); }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount >= 100) discard();
    }
}
