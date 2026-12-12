package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.CatalogButton;
import io.github.jimbozoomer.jugcraft.client.CreativeCatalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeCatalogMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow private EditBox searchBox;
    @Shadow protected abstract void refreshSearchResults();
    @Unique private CreativeCatalog jugcraft$catalog = new CreativeCatalog();
    @Unique private CreativeCatalog.Group jugcraft$group = CreativeCatalog.Group.ALL;
    @Unique private final List<CatalogButton> jugcraft$filters = new ArrayList<>();

    protected CreativeCatalogMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inv, Component title) {
        super(menu,inv,title);
    }

    @Inject(method="init",at=@At("HEAD"))
    private void jugcraft$reset(CallbackInfo ci) {
        jugcraft$filters.clear();
        jugcraft$catalog = new CreativeCatalog();
    }

    @Inject(method="init",at=@At("TAIL"))
    private void jugcraft$add(CallbackInfo ci) {
        int w = Math.min(87,leftPos-6);
        var groups = CreativeCatalog.Group.values();
        int y = (height-groups.length*18)/2;
        for (var group : groups) {
            var button = new CatalogButton(leftPos-w-4,y,w,group,() -> jugcraft$group == group,() -> {
                jugcraft$group = group;
                refreshSearchResults();
                setFocused(searchBox);
                searchBox.setFocused(true);
            });
            jugcraft$filters.add(addRenderableWidget(button));
            y += 18;
        }
        jugcraft$visibility();
    }

    // Outside the panel the container handles a click as dropping the carried stack.
    // Dispatch to the side rail first, including release, and leave focus in the search box.
    @Unique private boolean jugcraft$clickedFilter;

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void jugcraft$press(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> ci) {
        jugcraft$clickedFilter = false;
        for (var button : jugcraft$filters) {
            if (button.visible && event.x() >= button.getX() && event.x() < button.getX()+button.getWidth()
                    && event.y() >= button.getY() && event.y() < button.getY()+button.getHeight()) {
                jugcraft$clickedFilter = true;
                if (event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                    button.playDownSound(minecraft.getSoundManager());
                    button.onClick(event,twice);
                }
                ci.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void jugcraft$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> ci) {
        if (jugcraft$clickedFilter) {
            jugcraft$clickedFilter = false;
            ci.setReturnValue(true);
        }
    }

    @Unique private void jugcraft$visibility() {
        boolean show = selectedTab.getType() == CreativeModeTab.Type.SEARCH;
        for (var button : jugcraft$filters) button.visible = button.active = show;
    }

    @Inject(method="selectTab",at=@At("TAIL"))
    private void jugcraft$tab(CreativeModeTab tab, CallbackInfo ci) { jugcraft$visibility(); }

    @Inject(method="refreshSearchResults",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
    private void jugcraft$filter(CallbackInfo ci) {
        if (selectedTab.getType() == CreativeModeTab.Type.SEARCH)
            jugcraft$catalog.filter(menu.items,selectedTab.getDisplayItems(),jugcraft$group,searchBox.getValue());
    }
}
