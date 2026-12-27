package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The handset remembers only a frequency number. The current holder always supplies the owner. */
final class PortableDashboard extends Item {
    PortableDashboard(Properties properties) { super(properties.stacksTo(1)); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            server.openMenu(new ExtendedMenuProvider<Integer>() {
                @Override public Component getDisplayName() { return getName(player.getItemInHand(hand)); }
                @Override public Integer getScreenOpeningData(ServerPlayer p) { return QioBlock.Kind.DASHBOARD.ordinal(); }
                @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                    return new QioMenu(id, inventory, hand);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal("Your QIO frequency " + (1 + stack.getOrDefault(Juganism.qioFrequency, 0))));
        lines.accept(Component.literal("Access your loaded drive arrays across dimensions."));
        lines.accept(Component.literal("Use on an idle Blueprint Builder to link this frequency."));
    }
}
