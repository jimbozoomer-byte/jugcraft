package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Overworld workshop -> pyramid -> lower Cantor -> projector -> all
 * three films -> original pad. No grants or terrain edits after outfitting.
 * MarsJourneyReview runs the trip in a normal seeded save. Travel along
 * the paths is accelerated. Clues come from this world's seed. */
public final class MarsJourneyGameTests {
    private ServerPlayer p;
    private ExpeditionPath path;
    private Lander ship;
    private BlockPos home;
    private void empty(){
        if(p.getMainHandItem().isEmpty())return;
        for(int i=9;i<45;i++)if(!p.inventoryMenu.getSlot(i).hasItem()){
            p.inventoryMenu.clicked(i,p.getInventory().getSelectedSlot(),ContainerInput.SWAP,p);
            check(p.getMainHandItem().isEmpty(),"Free the hand");
            return;
        }
        throw new AssertionError("Inventory full");
    }
    private void touch(BlockPos q,ItemLike item,boolean sneak){
        if(item==null)empty();else hold(p,item);
        var hit=path.reach(q);
        p.setShiftKeyDown(sneak);
        try{
            var result=p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),MAIN_HAND,hit);
            check(result.consumesAction(),"No interaction at "+q+" "+p.level().getBlockState(q)+" with "+item+" "+result);
        }finally{p.setShiftKeyDown(false);}
    }
    private void touch(BlockPos q){touch(q,null,false);}
    private void earned(ItemLike item){check(p.getInventory().countItem(item.asItem())==1,"Missing or duplicate "+item);}
    void board(ServerPlayer pilot,BlockPos pad){
        p=pilot;
        path=new ExpeditionPath(p);
        home=pad;
        check(!p.isCreative() && !p.isSpectator(),"Survival pilot");
        ship=launchPad(p,home);
    }
    void depart(Port port){
        if(!p.isPassenger()){
            path.walk(ship.blockPosition(),v->v.distanceToSqr(ship.position())<=12);
            ship.interact(p,MAIN_HAND,Vec3.ZERO);
        }
        check(ship.pilot()==p,"Board for "+port);
        ship.openCustomInventoryScreen(p);
        var menu=(FlightMenu)p.containerMenu;
        menu.clickMenuButton(p,port.chartButton());
        check(menu.clickMenuButton(p,menu.confirmAction()),"Launch for "+port+" "+ship.check(port));
        p.closeContainer();
    }
    void arrive(Port port){
        check(p.level().dimension().equals(port.key) && p.getVehicle() instanceof Lander,"Destination "+port+" at "+p.position());
        ship=(Lander)p.getVehicle();
        check(!ship.approaching(),"Wait for touchdown");
        p.stopRiding();
        for(int i=0;i<4 && p.level().noBlockCollision(p,p.getBoundingBox().move(0,-.05,0));i++)
            p.move(MoverType.SELF,new Vec3(0,-1,0));
        System.out.println("[walk] landed "+port+" at "+ship.blockPosition()+" fuel "+ship.fuel()+" pilot "+p.position());
    }
    void fromPlaza(ServerPlayer visitor){
        p=visitor;
        path=new ExpeditionPath(p);
        pyramid();
    }
    void pyramid(){
        var w=p.level();
        var c=CanalSites.of(w).nearest(w.getSeed(),p.blockPosition());
        int[] marks=new int[3];
        for(int i=0;i<3;i++){
            var q=TideArchive.wall(c,2-i);
            touch(q);
            marks[i]=w.getBlockState(q).getValue(TideArchive.MARK);
        }
        for(int i=0;i<3;i++){
            var q=TideArchive.dial(c,i);
            for(int j=0;j<4 && w.getBlockState(q).getValue(TideArchive.MARK)!=marks[i];j++)touch(q);
        }
        touch(TideArchive.seal(c));
        check(w.isEmptyBlock(TideArchive.door(c,0)),"Shutter stayed closed");
        for(int n:new int[]{0,5,10,11}){
            var target=TideArchive.door(c,0).north(n).below(Math.max(0,n-1));
            path.walk(target,v->BlockPos.containing(v).equals(target));
        }
        touch(TideArchive.record(c));
        earned(TideArchive.RECORD);
        for(var panel:TideArchive.MURAL)earned(panel);
    }
    private BlockPos court(){
        var w=p.level();
        int rx=Math.floorDiv(p.getBlockX(),96),rz=Math.floorDiv(p.getBlockZ(),96);
        var candidates=new ArrayList<BlockPos>();
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)candidates.add(ChoirField.site(w.getSeed(),rx+x,rz+z));
        candidates.sort(Comparator.comparingDouble(q->q.distSqr(p.blockPosition())));
        for(var c:candidates){
            var at=c.south(2);
            w.getChunkAt(at);
            int y=w.getHeight(Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ());
            for(int j=1;j<=5;j++)if(w.getBlockState(at.atY(y-j)).is(LunarChoir.CANTOR))return c.atY(y-j);
        }
        throw new AssertionError("No court nearby");
    }
    void moon(){
        var w=p.level();
        var c=court();
        var upper=c.south(2);
        touch(upper);
        for(int note:LunarChoir.phrase(w.getSeed(),c))touch(LunarChoir.key(c,note));
        earned(LunarChoir.GIFT);
        touch(upper,null,true);
        var lower=upper.below(LunarArchive.DEPTH);
        check(p.blockPosition().closerThan(lower,6),"Lower lift");
        touch(lower,TideArchive.RECORD,false);
        earned(ShoreReply.TABLE);
        touch(lower,null,true);
        check(p.blockPosition().closerThan(upper,6),"Return lift");
        // Display the projector beside the court on a clear outer paving tile.
        var display=c.south(4).east(2);
        touch(display.below(),ShoreReply.TABLE,false);
        check(w.getBlockState(display).is(ShoreReply.TABLE),"Projector placement");
        touch(display);
        earned(ShoreReply.CHART);
    }
    void studio(){
        use(p,ShoreReply.CHART);
        var c=ZeroSites.find(p.level(),p.blockPosition(),null);
        touch(ZeroSites.mast(c));
        for(int i=0;i<3;i++){
            touch(ZeroWorks.reel(c,i));
            earned(ZeroWorks.PRINTS[i]);
            earned(ZeroWorks.REELS[i]);
        }
    }
    void finish(){
        check(ship.fuel()==0 && ship.blockPosition().below().equals(home),"Four legs back to the original pad");
        earned(ShoreReply.CHART);
        earned(TideArchive.RECORD);
        for(var panel:TideArchive.MURAL)earned(panel);
        for(var print:ZeroWorks.PRINTS)earned(print);
        check(p.isAlive() && Suit.sealed(p),"Traveler survives");
        System.out.println("[walk] home after "+path.steps()+" checked steps. Six panels, both accounts and all three films.");
    }
    @GameTest public void footOfTheStair(GameTestHelper h){
        for(int k=0;k<3;k++){
            var last=CanalPlan.get(k).column(0,-46);
            check(last.get(-3).is(Mars.STEP) && last.get(-2).isAir() && last.get(-1).isAir()
                    && last.get(0).isAir(),"Standing clearance over the last tread in district "+k);
        }
        h.succeed();
    }
}
