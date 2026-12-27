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
import static io.github.jimbozoomer.jugcraft.space.InvertedChoir.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Private, disposable normal world. Only the two display samples are staged. */
public final class InvertedChoirReview implements FabricClientGameTest {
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
            var c=host.computeOnServer(server->{
                var w=server.getLevel(MOON);
                var gate=LunarGameTests.find(w,LunarDistricts.Kind.GATE);
                var heart=gate.center().north(InvertedPlan.NORTH);
                w.getChunkAt(heart);
                w.getChunkAt(heart.south(8));
                w.getChunkAt(heart.offset(-15,11,-1));
                check(authentic(w,heart),"Missing generated Choir at "+heart);
                check(w.getBlockState(heart.offset(-15,11,-1)).is(FOUNDRY),"Missing service loft");
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
                LunarGateGameTests.stand(p,w,heart.offset(13,1,35));
                return heart;
            });
            ctx.waitTicks(80);
            view(ctx,world,c,13,1,35,13,2.8,17,"threshold");
            view(ctx,world,c,11,1,15,-5,5,0,"gallery");
            view(ctx,world,c,0,1,14.5,0,5,-5,"aisle");
            view(ctx,world,c,-2,4,4,10,10,-8,"skyline");
            view(ctx,world,c,-4,5,4,-16,8,-1,"belfry");
            view(ctx,world,c,-13.8,11,.9,-15,11.55,-1,"foundry");
            use(ctx,c.offset(-15,11,-1),false);
            ctx.waitFor(mc->mc.player.getInventory().countItem(TONE.asItem())==1,120);
            view(ctx,world,c,7,11,9,0,.5,0,"arena");

            // The bandstand lights the glass and stone from behind. Keep the arena untouched.
            host.runOnServer(server->{
                var w=server.getLevel(MOON);
                check(w.setBlockAndUpdate(c.offset(0,1,-16),SKYLINE.defaultBlockState()
                        .setValue(StationFittings.FACE,Direction.SOUTH)),"Place the skyline");
                check(w.setBlockAndUpdate(c.offset(2,1,-16),TONE.defaultBlockState()),"Place the stone");
            });
            view(ctx,world,c,2.2,1,-13.95,1,1.46,-16,"displays");

            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
                p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
                Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),Suit.CAPACITY);
                LunarGateGameTests.stand(p,p.level(),c.offset(0,1,6));
            });
            host.runCommand("gamemode survival @p");
            // The stone can land in our selected slot. Switch to an empty hand on both sides.
            int empty=ctx.computeOnClient(mc->{
                for (int i=0;i<9;i++) if (mc.player.getInventory().getItem(i).isEmpty()) return i;
                throw new AssertionError("No free hotbar slot at the rostrum");
            });
            ctx.getInput().pressKey(options->options.keyHotbarSlots[empty]);
            ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty() && !mc.player.isCreative()
                    && mc.player.blockPosition().equals(c.offset(0,1,6)),120);
            use(ctx,c.south(8),true);
            var arena=new AABB(c).inflate(10);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(BellBelow.class,arena).size()==1,200);
            int id=ctx.computeOnClient(mc->mc.level.getEntitiesOfClass(BellBelow.class,arena).getFirst().getId());
            view(ctx,world,c,5,1,6.7,0,4.45,0,"conductor");
            // Watch a full cue from the safe outer ring. Follow the same actor into recovery.
            pose(ctx,id,BellBelow.Phase.INNER,"stroke");
            pose(ctx,id,BellBelow.Phase.OPEN,"recovery");
            camera(ctx,world,c,.65,4.8,3.75,0,6.45,1);
            pose(ctx,id,BellBelow.Phase.OUTER,"mask");
            pose(ctx,id,BellBelow.Phase.OPEN,"eyes");
        }
    }

    private static void use(ClientGameTestContext ctx,BlockPos at,boolean sneak) {
        if (sneak) {
            ctx.getInput().holdKey(options->options.keyShift);
            ctx.waitFor(mc->mc.player.isCrouching(),120);
            ctx.waitTicks(6);
        }
        var aim=Vec3.atCenterOf(at).add(0,sneak ? .48 : 0,0);
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,aim));
        ctx.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(at),120);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(6);
        if (sneak) ctx.getInput().releaseKey(options->options.keyShift);
    }

    private static void pose(ClientGameTestContext ctx,int id,BellBelow.Phase phase,String name) {
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell && bell.phase()==phase
                && bell.progress(0f)>=.4f,200);
        ctx.takeScreenshot("lunar_inverted_"+name);
    }

    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,double tx,double ty,double tz,String name) {
        camera(ctx,world,c,x,y,z,tx,ty,tz);
        LunarReview.shot(ctx,world,"inverted_"+name);
    }

    private static void camera(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                               double x,double y,double z,double tx,double ty,double tz) {
        var origin=Vec3.atBottomCenterOf(c);
        var feet=origin.add(x,y,z);
        var target=origin.add(tx,ty,tz);
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.teleportTo(server.getLevel(MOON),feet.x,feet.y,feet.z,Set.of(),180,0,true);
            // The elevated close-up also needs a stationary camera while the fight stays live.
            if (p.isCreative() || y>1) {
                p.getAbilities().mayfly=true;
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            }
        });
        ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(MOON)
                && mc.player.position().distanceToSqr(feet)<.09,200);
        ctx.waitTicks(3);
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,target));
    }
}
