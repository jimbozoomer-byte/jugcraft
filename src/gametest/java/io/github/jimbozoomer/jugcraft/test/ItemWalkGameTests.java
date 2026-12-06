package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.logistics.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.State;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public final class ItemWalkGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(4,3,4);
    // Fabric can load the suite before common initialization registers the pipe.
    private static Block pipe() {
        return JugcraftLogistics.BRASS_ITEM_PIPE;
    }
    private static ServerPlayer carrier(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.APPLE,2));
        return p;
    }
    static ItemSorterBlockEntity line(ServerLevel l,BlockPos p) {
        l.setBlockAndUpdate(p,JugcraftLogistics.PNEUMATIC_EXTRACTOR.defaultBlockState().setValue(PneumaticExtractorBlock.FACING,Direction.WEST));
        l.setBlockAndUpdate(p.west(),Blocks.BARREL.defaultBlockState());
        l.setBlockAndUpdate(p.east(),pipe().defaultBlockState());
        l.setBlockAndUpdate(p.east(2),JugcraftLogistics.ITEM_SORTER.defaultBlockState().setValue(ItemSorterBlock.FACING,Direction.EAST));
        l.setBlockAndUpdate(p.east(3),Blocks.BARREL.defaultBlockState());
        return (ItemSorterBlockEntity)l.getBlockEntity(p.east(2));
    }
    private static PipeWalk.End first(ServerPlayer v,BlockPos p) {
        return ItemWalk.read(v,p,Direction.EAST,4).ends().getFirst();
    }

    @GameTest(structure=ROOM)
    public void tracePredictsSortedDeliveryWithoutMoving(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);var v=carrier(h);
        var sorter=line(l,p);
        var src=(Container)l.getBlockEntity(p.west());
        var dst=(Container)l.getBlockEntity(p.east(3));
        src.setItem(0,new ItemStack(Items.APPLE,5));
        h.assertTrue(first(v,p).name().equals("Sorter filter"),"Reject absent pattern");
        sorter.setItem(0,new ItemStack(Items.APPLE));
        var r=ItemWalk.read(v,p,Direction.EAST,4);
        var end=r.ends().getFirst();
        h.assertTrue(r.kind()==PipeWalk.Kind.ITEM && end.state()==State.SPACE && end.last(p).equals(p.east(3)),"Follow the sorter into its store "+r);
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),l.registryAccess());
        try {
            PipeWalk.Report.CODEC.encode(buf,r);
            h.assertTrue(PipeWalk.Report.CODEC.decode(buf).equals(r),"Wire format retains the sample route");
        } finally {buf.release();}
        h.assertTrue(dst.isEmpty() && src.getItem(0).getCount()==5 && v.getOffhandItem().getCount()==2,"No speculative moves");
        var store=ItemStorage.SIDED.find(l,p.west(),Direction.EAST);
        h.assertTrue(ItemNetworks.push(l,p,Direction.EAST,store,1,java.util.Set.of(p.west()))==1
                && dst.getItem(0).is(Items.APPLE),"Real delivery agrees");
        for(int i=0;i<dst.getContainerSize();i++)dst.setItem(i,new ItemStack(Items.STONE,64));
        h.assertTrue(first(v,p).state()==State.STOP,"Full");
        dst.setItem(3,new ItemStack(Items.APPLE,63));
        h.assertTrue(first(v,p).state()==State.SPACE,"One matching slot");
        var named=new ItemStack(Items.APPLE,63);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Different"));
        dst.setItem(3,named);
        h.assertTrue(first(v,p).state()==State.STOP,"Components matter");
        h.assertTrue(ItemWalk.read(v,p,Direction.WEST,8).ends().getFirst().steps().isEmpty(),"Reject intake");
        v.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        h.assertTrue(first(v,p).name().equals("Bring a sample"),"Empty hand hint");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void honorsPaintAndDoesNotRollLoot(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);var v=carrier(h);
        l.setBlockAndUpdate(p,pipe().defaultBlockState());
        var paint=IndustrialTransport.BLOCKS.get("jimta_pipe_lapis_item").defaultBlockState();
        var filter=IndustrialTransport.BLOCKS.get("jimta_pipe_daizuli_item").defaultBlockState();
        l.setBlockAndUpdate(p.east(),paint);
        l.setBlockAndUpdate(p.east(2),filter);
        l.setBlockAndUpdate(p.east(3),Blocks.CHEST.defaultBlockState());
        h.assertTrue(first(v,p).state()==State.SPACE,"Matching colour reaches chest");
        l.setBlockAndUpdate(p.east(),paint.setValue(IndustrialTransportDevices.ColorPipe.COLOR,2));
        h.assertTrue(first(v,p).state()==State.STOP && first(v,p).last(p).equals(p.east(2)),"Wrong paint stops at filter");
        l.setBlockAndUpdate(p.east(),paint);
        var chest=(ChestBlockEntity)l.getBlockEntity(p.east(3));
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
        h.assertTrue(first(v,p).state()==State.CHECK && chest.getLootTable()!=null,"Never roll a sealed chest");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void loopsAndBranchesAreBounded(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);var v=carrier(h);
        for(int x=0;x<8;x++)for(int z=0;z<8;z++)l.setBlockAndUpdate(p.offset(x,0,z),pipe().defaultBlockState());
        l.setBlockAndUpdate(p.east().above(),Blocks.BARREL.defaultBlockState());
        var r=ItemWalk.read(v,p,Direction.EAST,4);
        h.assertTrue(r.partial() && r.ends().size()==1 && r.ends().getFirst().steps().size()==2,"Find short outlet, bound loop and flag partial");
        h.succeed();
    }
}
