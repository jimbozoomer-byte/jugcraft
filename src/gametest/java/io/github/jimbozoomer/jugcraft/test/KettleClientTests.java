package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.ShopScreen;
import io.github.jimbozoomer.jugcraft.town.ShopMenu;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;

public final class KettleClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runOnServer(s -> {
                var lamp = BuiltInRegistries.BLOCK.getValue(Identifier.parse("jugcraft:kettle_lamp"));
                if (lamp.defaultBlockState().getLightEmission() != 12)
                    throw new AssertionError("The snug lamp must light a table without a pylon");
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3400");
            server.runCommand("tp @p 12 243 13");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -15 239 -15 40 239 40 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/copper_kettle 0 239 0");
            for (String role:new String[]{"baker","innkeeper"}) {
                int x=role.equals("baker")?6:18;
                server.runCommand("summon jugcraft:townsfolk "+x+".5 240 7.4 {NoAI:1b,PersistenceRequired:1b,role:'"+role+"',skin:'"+role+"',Rotation:[0f,0f]}");
            }
            c.waitTicks(25);
            c.getInput().pressKey(o->o.keyToggleGui);
            for(String line:new String[]{
                    "front 19 244 33 161 -1","porch 12.5 241 26 180 -18",
                    "room 12.5 242 16 180 4","bread 8 241 10.7 154 8",
                    "supper 16.6 241 10.7 205 8","booth 15.1 241 12.5 -52 19",
                    "hearth 12.5 240 9 180 -13","cups 17.3 241 6.2 213 15"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(20);
                c.takeScreenshot("kettle_"+fields[0]);
            }
            c.getInput().pressKey(o->o.keyToggleGui);
            server.runCommand("gamemode survival @p");
            server.runCommand("clear @p");
            for (String order:new String[]{"bakery_counter","tavern_supper","general"}) {
                boolean baker=order.equals("bakery_counter");
                server.runCommand("time set "+(baker?3400:15000));
                server.runCommand("tp @p "+(baker?"6.5":"18.5")+" 240 9.65 180 0");
                c.waitTicks(20);
                server.runOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    var keeper=s.overworld().getEntitiesOfClass(Townsfolk.class,p.getBoundingBox().inflate(4)).getFirst();
                    p.setShiftKeyDown(!order.equals("general"));
                    keeper.talkTo(p,InteractionHand.MAIN_HAND);
                    p.setShiftKeyDown(false);
                    if (!(p.containerMenu instanceof ShopMenu shop) || !shop.opening.shop().equals(order)
                            || shop.opening.essentials()!=order.equals("general") || shop.sales().isEmpty()
                            || shop.sales().stream().anyMatch(o->o.stack().isEmpty()))
                        throw new AssertionError("Wrong menu or missing stock for "+order);
                });
                c.waitForScreen(ShopScreen.class);
                c.waitTicks(65);
                c.takeScreenshot("kettle_menu_"+order);
                c.runOnClient(mc->mc.player.closeContainer());
                c.waitTicks(10);
            }
        }
    }
}
