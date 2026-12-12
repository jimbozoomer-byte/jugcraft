package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

/** Spend the guide's entire starting basket through ordinary crafting slots.
 * No recipe overrides, precharged equipment, extra launch tiles or fuel. */
public final class MarsFirstFlightGameTests {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static int find(AbstractContainerMenu m,int start,ItemLike item){
        for(int i=start;i<m.slots.size();i++)if(m.getSlot(i).getItem().is(item.asItem()))return i;
        throw new AssertionError("Missing "+item);
    }
    private static void click(ServerPlayer p,int slot,int button,ContainerInput type){
        p.containerMenu.clicked(slot,button,type,p);
    }
    static void make(ServerPlayer p,ItemLike result,int count,String pattern,Map<Character,ItemLike> key){
        var m=p.containerMenu;
        check(m instanceof CraftingMenu,"Open a workbench first");
        for(int i=0;i<pattern.length();i++){
            char c=pattern.charAt(i);
            if(c==' ')continue;
            int source=find(m,10,key.get(c));
            click(p,source,0,ContainerInput.PICKUP);
            click(p,1+i,1,ContainerInput.PICKUP);
            if(!m.getCarried().isEmpty())click(p,source,0,ContainerInput.PICKUP);
        }
        var output=m.getSlot(0).getItem();
        check(output.is(result.asItem()) && output.getCount()==count,"Expected "+count+" "+result+" but got "+output);
        click(p,0,0,ContainerInput.QUICK_MOVE);
        for(int i=0;i<10;i++)check(!m.getSlot(i).hasItem(),"Unexpected remainder in grid "+i);
        check(m.getCarried().isEmpty(),"Workbench cursor");
    }
    static void craft(ServerPlayer p){
        var key=new HashMap<Character,ItemLike>();
        var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
        Map.of('A',"aluminum_plate",'S',"steel_plate",'B',"basic_circuit",'C',"advanced_circuit",
                'M',"electric_motor",'R',"rubber").forEach((k,id)->key.put(k,registry.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id(id))));
        key.putAll(Map.of('I',Items.IRON_INGOT,'G',Items.GLASS,'W',Items.WOOL.white(),'K',Items.COAL_BLOCK,
                'P',Items.BLAZE_POWDER,'D',Items.REDSTONE));
        key.put('h',HULL);key.put('r',RIB);key.put('p',PAD);key.put('g',WINDOW);key.put('c',CYLINDER);
        make(p,HULL,16," A AIA A ",key);
        make(p,RIB,4,"ShS",key);
        make(p,WINDOW,8,"GGGGhGGGG",key);
        for(int i=0;i<2;i++)make(p,PAD,1,"SrShBhSrS",key);
        make(p,KIT,1,"ACAghgMpM",key);
        make(p,FUEL,4," D KPK A ",key);
        for(int i=0;i<2;i++)make(p,CYLINDER,1," R AGA A ",key);
        make(p,PACK,1,"W WAcARBR",key);
        make(p,LEGS,1,"AWAW WR R",key);
        make(p,BOOTS,1,"A AR R",key);
        make(p,HELMET,1,"AAAG G R ",key);
        p.closeContainer();
    }
    static void hold(ServerPlayer p,ItemLike item){
        check(p.containerMenu==p.inventoryMenu,"Close previous menu");
        int slot=find(p.inventoryMenu,9,item);
        int hotbar=p.getInventory().getSelectedSlot();
        if(slot!=36+hotbar)click(p,slot,hotbar,ContainerInput.SWAP);
        check(p.getMainHandItem().is(item.asItem()),"Select "+item);
    }
    static void use(ServerPlayer p,ItemLike item){
        hold(p,item);
        check(p.gameMode.useItem(p,p.level(),p.getMainHandItem(),MAIN_HAND).consumesAction(),"Use "+item);
    }
    static void top(ServerPlayer p,BlockPos q){
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(q.above()),Direction.UP,q,false);
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),MAIN_HAND,hit);
    }
    static void dress(ServerPlayer p){
        for(var item:List.of(HELMET,PACK,LEGS,BOOTS,CYLINDER,AIR,CYLINDER))use(p,item);
        check(Suit.sealed(p) && Suit.air(p.getItemBySlot(EquipmentSlot.CHEST))==720
                && p.getInventory().countItem(AIR)==1,"Ready with a full suit and one refill");
    }
    static Lander launchPad(ServerPlayer p,BlockPos pad){
        hold(p,PAD);
        top(p,pad.below());
        check(p.level().getBlockState(pad).is(PAD),"Place second launch tile");
        hold(p,KIT);
        top(p,pad);
        var ships=p.level().getEntitiesOfClass(Lander.class,new AABB(pad).inflate(3));
        check(ships.size()==1,"Expected one lander. Check the five-wide clearance at "+pad);
        var ship=ships.getFirst();
        ship.interact(p,MAIN_HAND,Vec3.ZERO);
        check(ship.pilot()==p,"Pilot seat");
        ship.openCustomInventoryScreen(p);
        click(p,find(p.containerMenu,9,FUEL),0,ContainerInput.QUICK_MOVE);
        check(ship.fuel()==4,"Four legs from one batch");
        p.closeContainer();
        return ship;
    }

    @GameTest public void lastCylinderAndSplitStack(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var hand=net.minecraft.world.InteractionHand.OFF_HAND;
        var pack=new ItemStack(PACK);
        p.setItemSlot(EquipmentSlot.CHEST,pack);
        p.setItemInHand(hand,new ItemStack(CYLINDER,2));
        p.gameMode.useItem(p,p.level(),p.getItemInHand(hand),hand);
        check(p.getOffhandItem().is(CYLINDER) && p.getOffhandItem().getCount()==1
                && p.getInventory().countItem(AIR)==1,"Split one refill into the inventory");
        p.gameMode.useItem(p,p.level(),p.getItemInHand(hand),hand);
        check(p.getOffhandItem().is(AIR),"Last empty becomes a full cylinder in the same hand");
        p.gameMode.useItem(p,p.level(),p.getItemInHand(hand),hand);
        check(p.getOffhandItem().is(CYLINDER) && Suit.air(pack)==720,"Last full returns its shell");
        h.succeed();
    }

    @GameTest public void listedMaterials(GameTestHelper h){
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var pad=h.absolutePos(BlockPos.ZERO).atY(185);
        var bench=pad.south(4);
        var base=pad.below();
        Lander ship=null;
        try{
            p.snapTo(Vec3.atBottomCenterOf(pad.south(3)),180,0);
            w.setBlockAndUpdate(bench,Blocks.CRAFTING_TABLE.defaultBlockState());
            w.setBlockAndUpdate(base,Blocks.STONE.defaultBlockState());
            for(var s:FlightManual.supplies())check(p.getInventory().add(new ItemStack(s.item(),s.needed())),"Room for "+s);
            top(p,bench);
            craft(p);
            for(var s:FlightManual.supplies())check(p.getInventory().countItem(s.item())==0,"Excess "+s.item());
            check(p.getInventory().countItem(HULL.asItem())==9 && p.getInventory().countItem(WINDOW.asItem())==6,"Spare hull and glass");
            dress(p);
            ship=launchPad(p,pad);
            System.out.println("[packing] Crafted and boarded from exactly the displayed basket");
        }finally{
            p.closeContainer();
            p.stopRiding();
            if(ship!=null)ship.discard();
            for(var q:List.of(bench,pad,base))w.removeBlock(q,false);
        }
        h.succeed();
    }
}
