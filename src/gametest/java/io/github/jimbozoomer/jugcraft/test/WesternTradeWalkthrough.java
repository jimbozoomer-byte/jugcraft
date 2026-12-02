package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.finance.Market;
import io.github.jimbozoomer.jugcraft.town.Jugs;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/** Real survival player, vanilla dialog controls, disposable furnished save. */
public final class WesternTradeWalkthrough implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        var reference=System.getenv("JUGCRAFT_WESTERN_BUSINESS_SAVE");
        if(reference==null) return;
        var save=HarbourWalkthroughWorlds.furnishedSave(c,Path.of(reference).toAbsolutePath().normalize());
        try(var world=save.open()){
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set 3500");
            server.runCommand("weather clear");
            server.runCommand("forceload add 1090 500 1254 569");
            server.runOnServer(s->{
                for(int x=1090>>4;x<=1254>>4;x++) for(int z=500>>4;z<=569>>4;z++) s.overworld().getChunk(x,z);
            });
            server.runCommand("jugcraft town expansion businesses apply");
            server.runCommand("tp @p 1182.5 85 517.0 0 0");
            server.runCommand("gamemode survival @p");
            world.getConnection().waitForChunksRender(true,1200);
            c.waitTicks(110);
            var at=new BlockPos(1182,85,519);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                Jugs.add(s,p.getUUID(),500);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.EMERALD,3));
                var clerk=s.overworld().getEntitiesOfClass(Townsfolk.class,new AABB(at).inflate(3),
                    npc->npc.getName().getString().contains("Agnes")).stream().findFirst().orElseThrow();
                clerk.talkTo(p,InteractionHand.MAIN_HAND);
            });
            button(c,"Pine · Available"); c.takeScreenshot("western_exchange_counter");
            WesternApartmentWalkthrough.clickDestination(c,"Pine · Available");
            button(c,"Rent for 7 days · 200 Jugs");
            long before=server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID()));
            WesternApartmentWalkthrough.clickDestination(c,"Rent for 7 days · 200 Jugs");
            c.waitTicks(5);
            if(server.computeOnServer(s->Jugs.balance(s,s.getPlayerList().getPlayers().getFirst().getUUID()))!=before-200)
                throw new AssertionError("Stall rental did not debit the quoted amount");
            server.runCommand("tp @p 1172.5 85 523.5 0 25");
            c.waitFor(mc->mc.player.distanceToSqr(1172.5,85,523.5)<.1,120);
            c.runOnClient(mc->mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,new net.minecraft.world.phys.Vec3(1172.5,86.2,525.5)));
            c.waitTicks(7);
            c.getInput().pressKey(o->o.keyUse);
            button(c,"Auction held stack · choose opening bid");
            WesternApartmentWalkthrough.clickDestination(c,"Auction held stack · choose opening bid");
            button(c,"Post auction · pay 30 Jugs"); c.takeScreenshot("western_auction_quote");
            WesternApartmentWalkthrough.clickDestination(c,"Post auction · pay 30 Jugs");
            c.waitTicks(5);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var sale=Market.get(s).listings().stream().filter(l->l.seller.equals(p.getUUID()) && l.item.is(Items.EMERALD)).findFirst().orElseThrow();
                if(!sale.auction || sale.price!=50 || sale.quantity!=3 || Jugs.balance(s,p.getUUID())!=before-230)
                    throw new AssertionError("Typed offer, holding or posting fee differs");
                Jugs.add(s, p.getUUID(), 1000);
            });
            c.runOnClient(mc -> mc.options.guiScale().set(2));
            showroom(c, server, 1115, 520, "Ragna", "Oak dining nook", 240, "western_furniture_showroom");
            showroom(c, server, 1133, 553, "Mara", "Framed cameo", 480, "western_portrait_studio");
        }
    }

    private static void showroom(ClientGameTestContext c, TestServerContext server, int x, int z,
            String name, String product, int price, String screenshot) {
        String label = product + " · " + price + " Jugs";
        WesternApartmentWalkthrough.teleport(server, x + .5, 67, z - 1.5, 0, 0);
        c.waitFor(mc -> mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity().getName().getString().contains(name), 200);
        c.getInput().pressKey(o -> o.keyUse);
        button(c, label);
        c.waitTicks(3);
        c.takeScreenshot(screenshot);
        var oldButton = c.computeOnClient(mc -> WesternApartmentWalkthrough.findButton(mc.gui.screen(), label));
        long before = server.computeOnServer(s -> Jugs.balance(s, s.getPlayerList().getPlayers().getFirst().getUUID()));
        WesternApartmentWalkthrough.clickDestination(c, label);
        c.waitFor(mc -> mc.gui.screen() == null, 100);
        // Press the original control again with its original server-issued order ticket.
        c.runOnClient(mc -> oldButton.onPress(new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));
        c.waitTicks(10);
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            if (Jugs.balance(s, player.getUUID()) != before - price) throw new AssertionError(name + " did not charge exactly once");
            checkDelivery(player, product);
        });
    }

    private static void checkDelivery(ServerPlayer player, String product) {
        boolean framed = product.equals("Framed cameo");
        String name = framed ? player.getGameProfile().name() + " · Framed Cameo" : product;
        var inventory = player.getInventory();
        int quantity = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (!stack.has(DataComponents.CUSTOM_NAME) || !name.equals(stack.getHoverName().getString())) continue;
            quantity += stack.getCount();
            if (framed) {
                if (!stack.is(Items.ITEM_FRAME)) throw new AssertionError("Cameo must be a placeable frame");
                var portrait = stack.get(DataComponents.ENTITY_DATA).copyTagWithoutId().read("Item", ItemStack.CODEC,
                        player.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElseThrow();
                if (!portrait.is(Items.PLAYER_HEAD) || !portrait.get(DataComponents.PROFILE).partialProfile().id().equals(player.getUUID()))
                    throw new AssertionError("Framed cameo does not contain the buyer's profile");
            } else {
                var parts = stack.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().collect(Collectors.toMap(
                        item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toString(), ItemStack::getCount, Integer::sum));
                if (!parts.equals(Map.of("jugcraft:crafted_oak_table", 1, "jugcraft:crafted_oak_chair", 4, "minecraft:lantern", 1)))
                    throw new AssertionError("Unexpected dining parcel contents " + parts);
            }
        }
        if (quantity != 1) throw new AssertionError("Replaying " + name + " left " + quantity + " orders in inventory");
    }

    private static void button(ClientGameTestContext c,String label) {
        c.waitFor(mc->mc.gui.screen()!=null && WesternApartmentWalkthrough.findButton(mc.gui.screen(),label)!=null,150);
    }
}
