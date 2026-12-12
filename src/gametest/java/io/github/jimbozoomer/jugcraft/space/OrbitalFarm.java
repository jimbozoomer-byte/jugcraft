package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDairyVoyage.*;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Staged player-buildable hull. The herd, air, feed, hoppers and cellar tick normally. */
public final class OrbitalFarm {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void board(MinecraftServer server,boolean resume){
        var w=server.getLevel(ORBIT);
        if(!resume){
            build(w,false);
            var vent=BASE.offset(3,2,1);
            w.setBlockAndUpdate(vent,Station.SUPPORT.defaultBlockState().setValue(LifeSupport.FACE,Direction.WEST));
            var unit=(LifeSupport.Unit)w.getBlockEntity(vent);
            unit.water.fill(Fluids.WATER,4000);
            unit.power.setAmount(24000);
            w.setBlockAndUpdate(BASE.offset(0,3,4),LunarChoir.LIGHT.defaultBlockState());
        }
        int side=-1;
        for(var p:server.getPlayerList().getPlayers()){
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(w,BASE.getX()+.5+side,BASE.getY(),BASE.getZ()+2.5,Set.of(),180,0,true);
            side+=2;
        }
        if(resume){
            check(BuiltOrbitalFarm.joined(w),"Rack join persisted");
            int remaining=remaining(w);
            check(remaining>0 && remaining<120,"Reload in the middle of aging");
            System.out.println("[orbital-farm] reopened with "+remaining+" seconds left");
            // Entities join the level asynchronously. Check the herd after normal ticks.
        }
    }
    private static ItemStack take(ServerPlayer p,net.minecraft.world.item.Item item){
        var inv=p.getInventory();
        for(int i=0;i<36;i++)if(inv.getItem(i).is(item))return inv.removeItem(i,1);
        throw new AssertionError("Missing harvest "+item);
    }
    public static void supply(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var hand=InteractionHand.MAIN_HAND;
        int side=-1;
        for(var p:server.getPlayerList().getPlayers()){
            var bed=BASE.offset(2*side,0,1);
            w.setBlockAndUpdate(bed,BED.defaultBlockState().setValue(AGE,3));
            w.getBlockState(bed).useWithoutItem(w,p,new BlockHitResult(Vec3.atCenterOf(bed),Direction.UP,bed,false));
            check(p.getInventory().countItem(CLOVER)==3,"Harvested feed");
            var cow=MoonCow.TYPE.create(w,EntitySpawnReason.COMMAND);
            cow.snapTo(BASE.getX()+.5+side,BASE.getY(),BASE.getZ()+1.35,0,0);
            cow.setPersistenceRequired();
            w.addFreshEntity(cow);
            var feed=take(p,CLOVER);
            if(!p.getMainHandItem().isEmpty()){
                var rest=p.getMainHandItem();
                p.setItemInHand(hand,ItemStack.EMPTY);
                p.getInventory().setItem(8,rest);
            }
            p.setItemInHand(hand,new ItemStack(TIN));
            cow.mobInteract(p,hand);
            var milk=take(p,MILK.asItem());
            var hopper=at(w,7);
            hopper.setItem(side<0 ? 0 : 1,milk);
            hopper.setChanged();
            p.setItemInHand(hand,feed);
            cow.mobInteract(p,hand);
            check(cow.isInLove(),"Fed both adults");
            side+=2;
        }
    }
    private static void herd(ServerLevel w){
        var cows=w.getEntitiesOfClass(MoonCow.class,new AABB(BASE).inflate(6));
        check(cows.size()==3 && cows.stream().anyMatch(MoonCow::isBaby),"Expected two adults and a calf, found "+cows);
    }
    private static void healthy(ServerLevel w){
        herd(w);
        check(w.players().size()==2,"Both crew aboard");
        for(var p:w.players())check(p.isAlive() && Atmosphere.of(w).safe(p),"Breathable cabin for both farmers");
    }
    private static int remaining(ServerLevel w){
        var rack=(Creamery)at(w,2);
        check(rack.batch()==Creamery.Batch.GOLD && at(w,0).isEmpty(),"First batch aging");
        return rack.remaining();
    }
    public static void depart(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        healthy(w);
        int seconds=remaining(w);
        check(seconds>0 && seconds<120,"Aging underway");
        System.out.println("[orbital-farm] leaving with "+seconds+" seconds left");
        var home=server.overworld();
        var pad=new BlockPos(0,160,0);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)home.setBlockAndUpdate(pad.offset(x,0,z),HULL.defaultBlockState());
        int i=0;
        for(var p:server.getPlayerList().getPlayers())p.teleportTo(home,.5+i++,161,.5,Set.of(),0,0,true);
    }
    public static void unloaded(MinecraftServer server){
        check(!server.getLevel(ORBIT).hasChunkAt(BASE),"Both left and station unloaded");
    }
    public static void open(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        healthy(w);
        check(at(w,0).countItem(AGED.asItem())==2,"Two aged wheels");
        check(at(w,5).countItem(TIN.asItem())==2 && at(w,5).countItem(CULTURE.asItem())==2,"Recovered containers and starter");
        check(at(w,6).countItem(CULTURE.asItem())==1,"Mother culture retained");
        var p=server.getPlayerList().getPlayerByName("EchoPeer");
        p.teleportTo(BASE.getX()+.5,BASE.getY(),BASE.getZ()+1.5);
        p.openMenu((MenuProvider)w.getBlockEntity(BASE));
    }
    public static void collected(MinecraftServer server){
        var p=server.getPlayerList().getPlayerByName("EchoPeer");
        check(p.getInventory().countItem(AGED.asItem())==2 && at(server.getLevel(ORBIT),0).isEmpty(),"Peer took exactly both wheels");
        p.closeContainer();
    }
}
