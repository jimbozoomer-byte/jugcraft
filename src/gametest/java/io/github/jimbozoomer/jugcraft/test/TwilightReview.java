package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.GuideAtlas;

import static io.github.jimbozoomer.jugcraft.test.ReverieReview.*;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class TwilightReview implements FabricClientGameTest {
    private static final BlockPos P=new BlockPos(0,101,0);
    private static void press(ClientGameTestContext c,String title) {
        c.runOnClient(mc->{
            var b=mc.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                    .map(net.minecraft.client.gui.components.Button.class::cast)
                    .filter(a->a.getMessage().getString().equals(title)).findFirst().orElseThrow();
            if (b.active) b.onPress(new net.minecraft.client.input.KeyEvent(257,0,0));
        });
        c.waitTicks(6);
    }
    private static void book(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            p.setItemInHand(InteractionHand.MAIN_HAND,DreamStudies.folio(p).copy());
        });
        w.getServer().runCommand("tp @p 0.5 101 -4 180 -80");
        c.waitTicks(12);
        c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));
        c.waitForScreen(GuideAtlas.class);
        c.runOnClient(mc->{
            var map=(GuideAtlas)mc.gui.screen();
            if (!map.currentTree().equals("reverie") || !map.activate("study_0"))
                throw new AssertionError("Held Dream Folio should open the player's study tree");
        });
        c.waitForScreen(io.github.jimbozoomer.jugcraft.client.ReverieBook.class);
        c.runOnClient(mc->mc.gui.toastManager().clear());
        press(c,"More studies  >");
        c.takeScreenshot("folio_shadow");
        press(c,"Find a missing print");
        c.takeScreenshot("folio_missing");
        press(c,"Low water");
        c.takeScreenshot("folio_tides");
        press(c,"+ Procession");
        c.takeScreenshot("folio_crown");
        press(c,"Duets");
        c.takeScreenshot("folio_songs");
        press(c,"<  First studies");
        c.takeScreenshot("folio_first");
        c.runOnClient(mc->mc.gui.screen().onClose());
        c.waitForScreen(GuideAtlas.class);
        c.runOnClient(mc->mc.gui.screen().onClose());
    }
    @Override public void runTest(ClientGameTestContext c) {
        try (var w=c.worldBuilder().adjustSettings(s->{
            for (var preset:s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("gamemode creative @p");
            w.getServer().runCommand("time set 12900");
            w.getServer().runCommand("weather clear");
            w.getServer().runOnServer(s->stage(s.overworld()));
            w.getServer().runCommand("tp @p 0.5 101 -2.5 0 20");
            c.waitTicks(14);
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                theatre(c,w);
                tides(c,w);
            } finally { c.getInput().pressKey(o->o.keyToggleGui); }
            duet(c,w);
            book(c,w);
        }
    }

    private static void duet(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            for (int i=0;i<6;i++) place(l,P.offset(2-i,0,1),DreamDuet.box(i));
            l.setBlockAndUpdate(P.south().above(),Blocks.AIR.defaultBlockState());
            place(l,P,DreamDuet.desk);
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ReverieGameTests.canvas()));
            ReverieGameTests.use(p,P);
        });
        c.waitForScreen(io.github.jimbozoomer.jugcraft.client.DuetScreen.class);
        c.waitTicks(10);
        c.runOnClient(mc->mc.gui.toastManager().clear());
        c.takeScreenshot("duet_selection");
        press(c,"Solo echo");
        for (int i=0;i<DreamDuet.LENGTH;i+=2) {
            if (i==6) c.takeScreenshot("duet_score");
            press(c,Integer.toString(1+DreamDuet.SONGS.get(0).key(i)));
            c.waitTicks(14);
        }
        press(c,"Print music box");
        c.takeScreenshot("duet_learned");
        c.runOnClient(mc->mc.gui.screen().onClose());
        c.waitTicks(8);
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var p=s.getPlayerList().getPlayers().getFirst();
            check(DreamDuet.current(p)==null,"Score closes on both sides");
            check(ReverieIndex.songs(DreamStudies.folio(p))==1 && p.getInventory().countItem(DreamDuet.box(0).asItem())==1,"Echo score and print");
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            l.setBlockAndUpdate(P,Blocks.AIR.defaultBlockState());
            for (int i=0;i<6;i++) l.setBlockAndUpdate(P.offset(2-i,-1,1),Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        c.getInput().pressKey(o->o.keyToggleGui);
        try {
            shot(c,w,"music_boxes","0 101 -3.6 0 9");
            shot(c,w,"music_detail","1.55 101 -.81 0 21");
            w.getServer().runOnServer(s->place(s.overworld(),P,DreamDuet.desk));
            shot(c,w,"keyboard","-.5 101 -1.14 -29 23");
        } finally { c.getInput().pressKey(o->o.keyToggleGui); }
    }

    private static void tides(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runCommand("time set 17500");
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            for (int x:new int[]{-1,1}) l.setBlockAndUpdate(P.offset(x,0,0),Blocks.AIR.defaultBlockState());
            place(l,P,TideBasin.basin);
            l.setBlockAndUpdate(P.below(),Blocks.DRIED_KELP_BLOCK.defaultBlockState());
            for (var d:Direction.Plane.HORIZONTAL) if (d!=Direction.NORTH)
                l.setBlockAndUpdate(P.south().relative(d),Blocks.PRISMARINE.defaultBlockState());
            l.setBlockAndUpdate(P.south(),Blocks.WATER.defaultBlockState());
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
            ReverieGameTests.use(p,P);
            check(ReverieIndex.tides(DreamStudies.folio(p))==2,"Orchard shoreline");
        });
        shot(c,w,"orchard","0.5 101 -6 0 -11");
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            l.setBlockAndUpdate(P.south(2),Blocks.AIR.defaultBlockState());
            for (int i=0;i<6;i++) place(l,P.offset(2-i,0,1),TideBasin.prize(i));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
            ReverieGameTests.use(p,P);
            check(ReverieIndex.tides(DreamStudies.folio(p))==66,"Procession prize");
        });
        shot(c,w,"procession","0.5 101 -6 0 -11");
        w.getServer().runCommand("time set 6000");
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            l.setBlockAndUpdate(P,Blocks.AIR.defaultBlockState());
            place(l,P.south().above(),TideBasin.prize(6));
        });
        shot(c,w,"frieze","0 101 -3.6 0 9");
    }

    private static void theatre(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            ReverieGameTests.vision(p,PsychedelicPharmacy.PSILOCYBIN);
            place(l,P,ShadowTheatre.stage);
            for (int i=0;i<3;i++) place(l,P.offset(1-i,0,1),ShadowTheatre.puppet(ShadowTheatre.actor(8,i)));
        });
        shot(c,w,"theatre","-1.5 102.4 -1.35 -45 42");
        w.getServer().runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
            ReverieGameTests.use(p,P);
            check(ReverieIndex.plays(DreamStudies.folio(p))==256,"Printed the walking house");
        });
        shot(c,w,"walking_house","0.5 101 -4 0 -7");
        w.getServer().runOnServer(s->{
            var l=s.overworld();
            for (int x=-1;x<=1;x++) place(l,P.offset(x,0,0),ShadowTheatre.lantern(8+9*(1+x)));
            for (int x=-1;x<=1;x++) l.setBlockAndUpdate(P.offset(x,0,1),Blocks.AIR.defaultBlockState());
        });
        shot(c,w,"paper_lights","-.42 101 -2.15 -19 20");
        w.getServer().runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            stand(p);
            ReverieGameTests.use(p,P);
        });
        shot(c,w,"reprise","1.4 101 -4 12 -7");
    }
}
