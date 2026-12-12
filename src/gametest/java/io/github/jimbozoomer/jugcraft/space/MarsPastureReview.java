package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

/** Staged comparison in real pens. Keep the lens four blocks away and
 * move each subject through the same mark, with its real walking rig.
 * Clear close foreground clutter only in this disposable review world. */
public final class MarsPastureReview implements FabricClientGameTest {
    private static void lens(TestSingleplayerContext world,ServerLevel w,BlockPos q,double x,double y,double z,float yaw,float pitch){
        world.getServer().runOnServer(s->s.getPlayerList().getPlayers().getFirst().teleportTo(
                w,q.getX()+.5+x,q.getY()+y,q.getZ()+.5+z,Set.of(),yaw,pitch,true));
    }
    private static void pose(Mob a,double x,double y,double z,float yaw){
        a.setNoAi(true);
        a.snapTo(x,y,z,yaw,0);
        a.setYBodyRot(yaw);
        a.setYHeadRot(yaw);
        a.setDeltaMovement(Vec3.ZERO);
    }
    private static void portrait(ClientGameTestContext ctx,TestSingleplayerContext world,Mob a,BlockPos q,String id,boolean walk){
        var host=world.getServer();
        var w=(ServerLevel)a.level();
        host.runOnServer(s->{
            for(int x=-2;x<=2;x++)for(int z=-4;z<=1;z++){
                for(int y=0;y<3;y++)w.setBlockAndUpdate(q.offset(x,y,z),Blocks.AIR.defaultBlockState());
                w.setBlockAndUpdate(q.offset(x,-1,z),w.dimension().equals(Spaceflight.MOON)
                        ? LunarGrove.TURF.defaultBlockState() : Mars.PAVER.defaultBlockState());
            }
            for(var b:w.getEntitiesOfClass(Mob.class,new AABB(q).inflate(5)))if(b!=a)
                pose(b,q.getX()+7,q.getY(),q.getZ()+2,0);
        });
        lens(world,w,q,0,0,-4,0,11);
        ctx.waitTicks(32);
        world.getConnection().waitForChunksRender();
        for(boolean side:new boolean[]{false,true}){
            float angle=side?-90:180;
            String key=id+(side?"_side":"_front");
            host.runOnServer(s->pose(a,q.getX()+.5,q.getY(),q.getZ()+.5,angle));
            ctx.waitTicks(28);
            ctx.takeScreenshot(key);
            if(!walk)continue;
            host.runOnServer(s->pose(a,q.getX()+.5-(side?1:0),q.getY(),q.getZ()+.5+(side?0:1),angle));
            ctx.waitTicks(18);
            for(int tick=0;tick<12;tick++){
                host.runOnServer(s->a.move(MoverType.SELF,new Vec3(side?.1:0,0,side?0:-.1)));
                ctx.waitTicks(1);
            }
            ctx.takeScreenshot(key+"_stride");
        }
    }
    private static <T extends Mob> T animal(TestSingleplayerContext world,ServerLevel w,BlockPos c,Class<T> type,
                                              java.util.function.Predicate<T> select){
        return world.getServer().computeOnServer(s->w.getEntitiesOfClass(type,new AABB(c).inflate(65)).stream()
                .filter(select).findFirst().orElseThrow(()->new AssertionError("Missing "+type)));
    }
    private static void freight(TestSingleplayerContext world,Sailback a,int slots){
        world.getServer().runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            p.teleportTo(a.getX(),a.getY(),a.getZ()-2);
            if(!a.packed()){
                MarsCutGameTests.use(p,a,new ItemStack(MirrorBasin.FRUIT),false);
                MarsCutGameTests.use(p,a,new ItemStack(Items.CHEST),false);
            }
            MarsCutGameTests.use(p,a,ItemStack.EMPTY,false);
            var bag=p.containerMenu.getSlot(0).container;
            if(bag.getContainerSize()!=27)throw new AssertionError("Basket menu");
            for(int i=0;i<slots;i++)bag.setItem(i,new ItemStack(Items.APPLE,64));
            p.closeContainer();
            if(a.cargoLevel()!=(slots==0?0:slots<14?1:2))throw new AssertionError("Visible cargo");
        });
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode creative @p");
            var milk=LunarReview.enter(world,LunarDistricts.Kind.MILK);
            ctx.waitTicks(90);
            var moon=host.computeOnServer(s->s.getLevel(Spaceflight.MOON));
            portrait(ctx,world,animal(world,moon,milk,MoonCow.class,a->!a.isBaby()),milk.offset(6,1,18),"cow",true);
            var mars=host.computeOnServer(s->s.getLevel(Spaceflight.MARS));
            var town=host.computeOnServer(s->MarsPyramidGameTests.town(mars,0,3));
            lens(world,mars,town,21,1,16,0,12);
            ctx.waitTicks(90);
            portrait(ctx,world,animal(world,mars,town,CanalChicken.class,a->a.blue()&&!a.isBaby()),
                    town.offset(22,1,18),"hen",true);
            var cut=host.computeOnServer(s->MarsDestination.CUT.find(mars,BlockPos.ZERO,null));
            var mark=cut.offset(29,1,13);
            lens(world,mars,mark,0,0,-4,0,11);
            ctx.waitTicks(90);
            for(boolean pale:new boolean[]{false,true}){
                var a=animal(world,mars,cut,Sailback.class,b->b.pale()==pale);
                String coat=pale?"salt":"red";
                portrait(ctx,world,a,mark,coat,true);
                for(int n:new int[]{0,1,27}){
                    freight(world,a,n);
                    portrait(ctx,world,a,mark,coat+n,n==27);
                }
            }
            host.runOnServer(s->{
                for(var a:mars.getEntitiesOfClass(Sailback.class,new AABB(mark).inflate(3)))
                    pose(a,mark.getX()+6,mark.getY(),mark.getZ(),0);
                for(int x=-2;x<=1;x++)for(int row=0;row<2;row++){
                    var pos=mark.offset(x,0,row*2);
                    mars.setBlockAndUpdate(pos,(row==0?GlassCut.KILN:LunarTimber.local(LunarDistricts.Kind.GATE).planks).defaultBlockState());
                    mars.setBlockAndUpdate(pos.above(),DateSquares.MAT.defaultBlockState().setValue(DateSquares.LEFT,x+3));
                }
                var p=s.getPlayerList().getPlayers().getFirst();
                p.getInventory().setItem(0,new ItemStack(DateSquares.PIECE));
                p.getInventory().setItem(1,new ItemStack(DateSquares.MAT));
                p.getInventory().setItem(2,new ItemStack(Milkglass.TOAST));
                p.getInventory().setItem(3,new ItemStack(Milkglass.CLOUD));
            });
            host.runCommand("gamemode spectator @p");
            lens(world,mars,mark,-.5,3.2,-1.2,0,59);
            ctx.waitTicks(35);
            ctx.takeScreenshot("servings");
            for(int row=0;row<2;row++){
                lens(world,mars,mark,-2.12,.66,row*2-.55,-10,67);
                ctx.waitTicks(20);
                ctx.takeScreenshot("last_"+row);
            }
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode creative @p");
            ctx.waitTicks(18);
            ctx.takeScreenshot("icons");
        }
    }
}
