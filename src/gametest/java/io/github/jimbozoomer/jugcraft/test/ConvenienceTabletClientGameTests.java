package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.client.AlchemyPatternScreen;
import io.github.jimbozoomer.jugcraft.concordance.assay.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.*;

/** Real rendered local client; no interaction with the owner's launcher or live server. */
public final class ConvenienceTabletClientGameTests implements FabricClientGameTest {
    private static void clickSlot(net.minecraft.client.Minecraft mc,int slot,int modifiers) {
        var screen=(AlchemyPatternScreen)mc.gui.screen();
        var s=mc.player.containerMenu.getSlot(slot);
        var mouse=new MouseButtonEvent((screen.width-318)/2+s.x+8,(screen.height-236)/2+s.y+8,
            new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,modifiers));
        screen.mouseClicked(mouse,false);
        screen.mouseReleased(mouse);
    }

    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().create()){
            var server=world.getServer();world.getConnection().waitForChunksRender();
            int originalScale=c.computeOnClient(mc->mc.options.guiScale().get());
            c.runOnClient(mc->{mc.options.guiScale().set(2);mc.resizeGui();});
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();p.getInventory().clearContent();Assaying.setBalance(p,4000);
                for(var item:new Item[]{Items.OAK_LOG,Items.SPRUCE_LOG,Items.BIRCH_LOG,Items.TORCH,Items.GLASS,Items.STONE_BRICKS,Items.COBBLESTONE,Items.STONE,Items.LADDER,Items.TERRACOTTA,Items.SAND,Items.BRICKS,Items.OAK_PLANKS,Items.DIAMOND})AlchemyPatterns.learn(p,new ItemStack(item));
                Item[] supplies={Items.OAK_LOG,Items.SPRUCE_PLANKS,Items.BRICKS,Items.GLASS,Items.LANTERN,Items.LADDER,
                    Items.COBBLESTONE,Items.STONE_BRICKS,Items.OAK_LEAVES,Items.APPLE,Items.BREAD,Items.COPPER_INGOT,
                    Items.AMETHYST_SHARD,Items.REDSTONE,Items.GLOWSTONE_DUST,Items.BOOK,Items.COMPASS};
                for(int i=0;i<supplies.length;i++)p.getInventory().setItem(i,new ItemStack(supplies[i],Math.min(new ItemStack(supplies[i]).getMaxStackSize(),1+i%7)));
                p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv),Component.literal("Transmutation Tablet")));
            });
            c.waitForScreen(AlchemyPatternScreen.class);c.waitTicks(15);
            c.runOnClient(mc->{mc.gui.toastManager().clear();
                var menu=(AlchemyPatternMenu)mc.player.containerMenu;
                for(int i=0;i<AlchemyPatternMenu.PAGE_SIZE;i++)if(menu.getSlot(AlchemyPatternMenu.GHOST_START+i).getItem().is(Items.DIAMOND))throw new AssertionError("Diamond appeared in client catalogue");
            });
            c.takeScreenshot("convenience_tablet_interface");
            c.clickScreenButton("screen.jugcraft.pattern.next");c.waitTicks(5);
            server.runOnServer(s->{var m=(AlchemyPatternMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;if(m.page()!=1)throw new AssertionError("Next page did not reach server");});
            c.takeScreenshot("convenience_tablet_last_page");
            c.clickScreenButton("screen.jugcraft.pattern.previous");c.waitTicks(5);
            server.runOnServer(s->{var m=(AlchemyPatternMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;m.getSlot(0).set(new ItemStack(Items.TORCH,4));m.broadcastChanges();});c.waitTicks(5);
            c.runOnClient(mc->clickSlot(mc,AlchemyPatternMenu.GHOST_START,0));
            c.waitTicks(5);
            c.runOnClient(mc->{
                var m=(AlchemyPatternMenu)mc.player.containerMenu;
                if(!ItemStack.isSameItemSameComponents(m.selection(),m.getSlot(AlchemyPatternMenu.GHOST_START).getItem()))
                    throw new AssertionError("Ring selection did not reach the server");
                mc.gui.toastManager().clear();
            });
            c.takeScreenshot("convenience_tablet_payout");
            c.clickScreenButton("screen.jugcraft.pattern.learn");c.waitTicks(5);
            c.clickScreenButton("screen.jugcraft.pattern.make");c.waitTicks(5);
            server.runOnServer(s->{var m=(AlchemyPatternMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;if(!m.getSlot(0).getItem().isEmpty()||!m.getSlot(1).getItem().is(Items.TORCH))throw new AssertionError("Actual UI dissolve/withdraw transaction failed");});
            c.takeScreenshot("convenience_tablet_torch_withdrawal");
            // Search must own printable inventory keys, including E. Use the actual
            // bound inventory key event, followed by the platform's separate text event.
            c.runOnClient(mc->{
                var screen=(AlchemyPatternScreen)mc.gui.screen();
                var box=(EditBox)screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
                screen.setFocused(box);
                var e=new KeyEvent(InputConstants.KEY_E,InputConstants.KEYCODE_E,0);
                if(!mc.options.keyInventory.matches(e))throw new AssertionError("Fixture expects default inventory key");
                screen.keyPressed(e);
                screen.charTyped(new CharacterEvent('e'));
                if(mc.gui.screen()!=screen||!box.getValue().equals("e"))throw new AssertionError("Search lost E");
                box.setValue("torch");
                screen.setFocused(null);
            });
            c.waitTicks(10);
            c.runOnClient(mc->{
                var m=(AlchemyPatternMenu)mc.player.containerMenu;
                int i=AlchemyPatternMenu.GHOST_START;
                if(!m.getSlot(i).getItem().is(Items.TORCH)||m.directCount(i)!=64)throw new AssertionError("Missing torch quote");
                clickSlot(mc,i,InputConstants.MOD_SHIFT);
            });
            c.waitTicks(6);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var m=(AlchemyPatternMenu)p.containerMenu;
                if(p.getInventory().countItem(Items.TORCH)!=64||m.getSlot(1).getItem().getCount()!=1)
                    throw new AssertionError("Shift withdrawal did not go directly to inventory");
                m.getSlot(0).set(new ItemStack(Items.TORCH,2));m.broadcastChanges();
            });
            c.waitTicks(5);
            c.clickScreenButton("screen.jugcraft.pattern.quick_off");c.waitTicks(3);
            c.runOnClient(mc->{
                var m=(AlchemyPatternMenu)mc.player.containerMenu;
                clickSlot(mc,m.slots.stream().filter(s->s.index>=2&&s.index<AlchemyPatternMenu.GHOST_START&&s.getItem().is(Items.TORCH)).findFirst().orElseThrow().index,InputConstants.MOD_SHIFT);
            });
            c.waitTicks(6);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                if(p.getInventory().countItem(Items.TORCH)!=0||p.containerMenu.getSlot(0).getItem().getCount()!=2)
                    throw new AssertionError("Quick dissolve disturbed staged input or left inventory untouched");
            });
            c.runOnClient(mc->mc.gui.toastManager().clear());
            c.takeScreenshot("convenience_tablet_quick");
            c.runOnClient(mc->{
                var key=KeyMapping.get("key.jugcraft.tablet_dissolve");
                var saved=InputConstants.getKey(key.saveString());
                var event=new KeyEvent(InputConstants.KEY_K,'k',0);
                try {
                    key.setKey(InputConstants.getKey(event));
                    mc.gui.screen().keyPressed(event);
                    mc.gui.screen().keyPressed(event);
                    mc.gui.screen().keyReleased(event);
                } finally {key.setKey(saved);}
            });
            c.waitTicks(6);
            server.runOnServer(s->{
                var m=(AlchemyPatternMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;
                if(m.getSlot(0).hasItem()||m.receiptError())throw new AssertionError("Bound key must dissolve once");
            });
            c.runOnClient(mc->{mc.options.guiScale().set(1);mc.resizeGui();});c.waitTicks(5);c.takeScreenshot("convenience_tablet_scale1");
            c.getInput().pressKey(InputConstants.KEY_TAB);c.waitTicks(2);
            c.runOnClient(mc->{if(mc.gui.screen().getFocused()==null)throw new AssertionError("Missing keyboard focus");mc.options.guiScale().set(originalScale);mc.resizeGui();});
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);c.waitForScreen(null);
            // Reopen through each actual provider. Quick mode was on before close, so
            // an ordinary shift-click must now stage its sample without spending it.
            for (String provider : new String[]{"transmutation_tablet","transmutation_table","philosophers_stone"}) {
                c.waitTicks(6);
                server.runOnServer(s->{
                    var player=s.getPlayerList().getPlayers().getFirst();
                    player.getInventory().clearContent();
                    player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    var level=player.level();
                    if(provider.equals("transmutation_table")){
                        var pos=player.blockPosition().east();
                        level.setBlockAndUpdate(pos,AlchemyStorage.BLOCKS.get(provider).defaultBlockState());
                        level.getBlockState(pos).useWithoutItem(level,player,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
                    }else{
                        var held=new ItemStack(provider.equals("philosophers_stone") ? AlchemicalGear.STONE : AlchemyStorage.ITEMS.get(provider));
                        player.setItemInHand(InteractionHand.MAIN_HAND,held);
                        held.use(level,player,InteractionHand.MAIN_HAND);
                    }
                    if(!(player.containerMenu instanceof AlchemyPatternMenu menu))throw new AssertionError("Failed to open "+provider);
                    menu.getSlot(2).set(new ItemStack(Items.TORCH,3));
                    menu.broadcastChanges();
                });
                c.waitForScreen(AlchemyPatternScreen.class);c.waitTicks(6);
                c.runOnClient(mc->clickSlot(mc,2,InputConstants.MOD_SHIFT));c.waitTicks(6);
                server.runOnServer(s->{
                    var menu=s.getPlayerList().getPlayers().getFirst().containerMenu;
                    if(menu.getSlot(0).getItem().getCount()!=3)throw new AssertionError("Expected staged input in "+provider);
                });
                c.clickScreenButton("screen.jugcraft.pattern.learn");c.waitTicks(6);
                server.runOnServer(s->{
                    var menu=s.getPlayerList().getPlayers().getFirst().containerMenu;
                    if(menu.getSlot(0).hasItem())throw new AssertionError("Single dissolve failed in "+provider);
                });
                c.getInput().pressKey(InputConstants.KEY_ESCAPE);c.waitForScreen(null);
            }
        }
    }
}
