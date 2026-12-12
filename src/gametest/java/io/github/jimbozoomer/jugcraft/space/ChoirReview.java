package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.*;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.LunarArchive.*;

/** Private review in a disposable world. Photograph actual generated terrain before staging the dairy. */
public final class ChoirReview implements FabricClientGameTest {
    private static final String MARKER=".choir-review";
    private static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    private void shot(ClientGameTestContext ctx,TestSingleplayerContext world,String name) {
        ctx.waitTicks(20);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("lunar_"+name);
    }
    private void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                      double x,double y,double z,int yaw,int pitch,String name) {
        world.getServer().runCommand("execute in jugcraft:moon run tp @p "+(c.getX()+.5+x)+" "+(c.getY()+y)+" "+(c.getZ()+.5+z)+" "+yaw+" "+pitch);
        shot(ctx,world,name);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        String phase=System.getProperty("jugcraft.wayfarerReview","");
        if (phase.equals("resume")) { resume(ctx); return; }
        Path save=null;
        try (var world=ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
        }).create()) {
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            BlockPos c=host.computeOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var w=server.getLevel(MOON);
                var at=ChoirGameTests.find(w);
                p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+1.5,Set.of(),180,14,true);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                return at;
            });
            host.runCommand("gamemode spectator @p");
            ctx.waitTicks(45);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            view(ctx,world,c,8,3,13,154,-6,"court");
            view(ctx,world,c,-4,8,-23,-12,-5,"earthrise");
            view(ctx,world,c,2,1,5,158,22,"keys");
            view(ctx,world,c,0,0,1,180,16,"listen");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode survival @p");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new net.minecraft.world.item.ItemStack(HELMET));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(PACK));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,new net.minecraft.world.item.ItemStack(LEGS));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,new net.minecraft.world.item.ItemStack(BOOTS));
                Suit.charge(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST),720);
                ChoirGameTests.press(p,c.south(2));
            });
            ctx.waitTicks(21);
            ctx.takeScreenshot("lunar_phrase");
            ctx.waitTicks(48);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                for (int i:phrase(p.level().getSeed(),c)) ChoirGameTests.press(p,key(c,i));
                check(p.getInventory().countItem(GIFT.asItem())==1 && Visits.of(p.level()).knows(p,c),"Survival claim");
                p.setShiftKeyDown(true);
                var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
                int slot=p.getInventory().getFreeSlot();
                check(slot>=0,"Need room for a souvenir");
                p.getInventory().setItem(slot,p.getMainHandItem().copy());
                p.setItemInHand(hand,net.minecraft.world.item.ItemStack.EMPTY);
                ChoirGameTests.use(p,c.south(2));
                check(p.getBlockY()==c.getY()-DEPTH,"Enter the archive");
                p.setShiftKeyDown(false);
                p.setItemInHand(hand,new net.minecraft.world.item.ItemStack(SELENITE));
                ChoirGameTests.use(p,c.south(2).below(DEPTH));
                check(p.getInventory().countItem(BOXES[tale(c)].asItem())==1,"Record a song");
            });
            ctx.waitTicks(15);
            ctx.takeScreenshot("lunar_story");
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            view(ctx,world,c.below(DEPTH),1.7,1.2,4.65,166,-4,"vault");
            view(ctx,world,c.below(DEPTH),0,1.65,-.6,180,-3,"history");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.teleportTo(c.getX()+.5,c.getY()-DEPTH,c.getZ()+1.5);
            });
            host.runCommand("gamemode survival @p");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setShiftKeyDown(true);
                ChoirGameTests.use(p,c.south(2).below(DEPTH));
                check(p.getBlockY()==c.getY(),"Return from the archive");
                p.setShiftKeyDown(false);
            });
            host.runCommand("gamemode creative @p");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                BlockPos table=c.north(16).above(10);
                var gallery=table.east(20);
                for (int x=-7;x<=7;x++) {
                    for (int z=-1;z<=8;z++) w.setBlockAndUpdate(gallery.offset(x,-1,z),PAVERS.defaultBlockState());
                    for (int y=0;y<=5;y++) w.setBlockAndUpdate(gallery.offset(x,y,0),
                            (y==1 || y==5 ? INLAY : ASHLAR).defaultBlockState());
                }
                for (int i=0;i<3;i++) {
                    int x=4*(i-1);
                    for (int k=0;k<9;k++) w.setBlockAndUpdate(gallery.offset(x+k%3-1,4-k/3,0),
                            MURALS[i].defaultBlockState().setValue(PANEL,k));
                    w.setBlockAndUpdate(gallery.offset(x,0,2),IVORY.defaultBlockState());
                    w.setBlockAndUpdate(gallery.offset(x,1,2),BOXES[i].defaultBlockState());
                }
                for (int x=-4;x<=4;x++) for (int z=-3;z<=5;z++)
                    w.setBlockAndUpdate(table.offset(x,-1,z),PAVERS.defaultBlockState());
                for (int x=-2;x<=2;x++) {
                    w.setBlockAndUpdate(table.offset(x,0,0),IVORY.defaultBlockState());
                    w.setBlockAndUpdate(table.offset(x,0,1),net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState());
                    w.setBlockAndUpdate(table.offset(x,0,2),ROCK.defaultBlockState());
                    w.setBlockAndUpdate(table.offset(x,1,2),CAP.defaultBlockState().setValue(AGE,Math.min(3,x+2)));
                }
                w.setBlockAndUpdate(table.above(),GIFT.defaultBlockState());
                w.setBlockAndUpdate(table.west().above(),FRESH.defaultBlockState());
                w.setBlockAndUpdate(table.east().above(),AGED.defaultBlockState().setValue(PORTIONS,3));
                w.setBlockAndUpdate(table.south().above(),CURD.defaultBlockState());
                w.setBlockAndUpdate(table.south().west().above(),CREAM.defaultBlockState());
                w.setBlockAndUpdate(table.south().east().above(),GOLD.defaultBlockState());
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var table=c.north(16).above(10);
            view(ctx,world,table.east(20),0,1.8,5.95,180,6,"gallery");
            view(ctx,world,table.east(20),.6,.45,3.35,156,24,"music");
            view(ctx,world,table,-1.25,2.3,-2.75,-17,33,"dairy");
            view(ctx,world,table,1.8,1.6,5.2,154,25,"garden");
            view(ctx,world,table,-.45,1.55,-2.0,-10,33,"wheel");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            if (phase.equals("save")) save=world.getWorldSave().getSaveDirectory();
        }
        if (save!=null) try {
            Files.writeString(save.resolve(MARKER),Long.toString(ProcessHandle.current().pid()),StandardOpenOption.CREATE_NEW);
        } catch (java.io.IOException ex) { throw new AssertionError(ex); }
    }

    private void resume(ClientGameTestContext ctx) {
        Path saves=ctx.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try (var paths=Files.list(saves)) {
            var found=paths.filter(p->!Files.isSymbolicLink(p) && Files.isRegularFile(p.resolve(MARKER))).toList();
            check(found.size()==1,"Need an isolated marked test world");
            dir=found.getFirst();
            check(Long.parseLong(Files.readString(dir.resolve(MARKER)))!=ProcessHandle.current().pid(),"Fresh process");
        } catch (java.io.IOException ex) { throw new AssertionError(ex); }
        ctx.runOnClient(mc->mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),()->{throw new AssertionError("Reopen failed");}));
        ctx.waitFor(mc->mc.player!=null && mc.getSingleplayerServer()!=null,2400);
        ctx.waitTicks(50);
        var server=ctx.computeOnClient(mc->mc.getSingleplayerServer());
        var checkSave=server.submit(()->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=p.level();
            var c=ChoirGameTests.find(w);
            check(Visits.of(w).knows(p,c),"Court memory survived");
            check(p.getInventory().countItem(BOXES[tale(c)].asItem())==1,"Recorded song survived");
            check(lower(w,c.south(2).below(DEPTH)),"Archive survived");
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(c.getX()+.5,c.getY(),c.getZ()+1.5);
            ChoirGameTests.play(p,c);
            check(p.getInventory().countItem(GIFT.asItem())==1,"Replay after a save must not duplicate the gift");
            return true;
        });
        ctx.waitFor(mc->checkSave.isDone(),400);
        checkSave.join();
        ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        ctx.waitFor(mc->server.isStopped() && !mc.hasSingleplayerServer() && mc.gui.screen() instanceof TitleScreen,1200);
        ctx.waitTicks(3);
    }
}
