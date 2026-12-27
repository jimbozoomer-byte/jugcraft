package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.MarketPrize.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

public final class MarsPrizeGameTests {
    private static void use(ServerPlayer p,Item item){
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));
        p.setShiftKeyDown(true);
        try{item.use(p.level(),p,InteractionHand.MAIN_HAND);}
        finally{p.setShiftKeyDown(false);}
    }
    static void share(ServerPlayer p,ServerPlayer q,BlockPos at){
        var w=p.level();
        var mat=(DateSquares)DateSquares.MAT;
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);
        int before=p.getInventory().countItem(DateSquares.PIECE)+q.getInventory().countItem(DateSquares.PIECE);
        w.setBlockAndUpdate(at,mat.defaultBlockState());
        MarsGameTests.touch(p,at);
        MarsGameTests.touch(q,at);
        var state=w.getBlockState(at);
        if(state.getValue(DateSquares.LEFT)!=2 || mat.getAnalogOutputSignal(state,w,at,Direction.NORTH)!=7)
            throw new AssertionError("Two diners leave half the mat");
        var drops=net.minecraft.world.level.block.Block.getDrops(state,w,at,null);
        if(drops.size()!=1 || !drops.getFirst().is(DateSquares.PIECE) || drops.getFirst().getCount()!=2)
            throw new AssertionError("Breaking a half mat must return just two servings: "+drops);
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            var item=p.getInventory().getItem(i);
            if(!item.is(DateSquares.PIECE))continue;
            mat.useItemOn(item,state,w,at,p,InteractionHand.MAIN_HAND,hit);
            break;
        }
        if(w.getBlockState(at).getValue(DateSquares.LEFT)!=3)throw new AssertionError("Refill a single space");
        for(int i=0;i<3;i++)MarsGameTests.touch(q,at);
        if(!w.isEmptyBlock(at) || p.getInventory().countItem(DateSquares.PIECE)
                +q.getInventory().countItem(DateSquares.PIECE)!=before+4)
            throw new AssertionError("One mat yields exactly four shares");
    }
    @GameTest public void lunch(GameTestHelper h){
        share(TestPlayers.survivor(h),TestPlayers.survivor(h),h.absolutePos(BlockPos.ZERO).above(4));
        h.succeed();
    }
    @GameTest public void suitColors(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Spaceflight.HELMET));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Spaceflight.LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(Spaceflight.BOOTS));
        var tank=new ItemStack(Spaceflight.PACK);
        p.setItemSlot(EquipmentSlot.CHEST,tank);
        tank.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("For the long crossing"));
        Suit.charge(tank,317);
        var original=tank.copy();
        use(p,COAT);use(p,SKIRT);
        h.assertTrue(Suit.sealed(p) && Suit.air(tank)==317 && !ItemStack.matches(tank,original),
                "Applying the pattern changes the appearance and keeps a sealed, charged pack");
        use(p,COAT);use(p,SKIRT);
        h.assertTrue(ItemStack.matches(tank,original),"Removing the pattern restores every original component");
        h.succeed();
    }
    @GameTest public void collectors(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var q=TestPlayers.survivor(h);
        for(int i:new int[]{2,2,0})PortKeepsakes.witness(p,i);
        h.assertTrue(shop(p).stream().noneMatch(o->o.getResult().is(FreightCart.KIT)),"Need three distinct films");
        PortKeepsakes.witness(p,1);
        for(var item:new Item[]{FreightCart.KIT,PROP.asItem(),SHIP.asItem()}){
            h.assertTrue(shop(p).stream().anyMatch(o->o.getResult().is(item)),"Return offer "+item);
            h.assertTrue(shop(q).stream().noneMatch(o->o.getResult().is(item)),"Another customer has a separate history");
        }
        h.succeed();
    }
    @GameTest(maxTicks=120) public void liftAndModels(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var at=h.absolutePos(new BlockPos(2,5,2));
        p.teleportTo(at.getX()+1,at.getY()+1,at.getZ()+1);
        w.setBlockAndUpdate(at,GATE.defaultBlockState());
        w.setBlockAndUpdate(at.above(),PUMP.defaultBlockState());
        for(int i=1;i<=2;i++)w.setBlockAndUpdate(at.below(i),GlassCut.GLASS.defaultBlockState());
        w.setBlockAndUpdate(at.below(3),Blocks.WATER.defaultBlockState());
        for(int i=0;i<=2;i++)w.setBlockAndUpdate(at.west().above(i),CHANNEL.defaultBlockState());
        var upper=at.west().above(2);
        h.assertTrue(!operate(p,at),"The original sluice cannot reach the well alone");
        MarsGameTests.touch(p,at.above());
        h.assertTrue(w.getBlockState(upper).getValue(WET),"Raise water two courses");
        h.assertTrue(w.getFluidState(at.below(3)).isSource(),"Intake never spends the spring");
        for(var b:new net.minecraft.world.level.block.Block[]{PROP,SHIP,STONE}){
            var q=at.east(b==PROP ? 1 : b==SHIP ? 2 : 3);
            w.setBlockAndUpdate(q,b.defaultBlockState());
            MarsGameTests.touch(p,q);
            h.assertTrue(w.getBlockState(q).getValue(FRAME)==1,"Exhibit responds");
        }
        h.runAfterDelay(20,()->{
            w.removeBlock(at.below(2),false);
            MarsGameTests.touch(p,at.above());
            h.assertTrue(!w.getBlockState(upper).getValue(WET),"Can drain even after an intake breaks");
            h.assertTrue(!operate(p,at,true),"Cannot lift through missing pipe");
        });
        h.runAfterDelay(80,()->{
            for(int x=1;x<=3;x++)h.assertTrue(w.getBlockState(at.east(x)).getValue(FRAME)==(x==3 ? 1 : 0),
                    "Both discs settle. Capstone preserves the chosen face.");
            h.succeed();
        });
    }
    static void cartUse(ServerPlayer p,FreightCart cart,ItemStack hand,boolean sneak){
        p.setItemInHand(InteractionHand.MAIN_HAND,hand);
        p.setShiftKeyDown(sneak);
        try{cart.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);}
        finally{p.setShiftKeyDown(false);}
    }
    @GameTest public void pilotAndHold(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var q=TestPlayers.survivor(h);
        var w=p.level();
        var base=h.absolutePos(new BlockPos(2,7,2));
        for(int x=-1;x<=1;x++)for(int z=-1;z<=11;z++){
            var f=base.offset(x,-1,z);
            w.setBlockAndUpdate(f,z>=6 && z<=9 ? Blocks.WATER.defaultBlockState() : Blocks.STONE.defaultBlockState());
            for(int y=1;y<=4;y++)w.setBlockAndUpdate(f.above(y),
                    y==1 && z==3 || z==11 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        for(var who:new ServerPlayer[]{p,q})who.teleportTo(base.getX()+2,base.getY(),base.getZ());
        var a=FreightCart.place(p,base);
        h.assertTrue(a!=null,"Deploy on the road");
        a.setYRot(0);
        cartUse(q,a,ItemStack.EMPTY,false);
        cartUse(q,a,ItemStack.EMPTY,true);
        h.assertTrue(!a.isVehicle() && !(q.containerMenu instanceof ChestMenu),"Private seat and freight");
        cartUse(p,a,ItemStack.EMPTY,true);
        h.assertTrue(p.containerMenu instanceof ChestMenu && p.containerMenu.slots.size()==90,"Six cargo rows");
        var hold=p.containerMenu.getSlot(53).container;
        hold.setItem(53,new ItemStack(Items.DIAMOND,2));
        p.closeContainer();
        cartUse(p,a,new ItemStack(Items.SHEARS),true);
        h.assertTrue(a.laden() && !a.isRemoved(),"Full cart cannot become a kit");
        cartUse(p,a,ItemStack.EMPTY,false);
        h.assertTrue(p.getVehicle()==a && !hold.stillValid(p),"Boarding closes the hold");
        boolean climbed=false,crossed=false;
        for(int i=0;i<85;i++){
            a.drive(w,1,0,false);
            climbed|=a.getY()>base.getY()+.9;
            crossed|=a.getZ()>base.getZ()+9;
        }
        h.assertTrue(climbed && crossed && a.getZ()<base.getZ()+10.25,"Cross a step and water then stop at wall "+a.position());
        p.stopRiding();
        p.teleportTo(a.getX(),a.getY(),a.getZ()-2);
        h.assertTrue(hold.removeItem(53,2).getCount()==2 && !a.laden(),"Cargo arrived intact");
        for(int i=0;i<2;i++)cartUse(p,a,new ItemStack(Items.SHEARS),true);
        h.assertTrue(a.isRemoved() && p.getInventory().countItem(FreightCart.KIT)==1,"Return exactly one kit");
        h.succeed();
    }
}
