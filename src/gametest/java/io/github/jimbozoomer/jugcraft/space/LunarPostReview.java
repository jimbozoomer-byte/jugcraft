package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;
import static io.github.jimbozoomer.jugcraft.space.BellmarketPlan.*;
import static io.github.jimbozoomer.jugcraft.space.PostFixture.*;

/** Exercise an actual generated shed with a connected player. */
public final class LunarPostReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->{
                var w=s.getLevel(Spaceflight.MOON);
                var center=LunarDistricts.of(w).site(w.getSeed(),0,0).center();
                var p=s.getPlayerList().getPlayers().getFirst();
                io.github.jimbozoomer.jugcraft.test.WayfarerReview.dress(p);
                move(p,w,center,13,2,2,-132,9);
                return center;
            });
            ctx.waitTicks(50);
            world.getConnection().waitForChunksRender();
            ctx.takeScreenshot("shed");
            host.runOnServer(s->move(s.getPlayerList().getPlayers().getFirst(),s.getLevel(Spaceflight.MOON),c,17,2,3,-171,9));
            ctx.waitTicks(20);
            ctx.takeScreenshot("boathouse");
            var a=c.offset(SHED);
            var b=c.offset(QUAY);
            var obstruction=c.offset(13,-1,-3);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                move(p,w,a,0,0,1,180,20);
                var route=PostBoat.find(w,locker(w,a));
                check(route!=null && route.end()==locker(w,b) && route.points().contains(obstruction),"Navigable slip");
                System.out.println("[mail] generated route spans "+route.points().size()+" water blocks");
                pack(p,a);
                send(p,a);
                w.setBlockAndUpdate(obstruction,Blocks.DIAMOND_BLOCK.defaultBlockState());
            });
            ctx.waitTicks(110);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                var box=locker(w,a);
                check(!box.busy(w) && ItemStack.matches(box.stack,fruit()) && locker(w,b).stack.isEmpty(),"Interrupted delivery retained");
                check(w.getBlockState(obstruction).is(Blocks.DIAMOND_BLOCK),"Player block intact");
                w.setBlockAndUpdate(obstruction,Blocks.WATER.defaultBlockState());
                send(p,a);
                // Recall immediately. An older hull must never take the next parcel.
                use(p,a,true);
                check(p.getInventory().countItem(LunarTimber.PEAR.harvest)==12 && box.stack.isEmpty(),"Recall once");
                for(int i=0;i<36;i++)if(ItemStack.matches(p.getInventory().getItem(i),fruit())){
                    var stack=p.getInventory().removeItemNoUpdate(i);
                    p.setItemInHand(InteractionHand.MAIN_HAND,stack);
                    break;
                }
                use(p,a,false);
                send(p,a);
                p.teleportTo(w,c.getX()+15.5,c.getY()+1,c.getZ()-1.5,Set.of(),-108,40,true);
            });
            ctx.waitTicks(20);
            ctx.takeScreenshot("departure");
            ctx.waitTicks(18);
            ctx.takeScreenshot("slip");
            ctx.waitTicks(80);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.teleportTo(p.level(),b.getX()+.5,b.getY(),b.getZ()-2.5,Set.of(),0,27,true);
            });
            ctx.waitTicks(245);
            ctx.takeScreenshot("delivered");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                check(locker(w,a).stack.isEmpty() && ItemStack.matches(locker(w,b).stack,fruit()),"Named stack at destination");
                check(w.getBlockState(b).getValue(MAIL)==2 && w.getBlockState(a).getValue(MAIL)==0,"Delivery signals");
                use(p,b,false);
                var inv=p.getInventory();
                check(inv.countItem(LunarTimber.PEAR.harvest)==12 && locker(w,b).stack.isEmpty(),
                        "Collect once. Inventory "+inv.countItem(LunarTimber.PEAR.harvest)+" locker "+locker(w,b).stack+" held "+p.getMainHandItem());
                // Collection may put the pears straight into the selected slot.
                if(!p.getMainHandItem().isEmpty()){
                    int slot=inv.getFreeSlot();
                    check(slot>=0,"Free slot for collected fruit");
                    inv.setItem(slot,p.getMainHandItem().copyAndClear());
                }
                use(p,b,false);
                check(inv.countItem(LunarTimber.PEAR.harvest)==12 && locker(w,b).stack.isEmpty(),"No duplicate on empty use");
                System.out.println("[mail] obstruction, recall, relaunch, named delivery and collection passed");
            });
        }
    }
}
