package io.github.jimbozoomer.jugcraft.mixin;

import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Set only on newly created Obsidian TNT. Vanilla persists and limits this field on reload. */
@Mixin(PrimedTnt.class)
public interface ObsidianTntAccessor {
    @Accessor("explosionPower") void jugcraft$setPower(float power);
}
