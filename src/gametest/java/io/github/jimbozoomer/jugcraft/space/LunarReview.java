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
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.LunarArchive.*;

/** Private review in a disposable world. Photograph actual generated terrain and the people who live here. */
public final class LunarReview implements FabricClientGameTest {
    private static final String MARKER=".district-review";
    private static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    static void shot(ClientGameTestContext ctx,TestSingleplayerContext world,String name) {
        ctx.waitTicks(20);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("lunar_"+name);
    }
    static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                      double x,double y,double z,int yaw,int pitch,String name) {
        world.getServer().runCommand("execute in jugcraft:moon run tp @p "+(c.getX()+.5+x)+" "+(c.getY()+y)+" "+(c.getZ()+.5+z)+" "+yaw+" "+pitch);
        shot(ctx,world,name);
    }

    static BlockPos enter(TestSingleplayerContext world,Kind k) {
        return world.getServer().computeOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=server.getLevel(MOON);
            var site=LunarGameTests.find(w,k);
            var at=LunarGameTests.upper(w,site);
            p.teleportTo(w,at.getX()+.5,at.getY(),at.getZ()+1.5,Set.of(),180,14,true);
            p.getAbilities().flying=true;
            p.onUpdateAbilities();
            ChoirGameTests.play(p,at);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            p.setShiftKeyDown(true);
            ChoirGameTests.use(p,at.south(2));
            ChoirGameTests.use(p,at.below(DEPTH).south(4));
            p.setShiftKeyDown(false);
            check(p.getBlockY()==STREET+1,"Ride to "+k+" from "+at+" got "+p.blockPosition());
            return site.center();
        });
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        String phase=System.getProperty("jugcraft.wayfarerReview","");
        if (phase.equals("rounds")) { new LunarRoundsReview().runTest(ctx); return; }
        if (phase.equals("ranch")) { new LunarRanchReview().runTest(ctx); return; }
        if (phase.equals("resume")) { resume(ctx); return; }
        Path save=null;
        try (var world=ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
        }).create()) {
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for(Kind k:Kind.values()){
                BlockPos c=enter(world,k);
                ctx.waitTicks(90);
                view(ctx,world,c,4,6,15,168,-5,k.id+"_hall");
                view(ctx,world,c,7,10,-15,22,22,k.id+"_canals");
                view(ctx,world,c,-5,2,2,129,0,k.id+"_shops");
                if(k==Kind.BELL){
                    for(var stand:Lunaryan.posts(k)){
                        int s=Integer.signum(stand.x());
                        view(ctx,world,c,stand.x()-s*2.55,1,stand.z()+.20,s>0 ? -95 : 95,7,stand.role().id());
                    }
                    view(ctx,world,c,0,1.1,8,180,-14,"street");
                    view(ctx,world,c,8,4,-2,18,1,"stage");
                    view(ctx,world,c,-9.6,2.0,12,141,0,"quay");
                    view(ctx,world,c,3,9,-9,161,-9,"window");
                    BellmarketReview.tour(ctx,world,c);
                }
                if(k==Kind.MILK)view(ctx,world,c,6,4,9,-18,12,"pasture");
                if(k==Kind.MILK)MilkglassReview.tour(ctx,world,c);
                if(k==Kind.GATE)view(ctx,world,c,1,4,-19,170,0,"ledger");
                if(k==Kind.GATE)LunarGateReview.tour(ctx,world,c);
            }
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var site=LunarGameTests.find(p.level(),Kind.BELL);
                var at=site.landing();
                p.teleportTo(at.getX()+.5,at.getY(),at.getZ()-1.5);
            });
            ctx.waitTicks(80);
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
            check(GateKeeper.won(p,LunarGameTests.find(w,Kind.GATE).center()),"Passage survived restart");
            MilkglassReview.reopened(w,LunarGameTests.find(w,Kind.MILK).center());
            var site=LunarGameTests.find(w,Kind.BELL);
            check(io.github.jimbozoomer.jugcraft.pets.PetRoster.get(server).entries.values().stream()
                .anyMatch(tag->tag.getStringOr("type","").endsWith("bell_moth") && tag.getStringOr("owner","").equals(p.getStringUUID())),
                "Adopted moth survived in pet journal");
            check(LunarChoir.Visits.of(w).knows(p,site.center()),"Court memory survived");
            var crew=Set.copyOf(LunarGameTests.residents(w,site));
            for(var post:Lunaryan.posts(Kind.BELL))
                check(crew.stream().filter(npc->npc.role()==post.role()).count()==1,"One returning "+post.role());
            check(crew.size()==Lunaryan.posts(Kind.BELL).size()+1
                    && crew.stream().anyMatch(npc->npc.role()==Lunaryan.Role.SHOREHAND),"One returning shorehand");
            Lunaryan.staff(w,site);
            check(Set.copyOf(LunarGameTests.residents(w,site)).equals(crew),"Reopen did not move or duplicate staff");
            return true;
        });
        ctx.waitFor(mc->checkSave.isDone(),400);
        checkSave.join();
        ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        ctx.waitFor(mc->server.isStopped() && !mc.hasSingleplayerServer() && mc.gui.screen() instanceof TitleScreen,1200);
        ctx.waitTicks(3);
    }
}
