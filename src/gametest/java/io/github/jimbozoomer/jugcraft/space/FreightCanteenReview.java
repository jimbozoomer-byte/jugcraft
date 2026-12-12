package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;

public final class FreightCanteenReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            var c=enter(world,LunarDistricts.Kind.GATE);
            ctx.waitTicks(35);
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            view(ctx,world,c,1,4.4,10,48,13,"freight_yard_street");
            view(ctx,world,c,-3.7,1.5,17.4,107,12,"freight_canteen");
            view(ctx,world,c,-5.85,1.1,16.35,99,24,"freight_griddle");
            view(ctx,world,c,-6.2,1.9,15.1,94,35,"saffron_braid");
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();var at=c.offset(-8,1,16);
                p.setGameMode(GameType.SURVIVAL);
                LunarGateGameTests.stand(p,p.level(),at.east());
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MoonDairy.CURD));
                p.getInventory().add(new ItemStack(LunarTimber.SPIRE.flower));
                ChoirGameTests.use(p,at);
                if(p.getInventory().countItem(FreightCanteen.BRAID.asItem())!=1)
                    throw new AssertionError("The yard cook must serve the visitor one braid");
            });
        }
    }
}
