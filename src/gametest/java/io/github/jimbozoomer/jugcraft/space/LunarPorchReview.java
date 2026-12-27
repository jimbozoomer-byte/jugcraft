package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.Kind;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.*;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;

/** Ordinary light. Photograph the street before staging three different
 * batches and a breakfast on the existing counter in a disposable save. */
public final class LunarPorchReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode creative @p");
            var c=enter(world,Kind.MILK);
            ctx.waitTicks(80);
            host.runCommand("gamemode spectator @p");
            host.runCommand("effect clear @p");
            view(ctx,world,c,0,2,6,32,-4,"porch");
            view(ctx,world,c,-6,1,10,0,0,"gate");
            view(ctx,world,c,13.5,1,-21.4,96,5,"cellar");
            view(ctx,world,c,10.7,1,-22,90,21,"stairs");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MOON);
                for(int i=0;i<3;i++){
                    var at=c.offset(-5+i,3,13);
                    if(!(w.getBlockEntity(at) instanceof Creamery bag))throw new AssertionError("Missing cloth "+at);
                    bag.setItem(Creamery.INPUT,new ItemStack(BUNDLE));
                    for(int j=0;j<30*i;j++)bag.advance(w);
                }
                w.setBlockAndUpdate(c.offset(-4,2,14),TOAST.defaultBlockState());
            });
            view(ctx,world,c,-4,1.3,10.35,0,-8,"cloth");
            view(ctx,world,c,-6.8,2,10, -30,1,"milking");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MOON);
                for(int x=-5;x<=-3;x++)w.removeBlock(c.offset(x,1,10),false);
                for(int x=-5;x<=-3;x++)w.setBlockAndUpdate(c.offset(x,1,11),LunarTimber.local(Kind.GATE).planks.defaultBlockState());
                w.setBlockAndUpdate(c.offset(-5,2,11),CLOUD.defaultBlockState());
                w.setBlockAndUpdate(c.offset(-4,2,11),TOAST.defaultBlockState());
                w.setBlockAndUpdate(c.offset(-3,2,11),BUNDLE.defaultBlockState());
            });
            view(ctx,world,c,-4,1.92,9.25,0,38,"breakfast");
            view(ctx,world,c,-4.35,1.34,10.42,-30,48,"toast");
            view(ctx,world,c,-4.75,1.34,10.42,22,48,"curds");
            for(int n=4;n>0;n--){
                int portions=n;
                host.runOnServer(s->{
                    var w=s.getLevel(Spaceflight.MOON);
                    w.setBlockAndUpdate(c.offset(-5,2,11),MoonDairy.ROSE_WHEEL.defaultBlockState()
                            .setValue(MoonDairy.PORTIONS,portions));
                    w.setBlockAndUpdate(c.offset(-4,2,11),MoonDairy.ROSE.defaultBlockState());
                });
                view(ctx,world,c,-4.94,1.84,12.6,-164,37,"rose_"+n);
            }
            view(ctx,world,c,-4.35,1.34,10.42,-30,48,"rose_wedge");
            host.runCommand("gamemode creative @p");
            var g=enter(world,Kind.GATE);
            ctx.waitTicks(80);
            host.runCommand("gamemode spectator @p");
            host.runCommand("effect clear @p");
            view(ctx,world,g,0,1,-2,180,-16,"checkpoint");
            view(ctx,world,g,0,1,-11,180,-21,"steps");
            view(ctx,world,g,-12,1,1.45,0,-26,"cliff");
            view(ctx,world,g,-14,7,9,180,-24,"bend");
            view(ctx,world,g,0,4,-17,0,9,"refuge");
            view(ctx,world,g,0,1,12,180,-8,"lift");
            host.runCommand("gamemode creative @p");
            var market=enter(world,Kind.BELL);
            host.runCommand("execute in jugcraft:moon run tp @p "+(market.getX()+14.5)+" "+(market.getY()+1)+" "+(market.getZ()+7.5)+" -90 0");
            ctx.waitTicks(100);
            host.runCommand("gamemode survival @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var w=p.level();
                var at=market.offset(16,1,7);
                var trader=w.getEntitiesOfClass(Lunaryan.class,new net.minecraft.world.phys.AABB(at).inflate(1),
                        e->e.getType()==Lunaryan.Role.DAIRY.type).getFirst();
                var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
                p.setItemInHand(hand,new ItemStack(MoonDairy.ROSE_WHEEL));
                trader.mobInteract(p,hand);
                var menu=(net.minecraft.world.inventory.MerchantMenu)p.containerMenu;
                int i=0;
                while(i<menu.getOffers().size() && !menu.getOffers().get(i).getCostA().is(MoonDairy.ROSE_WHEEL.asItem()))i++;
                if(i==menu.getOffers().size())throw new AssertionError("Missing export offer");
                menu.setSelectionHint(i);
                menu.tryMoveItems(i);
                menu.broadcastChanges();
            });
            ctx.waitTicks(12);
            ctx.takeScreenshot("rose_export");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var menu=(net.minecraft.world.inventory.MerchantMenu)p.containerMenu;
                var pay=Spaceflight.SELENITE.asItem();
                int before=p.getInventory().countItem(pay);
                menu.quickMoveStack(p,2);
                p.closeContainer();
                if(p.getInventory().countItem(pay)!=before+6 || p.getInventory().countItem(MoonDairy.ROSE_WHEEL.asItem())!=0)
                    throw new AssertionError("The merchant must pay once and keep the wheel");
                System.out.println("[dairy] Sold a whole Rose Rind Wheel for six selenite at Bellmarket");
            });
        }
    }
}
