package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class SocketGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";

    @GameTest(structure=ROOM)
    public void everyPortRotates(GameTestHelper h) {
        var master=new BlockPos(-29990000,-57,22111355);
        for(var at:new BlockPos[]{master,BlockPos.ZERO,new BlockPos(1024,319,-340000)}) {
            var copy=MachineAnchor.read(i->(short)MachineAnchor.word(at,i),0);
            h.assertTrue(at.equals(copy),"Coordinates survive signed menu words");
        }
        int count=0;
        for(var block:BuiltInRegistries.BLOCK) if(block instanceof FormMachineBlock b) {
            var f=b.form();
            int m=f.controllerCell();
            for(var d:Direction.Plane.HORIZONTAL) for(var p:f.ports()) {
                var world=MachineAnchor.at(master,d,p.column()-f.column(m),p.row()-f.row(m),p.layer()-f.layer(m));
                h.assertTrue(world.equals(f.cellPos(master,d,f.cellIndex(p.column(),p.row(),p.layer()))),"Map agrees with "+p.name()+" facing "+d);
                h.assertTrue(FormSide.of(p.side().world(d),d)==p.side(),"Face rotates too");
                count++;
            }
        }
        h.assertTrue(count>100,"Exercise registered forms");
        System.out.println("Checked "+count+" installed port orientations");
        h.succeed();
    }
    @GameTest(structure=ROOM)
    public void usableSharedDrawOffs(GameTestHelper h) {
        for(var k:MachineKind.values()) if(k.isFluidProcessor()) {
            var shape=k.footprint();
            var spec=k.fluidSpec();
            for(int i=0;i<spec.tanks();i++) {
                boolean out=!spec.isInput(i);
                int tank=out?i-spec.inputTanks().size():i;
                var options=MachineSockets.options(k,shape,tank,out);
                h.assertFalse(options.isEmpty(),"At least one face for "+k+" tank "+i);
                for(var option:options) {
                    var at=shape.offsets().get(option.part());
                    var d=option.side().world(Direction.NORTH);
                    h.assertFalse(shape.offsets().contains(at.relative(d)),"Never directs a pipe into another part");
                    if(out && k.outputLayer(tank)>=0)h.assertTrue(k.outputLayer(tank)==at.getY(),"Correct draw-off layer");
                    if(!out && k==MachineKind.CHEMICAL_REACTOR && tank==2)h.assertTrue(d==Direction.UP,"Third feed only from top");
                }
            }
        }
        h.succeed();
    }
    @GameTest(structure=ROOM)
    public void actualRotatedIntakes(GameTestHelper h) {
        var l=h.getLevel();
        var b=IndustrialForms.BRINE_CONCENTRATOR;
        var f=b.form();
        var feed=f.ports().stream().filter(p->p.kind()==FormPort.Kind.FLUID_IN).findFirst().orElseThrow();
        int i=0;
        for(var d:Direction.Plane.HORIZONTAL) {
            var origin=h.absolutePos(new BlockPos(6+i++*8,2,9));
            var s=b.defaultBlockState().setValue(MachineBlock.FACING,d);
            l.setBlock(origin,s,Block.UPDATE_ALL);
            b.setPlacedBy(l,origin,s,null,ItemStack.EMPTY);
            var port=MachineAnchor.at(origin,d,feed.column(),feed.row(),feed.layer());
            var face=feed.side().world(d);
            h.assertTrue(b.masterPos(port,l.getBlockState(port)).equals(origin),"Marked block belongs to this installation");
            var water=FluidVariant.of(PetroFluids.SEAWATER.source());
            try(var tx=Transaction.openOuter()) {
                var wrong=FluidStorage.SIDED.find(l,port,face.getOpposite());
                h.assertTrue(wrong==null || wrong.insert(water,FluidConstants.BUCKET,tx)==0,"Same part, wrong face rejects the batch");
                var right=FluidStorage.SIDED.find(l,port,face);
                h.assertTrue(right!=null && right.insert(water,FluidConstants.BUCKET,tx)==FluidConstants.BUCKET,"Selected intake accepts seawater");
                tx.commit();
            }
            var node=(FormMachineBlockEntity)l.getBlockEntity(origin);
            h.assertTrue(node.tanks().input(0).millibuckets()==1000,"Exactly one bucket arrived");
            var from=port.relative(face);
            l.setBlockAndUpdate(from,JugcraftFluids.FLUID_FILTER.defaultBlockState());
            ((FluidFilterBlockEntity)l.getBlockEntity(from)).setFilter(water);
            var result=PipeWalk.read(TestPlayers.survivor(h),from,face.getOpposite(),3).ends().getFirst();
            h.assertTrue(result.last(from).equals(port) && result.state()==PipeWalk.State.SPACE,"Trace agrees with the real rotated inlet "+result);
            h.assertTrue(node.tanks().input(0).millibuckets()==1000,"An inspection changes no contents");
        }
        h.succeed();
    }
}
