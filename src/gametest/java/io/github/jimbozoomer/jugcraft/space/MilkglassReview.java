package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;

/** Look at the generated pens first, then lay out a separate tasting table in
 * a disposable test world. Leave a real working vat for the fresh-process test. */
final class MilkglassReview {
    private static void require(boolean ok,String detail){if(!ok)throw new AssertionError(detail);}
    private static Creamery vat(ServerLevel w,BlockPos c){
        var at=c.offset(5,2,23);
        w.getChunkAt(at);
        require(w.getBlockEntity(at) instanceof Creamery,"Generated vat at "+at);
        return (Creamery)w.getBlockEntity(at);
    }
    static void reopened(ServerLevel w,BlockPos c){
        var owner=w.getServer().getPlayerList().getPlayers().getFirst();
        for(int i=0;i<3;i++)require(GuildLedger.of(w).flags(MarketOrders.ticket(owner,
            new LunarDistricts.Site(c,LunarDistricts.Kind.MILK),i))>0,"Saved shipment "+i);
        var vat=vat(w,c);
        require(vat.getItem(Creamery.STARTER).is(CULTURE.asItem()),"Vat starter survived save");
        require(vat.remaining()<44 || vat.getItem(Creamery.OUT).is(BUNDLE.asItem()),"Vat progress survived save");
        require(vat.batch()==Creamery.Batch.DRAIN || vat.getItem(Creamery.OUT).is(BUNDLE.asItem()),"One batch after reopen");
    }

