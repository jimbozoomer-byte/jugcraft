package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

public final class HourReview implements FabricClientGameTest {
    private static final BlockPos DIAL=new BlockPos(16,65,4);
    private static final BlockPos CENTER=new BlockPos(208,64,16);
    private static void check(boolean ok,String why) { if (!ok) throw new AssertionError(why); }
    private static boolean use(ServerPlayer p,BlockPos pos,boolean crouch) {
        p.setShiftKeyDown(crouch);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        var result=UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,hit);
        p.setShiftKeyDown(false);
        return result.consumesAction();
    }
    private static void tp(TestSingleplayerContext w,double x,double y,double z,double yaw,double pitch) {
        w.getServer().runCommand(String.format(Locale.ROOT,
                "execute in jugcraft:meridian run tp @a %.2f %.2f %.2f %.2f %.2f",x,y,z,yaw,pitch));
    }
    private static void shot(ClientGameTestContext ctx,TestSingleplayerContext w,String name,
                             double x,double y,double z,double yaw,double pitch) {
        String at=(int)Math.floor(x)+" "+((int)Math.floor(y)-1)+" "+(int)Math.floor(z)+" ";
        String support="execute in jugcraft:meridian run setblock "+at;
        if (y>65) w.getServer().runCommand(support+"minecraft:barrier keep");
        tp(w,x,y,z,yaw,pitch);
        ctx.waitTicks(21);
        w.getConnection().waitForChunksRender();
        ctx.takeScreenshot("hour_"+name);
        if (y>65) w.getServer().runCommand("execute in jugcraft:meridian if block "+at+"minecraft:barrier run setblock "+at+"air");
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var w=ctx.worldBuilder().adjustSettings(s->{
            for (var preset:s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("gamemode creative @p");
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                MeridianGameTests.vision(p);
                check(MeridianGameTests.watch(p),"Market entry");
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                check(!use(p,DIAL,true),"Reject distant use");
            });
            ctx.waitTicks(22);
            tp(w,16.5,65,6.6,180,24);
            ctx.waitTicks(8);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.level().setBlockAndUpdate(CENTER,Blocks.CHEST.defaultBlockState());
                check(use(p,DIAL,true),"Request even when footprint occupied");
            });
            ctx.waitTicks(52);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(!Hours.below(p.position()) && p.level().getBlockState(CENTER).is(Blocks.CHEST)
                        && p.level().isEmptyBlock(CENTER.north()),"Conflict preserves storage and prevents partial build");
                p.level().removeBlock(CENTER,false);
            });
            ctx.getInput().holdKey(o->o.keyShift);
            ctx.waitTicks(6);
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitTicks(4);
            ctx.getInput().releaseKey(o->o.keyShift);
            ctx.waitTicks(125);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                check(Hours.below(p.position()) && MeridianVisits.visiting(p),"Lower landing, got "+p.position());
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                var keepers=p.level().getEntitiesOfClass(HourKeeper.class,new AABB(176,48,-16,240,112,48));
                check(keepers.size()==3,"Expected three keepers, found "+keepers.size());
                for (var elf:keepers) {
                    check(!elf.canAttack(p) && elf.isNoAi() && !elf.hurtServer(p.level(),p.damageSources().playerAttack(p),1)
                            && elf.getTarget()==null,"Peaceful when disturbed");
                }
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            shot(ctx,w,"arrival",208.5,65,26.5,180,-13);
            shot(ctx,w,"west",201.5,65,16.5,90,-19);
            shot(ctx,w,"east",215.5,65,16.5,-90,-19);
            shot(ctx,w,"north",208.5,65,9.5,180,-19);
            shot(ctx,w,"crown",211.5,73,2,165,0);
            shot(ctx,w,"nave",193,73,38,-146,9);
            shot(ctx,w,"above",209,85,38,180,35);
            shot(ctx,w,"south",208.5,65,17,0,-10);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            shot(ctx,w,"keys",196.5,65,16.5,90,10);
            solve(ctx,w);
            gifts(ctx,w);
        }
    }

    private static BlockPos key(Court c,int n) {
        return CENTER.relative(c.side,15).relative(c.side.getClockWise(),(n-2)*2).above();
    }
    private static void solve(ClientGameTestContext ctx,TestSingleplayerContext w) {
        for (var c:Court.values()) {
            var front=CENTER.relative(c.side,12);
            tp(w,front.getX()+.5,65,front.getZ()+.5,c.side.toYRot(),14);
            ctx.waitTicks(9);
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var s=Hours.score(p);
                check(use(p,key(c,2),true) && Hours.score(p).equals(s),"Listen without changing the answer");
                if (c==Court.UNWOUND) {
                    check(use(p,key(c,3),false) && !Hours.score(p).done(c),"Reject premature seal");
                    int goal=Hours.target(p.getUUID());
                    for (int i=0;i<goal/4;i++) check(use(p,key(c,2),false),"Turn four");
                    for (int i=0;i<goal%4;i++) check(use(p,key(c,1),false),"Turn one");
                } else {
                    int[] a=Hours.melody(p.getUUID(),c);
                    check(use(p,key(c,a[0]%3+1),false) && Hours.score(p).count(c)==0,"Wrong key resets only this phrase");
                    for (int i=0;i<2;i++) check(use(p,key(c,a[i]),false),"Phrase step");
                }
            });
            ctx.waitTicks(9);
            ctx.runOnClient(mc->check(Hours.score(mc.player).hour()>0 || Hours.score(mc.player).count(c)==2,"Private score sync"));
            ctx.takeScreenshot("hour_"+c.name().toLowerCase(Locale.ROOT)+"_clue");
            w.getServer().runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                if (c==Court.UNWOUND)
                    for (int i=0;i<36;i++) if (p.getInventory().getItem(i).isEmpty())
                        p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
                int last=c==Court.UNWOUND?3:Hours.melody(p.getUUID(),c)[2];
                check(use(p,key(c,last),false) && Hours.score(p).done(c),"Solve "+c);
                use(p,key(c,last),false);
                if (c==Court.UNWOUND) {
                    check(Hours.score(p).owing()==12,"Full inventory saves both rewards");
                    for (int i=0;i<36;i++) if (p.getInventory().getItem(i).is(Items.STONE))
                        p.getInventory().setItem(i,ItemStack.EMPTY);
                    return;
                }
                check(p.getInventory().countItem(MeridianGameTests.item(c.id().substring(9)+"_box"))==1,"One box per keeper");
            });
            ctx.waitTicks(10);
        }
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        w.getServer().runCommand("execute as @a run meridian gifts");
        w.getServer().runCommand("execute as @a run meridian gifts");
        ctx.waitTicks(32);
        shot(ctx,w,"witness",208.5,65,16.5,0,-18);
        shot(ctx,w,"bow",207,66,9,184,-17);
        tp(w,208.5,65,27,0,14);
        ctx.waitTicks(6);
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(Hours.score(p).paid()==15 && p.getInventory().countItem(MeridianGameTests.item("thirteenth_box"))==1,"Final orrery");
            var ticket=MeridianVisits.record(p).trip();
            check(use(p,CENTER.south(13).above(),false) && !Hours.below(p.position()),"Return to market");
            check(ticket.equals(MeridianVisits.record(p).trip()),"No new ticket or clock");
        });
        tp(w,16.5,65,6.6,180,24);
        ctx.waitTicks(8);
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(use(p,DIAL,true) && Hours.below(p.position()),"Reopen completed hall");
        });
        ctx.waitTicks(28);
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(p.level().getEntitiesOfClass(HourKeeper.class,new AABB(176,48,-16,240,112,48)).size()==3,"No duplicate elves");
            var home=MeridianVisits.record(p).trip().orElseThrow().feet();
            check(MeridianGameTests.watch(p) && p.level()==server.overworld() && p.position().distanceToSqr(home)<.01,"Exact return from lower hall");
        });
        ctx.waitTicks(18);
    }
    private static void gifts(ClientGameTestContext ctx,TestSingleplayerContext w) {
        w.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying=true;
            p.onUpdateAbilities();
        });
        String[] boxes={"vesper","looking_glass","unwound","thirteenth"};
        String[] wall={"bell_lace","mirror_knot","royal_maze","open_eye"};
        String[] floor={"ember","lagoon","violet","eclipse"};
        w.getServer().runCommand("execute as @p at @s run meridian gifts");
        w.getServer().runCommand("fill -16 79 5 23 79 23 jugcraft:meridian_lapis_brick");
        w.getServer().runCommand("fill -16 79 15 23 91 15 jugcraft:meridian_enamel");
        w.getServer().runCommand("fill -16 80 15 23 80 15 jugcraft:meridian_brass_frame");
        w.getServer().runCommand("fill -16 85 15 23 85 15 jugcraft:meridian_brass_frame");
        w.getServer().runCommand("fill -1 80 12 8 80 12 jugcraft:meridian_fluted_column");
        w.getServer().runCommand("time set noon");
        for (int i=0;i<4;i++) {
            int x=i*2;
            for(int j=0;j<2;j++) {
                w.getServer().runCommand("setblock "+(x+j)+" 81 12 jugcraft:meridian_"+floor[i]+"_glass");
                w.getServer().runCommand("setblock "+(x+j)+" 81 13 jugcraft:meridian_"+wall[i]);
            }
            w.getServer().runCommand("setblock "+x+" 82 12 jugcraft:meridian_"+boxes[i]+"_box[facing=north]");
        }
        TabletopDrinkClientGameTests.photograph(ctx,w,3.6,82.4,9.05,3.6,82.36,12.6,"hour_gifts");
    }
}
