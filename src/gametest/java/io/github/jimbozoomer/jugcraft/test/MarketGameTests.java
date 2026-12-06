package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MarketDisplay;
import io.github.jimbozoomer.jugcraft.agriculture.ShowcaseBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class MarketGameTests {
    @GameTest public void fourSlotsInAllDirections(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var hand=InteractionHand.MAIN_HAND;
        l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        for (String id:new String[]{"windowbox","trough","steps","tray"}) {
            var block=(MarketDisplay)BuiltInRegistries.BLOCK.getValue(Jugcraft.id("market_"+id));
            for (var f:Direction.Plane.HORIZONTAL) {
                var s=block.defaultBlockState().setValue(MarketDisplay.FACING,f);
                l.setBlockAndUpdate(pos,s);
                var stock=(ShowcaseBlockEntity)l.getBlockEntity(pos);
                h.assertTrue(!block.accepts(new ItemStack(Items.DIRT)),"Dirt accepted");
                for (int i=0;i<4;i++) {
                    var item=new ItemStack(block.flowers()?Items.POPPY:Items.BREAD,2);
                    item.set(DataComponents.CUSTOM_NAME,Component.literal("Order "+i));
                    p.setItemInHand(hand,item);
                    var hit=hit(block,pos,f,i);
                    s.useItemOn(item,l,p,hand,hit);
                    h.assertTrue(stock.get(i).getCount()==1 && p.getMainHandItem().getCount()==1,"Deposit "+id+" "+f+" "+i);
                    h.assertTrue(s.getAnalogOutputSignal(l,pos,Direction.NORTH)==(i+1)*15/4,"Comparator");
                    h.assertTrue(s.getShape(l,pos).max(Direction.Axis.Y)>block.y(i)/16,"Cannot select stock");
                }
                for(int i=3;i>=0;i--) {
                    p.setItemInHand(hand,ItemStack.EMPTY);
                    s.useWithoutItem(l,p,hit(block,pos,f,i));
                    h.assertTrue(stock.get(i).isEmpty() && p.getMainHandItem().getHoverName().getString().equals("Order "+i),"Lost order");
                }
                l.removeBlock(pos,false);
            }
        }
        h.succeed();
    }

    private static BlockHitResult hit(MarketDisplay block,BlockPos p,Direction f,int i) {
        double dx=block.x(i)/16-.5,dz=block.z(i)/16-.5;
        var side=f.getClockWise();
        var point=Vec3.atBottomCenterOf(p).add(side.getStepX()*dx-f.getStepX()*dz,block.y(i)/16,
                side.getStepZ()*dx-f.getStepZ()*dz);
        return new BlockHitResult(point,Direction.UP,p,false);
    }

    @GameTest public void supportLossReturnsContentsOnce(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("market_trough")).defaultBlockState());
        var stock=(ShowcaseBlockEntity)l.getBlockEntity(pos);
        for(int i=0;i<4;i++) stock.put(i,new ItemStack(Items.ALLIUM));
        l.removeBlock(pos.below(),false);
        h.assertTrue(l.isEmptyBlock(pos),"Floating trough");
        int drops=l.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2)).stream()
                .filter(e->e.getItem().is(Items.ALLIUM)).mapToInt(e->e.getItem().getCount()).sum();
        h.assertTrue(drops==4,"Expected four flowers, got "+drops);
        h.succeed();
    }
}
