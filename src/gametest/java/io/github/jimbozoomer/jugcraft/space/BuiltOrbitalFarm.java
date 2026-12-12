package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.machine.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDairyVoyage.*;
import static io.github.jimbozoomer.jugcraft.space.Milkglass.*;
import static io.github.jimbozoomer.jugcraft.space.MoonDairy.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Two-client construction fixture. Supply inventory, a single orbital anchor
 * and EVA viewpoints. Use survival placement, menus, buckets and carriers.
 * Never set machine inventories, pressure, power, crop age or animal age. */
public final class BuiltOrbitalFarm {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static final BlockPos VENT=BASE.offset(-3,2,1), INNER=BASE.south(4), OUTER=BASE.south(7);
    private static final Block GENERATOR=JugcraftMachines.MACHINES.get(MachineKind.COAL_GENERATOR);
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void stand(ServerPlayer p,BlockPos at,Direction look){
        p.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);
        p.setYRot(look.toYRot());p.setYHeadRot(look.toYRot());p.setXRot(0);
    }
    private static void hold(ServerPlayer p,ItemLike item,int n){
        p.setItemInHand(HAND,new ItemStack(item,n));
    }
    private static void use(ServerPlayer p,BlockPos support,Direction face,boolean sneak){
        var hit=new BlockHitResult(Vec3.atCenterOf(support).relative(face,.5),face,support,false);
        check(p.getEyePosition().distanceTo(hit.getLocation())<4.5,"Out of reach "+support);
        p.setShiftKeyDown(sneak);
        try{
            var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,hit);
            check(result.consumesAction(),"Use "+support+" with "+p.getMainHandItem()+" returned "+result);
        }finally{p.setShiftKeyDown(false);}
    }
    private static void place(ServerPlayer p,BlockPos pos,Block block,Direction face,Direction look){
        p.setYRot(look.toYRot());
        var support=pos.relative(face.getOpposite());
        check(!p.level().isEmptyBlock(support),"Missing backing at "+support);
        hold(p,block,1);
        use(p,support,face,true);
        check(p.level().getBlockState(pos).is(block) && p.getMainHandItem().isEmpty(),
                "Survival placement "+block+" at "+pos+" from "+p.position()+" got "+p.level().getBlockState(pos));
    }
    private static void shell(ServerPlayer p,BlockPos pos){
        if(!p.level().isEmptyBlock(pos))return;
        for(var dir:List.of(Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST,Direction.DOWN)){
            if(p.level().isEmptyBlock(pos.relative(dir.getOpposite())))continue;
            // Work along the exposed face. For ceiling panels approach from above.
            stand(p,dir==Direction.UP ? pos.above() : pos.relative(dir,2).below(),Direction.NORTH);
            place(p,pos,HULL,dir,Direction.NORTH);
            return;
        }
        throw new AssertionError("Detached hull panel "+pos);
    }

    /** Open the actual block menu and shift the supplied stack out of the
     * selected hotbar slot. Check both sides of the transfer. */
    private static void insert(ServerPlayer p,BlockPos at,ItemStack supply){
        p.setItemInHand(HAND,ItemStack.EMPTY);
        use(p,at,Direction.UP,false);
        var menu=p.containerMenu;
        check(menu!=p.inventoryMenu,"No menu at "+at);
        p.setItemInHand(HAND,supply);
        var slot=menu.slots.stream().filter(s->s.container==p.getInventory() && s.getItem()==supply).findFirst().orElseThrow();
        menu.clicked(slot.index,0,ContainerInput.QUICK_MOVE,p);
        check(p.getMainHandItem().isEmpty(),"Menu refused "+supply+" at "+at);
        p.closeContainer();
    }

    public static void build(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var crew=server.getPlayerList().getPlayers();
        check(crew.size()==2,"Two builders");
        var a=crew.getFirst();var b=crew.getLast();
        for(var p:crew){
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(w,BASE.getX()+9.5,BASE.getY(),BASE.getZ()+.5,Set.of(),180,0,true);
        }
        // Adult Moon Cows need a two-block path around the processing column.
        // Give them a shared aisle behind it when the calves grow up.
        int north=-4;
        var anchor=BASE.offset(-3,-1,north);
        check(w.isEmptyBlock(anchor),"Need an unused orbit");
        w.setBlockAndUpdate(anchor,HULL.defaultBlockState());
        for(int y=-1;y<=9;y++){
            for(int z=north;z<=4;z++)for(int x=-3;x<=3;x++){
                if(y!=-1 && y!=9 && z!=north && z!=4 && Math.abs(x)!=3)continue;
                var at=BASE.offset(x,y,z);
                if(at.equals(VENT) || at.equals(INNER) || at.equals(INNER.above()))continue;
                shell(x<0 ? a : b,at);
            }
        }
        for(int z=5;z<=7;z++)for(int y=-1;y<=2;y++)for(int x=-1;x<=1;x++)
            if(x!=0 || y==-1 || y==2)shell(b,BASE.offset(x,y,z));
        stand(b,INNER.south(),Direction.NORTH);
        place(b,INNER,Station.HATCH,Direction.UP,Direction.NORTH);
        stand(b,OUTER.north(),Direction.SOUTH);
        place(b,OUTER,Station.HATCH,Direction.UP,Direction.SOUTH);
        check(w.getBlockState(INNER).getValue(PressureDoor.FACING)==Direction.SOUTH
                && w.getBlockState(OUTER).getValue(PressureDoor.FACING)==Direction.NORTH,"Opposed bulkheads");

        stand(a,VENT.east(2).below(),Direction.WEST);
        place(a,VENT,Station.SUPPORT,Direction.UP,Direction.WEST);
        for(int i=0;i<4;i++){
            hold(a,Items.WATER_BUCKET,1);
            use(a,VENT,Direction.EAST,false);
            check(a.getMainHandItem().is(Items.BUCKET),"Empty bucket");
        }
        stand(a,VENT.west(3).south(2),Direction.WEST);
        place(a,VENT.west(),GENERATOR,Direction.WEST,Direction.WEST);
        insert(a,VENT.west(),new ItemStack(Items.CHARCOAL,32));
        stand(a,BASE.south(2),Direction.NORTH);
        Block[] column={Blocks.BARREL,Blocks.HOPPER,RACK,Blocks.HOPPER,PRESS,Blocks.HOPPER,VAT,Blocks.HOPPER};
        for(int i=0;i<column.length;i++){
            var at=BASE.above(i);
            stand(b,at.south(2).below(i==0?0:1),Direction.NORTH);
            place(b,at,column[i],Direction.UP,Direction.NORTH);
        }
        stand(b,BASE.above().south(2),Direction.NORTH);
        place(b,BASE.above(2).east(),RACK,Direction.EAST,Direction.NORTH);
        place(b,BASE.above(2).west(),LunarChoir.LIGHT,Direction.WEST,Direction.NORTH);
        stand(b,BASE.above(5).south(2),Direction.NORTH);
        var starter=BASE.above(6).west();
        place(b,starter,Blocks.HOPPER,Direction.WEST,Direction.NORTH);
        insert(b,starter,new ItemStack(CULTURE));
        for(int s:new int[]{-1,1}){
            var p=s<0?a:b;
            stand(p,BASE.offset(s,0,2),Direction.NORTH);
            place(p,BASE.offset(2*s,0,1),BED,Direction.UP,Direction.NORTH);
            // Light the growing bed from the south wall.
            place(p,BASE.offset(2*s,2,3),LunarChoir.LIGHT,Direction.NORTH,Direction.NORTH);
            hold(p,CARRIER,1);
            stand(p,BASE.offset(2*s,0,-1),Direction.NORTH);
            use(p,BASE.offset(s,-1,-2),Direction.UP,false);
            check(p.getMainHandItem().isEmpty(),"Released a calf from a carrier");
        }
        System.out.println("[built-farm] Two survival builders closed the hull, supplied water, fuel and starter, and released calves");
    }

    private static List<MoonCow> cows(ServerLevel w){
        return w.getEntitiesOfClass(MoonCow.class,new AABB(BASE).inflate(6));
    }
    public static void raise(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var animals=cows(w);
        check(animals.size()==2,"Two calves from carriers");
        int i=0;
        for(var p:server.getPlayerList().getPlayers()){
            var calf=animals.get(i++);
            hold(p,CLOVER,64);
            for(int n=0;n<55 && calf.isBaby();n++)calf.mobInteract(p,HAND);
            check(p.getMainHandItem().getCount()<64,"Calf ate supplied Silver Clover");
            p.setItemInHand(HAND,ItemStack.EMPTY);
        }
    }

    public static void cycle(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var p=server.getPlayerList().getPlayers().getFirst();
        var unit=(LifeSupport.Unit)w.getBlockEntity(VENT);
        System.out.println("[built-farm] seal="+unit.seal+" air="+unit.air+" water="+unit.water.millibuckets()
                +" power="+unit.power.getAmount()+" herd ages="+cows(w).stream().map(MoonCow::getAge).toList());
        check(Atmosphere.of(w).safe(p),"Generator and water must pressurize the cabin");
        stand(p,INNER.north(),Direction.SOUTH);
        use(p,INNER,Direction.NORTH,false);
    }
    public static void cross(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var p=server.getPlayerList().getPlayers().getFirst();
        check(w.getBlockState(INNER).getValue(PressureDoor.OPEN),"Inner door opened");
        stand(p,INNER.south(),Direction.SOUTH);
        use(p,OUTER,Direction.NORTH,false);
        check(!w.getBlockState(INNER).getValue(PressureDoor.OPEN),"Other door closes");
    }
    public static void back(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var p=server.getPlayerList().getPlayers().getFirst();
        check(w.getBlockState(OUTER).getValue(PressureDoor.OPEN),"Outer door opened");
        use(p,INNER,Direction.SOUTH,false);
    }

    public static void supply(MinecraftServer server){
        var w=server.getLevel(ORBIT);
        var first=server.getPlayerList().getPlayers().getFirst();
        check(w.getBlockState(INNER).getValue(PressureDoor.OPEN)
                && !w.getBlockState(OUTER).getValue(PressureDoor.OPEN),"Cycle back without exposing the cabin");
        stand(first,INNER.north(),Direction.SOUTH);
        use(first,INNER,Direction.NORTH,false);
        var adults=cows(w);
        check(adults.size()==2 && adults.stream().noneMatch(MoonCow::isBaby),"Both calves grew up");
        int i=0;
        for(var p:server.getPlayerList().getPlayers()){
            int side=i==0?-1:1;
            var cow=adults.get(i++);
            var bed=BASE.offset(2*side,0,1);
            stand(p,BASE.offset(side,0,2),Direction.NORTH);
            check(w.getBlockState(bed).getValue(AGE)==3,"Clover matured in the cabin");
            p.setItemInHand(HAND,ItemStack.EMPTY);
            use(p,bed,Direction.UP,false);
            check(p.getInventory().countItem(CLOVER)==3,"Three harvested clover");
            for(int slot=0;slot<p.getInventory().getContainerSize();slot++){
                if(p.getInventory().getItem(slot).is(CLOVER)){
                    var feed=p.getInventory().removeItem(slot,1);
                    var rest=p.getMainHandItem();
                    p.setItemInHand(HAND,feed);
                    cow.mobInteract(p,HAND);
                    check(cow.isInLove(),"Bred with station-grown clover");
                    p.setItemInHand(HAND,rest);
                    break;
                }
            }
            if(!p.getMainHandItem().isEmpty()){
                var rest=p.getMainHandItem();
                p.setItemInHand(HAND,ItemStack.EMPTY);
                p.getInventory().add(rest);
            }
            hold(p,TIN,1);
            cow.mobInteract(p,HAND);
            ItemStack milk=ItemStack.EMPTY;
            for(int slot=0;slot<p.getInventory().getContainerSize();slot++)
                if(p.getInventory().getItem(slot).is(MILK.asItem())){milk=p.getInventory().removeItem(slot,1);break;}
            check(!milk.isEmpty(),"Filled a can from the raised cow");
            stand(p,BASE.offset(side,6,2),Direction.NORTH);
            insert(p,BASE.above(7),milk);
            stand(p,BASE.offset(side,0,2),Direction.NORTH);
        }
        System.out.println("[built-farm] Airlock cycled, both beds harvested, two milk cans submitted through the hopper menu");
    }

    static boolean joined(ServerLevel w){
        var state=w.getBlockState(BASE.above(2));
        var east=w.getBlockState(BASE.above(2).east());
        if(!state.is(RACK) || !east.is(RACK))return false;
        var front=state.getValue(StationFittings.FACE);
        if(front.getAxis()!=Direction.Axis.Z || east.getValue(StationFittings.FACE)!=front)return false;
        boolean left=front.getClockWise()==Direction.EAST;
        return state.getValue(AgingRack.LEFT)==left && state.getValue(AgingRack.RIGHT)!=left
                && east.getValue(AgingRack.RIGHT)==left && east.getValue(AgingRack.LEFT)!=left;
    }
}
