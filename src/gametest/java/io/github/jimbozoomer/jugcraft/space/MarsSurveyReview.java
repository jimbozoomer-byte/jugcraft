package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static io.github.jimbozoomer.jugcraft.space.PostFixture.check;

public final class MarsSurveyReview implements FabricClientGameTest {
    private static void click(ClientGameTestContext ctx,int y){
        var delta=ctx.computeOnClient(mc->{
            var screen=mc.gui.screen();
            double scale=mc.getWindow().getGuiScale();
            return new double[]{((screen.width-302)/2+225)*scale-mc.mouseHandler.xpos(),
                    ((screen.height-208)/2+y)*scale-mc.mouseHandler.ypos()};
        });
        ctx.getInput().moveCursor(delta[0],delta[1]);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(4);
    }
    private static void read(ClientGameTestContext ctx){
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitFor(mc->mc.gui.screen()!=null && mc.gui.screen().getTitle().getString().contains("Cydonia"),140);
        ctx.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            var window=new BlockPos(310,101,310);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=s.getLevel(ORBIT);
                w.setBlockAndUpdate(window,WINDOW.defaultBlockState());
                w.setBlockAndUpdate(window.south(2).below(2),HULL.defaultBlockState());
                p.teleportTo(w,310.5,100,312.5,Set.of(),180,0,true);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.SPYGLASS));
            });
            ctx.waitTicks(55);
            world.getConnection().waitForChunksRender();
            ctx.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(window),120);
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            ctx.waitTicks(105);
            read(ctx);
            ctx.takeScreenshot("sunset");
            click(ctx,112);
            ctx.takeScreenshot("noon");
            click(ctx,90);
            click(ctx,160);
            ctx.takeScreenshot("eye");
            click(ctx,187);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.level().removeBlock(window,false);
                p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RiverMarket.CHARTS[0]));
            });
            ctx.waitTicks(12);
            read(ctx);
            ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
            ctx.waitTicks(8);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=s.getLevel(MARS);
                var c=RiverMarket.find(CanalSites.of(w),w.getSeed(),BlockPos.ZERO,0);
                var pin=p.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY)
                        .copyTag().getLong("martian_plaza").orElseThrow();
                check(c.asLong()==pin,"Orbit chart pins the same Water Stair");
                var eye=FaceMesa.eye(c);
                check(w.getBlockState(eye).is(SunsetGlass.EYE),"Find the eye at the advertised address");
                var relief=new OrbitalSurvey.Relief();
                int checked=0;
                for(int z=0;z<64;z++)for(int x=0;x<64;x++){
                    int y=relief.height(x,z);
                    if(y==0)continue;
                    var q=new OrbitalSurvey(c).center().offset(x-32,y,z-32);
                    check(!w.isEmptyBlock(q) && w.isEmptyBlock(q.above()),"Surface of relief at "+q);
                    checked++;
                }
                check(checked>400,"Survey coverage");
                System.out.println("[survey] Two openings, same destination, "+checked+" matching relief columns");
            });
        }
    }
}
