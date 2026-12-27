package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Items;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Private, disposable normal world. Stage the viewer, two breeding feeds and one ladder at the actual east rail. */
public final class GripHareReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world=ctx.worldBuilder().adjustSettings(settings->{
            for (var preset:settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.NORMAL)) settings.setWorldType(preset);
            settings.setSeed("42");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
        }).create()) {
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("difficulty normal");
            host.runCommand("gamemode creative @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var at=host.computeOnServer(server->{
                var w=server.getLevel(BELT);
                var c=DriftHarbor.center(w.getSeed(),BlockPos.ZERO);
                var a=DriftCrew.hareLedge(c,false).south(4);
                w.getChunkAt(a);
                check(w.getBlockState(a.below()).is(DriftBelt.DECK),"Missing sorting platform");
                var p=server.getPlayerList().getPlayers().getFirst();
                p.teleportTo(w,a.getX()+.5,a.getY(),a.getZ()+3.5,Set.of(),180,20,true);
                return a;
            });
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(120);
            var id=host.computeOnServer(server->{
                var w=server.getLevel(BELT);
                var hares=w.getEntitiesOfClass(GripHare.class,new AABB(at).inflate(19));
                check(hares.size()==2,"Missing breeding pair at the glasshouse, found "+hares.size());
                var a=hares.getFirst();
                var b=hares.getLast();
                hold(a,at,.0,0,20);
                hold(b,at,-.73,-1.45f,-24);
                // The camera fixture supplies the food, then uses normal breeding and the real follow-up actions.
                var p=server.getPlayerList().getPlayers().getFirst();
                a.setInLove(p);b.setInLove(p);
                a.spawnChildFromBreeding(w,b);
                var kit=w.getEntitiesOfClass(GripHare.class,new AABB(at).inflate(2),GripHare::isBaby).getFirst();
                check(kit.bredBy(p),"Missing breeder");
                hold(kit,at,-.75,.32f,-42);
                return new int[]{a.getId(),kit.getId()};
            });
            ctx.waitTicks(25);
            ctx.waitFor(mc->mc.level.getEntity(id[1]) instanceof GripHare child && child.isBaby(),100);
            camera(ctx,world,at,-.3,-.50,2.0,-.25,.43,-.15);
            shot(ctx,world,"family");
            camera(ctx,world,at,.30,-.62,1.22,.0,.30,0);
            shot(ctx,world,"paws");
            camera(ctx,world,at,.4,-.40,-2.3,0,.38,0);
            shot(ctx,world,"tuft");
            camera(ctx,world,at,0,0,2,0,.35,0);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BRUSH));
                ((GripHare)w.getEntity(id[0])).mobInteract(p,InteractionHand.MAIN_HAND);
                check(p.getInventory().countItem(DriftBelt.DOWN)==1,"Missing down");
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(DriftCrew.NEST));
                var kit=(GripHare)w.getEntity(id[1]);
                check(w.getBlockState(kit.blockPosition().below()).is(DriftBelt.DECK),"Kit off the deck");
                // The staged family is frozen for the camera. Restore ground contact on the solid deck.
                kit.setDeltaMovement(Vec3.ZERO);
                kit.setOnGround(true);
                var result=kit.mobInteract(p,InteractionHand.MAIN_HAND);
                check(GripNest.receipt(p.getMainHandItem())!=null,"No kit in the nest, "+result+
                        " age locked="+kit.isAgeLocked()+" effects="+kit.getActiveEffects());
                var occupied=p.getMainHandItem();
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND,occupied);
            });
            ctx.waitFor(mc->mc.level.getEntity(id[0]) instanceof GripHare hare && !hare.fleeced(),100);
            camera(ctx,world,at,-.7,-.44,1.8,0,.40,0);
            shot(ctx,world,"summer");
            host.runOnServer(server->{
                var w=server.getLevel(BELT);
                var rock=at.east(3).above(4);
                w.setBlockAndUpdate(rock,DriftBelt.SEAM.defaultBlockState());
                for(int i=1;i<=7;i++)
                    w.setBlockAndUpdate(rock.below(i),DriftBelt.LADDER.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.LadderBlock.FACING,Direction.EAST));
            });
            camera(ctx,world,at,6,.35,2.6,3,1.45,0);
            shot(ctx,world,"ladder");
            camera(ctx,world,at,4,2.5,7,0,.5,-1);
            shot(ctx,world,"rail");
        }
    }
    static void hold(GripHare hare,BlockPos at,double x,double z,float angle){
        hare.setNoAi(true);
        hare.snapTo(Vec3.atBottomCenterOf(at).add(x,0,z),angle,0);
        hare.setYHeadRot(angle);
        hare.setYBodyRot(angle);
    }
    static void shot(ClientGameTestContext ctx,TestSingleplayerContext world,String name){
        ctx.waitTicks(12);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("drift_hare_"+name);
    }
    private static void camera(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                               double x,double y,double z,double tx,double ty,double tz) {
        var origin=Vec3.atBottomCenterOf(c);
        var feet=origin.add(x,y,z);
        var target=origin.add(tx,ty,tz);
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.teleportTo(server.getLevel(BELT),feet.x,feet.y,feet.z,Set.of(),180,0,true);
            if (p.isCreative() || y>1) {
                p.getAbilities().mayfly=true;
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            }
        });
        ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(BELT)
                && mc.player.position().distanceToSqr(feet)<.09,200);
        ctx.waitTicks(3);
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,target));
    }
}