    static void tour(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c){
        var host=world.getServer();
        LunarReview.view(ctx,world,c,1,4.4,-20.35,173,10,"fair");
        LunarReview.view(ctx,world,c,-1.1,4.7,-22.35,180,32,"board");
        host.runOnServer(server->{
            var w=server.getPlayerList().getPlayers().getFirst().level();
            w.setBlockAndUpdate(c.offset(2,6,-24),CheeseFair.MEDAL.defaultBlockState()
                .setValue(StationFittings.FACE,Direction.SOUTH));
        });
        LunarReview.view(ctx,world,c,2.9,5.15,-22,159,10,"rosette");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=p.level();
            var cows=w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(31));
            require(cows.size()==4,"Four animals in new pens, saw "+cows.size());
            require(cows.stream().anyMatch(MoonCow::isBaby),"A calf in the herd");
            require(cows.stream().anyMatch(MoonCow::dark),"A basalt coat");
            var site=LunarDistricts.of(w).nearby(w.getSeed(),c);
            MoonCow.herd(w,site);
            require(w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(31)).size()==4,"No restock");
            var cow=cows.stream().filter(e->!e.isBaby() && !e.dark()).findFirst().orElseThrow();
            var at=cow.position();
            p.teleportTo(w,at.x+2.6,at.y+.45,at.z-3.3,java.util.Set.of(),39,15,true);
        });
        LunarReview.shot(ctx,world,"herd");
        LunarReview.view(ctx,world,c,5,1.5,20,-170,8,"pens");
        LunarReview.view(ctx,world,c,5.1,1.46,20.35,0,12,"equipment");
        // Portraits in the original pasture after the unposed establishing shots.
        for(boolean dark:new boolean[]{true,false}){
            host.runOnServer(server->{
                var p=server.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                var herd=w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(31));
                var adult=herd.stream().filter(e->!e.isBaby() && e.dark()==dark).findFirst().orElseThrow();
                var calf=herd.stream().filter(MoonCow::isBaby).findFirst().orElseThrow();
                for(var cow:herd) {
                    cow.getNavigation().stop();
                    cow.setNoAi(true);
                    double x=cow==adult ? 5 : cow==calf ? 7.5 : -5-(cow.dark()?2.5:0);
                    cow.snapTo(c.getX()+x,c.getY()+1,c.getZ()+19.1,155,0);
                    cow.setYHeadRot(170);cow.setYBodyRot(155);
                }
            });
            LunarReview.view(ctx,world,c,3.45,1.15,16.7,-33,12,dark?"basalt":"pearl");
        }
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=p.level();
            for(var cow:w.getEntitiesOfClass(MoonCow.class,new AABB(c).inflate(31)))cow.setNoAi(false);
            var trader=w.getEntitiesOfClass(Lunaryan.class,new AABB(c).inflate(31)).stream()
                .filter(e->e.role()==Lunaryan.Role.DAIRY).findFirst().orElseThrow();
            p.teleportTo(trader.getX()-2.6,trader.getY(),trader.getZ());
            p.setShiftKeyDown(false);
            trader.mobInteract(p,InteractionHand.MAIN_HAND);
            require(p.containerMenu instanceof MerchantMenu,"Open native dairy trade");
        });
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        ctx.waitTicks(25);ctx.takeScreenshot("milkglass_trades");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();p.closeContainer();
            var w=p.level();
            for(int x:new int[]{-5,4})for(int z=9;z<=11;z++)w.removeBlock(c.offset(x,2,z),false);
            Block[] samples={PLUSH,CULTURE,SWISS_WHEEL,SWISS,BLUE_WHEEL,BLUE,MILK,BUNDLE};
            for(int i=0;i<samples.length;i++){
                var pos=c.offset(i-4,1,9);
                w.setBlockAndUpdate(pos,TILE.defaultBlockState());
                var show=samples[i].defaultBlockState();
                if(show.hasProperty(StationFittings.FACE))show=show.setValue(StationFittings.FACE,Direction.SOUTH);
                if(samples[i]==BLUE_WHEEL)show=show.setValue(PORTIONS,3);
                w.setBlockAndUpdate(pos.above(),show);
            }
        });
        ctx.waitFor(mc->mc.gui.screen()==null,200);
        ctx.waitTicks(6);
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        LunarReview.view(ctx,world,c,2,3.1,13,149,31,"tasting");
        LunarReview.view(ctx,world,c,-.6,2.3,11.3,180,35,"wedges");
        LunarReview.view(ctx,world,c,-1.9,2.02,10.55,219,32,"cheeseboard");
        LunarReview.view(ctx,world,c,-3.05,1.2,10.1,140,24,"plush");
        host.runOnServer(server->{
            var w=server.getPlayerList().getPlayers().getFirst().level();
            var at=c.offset(0,2,9);
            w.setBlockAndUpdate(at,MoonSupper.POT.defaultBlockState());
            w.setBlockAndUpdate(at.west(),MoonSupper.TOAST.defaultBlockState());
            w.setBlockAndUpdate(at.east(),MoonSupper.DIP.defaultBlockState());
            w.setBlockAndUpdate(at.east(2),CheeseFair.BOARD.defaultBlockState().setValue(CheeseFair.SAMPLES,15));
        });
        LunarReview.view(ctx,world,c,.15,2.2,11.15,180,33,"supper");
        LunarReview.view(ctx,world,c,1.55,2,10.7,161,32,"fondue");
        LunarReview.view(ctx,world,c,-1,1.73,10.18,180,42,"toast");
        var cart=c.offset(2,4,-22);
        LunarReview.view(ctx,world,c,.8,4,-20.5,218,27,"handcart");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            p.getInventory().clearContent();
            var menu=LunarOrdersGameTests.visit(p,cart);
            require(menu.getOffers().size()==3,"Crew orders");
        });
        ctx.waitTicks(14);
        ctx.takeScreenshot("crew_orders");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            for(int i=0;i<3;i++)LunarOrdersGameTests.pay(p,(MerchantMenu)p.containerMenu,i);
            p.closeContainer();
            var w=p.level();
            int x=-2;
            for(Block block:new Block[]{MarketOrders.CLOCK,MarketOrders.CHAIR,MarketOrders.ORRERY}){
                require(p.getInventory().countItem(block.asItem())==1,"Earn "+block);
                BlockPos at=c.offset(x,4,-20);
                if(block!=MarketOrders.CHAIR){
                    w.setBlockAndUpdate(at,MoonTown.COUNTER.defaultBlockState());
                    at=at.above();
                }
                w.setBlockAndUpdate(at,block.defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
                if(block==MarketOrders.CHAIR){
                    LunarGateGameTests.stand(p,w,at.south());
                    ChoirGameTests.press(p,at);
                    require(p.isPassenger(),"Observation chair seats the visitor");
                    p.stopRiding();
                }else ChoirGameTests.press(p,at);
                x+=2;
            }
            w.setBlockAndUpdate(c.offset(0,4,-22),MarketOrders.CART.defaultBlockState()
                .setValue(StationFittings.FACE,Direction.SOUTH).setValue(CheeseFair.DISPLAY,3));
        });
        ctx.waitTicks(12);
        LunarReview.view(ctx,world,c,.4,5,-16.7,174,18,"crew_rewards");
        LunarReview.view(ctx,world,c,3.1,4.8,-18.3,148,26,"orrery");
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var vat=vat(p.level(),c);
            vat.setItem(Creamery.INPUT,new ItemStack(MILK));
            vat.setItem(Creamery.STARTER,new ItemStack(CULTURE));
            require(vat.batch()==Creamery.Batch.DRAIN,"Vat started");
        });
        ctx.waitTicks(55);
        host.runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            require(vat(p.level(),c).remaining()<44,"Scheduled vat advances");
        });
    }
}
