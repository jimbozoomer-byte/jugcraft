package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Private, disposable normal world. Only the camera is staged. Both journeys use the generated stops. */
public final class ConvoyReview implements FabricClientGameTest {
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
                var site=LunarDistricts.of(w).site(w.getSeed(),0,0);
                var port=ConvoyPlan.center(site);
                var p=server.getPlayerList().getPlayers().getFirst();
                var deck=port.north(32);
                w.getChunkAt(deck);
                w.getChunkAt(port);
                check(w.getBlockState(port).is(Convoy.PORT),"Missing public dock");
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
                p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
                p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
                p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
                Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),Suit.CAPACITY);
                p.teleportTo(w,deck.getX()+.5,deck.getY()+1,deck.getZ()+1.5,Set.of(),180,40,true);
                return port;
            });
            world.getConnection().waitForChunksRender();
            ctx.waitTicks(30);
            host.runCommand("gamemode survival @p");
            ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty() && !mc.player.isCreative(),120);
            use(ctx,c.north(32),true);
            ctx.waitFor(mc->mc.player.blockPosition().closerThan(c,3),140);
            shot(ctx,world,"port");
            use(ctx,c.offset(0,2,-4),false);
            check(host.computeOnServer(s->(Convoy.done(s.getPlayerList().getPlayers().getFirst(),c)&Convoy.LEAD)!=0),
                    "Read the invoice with a real click");
            host.runCommand("gamemode creative @p");
            ctx.waitTicks(35);
            camera(ctx,world,c,29,30,51,0,2,4);
            shot(ctx,world,"fleet");
            camera(ctx,world,c,-10,20,40,0,1,16);
            shot(ctx,world,"barge");
            camera(ctx,world,c,-5.9,1,0,-9,2,0);
            shot(ctx,world,"marn");
            camera(ctx,world,c,6.8,1,.23,9,1.71,0);
            shot(ctx,world,"grey");
            camera(ctx,world,c,16,1,.35,19,1.98,0);
            shot(ctx,world,"breakfast");
            camera(ctx,world,c,-16,1,.35,-19,1.87,0);
            shot(ctx,world,"wreck");
            camera(ctx,world,c,0,1,29,0,2,34);
            shot(ctx,world,"captives");
            var pen=new AABB(c.south(34)).inflate(5);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(ConvoyCrew.class,pen).size()==2,120);
            camera(ctx,world,c,0,1,15,0,.5,16);
            host.runCommand("gamemode survival @p");
            ctx.waitFor(mc->!mc.player.isCreative(),120);
            use(ctx,c.south(16),true);
            var arena=new AABB(c.south(25)).inflate(10);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(DracoJailer.class,arena).size()==1,100);
            camera(ctx,world,c,1,1,19.75,0,2.2,25);
            ctx.waitFor(mc->!mc.level.getEntitiesOfClass(DracoJailer.class,arena,
                    j->j.windup(0)>.68f).isEmpty(),120);
            ctx.takeScreenshot("convoy_jailer");
            camera(ctx,world,c,-1,1,16,0,1,16);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(DracoJailer.class,arena).isEmpty(),180);
            host.runOnServer(s->s.getPlayerList().getPlayers().getFirst().setItemInHand(
                    net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(MoonDairy.CURD,4)));
            ctx.waitFor(mc->mc.player.getMainHandItem().is(MoonDairy.CURD.asItem()),80);
            use(ctx,c.south(16),false);
            ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty(),120);
            camera(ctx,world,c,0,1,31,0,1.7,33);
            use(ctx,c.offset(0,1,33),false);
            camera(ctx,world,c,0,1,28,0,2,34);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(ConvoyCrew.class,pen).isEmpty(),140);
            shot(ctx,world,"cleared");
            camera(ctx,world,c,-16,1,.35,-19,1.87,0);
            var room=new AABB(c.west(19)).inflate(4);
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(ConvoyCrew.class,room).size()==2,140);
            shot(ctx,world,"home");
            camera(ctx,world,c,0,1,-1,0,2,-4);
            use(ctx,c.offset(0,2,-4),true);
            ctx.waitFor(mc->mc.player.getInventory().countItem(Convoy.MEMORY.asItem())==1,120);
            camera(ctx,world,c,0,1,-1,0,1,0);
            use(ctx,c,false);
            ctx.waitFor(mc->mc.player.blockPosition().closerThan(c.north(32),3),120);
            shot(ctx,world,"return");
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

    static void shot(ClientGameTestContext ctx,TestSingleplayerContext world,String name){
        ctx.waitTicks(12);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot("convoy_"+name);
    }
    private static void camera(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                               double x,double y,double z,double tx,double ty,double tz) {
        var origin=Vec3.atBottomCenterOf(c);
        var feet=origin.add(x,y,z);
        var target=origin.add(tx,ty,tz);
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.teleportTo(server.getLevel(MOON),feet.x,feet.y,feet.z,Set.of(),180,0,true);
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
