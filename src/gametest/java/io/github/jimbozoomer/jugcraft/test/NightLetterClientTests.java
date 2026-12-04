package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.NightChartScreen;
import io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Walk a fresh shop, verify a real job claim, inspect the client chart and redeem in Survival. */
public final class NightLetterClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var server=world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("weather clear");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3000");
            server.runCommand("tp @p 10 247 12");
            world.getConnection().waitForChunksRender();
            server.runCommand("fill -19 239 -19 35 239 43 minecraft:grass_block");
            server.runCommand("place template jugcraft:town/night_house 0 239 0");
            server.runOnServer(s->{
                if (!(s.overworld().getBlockState(new BlockPos(10,240,8)).getBlock() instanceof NightLetters.Desk))
                    throw new AssertionError("Shop failed to place");
            });
            server.runCommand("summon villager 10.5 240 7.5 {VillagerData:{type:'minecraft:plains',profession:'minecraft:none',level:1}}");
            c.getInput().pressKey(o->o.keyToggleGui);
            for (String line:new String[]{
                    "front 22 246 35 149 13","terrace 22 249 18 129 22","shop 10.5 240 15.4 180 8",
                    "mail 12.8 240 11.7 149 11","window 7.9 240 12.9 0 7",
                    "phases 8 245 9.5 180 3","observing 14 245 11 -23 12",
                    "study 7.5 245 10 0 6"}) {
                var fields=line.split(" ",2);
                server.runCommand("tp @p "+fields[1]);
                world.getConnection().waitForChunksRender();
                c.waitTicks(23);
                c.takeScreenshot("oriel_"+fields[0]);
            }
            server.runCommand("tp @p 10.5 240 10.4 180 6");
            c.waitTicks(50);
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var villagers=p.level().getEntities(EntityTypes.VILLAGER,p.getBoundingBox().inflate(20),v->true);
                var v=villagers.stream().filter(a->a.getVillagerData().profession().is(NightLetters.JOB)).findFirst()
                        .orElseThrow(()->new AssertionError("No villager claimed the desk"));
                v.snapTo(10.5,240,7.5,0,0);
                v.setNoAi(true);
                v.setYHeadRot(0);
                v.setYBodyRot(0);
                villagers.stream().filter(other->other!=v).forEach(other->other.discard());
            });
            c.waitTicks(12);
            c.takeScreenshot("oriel_astrologer");
            server.runCommand("time set 13000");
            server.runCommand("tp @p 2 244 34 -154 9");
            world.getConnection().waitForChunksRender();
            c.waitTicks(16);
            c.takeScreenshot("oriel_evening");
            c.getInput().pressKey(o->o.keyToggleGui);
            server.runCommand("tp @p 10.5 240 10.5 180 7");
            server.runCommand("gamemode survival @p");
            server.runCommand("time set 3000");
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var pos=new BlockPos(10,240,8);
                p.level().getBlockState(pos).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
            });
            c.waitTicks(15);
            c.runOnClient(mc->{if (!(mc.gui.screen() instanceof NightChartScreen)) throw new AssertionError("No calendar");});
            c.takeScreenshot("oriel_calendar");
            c.runOnClient(mc->mc.gui.setScreen(null));
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var hand=InteractionHand.MAIN_HAND;
                p.setItemInHand(hand,new ItemStack(NightLetters.LETTER,3));
                p.setShiftKeyDown(true);
                NightLetters.LETTER.use(p.level(),p,hand);
                if (p.getItemInHand(hand).getCount()!=3) throw new AssertionError("Daytime spent a letter");
            });
            for(int day:new int[]{0,4,7}) {
                server.runCommand("time set "+(day*24000+18000));
                server.runOnServer(s->{
                    var p=s.getPlayerList().getPlayers().getFirst();
                    var hand=InteractionHand.MAIN_HAND;
                    var chart=NightLetters.chart(p);
                    if (chart.used() || chart.at(0)!=NightLetters.reading(chart.time())) throw new AssertionError("Wrong forecast");
                    int count=p.getItemInHand(hand).getCount();
                    p.setShiftKeyDown(true);
                    NightLetters.LETTER.use(p.level(),p,hand);
                    if (day!=7) NightLetters.LETTER.use(p.level(),p,hand);
                    var effect=p.getEffect(day==4?MobEffects.NIGHT_VISION:MobEffects.LUCK);
                    if (effect==null || effect.getAmplifier()!=(day==7?1:0)
                            || !NightLetters.chart(p).used() || p.getItemInHand(hand).getCount()!=count-1)
                        throw new AssertionError("Reading failed on day "+day+" count "+p.getItemInHand(hand)+" effect "+effect+" chart "+chart);
                    p.setShiftKeyDown(false);
                });
            }
        }
    }
}
