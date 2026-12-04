package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import io.github.jimbozoomer.jugcraft.menagerie.AuroraHart;
import io.github.jimbozoomer.jugcraft.pets.PetRoster;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AuroraHartClientTests implements FabricClientGameTest {
    private static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    private static boolean call(ServerPlayer p,BlockPos pos) {
        return p.getMainHandItem().getItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false))).consumesAction();
    }

    @Override public void runTest(ClientGameTestContext c) {
        var camera=c.computeOnClient(mc->mc.options.getCameraType());
        boolean hidden=c.computeOnClient(mc->mc.gui.hud.isHidden());
        try (var world=c.worldBuilder().create()) {
            var host=world.getServer();
            host.runCommand("gamerule minecraft:spawn_mobs false");
            host.runCommand("time set 1000");
            host.runCommand("weather clear");
            host.runCommand("fill -24 210 -24 24 210 24 snow_block");
            host.runCommand("tp @p -4.5 211 4.5 -128 5");
            host.runCommand("gamemode survival @a");
            int id=host.computeOnServer(s->{
                var w=s.overworld();
                var p=s.getPlayerList().getPlayers().getFirst();
                var ground=new BlockPos(0,210,0);
                var bridle=new ItemStack(Krampus.item("aurora_bridle"));
                p.setItemInHand(InteractionHand.MAIN_HAND,bridle);
                var roof=new BlockPos(0,w.getMaxY(),0);
                w.setBlockAndUpdate(roof,Blocks.STONE.defaultBlockState());
                check(!call(p,roof) && bridle.getCount()==1,"World ceiling must preserve the bridle");
                w.setBlockAndUpdate(roof,Blocks.AIR.defaultBlockState());
                w.setBlockAndUpdate(ground.above(2),Blocks.STONE.defaultBlockState());
                check(!call(p,ground) && bridle.getCount()==1,"Low ceiling must preserve the bridle");
                w.setBlockAndUpdate(ground.above(2),Blocks.AIR.defaultBlockState());
                w.setBlockAndUpdate(ground.above(),Blocks.SNOW.defaultBlockState());
                check(call(p,ground.above()) && bridle.isEmpty(),"Spend one bridle on snow");
                var hart=w.getEntitiesOfClass(AuroraHart.class,p.getBoundingBox().inflate(12),e->true).getFirst();
                hart.setNoAi(true);
                hart.snapTo(hart.position(),0,0);
                hart.setYBodyRot(0);
                hart.setYHeadRot(0);
                check(hart.ownedBy(p) && hart.saddled() && !hart.canFallInLove(),"Bound adult mount");
                hart.setHealth(40);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GOLDEN_CARROT));
                hart.mobInteract(p,InteractionHand.MAIN_HAND);
                check(hart.getHealth()==52 && p.getMainHandItem().isEmpty(),"Golden carrot heals");
                return hart.getId();
            });
            c.runOnClient(mc->{if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();});
            c.waitFor(mc->mc.level.getEntity(id) instanceof AuroraHart a && a.saddled());
            world.getConnection().waitForChunksRender();
            c.waitTicks(32);
            WinterPreview.capture(c,"aurora_hart");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var hart=(AuroraHart)s.overworld().getEntity(id);
                check(PetRoster.get(s).entries.containsKey(hart.getUUID()),"Enrolled in the player's journal");
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.CHEST));
                hart.mobInteract(p,InteractionHand.MAIN_HAND);
                check(hart.chested(),"Fitted cargo");
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.teleportTo(-1,211,1);
                hart.setNoAi(false);
                hart.mobInteract(p,InteractionHand.MAIN_HAND);
            });
            c.waitFor(mc->mc.player.getVehicle() instanceof AuroraHart a && a.getId()==id);
            c.runOnClient(mc->{
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.player.setXRot(-9);
                mc.player.setYRot(20);
            });
            var origin=c.computeOnClient(mc->mc.player.getVehicle().position());
            c.getInput().holdKey(o->o.keyUp);
            c.waitFor(mc->mc.player.getVehicle() instanceof AuroraHart a && a.position().distanceToSqr(origin)>4);
            c.getInput().releaseKey(o->o.keyUp);
            c.waitTicks(12);
            WinterPreview.capture(c,"aurora_rider");
            c.getInput().holdKey(o->o.keyShift);
            c.waitFor(mc->!mc.player.isPassenger());
        } finally {
            c.getInput().releaseKey(o->o.keyUp);
            c.getInput().releaseKey(o->o.keyShift);
            c.runOnClient(mc->{
                mc.options.setCameraType(camera);
                if (mc.gui.hud.isHidden()!=hidden) mc.gui.hud.toggle();
            });
        }
    }
}
