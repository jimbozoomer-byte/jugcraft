package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;
import static io.github.jimbozoomer.jugcraft.space.PostFixture.*;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.camera;

/** A late obstruction leaves one named parcel. Remove it and send again. */
public final class MarsPostReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_weather false");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->MarsDestination.CUT.find(s.getLevel(Spaceflight.MARS),BlockPos.ZERO,null));
            var a=c.offset(24,10,0);
            var b=a.west(22);
            var obstacle=a.west(5).above();
            camera(world,a,0,0,2,180,0);
            ctx.waitTicks(70);
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                for(int i=0;i<=22;i++)w.removeBlock(a.west(i).above(),false);
                for(var q:new BlockPos[]{a,b}){
                    for(int i=1;i<=4;i++)w.setBlockAndUpdate(q.below(i),GlassCut.RIB.defaultBlockState());
                    w.setBlockAndUpdate(q,SKY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                            q.equals(a) ? Direction.WEST : Direction.EAST));
                    for(int z=1;z<=3;z++)w.setBlockAndUpdate(q.south(z).below(),Mars.SUN.defaultBlockState());
                }
                var p=s.getPlayerList().getPlayers().getFirst();
                move(p,w,a,0,0,2,180,24);
                pack(p,a);
                send(p,a);
                w.setBlockAndUpdate(obstacle,Blocks.GLASS.defaultBlockState());
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            ctx.waitTicks(46);
            camera(world,a,-1.65,.46,1.2,-126,36);
            ctx.waitTicks(12);
            ctx.takeScreenshot("letter");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                var box=locker(w,a);
                check(!box.busy(w) && ItemStack.matches(box.stack,fruit()) && locker(w,b).stack.isEmpty(),"Safe interruption");
                w.removeBlock(obstacle,false);
                move(p,w,a,0,0,2,180,24);
                send(p,a);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            camera(world,a,-9,.35,2.15,180,12);
            ctx.waitTicks(41);
            ctx.takeScreenshot("approach");
            ctx.waitTicks(9);
            ctx.takeScreenshot("flying");
            ctx.waitTicks(9);
            ctx.takeScreenshot("leaving");
            camera(world,b,1,.8,1.9,151,39);
            ctx.waitTicks(110);
            ctx.takeScreenshot("arrival");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                check(locker(w,a).stack.isEmpty() && ItemStack.matches(locker(w,b).stack,fruit()),"Named parcel delivered");
                check(w.getBlockState(b).getValue(MAIL)==2,"Arrival lamp");
                move(p,w,b,0,0,2,180,24);
                use(p,b,false);
                check(p.getInventory().countItem(LunarTimber.PEAR.harvest)==12 && locker(w,b).stack.isEmpty(),"Single collection");
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                for(int x=-2;x<=2;x++)for(int z=-1;z<=1;z++)
                    w.setBlockAndUpdate(b.offset(x,0,z+4),GlassCut.KILN.defaultBlockState());
                for(int x=-1;x<=1;x++)w.setBlockAndUpdate(b.offset(x,1,4),DateSquares.MAT.defaultBlockState()
                        .setValue(DateSquares.LEFT,4-(x+1)));
                System.out.println("[mail] Flight obstruction, safe retry and named delivery passed");
            });
            camera(world,b,-.48,.87,5.24,-159,49);
            ctx.waitTicks(18);
            ctx.takeScreenshot("lunch");
        }
    }
}
