package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Optional shortcut to the Engineering edition. The dedicated server never references client screens. */
public final class EngineeringGuide extends Item {
    public static Runnable open = () -> {};

    EngineeringGuide(Properties properties) { super(properties.stacksTo(1)); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) open.run();
        return InteractionResult.SUCCESS;
    }
}
