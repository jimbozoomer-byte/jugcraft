package io.github.jimbozoomer.jugcraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The exact server mount, even when two saddled animals stand on the same block. */
@Mixin(AbstractMountInventoryMenu.class)
public interface MountMenuAccess {
    @Accessor("mount") LivingEntity jugcraft$mount();
}
