package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.space.*;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static net.minecraft.world.InteractionHand.*;

/** Real card item use, inventory sync and HUD layout on foot and from the pilot seat. */
public final class BerthBearingReview implements FabricClientGameTest {
    private static void pad(ServerLevel w,BlockPos at) {
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            boolean edge=Math.abs(x)==3 || Math.abs(z)==3;
            var tile=!edge ? StationFittings.DECK : (x+z)%3==0 ? LAMP : StationFittings.BAND;
            w.setBlockAndUpdate(at.offset(x,0,z),tile.defaultBlockState());
        }
        w.setBlockAndUpdate(at,PAD.defaultBlockState());
    }

    private static void bind(ServerPlayer p,InteractionHand hand,BlockPos at,String name){
        p.setItemInHand(hand,new ItemStack(CARD));
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(at.above()),Direction.UP,at,false);
        CARD.useOn(new UseOnContext(p,hand,hit));
        var card=p.getItemInHand(hand);
        if(BerthCard.read(card)==null)throw new AssertionError("Unbound card at "+at);
        card.set(DataComponents.CUSTOM_NAME,Component.literal(name));
        p.inventoryMenu.sendAllDataToRemote();
    }

    private static void photo(ClientGameTestContext ctx,String label){
        ctx.runOnClient(mc->{
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(false);
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("berth_"+label);
    }

    @Override public void runTest(ClientGameTestContext ctx){
        // Client reviews share one HUD across their separate test worlds.
        boolean hidden=ctx.computeOnClient(mc->mc.gui.hud.isHidden());
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.NORMAL))settings.setWorldType(preset);
            settings.setSeed("42");
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            ctx.runOnClient(mc->{
                mc.gui.setScreen(null);
                if(mc.gui.hud.isHidden())mc.gui.hud.toggle();
            });
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var at=p.blockPosition().atY(175);
                pad(p.level(),at);
                p.teleportTo(p.level(),at.getX()+.5,176,at.getZ()-2.5,Set.of(),0,26,true);
                bind(p,MAIN_HAND,at,"Highland Landing");
            });
            ctx.waitFor(mc->mc.player!=null && mc.player.getMainHandItem().is(CARD)
                    && FlightHud.guideTop()>27,200);
            photo(ctx,"home");
            var at=new BlockPos(8,99,24);
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var orbit=Objects.requireNonNull(server.getLevel(ORBIT));
                pad(orbit,at);
                pad(orbit,new BlockPos(1,95,6));
                p.teleportTo(orbit,1.5,96,6.5,Set.of(),0,-7,true);
            });
            ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(ORBIT)
                    && FlightHud.guideTop()>37,400);
            world.getConnection().waitForChunksRender();
            int baseline=ctx.computeOnClient(mc->FlightHud.guideTop());
            host.runOnServer(server->bind(server.getPlayerList().getPlayers().getFirst(),OFF_HAND,at,
                    "Bluebell Ranch and Lunar Cheese Cooperative"));
            ctx.waitFor(mc->mc.player.getOffhandItem().is(CARD) && FlightHud.guideTop()>baseline,160);
            photo(ctx,"walk");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var ship=Objects.requireNonNull(LANDER.create(p.level(),EntitySpawnReason.SPAWN_ITEM_USE));
                ship.snapTo(8.5,105,9.5,0,0);
                if(!p.level().addFreshEntity(ship))throw new AssertionError("Missing lander");
                ship.interact(p,MAIN_HAND,Vec3.ZERO);
                if(ship.pilot()!=p)throw new AssertionError("Missing pilot");
            });
            ctx.waitFor(mc->mc.player.getVehicle() instanceof Lander && FlightHud.guideTop()>baseline,160);
            photo(ctx,"helm");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
                p.inventoryMenu.sendAllDataToRemote();
            });
            ctx.waitFor(mc->mc.player.getOffhandItem().isEmpty() && FlightHud.guideTop()<=baseline+13,160);
            photo(ctx,"stowed");
        }finally{
            ctx.runOnClient(mc->{
                if(mc.gui.hud.isHidden()!=hidden)mc.gui.hud.toggle();
            });
        }
    }
}
