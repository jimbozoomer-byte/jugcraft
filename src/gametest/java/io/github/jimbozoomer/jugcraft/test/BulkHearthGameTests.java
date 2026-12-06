package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class BulkHearthGameTests {
    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void realPlacementAndBreakAllSides(GameTestHelper h){
        var l=h.getLevel();
        var p=TestPlayers.survivor(h);
        var origin=h.absolutePos(new BlockPos(10,1,10));
        var floor=origin.below();
        l.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
        p.snapTo(origin.getX(),origin.getY()+8,origin.getZ(),0,0);
        for(Block shell:new Block[]{JugcraftMachines.BULK_COKE_OVEN,JugcraftMachines.BULK_STEEL_FOUNDRY}){
            var block=(BulkHearth)shell;
            for(int yaw=0;yaw<360;yaw+=90){
                p.setYRot(yaw);
                var stack=new ItemStack(block);
                p.setItemInHand(InteractionHand.MAIN_HAND,stack);
                var hit=new BlockHitResult(Vec3.atCenterOf(floor).relative(Direction.UP,.5),Direction.UP,floor,false);
                var place=new BlockPlaceContext(p,InteractionHand.MAIN_HAND,stack,hit);
                var state=block.getStateForPlacement(place);
                h.assertTrue(state!=null,"Empty bay fits "+block+" at "+yaw);
                var shape=block.footprint(state);
                var facing=state.getValue(MachineBlock.FACING);
                var corner=shape.partPos(origin,facing,shape.size()-1);
                l.setBlockAndUpdate(corner,Blocks.STONE.defaultBlockState());
                h.assertTrue(!block.ghost(place).fits() && block.getStateForPlacement(place)==null,"Reject obstructed crown");
                l.removeBlock(corner,false);
                h.assertTrue(block.ghost(place).cells().size()==shape.size() && block.ghost(place).fits(),"Full ghost fits");
                ((BlockItem)block.asItem()).place(place);
                h.assertTrue(stack.isEmpty() && l.getBlockEntity(origin) instanceof MachineBlockEntity,"One item places one controller");
                for(int i=0;i<shape.size();i++){
                    var at=shape.partPos(origin,facing,i);
                    var part=l.getBlockState(at);
                    h.assertTrue(part.is(block) && block.part(part)==i && block.masterPos(at,part).equals(origin),"Address "+at);
                    h.assertTrue(!part.getShape(l,at).isEmpty() && !part.getCollisionShape(l,at).isEmpty(),"Occupied cell has a shape");
                    if(i!=0)h.assertTrue(l.getBlockEntity(at)==null,"No per-cell ticker");
                }
                h.assertTrue(ItemStorage.SIDED.find(l,corner,Direction.UP)!=null,"Automation reaches the controller");
                l.destroyBlock(corner,true);
                int drops=0;
                for(var e:l.getEntitiesOfClass(ItemEntity.class,new AABB(origin).inflate(10))){
                    if(e.getItem().is(block.asItem()))drops+=e.getItem().getCount();
                    e.discard();
                }
                h.assertTrue(drops==1,"Exactly one shell drop, got "+drops);
                for(int i=0;i<shape.size();i++)h.assertFalse(l.getBlockState(shape.partPos(origin,facing,i)).is(block),"No orphan "+i);
            }
        }
        h.succeed();
    }

    private static MachineBlockEntity install(GameTestHelper h,BlockPos p,Block block){
        var state=block.defaultBlockState().setValue(MachineBlock.FACING,Direction.NORTH);
        var level=h.getLevel();
        level.setBlockAndUpdate(p,state);
        block.setPlacedBy(level,p,state,null,new ItemStack(block));
        return (MachineBlockEntity)level.getBlockEntity(p);
    }
    private static void tick(GameTestHelper h,MachineBlockEntity m,int n){
        var level=h.getLevel();
        for(int i=0;i<n;i++)m.serverTick(level,m.getBlockPos(),m.getBlockState());
    }
    private static long lit(GameTestHelper h,MachineBlockEntity m){
        var state=m.getBlockState();
        var block=(BulkHearth)state.getBlock();
        return block.footprint(state).offsets().stream().map(v->h.getLevel().getBlockState(m.getBlockPos().offset(v)))
                .filter(s->s.getValue(MachineBlock.LIT)).count();
    }
    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void cokeAndSteelKeepTheirMaterialCosts(GameTestHelper h){
        var oven=install(h,h.absolutePos(new BlockPos(7,1,6)),JugcraftMachines.BULK_COKE_OVEN);
        var p=h.absolutePos(new BlockPos(16,1,6));
        var foundry=install(h,p,JugcraftMachines.BULK_STEEL_FOUNDRY);
        var coke=BuiltInRegistries.ITEM.getValue(Jugcraft.id("coke"));
        var steel=BuiltInRegistries.ITEM.getValue(Jugcraft.id("steel_ingot"));
        oven.setItem(0,new ItemStack(Items.COAL));
        tick(h,oven,299);
        h.assertTrue(oven.getItem(1).isEmpty() && lit(h,oven)>1,"Firing before completion");
        tick(h,oven,2);
        h.assertTrue(oven.getItem(1).is(coke) && oven.getItem(1).getCount()==1 && oven.getItem(0).isEmpty() && lit(h,oven)==0,"One coke then dark");
        foundry.setItem(0,new ItemStack(Items.IRON_INGOT,2));
        foundry.setItem(1,new ItemStack(coke,2));
        tick(h,foundry,199);
        h.assertTrue(foundry.getItem(2).isEmpty() && lit(h,foundry)>1,"Gate raised");
        tick(h,foundry,1);
        h.assertTrue(foundry.getItem(2).is(steel) && foundry.getItem(2).getCount()==1,"One steel in 200 ticks");
        var inlet=FluidStorage.SIDED.find(h.getLevel(),p.west(2).south(4).above(2),Direction.UP);
        h.assertTrue(inlet!=null,"Gas port on rear stack");
        long charge=400*FluidConstants.BUCKET/1000;
        try(var tx=Transaction.openOuter()){
            h.assertTrue(inlet.insert(FluidVariant.of(PetroFluids.OXYGEN.fluid()),charge,tx)==charge,"Accept oxygen");
            tx.commit();
        }
        tick(h,foundry,60);
        // Simulate an unload in mid-pour. Recreate the controller solely from its saved tag.
        var level=h.getLevel();
        var saved=foundry.saveWithFullMetadata(level.registryAccess());
        var at=foundry.getBlockPos();
        var state=foundry.getBlockState();
        level.removeBlockEntity(at);
        var restored=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at,state,saved,level.registryAccess());
        h.assertTrue(restored instanceof MachineBlockEntity,"Bulk controller must be valid for its saved type");
        level.setBlockEntity(restored);
        foundry=(MachineBlockEntity)restored;
        h.assertTrue(foundry.tankAmount()==160 && foundry.getItem(2).getCount()==1,"Prepaid progress survives reload");
        tick(h,foundry,39);
        h.assertTrue(foundry.getItem(2).getCount()==1 && foundry.tankAmount()==4,"Pay per extra step");
        tick(h,foundry,2);
        h.assertTrue(foundry.getItem(2).getCount()==2 && foundry.tankAmount()==0 && foundry.getItem(0).isEmpty()
                && foundry.getItem(1).isEmpty() && lit(h,foundry)==0,"One more steel and return to idle");
        h.succeed();
    }
}
