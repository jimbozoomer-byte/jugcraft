package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.MarsPilotReview.*;

/** Check the working souvenirs, both robe fits and a loaded cart. */
public final class MarsPrizeReview implements FabricClientGameTest {
    private static void view(ClientGameTestContext ctx,TestSingleplayerContext world,BlockPos c,
                             double x,double y,double z,float yaw,float pitch,String name){
        camera(world,c,x,y,z,yaw,pitch);
        ctx.waitTicks(28);
        world.getConnection().waitForChunksRender();
        ctx.takeScreenshot(name);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        try(var world=ctx.worldBuilder().adjustSettings(settings->{
            for(var preset:settings.getNormalPresetList())
                if(preset.preset().is(WorldPresets.FLAT))settings.setWorldType(preset);
        }).create()){
            var host=world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode creative @p");
            host.runCommand("gamerule minecraft:advance_weather false");
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
            });
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            var c=host.computeOnServer(s->MarsDestination.CUT.find(s.getLevel(Spaceflight.MARS),BlockPos.ZERO,null));
            var c0=c.offset(28,1,-5);
            camera(world,c0,0,0,2,180,0);
            ctx.waitTicks(70);
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                var p=s.getPlayerList().getPlayers().getFirst();
                for(int x=-5;x<=5;x++){
                    w.setBlockAndUpdate(c0.offset(x,0,0),GlassCut.RIB.defaultBlockState());
                    w.setBlockAndUpdate(c0.offset(x,1,0),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
                var goods=new net.minecraft.world.level.block.Block[]{MarketPrize.STONE,MarketPrize.PUMP,
                        MarketPrize.PROP,MarketPrize.SHIP,MarketPrize.STONE};
                for(int i=0;i<5;i++){
                    var q=c0.offset(i-2,1,0);
                    w.setBlockAndUpdate(q,goods[i].defaultBlockState().setValue(MarketPrize.FRAME,i==4 ? 1 : i==0 ? 0 : 3));
                }
            });
            view(ctx,world,c0,0,1,3.8,180,16,"shelf");
            view(ctx,world,c0,-2,1,1.9,-145,25,"pump");
            view(ctx,world,c0,1.6,1,2,154,25,"saucers");
            host.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                var p=s.getPlayerList().getPlayers().getFirst();
                for(int i=0;i<2;i++){
                    var stand=net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(w,net.minecraft.world.entity.EntitySpawnReason.EVENT);
                    stand.snapTo(c0.getX()+.5+2*i,c0.getY()+1,c0.getZ()+.5,i==0 ? 0 : 25,0);
                    stand.setYBodyRot(i==0 ? 0 : 25);
                    stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(MarketPrize.COAT));
                    stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,new net.minecraft.world.item.ItemStack(MarketPrize.SKIRT));
                    if(i==1){
                        var pack=new net.minecraft.world.item.ItemStack(Spaceflight.PACK);
                        var legs=new net.minecraft.world.item.ItemStack(Spaceflight.LEGS);
                        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,pack);
                        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,legs);
                        p.setShiftKeyDown(true);
                        for(var garment:new net.minecraft.world.item.Item[]{MarketPrize.COAT,MarketPrize.SKIRT}){
                            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(garment));
                            garment.use(w,p,net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                        p.setShiftKeyDown(false);
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,pack.copy());
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,legs.copy());
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new net.minecraft.world.item.ItemStack(Spaceflight.HELMET));
                        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,new net.minecraft.world.item.ItemStack(Spaceflight.BOOTS));
                    }
                    w.setBlockAndUpdate(c0.offset(i*2,1,0),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    w.addFreshEntity(stand);
                }
            });
            view(ctx,world,c0,1,1,3.5,180,10,"robes");
            var road=c.offset(35,1,-6);
            camera(world,road,1,0,1,25,0);
            ctx.waitTicks(20);
            host.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                var cart=FreightCart.place(p,road);
                check(cart!=null,"Cart deployment");
                cart.setYRot(35);
                MarsPrizeGameTests.cartUse(p,cart,net.minecraft.world.item.ItemStack.EMPTY,true);
                p.containerMenu.getSlot(53).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,7));
                p.closeContainer();
                check(cart.laden(),"Cargo");
            });
            view(ctx,world,road,1.2,0,2.9,158,15,"cart");
            view(ctx,world,road,2.8,.4,-1.3,66,22,"freight");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
