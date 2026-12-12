package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.view;
import static io.github.jimbozoomer.jugcraft.space.OrchardApiary.*;

/** Private client review of the generated orchard and a joinery display
 * assembled above it in this disposable world. Pause to see the pollen. */
public final class LunarApiaryReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            BlockPos c=host.computeOnServer(server->{
                var w=server.getLevel(Spaceflight.MOON);
                var p=server.getPlayerList().getPlayers().getFirst();
                var at=LunarGameTests.find(w,LunarDistricts.Kind.MILK).center();
                p.teleportTo(w,at.getX()+.5,at.getY()+2,at.getZ()+1.5,Set.of(),-90,0,true);
                return at;
            });
            ctx.waitTicks(40);
            view(ctx,world,c,3,1,2,-99,-2,"orchard");
            view(ctx,world,c,6,1,1,-90,-20,"hollow");
            view(ctx,world,c,-3.6,4.45,-22.7,-155,29,"tart");
            view(ctx,world,c,4,-1,-22,64,6,"shelves");
            host.runOnServer(server->{
                var w=server.getLevel(Spaceflight.MOON);
                var home=c.offset(8,3,1);
                for(var b:w.getEntitiesOfClass(Silverbee.class,new AABB(home).inflate(6)))b.discard();
                w.setBlockAndUpdate(home,w.getBlockState(home).setValue(COMB,2));
                Silverbee.launch(w,home,w.getBlockState(home));
            });
            ctx.waitFor(mc->!mc.level.getEntitiesOfClass(Silverbee.class,new AABB(c.offset(5,2,1)).inflate(1),
                    Silverbee::dusted).isEmpty(),400);
            ctx.waitTicks(4);
            host.runCommand("tick freeze");
            try {
                view(ctx,world,c,3.8,.97,1.75,-122,7,"silverbee_pollen");
                view(ctx,world,c,4,1.85,2.2,-140,31,"silverbee_wings");
            } finally {
                host.runCommand("tick unfreeze");
            }

            BlockPos display=c.above(110);
            host.runCommand("time set noon");
            host.runOnServer(server->{
                var w=server.getLevel(Spaceflight.MOON);
                for(int x=-11;x<=11;x++)for(int z=-2;z<=4;z++)
                    w.setBlockAndUpdate(display.offset(x,0,z),GuildDecor.CHALK.defaultBlockState());
                for(var tree:LunarTimber.values()){
                    int x=7*(tree.ordinal()-1);
                    for(int u=-3;u<=3;u++)for(int y=1;y<=3;y++)
                        w.setBlockAndUpdate(display.offset(x+u,y,-1),tree.planks.defaultBlockState());
                    var door=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                            io.github.jimbozoomer.jugcraft.Jugcraft.id(tree.id+"_door")).defaultBlockState()
                            .setValue(DoorBlock.FACING,Direction.SOUTH);
                    w.setBlockAndUpdate(display.offset(x,1,0),door);
                    w.setBlockAndUpdate(display.offset(x,2,0),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
                    w.setBlockAndUpdate(display.offset(x-2,1,0),tree.shelf.defaultBlockState());
                    w.setBlockAndUpdate(display.offset(x-1,1,0),tree.mapTable.defaultBlockState());
                    w.setBlockAndUpdate(display.offset(x-2,2,0),LunarMaterials.potted(tree.flower).defaultBlockState());
                    w.setBlockAndUpdate(display.offset(x+1,1,0),tree.workbench.defaultBlockState());
                    w.setBlockAndUpdate(display.offset(x+2,1,0),tree.log.defaultBlockState());
                    w.setBlockAndUpdate(display.offset(x+2,2,0),LunarMaterials.LAMP.defaultBlockState());
                }
                // Show the ten bay states without changing the test village's real batches.
                for(int x=0;x<10;x++){
                    var rack=Milkglass.RACK.defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH)
                            .setValue(Creamery.VIEW,x).setValue(AgingRack.LEFT,x>0).setValue(AgingRack.RIGHT,x<9);
                    w.setBlockAndUpdate(display.offset(x-10,0,9),GuildDecor.CHALK.defaultBlockState());
                    w.setBlock(display.offset(x-10,1,9),rack,net.minecraft.world.level.block.Block.UPDATE_CLIENTS|net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
                }
                for(int x=0;x<4;x++)w.setBlockAndUpdate(display.offset(4+x,1,3),HIVE.defaultBlockState()
                        .setValue(FACE,Direction.SOUTH).setValue(COMB,x));
            });
            for(var tree:LunarTimber.values())
                view(ctx,world,display,7*(tree.ordinal()-1),1.7,3.7,180,19,tree.id+"_joinery");
            view(ctx,world,display,5.5,1.2,6,180,22,"comb_stages");
            view(ctx,world,display,-5.5,1.8,15.5,180,11,"aging_bays");
            view(ctx,world,display,-2.2,1.4,12.2,168,15,"aging_close");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.runOnClient(mc->mc.player.connection.sendCommand("flightguide silverbees"));
            ctx.waitTicks(8);
            ctx.runOnClient(mc->{
                if(!mc.gui.screen().getNarrationMessage().getString().contains("Keep silverbees"))
                    throw new AssertionError("Orchard guide did not open");
            });
            ctx.takeScreenshot("orchard_guide");
            ctx.getInput().pressKey(InputConstants.KEY_I);
            ctx.waitTicks(4);
            ctx.takeScreenshot("orchard_contents");
            ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
        }
    }
}
