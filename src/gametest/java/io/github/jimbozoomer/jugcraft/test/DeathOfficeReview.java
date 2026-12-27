package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.grave.*;
import io.github.jimbozoomer.jugcraft.town.Jugs;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class DeathOfficeReview implements FabricClientGameTest {
    private static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }

    private static void press(ClientGameTestContext ctx,int action) {
        ctx.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,action));
        ctx.waitTicks(6);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        TestWorldSave save;
        BlockPos gravePos=new BlockPos(7,85,6);
        final UUID oldest=UUID.randomUUID(),farId=UUID.randomUUID();
        final BlockPos far=new BlockPos(5040,85,5040);
        try (var world=ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            settings.setGenerateStructures(false);
        }).create()) {
            var host=world.getServer();
            host.runCommand("gamemode survival @p");
            host.runCommand("time set noon");
            host.runCommand("weather clear");
            host.runCommand("fill -9 84 -7 10 84 12 minecraft:stone_bricks");
            host.runCommand("tp @p 0.5 85 6.5 180 0");
            host.runCommand("execute as @p at @s run jugcraft office place");
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                p.getInventory().clearContent();
                Jugs.add(server,p.getUUID(),500);
                var store=GraveStore.get(server);
                var keepsake=new ItemStack(Items.DIAMOND_PICKAXE);
                keepsake.setDamageValue(123);
                keepsake.set(DataComponents.CUSTOM_NAME,Component.literal("First winter"));
                var items=new ArrayList<>(List.of(keepsake,new ItemStack(Items.AMETHYST_SHARD,28),
                        new ItemStack(Items.GOLD_INGOT,8),new ItemStack(Items.CLOCK),new ItemStack(Items.ENDER_PEARL,4),
                        new ItemStack(Items.EMERALD,13),new ItemStack(Items.BOOK),new ItemStack(Items.LANTERN,6),
                        new ItemStack(Items.SNOWBALL,12),new ItemStack(Items.COMPASS),new ItemStack(Items.BREAD,10)));
                store.put(new GraveStore.Grave(oldest,p.getUUID(),GlobalPos.of(Level.OVERWORLD,gravePos),List.copyOf(items),true));
                // This old-save fixture installs a marker without the new chunk identity via the legacy test helper.
                io.github.jimbozoomer.jugcraft.grave.OfficeFixtures.legacyMarker(server.overworld(),gravePos);
                for (int i=0;i<5;i++) {
                    store.put(new GraveStore.Grave(UUID.randomUUID(),p.getUUID(),GlobalPos.of(i%2==0?Level.NETHER:Level.END,
                            new BlockPos(48+i*31,65,-32-i*13)),List.of(new ItemStack(Items.COPPER_INGOT,i+1),
                            new ItemStack(Items.APPLE,4),new ItemStack(Items.QUARTZ)),true));
                }
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("tp @p 0.5 85 9.5 180 -4");
            ctx.waitTicks(20);
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("office_gate");
            host.runCommand("tp @p 0.5 85 3.5 180 0");
            ctx.waitFor(mc -> mc.level!=null && mc.level.dimension()==DeathsOffice.REALM,400);
            ctx.waitTicks(55);
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("office_arrival");
            host.runCommand("execute in jugcraft:deaths_office run tp @a 0.5 65 7.5 180 -5");
            ctx.waitTicks(20);
            ctx.takeScreenshot("office_keeper");
            host.runCommand("execute in jugcraft:deaths_office run tp @a 0.5 65 2.5 180 12");
            ctx.waitTicks(20);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                var pos=new BlockPos(0,66,0);
                check(!p.level().getEntitiesOfClass(Reaper.class,new AABB(pos).inflate(6)).isEmpty(),"Missing Reaper");
                UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
                check(p.containerMenu instanceof DeathLedger,"Desk did not open");
                p.closeContainer();
                var keeper=p.level().getEntitiesOfClass(Reaper.class,new AABB(pos).inflate(6)).getFirst();
                keeper.interact(p,InteractionHand.MAIN_HAND,new Vec3(0,2,0));
                check(p.containerMenu instanceof DeathLedger,"Reaper did not open the ledger");
            });
            ctx.waitTicks(12);
            ctx.takeScreenshot("office_list");
            press(ctx,DeathLedger.NEXT);
            press(ctx,DeathLedger.SELECT+1);
            ctx.takeScreenshot("office_quote");
            press(ctx,DeathLedger.BACK);
            press(ctx,DeathLedger.SELECT+1);
            press(ctx,DeathLedger.PAY);
            ctx.takeScreenshot("office_paid");
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(GraveStore.get(server).get(oldest)==null,"Oldest grave still open");
                check(GraveStore.get(server).owned(p.getUUID()).size()==5,"Another grave changed");
                check(Jugs.balance(server,p.getUUID())==445,"Wrong charge");
                check(p.getInventory().countItem(Items.DIAMOND_PICKAXE)==1,"Missing keepsake");
                p.closeContainer();
            });
            host.runCommand("execute in jugcraft:deaths_office run tp @a 0.5 65 13.5 0 0");
            ctx.waitFor(mc -> mc.level!=null && mc.level.dimension()==Level.OVERWORLD,300);
            ctx.waitTicks(12);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                OfficeFixtures.remote(p,far,farId);
                check(p.blockPosition().closerThan(new BlockPos(0,85,4),4),"Wrong exit");
                check(!server.overworld().getBlockState(gravePos).is(DeathGraves.MARKER),"Paid marker survived " + io.github.jimbozoomer.jugcraft.grave.OfficeFixtures.describe(server.overworld(),gravePos,oldest));
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            save=world.getWorldSave();
        }
        try (var world=save.open()) {
            ctx.waitTicks(16);
            world.getServer().runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(Jugs.balance(server,p.getUUID())==445 && GraveStore.get(server).get(oldest)==null,"Settlement lost after reload");
                var axe=p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(Items.DIAMOND_PICKAXE)).findFirst().orElseThrow();
                check(axe.getDamageValue()==123 && axe.getHoverName().getString().equals("First winter"),"Lost components");
                check(!server.overworld().getBlockState(gravePos).is(DeathGraves.MARKER),"Marker returned after reload");
                check(server.overworld().getChunkSource().getChunkNow(far.getX()>>4,far.getZ()>>4)==null,"Remote grave unexpectedly loaded");
            });
            var host=world.getServer();
            host.runCommand("fill 23 84 0 30 84 10 minecraft:stone_bricks");
            host.runCommand("tp @p 26.5 85 6.5 180 0");
            host.runCommand("execute as @p at @s run jugcraft office place");
            host.runCommand("tp @p 26.5 85 3.5 180 0");
            ctx.waitFor(mc -> mc.level!=null && mc.level.dimension()==DeathsOffice.REALM,400);
            host.runCommand("execute in jugcraft:deaths_office run tp @a 0.5 65 2.5 180 0");
            ctx.waitTicks(30);
            host.runOnServer(server -> DeathLedger.open(server.getPlayerList().getPlayers().getFirst()));
            ctx.waitTicks(8);
            press(ctx,DeathLedger.SELECT);
            press(ctx,DeathLedger.PAY);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(GraveStore.get(server).get(farId)==null && p.getInventory().countItem(Items.DIAMOND)==3,"Remote delivery failed");
                check(Jugs.balance(server,p.getUUID())==440,"Wrong remote fee");
                check(server.overworld().getChunkSource().getChunkNow(far.getX()>>4,far.getZ()>>4)==null,"Purchase forced chunk load");
                p.closeContainer();
                OfficeFixtures.interruptAfterDebit(p);
            });
            save=world.getWorldSave();
        }
        try (var world=save.open()) {
            var host=world.getServer();
            ctx.waitTicks(32);
            host.runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(p.level().dimension()==DeathsOffice.REALM,"Office visit did not survive reconnect");
                check(p.getInventory().countItem(Items.APPLE)==4 && Jugs.balance(server,p.getUUID())==425,"Paid delivery did not resume once");
            });
            host.runCommand("execute as @p at @s run jugcraft office leave");
            ctx.waitFor(mc -> mc.level!=null && mc.level.dimension()==Level.OVERWORLD,300);
            host.runOnServer(server -> check(server.getPlayerList().getPlayers().getFirst().blockPosition()
                    .closerThan(new BlockPos(26,85,4),4),"Lost second entrance after reconnect"));
            host.runCommand("gamemode creative @p");
            host.runCommand("tp @p 5040 86 5040");
            ctx.waitTicks(45);
            host.runOnServer(server -> check(!server.overworld().getBlockState(far).is(DeathGraves.MARKER),"Remote marker survived return"));
        }
    }
}
