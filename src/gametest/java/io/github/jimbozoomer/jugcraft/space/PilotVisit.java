package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.MARS;

/** The pilot must finish every customer's visit before leaving. */
public final class PilotVisit {
    private static ServerPlayer player(MinecraftServer s,String name){return s.getPlayerList().getPlayerByName(name);}
    private static BlockPos center(MinecraftServer s){
        var w=s.getLevel(MARS);
        return CanalSites.of(w).nearest(w.getSeed(),BlockPos.ZERO);
    }
    private static void move(ServerPlayer p,BlockPos at){
        p.teleportTo(p.level().getServer().getLevel(MARS),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),-90,10,true);
    }
    public static void visitShed(MinecraftServer s){
        var w=s.getLevel(Spaceflight.MOON);
        var c=LunarDistricts.of(w).site(w.getSeed(),0,0).center();
        for(var p:s.getPlayerList().getPlayers()){
            boolean lead=p==player(s,"MusicLead");
            var at=c.offset(lead ? BellmarketPlan.SHED : BellmarketPlan.QUAY);
            io.github.jimbozoomer.jugcraft.test.WayfarerReview.dress(p);
            PostFixture.move(p,w,at,0,0,lead ? 1 : -2,lead ? 180 : 0,24);
        }
    }

    public static void competingMail(MinecraftServer s,int phase){
        var w=s.getLevel(Spaceflight.MOON);
        var c=LunarDistricts.of(w).site(w.getSeed(),0,0).center();
        var a=c.offset(BellmarketPlan.SHED);
        var b=c.offset(BellmarketPlan.QUAY);
        var sender=player(s,"MusicLead");
        var recipient=player(s,"EchoPeer");
        var home=PostFixture.locker(w,a);
        var end=PostFixture.locker(w,b);
        var fruit=LunarTimber.PEAR.harvest;
        switch(phase){
            case 0 -> {
                PostFixture.pack(sender,a);
                PostFixture.send(sender,a);
            }
            case 1 -> {
                check(home.busy(w),"Post boat still travelling");
                recipient.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(LunarTimber.WILLOW.harvest,3));
                PostFixture.use(recipient,b,false);
                check(end.stack.getCount()==3,"Second player's parcel staged");
            }
            case 2 -> {
                check(!home.busy(w) && ItemStack.matches(home.stack,PostFixture.fruit()),"Original mail retained");
                check(end.stack.getCount()==3 && end.stack.is(LunarTimber.WILLOW.harvest),"Other mail untouched");
                PostFixture.use(recipient,b,true);
                check(recipient.getInventory().countItem(LunarTimber.WILLOW.harvest)==3,"Recovered all seeds");
                var held=recipient.getMainHandItem();
                if(!held.isEmpty())recipient.getInventory().setItem(recipient.getInventory().getFreeSlot(),held.copyAndClear());
                PostFixture.send(sender,a);
            }
            case 3 -> {
                check(home.stack.isEmpty() && ItemStack.matches(end.stack,PostFixture.fruit()),"One delivery on retry");
                PostFixture.use(recipient,b,false);
                check(recipient.getInventory().countItem(fruit)==12 && end.stack.isEmpty(),"Recipient collected once");
                System.out.println("[mail] Two players, busy destination, retry and collection passed");
            }
            default -> throw new AssertionError(phase);
        }
    }

    public static void arrive(MinecraftServer s){
        var c=center(s);
        int i=0;
        for(var p:s.getPlayerList().getPlayers()){
            p.setGameMode(GameType.SURVIVAL);
            move(p,c.offset(-3,1,19+i++));
        }
    }
    private static void toggle(ServerPlayer p,BlockPos c){
        move(p,c.offset(0,1,5));
        check(CanalFarm.operate(p,c.offset(0,-1,6)),"Operate sluice");
        move(p,c.offset(-3,1,20));
    }
    public static void shop(MinecraftServer s){
        var c=center(s);
        var w=s.getLevel(MARS);
        toggle(player(s,"MusicLead"),c);
        Martian.staff(w,c);
        var pilot=pilot(w,c);
        for(var p:s.getPlayerList().getPlayers()){
            p.getInventory().add(new ItemStack(CanalFarm.FIG,2));
            pilot.mobInteract(p,InteractionHand.MAIN_HAND);
            check(p.containerMenu instanceof MerchantMenu,"Pilot opened for "+p.getName());
            var menu=(MerchantMenu)p.containerMenu;
            menu.setSelectionHint(0);
            menu.tryMoveItems(0);
            check(menu.getSlot(2).getItem().is(RiverMarket.CHARTS[0]),"Water Stair preview");
            menu.broadcastChanges();
        }
    }
    public static void sold(MinecraftServer s){
        var a=player(s,"MusicLead");
        check(a.getInventory().countItem(RiverMarket.CHARTS[0])==1
                && a.getInventory().countItem(CanalFarm.FIG)==0,"One chart paid for");
        a.closeContainer();
    }
    public static void drain(MinecraftServer s){
        var c=center(s);
        var w=s.getLevel(MARS);
        var b=player(s,"EchoPeer");
        check(b.containerMenu instanceof MerchantMenu && b.containerMenu.stillValid(b)
                && b.containerMenu.getSlot(0).getItem().getCount()==2,"Second visitor still shopping");
        check(pilot(w,c).blockPosition().equals(SurveyRun.landing(c)),"Wait for the last shopper");
        toggle(player(s,"MusicLead"),c);
        check(!b.containerMenu.stillValid(b),"A dry canal closes the open menu immediately");
    }
    public static void obstacle(MinecraftServer s){
        var c=center(s);
        var w=s.getLevel(MARS);
        var b=player(s,"EchoPeer");
        check(b.getInventory().countItem(CanalFarm.FIG)==2 && b.getInventory().countItem(RiverMarket.CHARTS[0])==0,
                "Refund both figs without a second chart");
        pilot(w,c).mobInteract(b,InteractionHand.MAIN_HAND);
        check(b.containerMenu==b.inventoryMenu,"Refuse new trades in dry channel");
        // A single block at the height of the pilot's head must turn the boat.
        w.setBlockAndUpdate(c.offset(0,2,24),Blocks.DIAMOND_BLOCK.defaultBlockState());
        toggle(player(s,"MusicLead"),c);
    }
    public static double position(MinecraftServer s){
        var w=s.getLevel(MARS);
        var c=center(s);
        check(w.getBlockState(c.offset(0,2,24)).is(Blocks.DIAMOND_BLOCK),"Leave player block intact");
        double z=pilot(w,c).getZ()-c.getZ()-.5;
        check(z<23,"Never pass through the obstruction");
        return z;
    }
}
