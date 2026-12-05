package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.logistics.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import io.github.jimbozoomer.jugcraft.machine.form.FormMachineBlock;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** A sample's possible destinations, never an insertion simulation. No capability calls, item moves,
 * loot rolls, ticket creation or network cache changes. Colour is part of a route through a loop. */
public final class ItemWalk {
    private record Hop(BlockPos pos,int color,List<Direction> steps,boolean sorter) {}
    private record Visit(BlockPos pos,int color) {}
    private final ServerPlayer viewer;
    private final ServerLevel level;
    private final BlockPos start;
    private BlockPos intake;
    private final ItemStack sample;
    private final ItemVariant variant;
    private final String name;
    private final Queue<Hop> queue=new ArrayDeque<>();
    private final Set<Visit> seen=new HashSet<>();
    private final Set<List<Direction>> reported=new HashSet<>();
    private final List<End> ends=new ArrayList<>();
    private boolean partial;

    private ItemWalk(ServerPlayer p,BlockPos start) {
        this.viewer=p;this.level=p.level();this.start=start;
        sample=p.getOffhandItem();
        variant=ItemVariant.of(sample);
        String type=sample.isEmpty()?"":sample.getItem().getDefaultInstance().getItemName().getString();
        name=type.length()>44?type.substring(0,43)+"…":type;
    }
    static boolean supports(Block b) {
        return b instanceof ItemPipeBlock || b instanceof PneumaticExtractorBlock || b instanceof ItemSorterBlock;
    }
    public static Report read(ServerPlayer p,BlockPos start,Direction side,int menu) {
        if(!LineSurvey.allowed(p,start))throw new IllegalArgumentException("Unavailable source");
        var w=new ItemWalk(p,start);
        w.inspect(side);
        return new Report(menu,start,side,p.level().getGameTime(),Kind.ITEM,w.partial,List.copyOf(w.ends));
    }
    private boolean open(BlockPos from,BlockPos next) {
        if(LineSurvey.allowed(viewer,next) && ClaimTransfers.allowed(level,from,next)
                && ClaimTransfers.allowed(level,start,next))return true;
        partial=true;
        return false;
    }
    private void say(List<Direction> steps,State state,String title,String detail) {
        if(ends.size()>=PipeWalk.RESULTS) {partial=true;return;}
        if(!reported.add(steps))return;
        ends.add(End.straight(state,title,name.isEmpty()?detail:name+" / "+detail,steps));
    }
    private void inspect(Direction side) {
        var s=level.getBlockState(start);
        var source=LineSurvey.controller(level,start);
        if(sample.isEmpty()) {
            say(List.of(),State.CHECK,"Bring a sample","Hold one example in your off hand and reopen the probe. It stays in your hand.");
            return;
        }
        if(!(supports(s.getBlock()) || s.getBlock() instanceof MachineBlock || s.getBlock() instanceof FormMachineBlock)
                || !LineSurvey.itemSide(s,source,side,true)) {
            say(List.of(),State.STOP,"Choose an outlet","Pick the sending face of an item pipe, extractor, sorter or mapped machine.");
            return;
        }
        if(s.getBlock() instanceof PneumaticExtractorBlock) {
            Direction d=s.getValue(PneumaticExtractorBlock.FACING);
            intake=start.relative(d);
            if(!open(start,intake)) {
                say(List.of(),State.CHECK,"Check intake","The supply side could not be inspected.");
                return;
            }
            if(!TransportAttachments.openEdge(level,start,d)) {
                say(List.of(),State.STOP,"Covered intake","Check the join behind the extractor.");
                return;
            }
        }
        if(source instanceof ItemSorterBlockEntity sorter && !sorter.matches(variant)) {
            say(List.of(),State.STOP,"Sorter filter","This sorter needs a matching filter sample.");
            return;
        }
        visit(new Hop(start,-1,List.of(),source instanceof ItemSorterBlockEntity),side);
        while(!queue.isEmpty() && ends.size()<PipeWalk.RESULTS) {
            Hop h=queue.remove();
            var state=level.getBlockState(h.pos);
            if(h.sorter) visit(h,state.getValue(ItemSorterBlock.FACING));
            else for(var d:Direction.values())visit(h,d);
        }
        if(!queue.isEmpty())partial=true;
        if(ends.isEmpty())say(List.of(),State.CHECK,partial?"Incomplete route":"No known receiver",
                "Check the last connection, loaded chunks and access. Only known storage can be read.");
    }
    private void visit(Hop h,Direction d) {
        var next=h.pos.relative(d);
        if(next.equals(start)||next.equals(intake)||!open(h.pos,next))return;
        if(!h.steps.isEmpty() && h.steps.getLast()==d.getOpposite())return;
        var s=level.getBlockState(next);
        if(s.isAir()) {
            if(h.pos.equals(start)||h.sorter)say(h.steps,State.STOP,"Open outlet","Connect a receiver at this face.");
            return;
        }
        var own=level.getBlockState(h.pos);
        var pipe=own.getBlock() instanceof ItemPipeBlock b?b:null;
        if(pipe!=null && !pipe.routesTo(own,d,s)) {
            if(h.pos.equals(start))say(h.steps,State.STOP,"Wrong direction","Choose a downstream face.");
            return;
        }
        if(!h.pos.equals(start) && !h.sorter && !(s.getBlock() instanceof EntityBlock || s.getBlock() instanceof ItemPipeBlock
                || s.getBlock() instanceof MachineBlock || s.getBlock() instanceof FormMachineBlock))return;
        var path=new ArrayList<>(h.steps);path.add(d);
        List<Direction> steps=List.copyOf(path);
        if(!TransportAttachments.openEdge(level,h.pos,d)) {
            say(steps,State.STOP,"Covered joint","Check the attachments on both sides.");
            return;
        }
        int color=pipe==null?h.color:pipe.routeColor(level,h.pos,own,variant,h.color);
        if(color< -1) {
            say(h.steps,State.STOP,"Pipe filter","The sample or incoming colour fails this pipe. Start upstream of the paint source.");
            return;
        }
        // Transport only carries colour along pipe routes, including entry and exit edges.
        int painted=pipe!=null || !h.sorter && s.getBlock() instanceof ItemPipeBlock
                ?TransportAttachments.routeAcross(level,h.pos,d,color):-1;
        if(painted< -1) {
            say(steps,State.STOP,"Colour mismatch","Check the paint on the two facing connections.");
            return;
        }
        if(s.getBlock() instanceof ItemPipeBlock other) {
            if(h.sorter) say(steps,State.STOP,"Sorter needs storage","Face the sorter into a receiving inventory.");
            else if(pipe!=null && (!pipe.joins(own,s)||!other.joins(s,own)))
                say(steps,State.STOP,"Separate lines","These pipe types do not join.");
            else enqueue(next,painted,steps,false);
            return;
        }
        var peer=LineSurvey.controller(level,next);
        if(peer!=null && peer==LineSurvey.controller(level,start))return;
        if(peer instanceof ItemSorterBlockEntity sorter) {
            if(s.getValue(ItemSorterBlock.FACING)==d.getOpposite())
                say(steps,State.STOP,"Sorter reversed","The arrow must point into the receiving inventory.");
            else if(!sorter.matches(variant))say(steps,State.STOP,"Sorter filter","The filter has no matching sample.");
            else enqueue(next,-1,steps,true);
        } else if(s.is(Blocks.BARREL) || s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST)) {
            if(!(peer instanceof RandomizableContainerBlockEntity box) || box.getLootTable()!=null
                    || (s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE)!=ChestType.SINGLE)
                    || box.collectComponents().has(DataComponents.LOCK)) {
                say(steps,State.CHECK,"Check storage","Inspect this container locally. Only ordinary single chests and barrels are measured.");
                return;
            }
            boolean preferred=pipe!=null && pipe.prefersAdjacentInventory();
            String label=h.sorter?"Sorted storage":preferred?"Preferred store":"Storage";
            for(int i=0;i<box.getContainerSize();i++) {
                var stack=box.getItem(i);
                if(stack.isEmpty() || (ItemStack.isSameItemSameComponents(stack,sample) && stack.getCount()<box.getMaxStackSize(stack))) {
                    say(steps,State.SPACE,label,"Room for this sample. Check supply and extraction separately.");
                    return;
                }
            }
            say(steps,State.STOP,label+" full","No free slot or matching stack with room.");
        } else if(s.getBlock() instanceof MachineBlock || s.getBlock() instanceof FormMachineBlock) {
            if(LineSurvey.itemSide(s,peer,d.getOpposite(),false))
                say(steps,State.CHECK,"Machine inlet","Face accepts items. Check the recipe, active slots and space on the machine.");
            else say(steps,State.CHECK,"Check machine face","No mapped input here. Inspect the machine sides.");
        } else if(h.pos.equals(start) || h.sorter || peer instanceof net.minecraft.world.Container) {
            say(steps,State.CHECK,"Check destination","Inspect this connection locally. No inventory test was made.");
        }
    }
    private void enqueue(BlockPos p,int color,List<Direction> steps,boolean sorter) {
        var v=new Visit(p,color);
        if(seen.contains(v))return;
        if(seen.size()>=PipeWalk.PIPES){partial=true;return;}
        seen.add(v);
        var s=level.getBlockState(p);
        if(s.getBlock() instanceof ItemPipeBlock b && b.routeColor(level,p,s,variant,color)< -1) {
            say(steps,State.STOP,"Pipe filter","The sample or incoming colour fails this pipe. Begin before the paint source.");
            return;
        }
        queue.add(new Hop(p,color,steps,sorter));
    }
}
