package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.GuideAtlas;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class ReverieReview implements FabricClientGameTest {
    private static final BlockPos P=new BlockPos(0,101,0);
    private static final String[] ORDERS={"LMF","LFM","MLF","MFL","FLM","FML"};
    static void check(boolean ok,String why) { if (!ok) throw new AssertionError(why); }
    static void stage(ServerLevel l) {
        // A small open courtyard, with nothing between the player and the study.
        for(int x=-16;x<=16;x++) for(int z=-14;z<=12;z++) {
            var pos=P.offset(x,-1,z);
            l.setBlockAndUpdate(pos,(Math.abs(x)>6?Blocks.MOSS_BLOCK:z%4==0?Blocks.DARK_OAK_PLANKS:Blocks.SPRUCE_PLANKS).defaultBlockState());
            if ((Math.abs(x)==9 || z==8) && Math.abs(x)%3==0 && z%4==0) {
                for (int y=1;y<=9;y++) l.setBlockAndUpdate(pos.above(y),Blocks.SPRUCE_LOG.defaultBlockState());
                for (int y=5;y<=11;y++) for (int a=-2;a<=2;a++) for (int b=-2;b<=2;b++)
                    if (Math.abs(a)+Math.abs(b)<=(y>9?1:3) && (a!=0 || b!=0 || y>9))
                        l.setBlockAndUpdate(pos.offset(a,y,b),Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true));
            }
        }
        for (int x:new int[]{-5,5}) {
            for (int z:new int[]{-2,3}) {
                l.setBlockAndUpdate(P.offset(x,0,z),Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
                l.setBlockAndUpdate(P.offset(x,1,z),Blocks.LANTERN.defaultBlockState());
                l.setBlockAndUpdate(P.offset(x-Integer.signum(x),0,z),Blocks.FLOWERING_AZALEA.defaultBlockState());
            }
        }
    }
    static void place(ServerLevel l,BlockPos pos,Block b) {
        l.setBlockAndUpdate(pos,b.defaultBlockState().setValue(FacingDecorationBlock.FACING,Direction.NORTH));
    }
    static void stand(ServerPlayer p) {
        p.snapTo(.5,101,-2.5,0,20);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
    }
    static void shot(ClientGameTestContext c,TestSingleplayerContext w,String name,String view) {
        w.getServer().runCommand("tp @p "+view);
        c.waitTicks(10);
        w.getConnection().waitForChunksRender();
        c.takeScreenshot("reverie_"+name);
    }
    @Override public void runTest(ClientGameTestContext c) {
        try (var w=c.worldBuilder().adjustSettings(s->{
            for (var preset:s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("gamemode creative @p");
            w.getServer().runCommand("time set 11900");
            w.getServer().runCommand("weather clear");
            w.getServer().runOnServer(server->stage(server.overworld()));
            w.getServer().runCommand("tp @p 0.5 101 -2.5 0 20");
            c.waitTicks(14);
            c.getInput().pressKey(o->o.keyToggleGui);
            try {
                choir(c,w);
                lights(c,w);
                weave(c,w);
            } finally { c.getInput().pressKey(o->o.keyToggleGui); }
            index(c,w);
        }
    }

    static void choir(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            stand(p);
            ReverieGameTests.vision(p,PsychedelicPharmacy.PSILOCYBIN);
            place(p.level(),P,DreamWorkshop.stump);
        });
        for (int i=0;i<6;i++) {
            int n=i;
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                stand(p);
                for (int j=0;j<3;j++) {
                    var block=switch(ORDERS[n].charAt(j)) {
                        case 'L'->Blocks.OAK_LOG.defaultBlockState();
                        case 'M'->Blocks.MOSS_BLOCK.defaultBlockState();
                        default->Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true);
                    };
                    p.level().setBlockAndUpdate(P.offset(1-j,0,1),block);
                }
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
                ReverieGameTests.use(p,P);
                place(p.level(),P.offset(n<3?4-n:1-n,0,0),DreamWorkshop.blocks.get(DreamWorkshop.VOICES.get(n)+"_chime"));
            });
            shot(c,w,DreamWorkshop.VOICES.get(i),"0.5 101 -5.0 0 -6");
        }
        w.getServer().runOnServer(server->{
            var l=server.overworld();
            for (int x=-4;x<=4;x++) {
                l.removeBlock(P.east(x),false);
                l.removeBlock(P.east(x).south(),false);
            }
            for (int i=0;i<6;i++)place(l,P.east(i-3),DreamWorkshop.blocks.get(DreamWorkshop.VOICES.get(i)+"_chime"));
        });
        shot(c,w,"chimes","0 101 -2.6 0 20");
    }

    static void lights(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            for (int i=-4;i<=4;i++) p.level().removeBlock(P.east(i),false);
            stand(p);
            ReverieGameTests.vision(p,PsychedelicPharmacy.MESCALINE);
            place(p.level(),P,DreamWorkshop.prism);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
            ReverieGameTests.use(p,P);
        });
        shot(c,w,"exposure","0.5 101 -4.8 0 -6");
        for (String name:DreamWorkshop.SKIES) {
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                stand(p);
                p.removeEffect(PsychedelicPharmacy.MESCALINE.marker());
                place(p.level(),P,DreamWorkshop.blocks.get(name+"_lantern"));
                ReverieGameTests.use(p,P);
            });
            shot(c,w,name,"0.5 101 -4.8 0 -6");
        }
        w.getServer().runOnServer(server->{
            var l=server.overworld();
            for (int i=0;i<10;i++) {
                var at=P.offset(i%5-2,i/5,i/5);
                if (i>=5)l.setBlockAndUpdate(at.below(),Blocks.DARK_OAK_PLANKS.defaultBlockState());
                place(l,at,DreamWorkshop.blocks.get(DreamWorkshop.SKIES.get(i)+"_lantern"));
            }
        });
        shot(c,w,"lanterns","0.5 101 -2.5 0 7");
    }

    static void index(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var book=DreamStudies.folio(p);
            check(Integer.bitCount(ReverieIndex.marks(book))==7 && ReverieIndex.swatches(book).length==1,"Folio carries all three studies");
            p.setItemInHand(InteractionHand.MAIN_HAND,book.copy());
        });
        w.getServer().runCommand("tp @p 0.5 101 -4 180 -80");
        c.waitTicks(10);
        c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));
        c.waitForScreen(GuideAtlas.class);
        c.runOnClient(mc->{
            var map=(GuideAtlas)mc.gui.screen();
            if (!map.currentTree().equals("reverie") || !map.activate("study_0"))
                throw new AssertionError("Held Dream Folio should open the player's study tree");
        });
        c.waitForScreen(io.github.jimbozoomer.jugcraft.client.ReverieBook.class);
        for (String tab:new String[]{"Choir","Sky atlas","Weaves"}) {
            c.runOnClient(mc->{
                var b=mc.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance)
                        .map(net.minecraft.client.gui.components.Button.class::cast)
                        .filter(a->a.getMessage().getString().equals(tab)).findFirst().orElseThrow();
                if (b.active) b.onPress(new net.minecraft.client.input.KeyEvent(257,0,0));
            });
            c.waitTicks(6);
            c.runOnClient(mc->mc.gui.toastManager().clear());
            c.waitTicks(2);
            c.takeScreenshot("folio_"+tab.replace(' ','_'));
        }
        c.runOnClient(mc->mc.gui.screen().onClose());
        c.waitForScreen(GuideAtlas.class);
        c.runOnClient(mc->mc.gui.screen().onClose());
    }

    static void weave(ClientGameTestContext c,TestSingleplayerContext w) {
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var l=p.level();
            for (int i=-2;i<=2;i++) for(int y=0;y<2;y++) for(int z=0;z<2;z++)l.removeBlock(P.offset(i,y,z),false);
            stand(p);
            ReverieGameTests.vision(p,PsychedelicPharmacy.LSD);
            place(l,P,DreamWorkshop.loom);
            Block[] swatch={Blocks.WOOL.red(),Blocks.WOOL.orange(),Blocks.WOOL.white(),
                    Blocks.WOOL.orange(),Blocks.WOOL.cyan(),Blocks.WOOL.blue(),
                    Blocks.WOOL.cyan(),Blocks.WOOL.blue(),Blocks.WOOL.yellow()};
            for (int i=0;i<9;i++)l.setBlockAndUpdate(P.offset(1-i%3,0,3-i/3),swatch[i].defaultBlockState());
            ReverieGameTests.use(p,P);
        });
        shot(c,w,"mirror","0.5 101 -4.6 0 -6");
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            stand(p);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ReverieGameTests.canvas()));
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FEATHER));
            ReverieGameTests.use(p,P);
            check(p.getInventory().countItem(DreamWorkshop.panel.asItem())==8,"Printed panels");
        });
        shot(c,w,"turn","0.5 101 -4.6 0 -6");
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var l=p.level();
            ItemStack sample=ItemStack.EMPTY;
            for (int i=0;i<36;i++) if(p.getInventory().getItem(i).is(DreamWorkshop.panel.asItem())) sample=p.getInventory().getItem(i);
            check((FoldedWeave.pattern(sample)&FoldedWeave.TURN)!=0,"Feather chooses pinwheel");
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND,sample.copy());
            l.removeBlock(P,false);
            for (int i=-3;i<=3;i++) for (int j=0;j<4;j++) {
                var wall=P.offset(i,j,0);
                l.setBlockAndUpdate(wall.south(),Blocks.DARK_OAK_PLANKS.defaultBlockState());
                var cloth=sample.copy();
                if (i<0)cloth.set(FoldedWeave.PATTERN,FoldedWeave.pattern(sample)&~FoldedWeave.TURN);
                var state=DreamWorkshop.panel.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.NORTH);
                l.setBlockAndUpdate(wall,state);
                DreamWorkshop.panel.setPlacedBy(l,wall,state,p,cloth);
            }
        });
        shot(c,w,"wall","0.5 101 -4.0 0 -5");
        c.runOnClient(mc->check(mc.level.getBlockEntity(P) instanceof FoldedWeave.Cloth a
                && (a.pattern()&FoldedWeave.TURN)!=0,"Client receives placed pattern"));
    }
}
