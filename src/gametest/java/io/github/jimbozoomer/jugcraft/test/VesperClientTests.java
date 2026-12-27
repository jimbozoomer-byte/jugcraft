package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.ShowcaseBlockEntity;
import io.github.jimbozoomer.jugcraft.client.EncyclopediaScreen;
import io.github.jimbozoomer.jugcraft.client.GuideAtlas;
import io.github.jimbozoomer.jugcraft.client.NightChartScreen;
import io.github.jimbozoomer.jugcraft.styx.StyxState;
import io.github.jimbozoomer.jugcraft.styx.Styxhexenhammer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class VesperClientTests implements FabricClientGameTest {
    private static void use(ServerPlayer player,BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(),player,
                new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
    }

    private static void waitForLesson(ClientGameTestContext c) {
        c.waitForScreen(GuideAtlas.class);
        c.waitFor(mc -> mc.gui.screen() instanceof GuideAtlas tree
                && tree.currentTree().equals("read/night_garden") && tree.nodeCount()==4);
        c.runOnClient(mc -> ((GuideAtlas)mc.gui.screen()).activate("topic0"));
        c.waitForScreen(EncyclopediaScreen.class);
        c.waitFor(mc->mc.gui.screen() instanceof EncyclopediaScreen e
                && e.page().equals("night_garden") && e.topics().size()==4);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try(var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3300");
            server.runCommand("tp @p 19 243 21");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -8 239 -8 47 239 47 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/vesper_garden 0 239 0");
            server.runCommand("summon jugcraft:styxhexenhammer 18.5 240 25.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}");
            c.waitTicks(25);
            server.runOnServer(s->{
                var l=s.overworld();
                for (int x:new int[]{10,28}) {
                    if (!(l.getBlockEntity(new BlockPos(x,241,28)) instanceof ShowcaseBlockEntity stock) || stock.count()!=4)
                        throw new AssertionError("Incomplete display at "+x);
                }
                if (!l.canSeeSky(new BlockPos(19,241,4))) throw new AssertionError("Covered observatory");
            });
            c.getInput().pressKey(o->o.keyToggleGui);
            for(String line:new String[]{
                    "front 30 246 51 158 -1","door 19.5 241 45 180 -10",
                    "hall 19.5 242 29 180 -8","vault 19.5 244 24 180 -40",
                    "plants 19.2 241 20.8 113 11","reader 18.4 240.8 14.2 104 20",
                    "potting 8.8 242 24 180 18","studio 30.5 241 17.6 180 10",
                    "flowers 10.5 241 30 180 18","bouquet 28.5 241 30 180 18",
                    "teacher 19.5 240.6 29 163 8","court 23 243 0 21 12"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(20);
                c.takeScreenshot("vesper_"+fields[0]);
            }
            server.runCommand("time set 14000");
            server.runCommand("tp @p 11 244 49 197 -6");
            c.waitTicks(40);
            c.takeScreenshot("vesper_night");
            c.getInput().pressKey(o->o.keyToggleGui);
            server.runCommand("tp @p 19.5 240 27.5 150 0");
            server.runCommand("gamemode survival @p");
            server.runCommand("clear @p");
            c.waitTicks(20);
            server.runOnServer(s->{
                var player=s.getPlayerList().getPlayers().getFirst();
                var wizard=s.overworld().getEntitiesOfClass(Styxhexenhammer.class,player.getBoundingBox().inflate(4)).getFirst();
                if (!player.getMainHandItem().isEmpty() || StyxState.get(s.overworld()).claimed(player.getUUID()))
                    throw new AssertionError("Expected an empty hand and unclaimed cuttings");
                player.setShiftKeyDown(true);
                wizard.interact(player,InteractionHand.MAIN_HAND,Vec3.ZERO);
                player.setShiftKeyDown(false);
                if (StyxState.get(s.overworld()).claimed(player.getUUID())) throw new AssertionError("Reading claimed the gift");
            });
            waitForLesson(c);
            c.waitTicks(12);
            c.takeScreenshot("vesper_lesson");
            c.runOnClient(mc->mc.gui.setScreen(null));
            c.waitTicks(22);
            server.runOnServer(s->{
                var player=s.getPlayerList().getPlayers().getFirst();
                var wizard=s.overworld().getEntitiesOfClass(Styxhexenhammer.class,player.getBoundingBox().inflate(4)).getFirst();
                wizard.interact(player,InteractionHand.MAIN_HAND,Vec3.ZERO);
                if (!StyxState.get(s.overworld()).claimed(player.getUUID())) throw new AssertionError("Normal gift unavailable");
                use(player,new BlockPos(17,240,26));
            });
            waitForLesson(c);
            c.runOnClient(mc->mc.gui.setScreen(null));
            server.runCommand("tp @p 22 240 7 180 0");
            c.waitTicks(20);
            server.runOnServer(s->use(s.getPlayerList().getPlayers().getFirst(),new BlockPos(22,241,5)));
            c.waitForScreen(NightChartScreen.class);
            c.runOnClient(mc->mc.gui.setScreen(null));
        }
    }
}
