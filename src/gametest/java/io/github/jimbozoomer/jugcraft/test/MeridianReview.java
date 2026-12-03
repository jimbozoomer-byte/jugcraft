package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.clockwork.MeridianVisits;
import java.util.Locale;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.pharmacology.PsychedelicPharmacy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Enter the real dimension in a disposable world, then photograph it at shop and skyline distances. */
public final class MeridianReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        if (MeridianRestartReview.requested(context)) return;
        try (var world=context.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            exercise(context,world);
            interruptions(context,world);
            world.getServer().runCommand("gamemode creative @p");
            world.getServer().runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                MeridianGameTests.vision(p);
                if (!MeridianGameTests.watch(p) || !MeridianVisits.visiting(p)) throw new AssertionError("Entry failed");
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            });
            context.waitTicks(40);
            world.getServer().runOnServer(server -> {
                var market=server.getLevel(Clockwork.REALM);
                var elves=market.getEntitiesOfClass(ClockworkElf.class,new AABB(0,60,0,32,90,32));
                check(elves.size()==3 && elves.stream().allMatch(e -> e.entityTags().contains("meridian_original_staff")),
                        "Repeat visits must keep all three original shopkeepers");
            });
            context.getInput().pressKey(InputConstants.KEY_F1);
            photo(context,world,"arrival",16.5,65,20.5,16.5,69,4.5);
            photo(context,world,"west",8.25,65,17.4,4.5,66.25,16.5);
            photo(context,world,"east",24.8,65,15.6,28.5,66.25,16.5);
            photo(context,world,"south",15.7,65,24.7,16.5,66.25,28.5);
            photo(context,world,"dial",16.8,65,6.6,16.5,65.5,4.5);
            photo(context,world,"square",27,82,28,15,68,14);
            world.getServer().runCommand("execute as @a at @s run meridian leave");
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
                if (server.getPlayerList().getPlayers().getFirst().level()!=server.overworld())
                    throw new AssertionError("The exit command did not return the player");
            });
            display(context,world);
            context.getInput().pressKey(InputConstants.KEY_F1);
        }
    }

    private static void check(boolean ok,String why) {
        if (!ok) throw new AssertionError(why);
    }

    private void exercise(ClientGameTestContext context,TestSingleplayerContext world) {
        var home=new BlockPos(8,85,8);
        world.getServer().runCommand("gamemode survival @p");
        world.getServer().runCommand("fill 5 84 5 11 84 11 minecraft:stone");
        world.getServer().runCommand("tp @p 8.5 85 8.5 41 12");
        context.waitTicks(15);
        world.getServer().runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            MeridianGameTests.vision(p);
            var market=server.getLevel(Clockwork.REALM);
            check(market!=null,"Missing market");
            var seal=new BlockPos(16,59,16);
            market.setBlockAndUpdate(seal,Blocks.CHEST.defaultBlockState());
            check(!MeridianGameTests.watch(p) && market.getBlockState(seal).is(Blocks.CHEST)
                    && !MeridianVisits.record(p).spent(),"Do not overwrite another build or spend the crossing");
            market.removeBlock(seal,false);
            check(MeridianGameTests.watch(p),"Enter market");
        });
        context.waitTicks(18);
        world.getServer().runCommand("execute in jugcraft:meridian run tp @a 26.5 65 16.5");
        context.waitTicks(10);
        world.getServer().runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            var elves=p.level().getEntitiesOfClass(ClockworkElf.class,new AABB(0,60,0,32,90,32));
            check(elves.size()==3,"Expected three shopkeepers, got "+elves.size());
            elves.forEach(elf -> elf.addTag("meridian_original_staff"));
            var smith=elves.stream().filter(e->e.getType()==ClockworkElf.Shop.HOROLOGIST.type).findFirst().orElseThrow();
            smith.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            check(p.containerMenu instanceof MerchantMenu,"Open the counter");
            var menu=(MerchantMenu)p.containerMenu;
            menu.setSelectionHint(menu.getOffers().size()-1);
            menu.getSlot(0).set(new ItemStack(PsychedelicPharmacy.item("oneiric_imprint")));
            menu.getSlot(1).set(new ItemStack(Items.GOLD_INGOT,2));
            menu.quickMoveStack(p,2);
            check(p.getInventory().countItem(Clockwork.bearing)==4 && menu.getSlot(0).getItem().isEmpty()
                    && menu.getSlot(1).getItem().isEmpty(),"Both costs paid for exactly four bearings");
            check(MeridianGameTests.watch(p) && p.level()==server.overworld() && p.blockPosition().equals(home),"Exact return");
            check(!MeridianGameTests.watch(p) && MeridianVisits.record(p).visits()==1,"No repeat crossing");
            p.removeEffect(PsychedelicPharmacy.DMT.marker());
        });
        context.waitTicks(24);
        world.getServer().runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            MeridianGameTests.vision(p);
            check(MeridianGameTests.watch(p),"New crossing");
            server.overworld().setBlockAndUpdate(home,Blocks.STONE.defaultBlockState());
            p.removeEffect(PsychedelicPharmacy.DMT.marker());
        });
        context.waitTicks(35);
        world.getServer().runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            check(p.level()==server.overworld() && !p.blockPosition().equals(home)
                    && p.position().distanceTo(Vec3.atCenterOf(home))<5,"Cleansing finds a nearby safe spot");
            check(p.getInventory().countItem(Clockwork.bearing)==4,"Travel conserves purchased goods");
        });
    }

    private void interruptions(ClientGameTestContext context,TestSingleplayerContext world) {
        for (String reason:java.util.List.of("expiry","damage","fall","death")) {
            world.getServer().runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                MeridianGameTests.vision(p);
                check(MeridianGameTests.watch(p),"Enter for "+reason);
            });
            context.waitTicks(24);
            world.getServer().runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                var book=MeridianVisits.record(p);
                var t=book.trip().orElseThrow();
                switch (reason) {
                    case "expiry" -> p.setAttached(MeridianVisits.PASSPORT,new MeridianVisits.Passport(book.visits(),true,
                            java.util.Optional.of(new MeridianVisits.Ticket(t.home(),t.feet(),t.yaw(),t.pitch(),server.overworld().getGameTime()+4))));
                    case "damage" -> p.hurtServer(p.level(),p.damageSources().generic(),2);
                    case "death" -> p.kill(p.level());
                    case "fall" -> p.teleportTo(4.5,57,5.5);
                }
            });
            if (reason.equals("death")) {
                context.waitTicks(15);
                context.runOnClient(client -> client.player.respawn());
            }
            context.waitTicks(28);
            world.getServer().runOnServer(server -> {
                var p=server.getPlayerList().getPlayers().getFirst();
                check(p.level()==server.overworld() && MeridianVisits.record(p).trip().isEmpty(),"Return after "+reason);
                check(p.getInventory().countItem(Clockwork.bearing)==4,"Goods after "+reason);
                p.removeEffect(PsychedelicPharmacy.DMT.marker());
            });
            context.waitTicks(16);
        }
    }

    private void display(ClientGameTestContext context,TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("fill 0 82 20 19 82 28 minecraft:spruce_planks");
        world.getServer().runCommand("fill 0 83 26 19 87 26 minecraft:stripped_spruce_log");
        String[][] rows={{"dial","orrery","celestial_globe","telescope","ledger"},
                {"gear_press","watch_tray","mantel_clock","hourglass","music_box","bell"},
                {"star_chair","moon_blossom","tea_service","prism_lamp","star_lantern"}};
        for (int i=0;i<rows.length;i++) {
            for (int j=0;j<rows[i].length;j++) {
                int x=6*i+j+1;
                world.getServer().runCommand("setblock "+x+" 83 25 jugcraft:meridian_workbench[facing=north]");
                world.getServer().runCommand("setblock "+x+" 84 25 jugcraft:meridian_"+rows[i][j]+"[facing=north]");
            }
            double x=6*i+1+rows[i].length*.5;
            TabletopDrinkClientGameTests.photograph(context,world,x+.65,84.3,22.4,x,84.37,25.5,"meridian_shelf_"+i);
        }
    }

    private void photo(ClientGameTestContext context,TestSingleplayerContext world,String name,
                       double x,double y,double z,double X,double Y,double Z) {
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute in jugcraft:meridian run tp @a %.2f %.2f %.2f %.2f %.2f",x,y,z,
                Math.toDegrees(Math.atan2(x-X,Z-z)),Math.toDegrees(Math.atan2(y+1.62-Y,Math.hypot(X-x,Z-z)))));
        context.waitTicks(24);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("meridian_"+name);
    }
}
