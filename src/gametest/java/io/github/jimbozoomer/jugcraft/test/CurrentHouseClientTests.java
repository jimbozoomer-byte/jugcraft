package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.EncyclopediaScreen;
import io.github.jimbozoomer.jugcraft.client.GuideAtlas;
import io.github.jimbozoomer.jugcraft.concordance.LeyPylonBlockEntity;
import io.github.jimbozoomer.jugcraft.concordance.PublicWorkshop;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Start from the saved empty apparatus. Never inject energy, unlocks or research. */
public final class CurrentHouseClientTests implements FabricClientGameTest {
    private static final BlockPos PYLON=new BlockPos(13,241,9);
    private static void use(ServerPlayer player,BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(),player,
                new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3300");
            server.runCommand("tp @p 14 243 13");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -19 239 -19 47 239 47 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/current_house 0 239 0");
            server.runCommand("tp @p 16.5 240 11.65 180 6");
            server.runCommand("gamemode survival @p");
            c.waitTicks(18);
            server.runOnServer(s->{
                if(!(s.overworld().getBlockEntity(PYLON) instanceof LeyPylonBlockEntity p) || p.ley()!=0 || p.energy.getAmount()!=0)
                    throw new AssertionError("The workshop must start empty");
                use(s.getPlayerList().getPlayers().getFirst(),PYLON.east(3));
            });
            c.waitTicks(142);
            server.runOnServer(s->{
                var l=s.overworld();
                var p=(LeyPylonBlockEntity)l.getBlockEntity(PYLON);
                var meter=l.getBlockState(PYLON.south());
                if(p.ley()!=1 || p.energy.getAmount()!=200 || meter.getValue(PublicWorkshop.Meter.BAND)!=1)
                    throw new AssertionError("After one turn got "+p.ley()+" Ley + "+p.energy.getAmount()+" JE, "+meter);
                use(s.getPlayerList().getPlayers().getFirst(),PYLON.south());
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            server.runCommand("tp @p 14.5 240 12.4 180 -4");
            c.waitTicks(23);
            c.takeScreenshot("works_charged");
            server.runOnServer(s->{
                var player=s.getPlayerList().getPlayers().getFirst();
                var l=s.overworld();
                var p=(LeyPylonBlockEntity)l.getBlockEntity(PYLON);
                use(player,PYLON.above());
                if(p.ley()!=1) throw new AssertionError("Inspection spent charge");
                player.setShiftKeyDown(true);
                use(player,PYLON.above());
                player.setShiftKeyDown(false);
                if(!l.getBlockState(PYLON.above()).getValue(BlockStateProperties.LIT) || p.ley()!=0 || p.energy.getAmount()!=200)
                    throw new AssertionError("Expected five minutes of light and the remainder");
            });
            server.runCommand("gamemode spectator @p");
            for(String line:new String[]{
                    "facade 24 246 38 156 -2","hall 14.5 243 20 180 -4",
                    "practical 17.8 241 13 143 12","class 11 242 10 -25 4",
                    "machines 21.8 241 14.5 223 19","light 6.8 241 9 48 20",
                    "display 14.5 241 7.5 180 13","roof 17 245 18 168 -23"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(21);
                c.takeScreenshot("works_"+fields[0]);
            }
            server.runCommand("time set 15000");
            server.runCommand("tp @p 8 244 38 200 -8");
            c.waitTicks(45);
            c.takeScreenshot("works_evening");
            c.getInput().pressKey(o->o.keyToggleGui);
            for(String page:new String[]{"technology_start","magic_start"}) {
                int x=page.equals("technology_start")?18:10;
                server.runCommand("tp @p "+x+" 240 11.7 180 -12");
                c.waitTicks(15);
                server.runOnServer(s->use(s.getPlayerList().getPlayers().getFirst(),new BlockPos(x,242,9)));
                c.waitForScreen(GuideAtlas.class);
                c.waitFor(mc -> ((GuideAtlas)mc.gui.screen()).currentTree().equals("read/" + page));
                c.runOnClient(mc -> ((GuideAtlas)mc.gui.screen()).activate(x == 18 ? "topic5" : "topic0"));
                c.waitForScreen(EncyclopediaScreen.class);
                c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaScreen screen && screen.page().equals(page));
                if(x==18) {
                    c.waitFor(mc->((EncyclopediaScreen)mc.gui.screen()).topics().size()>=6);
                    c.waitTicks(12);
                    c.waitFor(mc->((EncyclopediaScreen)mc.gui.screen()).section()==5);
                    c.takeScreenshot("works_guide");
                }
                c.runOnClient(mc->mc.gui.setScreen(null));
            }
        }
    }
}
