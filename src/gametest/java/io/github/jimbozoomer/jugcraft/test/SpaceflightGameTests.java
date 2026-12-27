package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.space.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public class SpaceflightGameTests {
    private static boolean knows(ServerPlayer p,String recipe) {
        return p.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE,Jugcraft.id(recipe)));
    }
    private static void learn(GameTestHelper h,ServerPlayer p,String sample,String... recipes) {
        var item=BuiltInRegistries.ITEM.getValue(Jugcraft.id(sample));
        h.assertTrue(item!=null && item!=Items.AIR,"Registered sample "+sample);
        p.getInventory().setItem(5,new ItemStack(item));
        p.inventoryMenu.broadcastChanges();
        for (var recipe:recipes) h.assertTrue(knows(p,recipe),"Finding "+sample+" should reveal "+recipe);
    }
    @GameTest
    public void recipeBookFollowsTheTrip(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        learn(h,p,"aluminum_plate","orbital_hull","eva_air_cylinder","eva_life_pack");
        learn(h,p,"orbital_hull","launch_plating","station_life_support","pressure_bulkhead");
        learn(h,p,"orbital_rib","orbital_pressure_gauge","orbital_porthole","orbital_grating");
        learn(h,p,"launch_plating","wayfarer_lander","orbital_fuel","wayfarer_berth_card");
        learn(h,p,"martian_ochre","canal_adobe","madder_sailcloth","indigo_sailcloth");
        learn(h,p,"saltstone_ashlar","canal_wave_tile","fluted_saltstone","saltstone_stairs","saltstone_slab");
        learn(h,p,"canal_wave_tile","glazed_watercourse","tide_lamp","martian_sun_tile","canal_lotus_border");
        learn(h,p,"glazed_watercourse","canal_sluice");
        learn(h,p,"reed_grain","singing_reed","reed_flatbread","reed_sunshade","reed_fence_gate","reed_grain_basket","helix_fig_basket");
        learn(h,p,"delta_egg","sunrise_tart");
        learn(h,p,"lunar_basalt","choir_ashlar");
        learn(h,p,"lunar_regolith","lunaryan_ivory");
        learn(h,p,"lunar_selenite","choir_cantor","bellmarket_star_glass");
        learn(h,p,"choir_fresco","archive_seal");
        learn(h,p,"bellmarket_reliquary","curd_cap");
        learn(h,p,"moon_curd","crescent_cream_wheel");
        for (String tale:new String[]{"market","choir","signal"})
            learn(h,p,"lunar_"+tale+"_music_box","lunar_"+tale+"_mural");
        h.succeed();
    }

    @GameTest
    public void automaticLandingChecksTheWholeFootprint(GameTestHelper h) {
        var w=h.getLevel();
        var at=h.absolutePos(BlockPos.ZERO).atY(179);
        var offset=at.east(7);
        var edge=at.north(2).west(2);
        var p=TestPlayers.survivor(h);
        try {
            w.setBlockAndUpdate(at,PAD.defaultBlockState());
            w.setBlockAndUpdate(offset,PAD.defaultBlockState());
            p.snapTo(Vec3.atBottomCenterOf(at.above()),0,0);
            h.assertTrue(BlockPos.containing(Port.HOME.approach(w,at)).equals(offset.above(21)),
                    "Do not land on another player");
            p.snapTo(Vec3.atBottomCenterOf(at.south(4)),0,0);
            w.setBlockAndUpdate(edge,Blocks.WATER.defaultBlockState());
            h.assertTrue(BlockPos.containing(Port.HOME.approach(w,at)).equals(offset.above(21)),
                    "Liquid under a corner blocks the berth");
            w.setBlockAndUpdate(edge,Blocks.AIR.defaultBlockState());
            h.assertTrue(BlockPos.containing(Port.HOME.approach(w,at)).equals(at.above(21)),
                    "Prefer the original column once clear");
        } finally {
            w.removeBlock(at,false);
            w.removeBlock(offset,false);
            w.setBlockAndUpdate(edge,Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    private static void suit(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
        Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),300);
    }

    private static FlightMenu chart(ServerPlayer p,Lander ship) {
        ship.openCustomInventoryScreen(p);
        return (FlightMenu)p.containerMenu;
    }

    private static Lander place(GameTestHelper h,ServerPlayer p,BlockPos pad) {
        var world=p.level();
        world.setBlockAndUpdate(pad,PAD.defaultBlockState());
        p.snapTo(Vec3.atBottomCenterOf(pad.above().south(4)),0,0);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(KIT));
        var hit=new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false);
        KIT.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
        h.assertTrue(p.getMainHandItem().isEmpty(),"Kit creates a lander on the pad");
        var ship=world.getEntitiesOfClass(Lander.class,new AABB(pad).inflate(3)).getFirst();
        ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        h.assertTrue(ship.pilot()==p,"Owner boards pilot seat");
        return ship;
    }

    private static Lander travel(GameTestHelper h,Lander ship,ServerPlayer p,ServerPlayer friend,Port port) {
        var old=p.level();
        var next=old.getServer().getLevel(port.key);
        var id=ship.getUUID();
        int before=ship.fuel();
        var pilot=chart(p,ship);
        pilot.clickMenuButton(p,port.ordinal());
        var guest=chart(friend,ship);
        if (port==Port.HOME) {
            h.assertTrue(before==1 && !pilot.fuelPlan().oneWay() && !guest.fuelPlan().oneWay(),
                    "The last fuel is enough for the trip home");
        }
        if (!ship.ready()) guest.clickMenuButton(friend,guest.confirmAction());
        h.assertTrue(pilot.clickMenuButton(p,pilot.confirmAction()),"Departure for "+port+" • "+ship.check(port));
        for (int i=0;i<160 && ship.isAlive();i++) ship.tick();
        h.assertTrue(p.level()==next && friend.level()==next,"Both players reached "+port+" • ticks left "+ship.seconds()+" at "+ship.position()+" status "+ship.check(port));
        p.hasChangedDimension();
        friend.hasChangedDimension();
        // A newly arrived entity can be mounted before the destination chunk becomes entity-ticking.
        h.assertTrue(ship.isRemoved() && old.getEntity(id)==null && p.getVehicle() instanceof Lander,
                "One craft at "+port+" • departed="+old.getEntity(id)+" arrived="+next.getEntity(id)+" seat="+p.getVehicle());
        var arrived=(Lander)p.getVehicle();
        h.assertTrue(arrived.isAlive() && arrived.level()==next && arrived.getUUID().equals(id),"Same craft identity");
        h.assertTrue(arrived.pilot()==p && arrived.guest()==friend,"Both seats survived transfer");
        h.assertTrue(arrived.fuel()==before-1 && !arrived.underway(),"Exactly one fuel spent");
        h.assertTrue(chart(p,arrived).getSlot(2).getItem().getCount()==17,"Cargo survived transfer");
        p.closeContainer();
        return arrived;
    }

    private static ItemStack mark(ServerPlayer p,BlockPos pad) {
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(CARD));
        CARD.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pad),Direction.UP,pad,false)));
        return p.getMainHandItem().copy();
    }

    @GameTest
    public void handheldBerthsStayLocalAndGuideToDeckHeight(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var pad=h.absolutePos(BlockPos.ZERO).atY(188);
        var lower=pad.north(3).below(4);
        var before=w.getBlockState(pad);
        var below=w.getBlockState(lower);
        try {
            w.setBlockAndUpdate(pad,PAD.defaultBlockState());
            w.setBlockAndUpdate(lower,PAD.defaultBlockState());
            var card=mark(p,pad);
            card.set(DataComponents.CUSTOM_NAME,Component.literal("Bluebell Ranch"));
            var saved=card.copy();
            var second=mark(p,lower);
            var blank=new ItemStack(CARD);
            double x=pad.getX()+.5,z=pad.getZ()+.5;
            h.assertTrue(ChartBearing.local(Port.HOME,blank,ItemStack.EMPTY,x,z)==null
                    && ChartBearing.local(Port.ORBIT,card,second,x,z)==null,"Ignore empty and other-world cards");
            var east=ChartBearing.local(Port.HOME,blank,card,x-12,z);
            h.assertTrue(east!=null && east.name().equals("Bluebell Ranch") && east.metres()==12
                    && east.turn(260)==10 && east.deckY()==189,"An offhand bearing points to the named deck");
            var above=ChartBearing.local(Port.HOME,card,second,x,z);
            h.assertTrue(above.metres()==0 && above.riseFrom(182)==7 && above.riseFrom(189.02)==0
                    && above.riseFrom(199)==-10,"Main hand wins, with vertical guidance even directly above a pad");
            var north=ChartBearing.local(Port.HOME,second,card,x,z);
            h.assertTrue(north.metres()==3 && north.turn(180)==0 && north.deckY()==185,"Swapping cards updates immediately");
            w.setBlockAndUpdate(pad,Blocks.GLASS.defaultBlockState());
            h.assertTrue(above.equals(ChartBearing.local(Port.HOME,card,second,x,z)) && ItemStack.matches(saved,card),
                    "A bearing is the recorded location, not a pad inspection or a card rewrite");
        } finally {
            w.setBlockAndUpdate(pad,before);
            w.setBlockAndUpdate(lower,below);
        }
        h.succeed();
    }

    @GameTest
    public void markedPadsRequireFreshConsentAndNeverDivert(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        var home=p.level();
        var orbit=home.getServer().getLevel(ORBIT);
        if (orbit==null) { h.succeed(); return; }
        var a=new BlockPos(102,111,-108);
        var b=a.east(18);
        orbit.setBlockAndUpdate(a,PAD.defaultBlockState());
        orbit.setBlockAndUpdate(b,PAD.defaultBlockState());
        var pad=h.absolutePos(BlockPos.ZERO).atY(188);
        p.teleportTo(orbit,102,112,-106,java.util.Set.of(),0,0,true);
        p.hasChangedDimension();
        ItemStack first=mark(p,a);
        ItemStack second=mark(p,b);
        h.assertTrue(BerthCard.read(second).pad().equals(b),"Bind real launch plating");
        p.teleportTo(home,pad.getX(),pad.getY()+1,pad.getZ(),java.util.Set.of(),0,0,true);
        p.hasChangedDimension();
        var ship=place(h,p,pad);
        var id=ship.getUUID();
        try {
            suit(p); suit(friend);
            friend.snapTo(ship.position().add(3,0,0),0,0);
            ship.interact(friend,InteractionHand.MAIN_HAND,Vec3.ZERO);
            var pilot=chart(p,ship);
            pilot.getSlot(0).set(new ItemStack(FUEL,2));
            pilot.getSlot(2).set(new ItemStack(HULL,17));
            pilot.getSlot(BerthCard.SLOT).set(first);
            pilot.clickMenuButton(p,Port.ORBIT.ordinal());
            var guest=chart(friend,ship);
            int old=guest.confirmAction();
            guest.clickMenuButton(friend,old);
            h.assertTrue(ship.ready(),"Guest accepted first address");
            pilot.getSlot(BerthCard.SLOT).set(second);
            h.assertTrue(!ship.ready() && !guest.clickMenuButton(friend,old) && !ship.ready(),
                    "Replacing the pad rejects stale confirmation clicks");
            guest.clickMenuButton(friend,guest.confirmAction());
            h.assertTrue(pilot.clickMenuButton(p,pilot.confirmAction()),"Ready for the marked station");
            orbit.setBlockAndUpdate(b.above(7),Blocks.GLASS.defaultBlockState());
            for (int i=0;i<160 && ship.isAlive();i++) ship.tick();
            h.assertTrue(ship.isAlive() && ship.fuel()==2 && !ship.underway(),"Blocked marked arrival cannot divert or charge");
            orbit.removeBlock(b.above(7),false);
            for (int i=0;i<160 && !ship.onGround();i++) ship.tick();
            var arrived=travel(h,ship,p,friend,Port.ORBIT);
            h.assertTrue(arrived.blockPosition().equals(b.above()),"Arrive at exact marked pad");
            h.assertTrue(BerthCard.read(chart(p,arrived).getSlot(BerthCard.SLOT).getItem()).pad().equals(b),"Card remains reusable");
            System.out.println("Verified exact marked station arrival, stale consent and occupied berth refusal");
        } finally {
            for (var world:java.util.List.of(orbit,home)) if (world.getEntity(id) instanceof Lander craft) craft.discard();
            orbit.removeBlock(a,false); orbit.removeBlock(b,false); orbit.removeBlock(b.above(7),false);
            home.removeBlock(pad,false);
        }
        h.succeed();
    }

    @GameTest
    public void bothSeatsSeeReturnFuel(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        var pad=h.absolutePos(BlockPos.ZERO).atY(213);
        var home=p.level();
        var before=home.getBlockState(pad);
        var ship=place(h,p,pad);
        try {
            suit(p); suit(friend);
            friend.snapTo(ship.position().add(3,0,0),0,0);
            ship.interact(friend,InteractionHand.MAIN_HAND,Vec3.ZERO);
            var pilot=chart(p,ship);
            var guest=chart(friend,ship);
            pilot.clickMenuButton(p,Port.MOON.chartButton());
            p.getInventory().setItem(1,new ItemStack(FUEL,6));
            pilot.getSlot(BerthCard.SLOT).set(new ItemStack(FUEL,2));
            pilot.getSlot(3).set(new ItemStack(FUEL));
            h.assertTrue(pilot.fuelPlan().equals(new Lander.FuelPlan(0,3,Port.MOON))
                    && pilot.fuelPlan().equals(guest.fuelPlan()),"Only ship cargo counts, including the last slot");
            boolean route=home.getServer().getLevel(MOON)!=null;
            if (route) h.assertTrue(ship.check(Port.MOON)==Lander.Check.FUEL,"Cargo cannot power a launch");

            pilot.getSlot(0).set(pilot.getSlot(3).remove(1));
            h.assertTrue(pilot.fuelPlan().reloadForReturn() && guest.fuelPlan().reloadForReturn()
                    && !guest.getSlot(BerthCard.SLOT).mayPickup(friend),"Spare in cargo requires a pilot refill");
            var spare=pilot.getSlot(BerthCard.SLOT).remove(2);
            h.assertTrue(pilot.fuelPlan().oneWay() && guest.fuelPlan().oneWay(),
                    "Both riders see the missing return reserve before agreeing");
            h.assertTrue(!pilot.clickMenuButton(p,pilot.confirmAction()),"Passenger must still consent");
            if (route) {
                guest.clickMenuButton(friend,guest.confirmAction());
                h.assertTrue(pilot.clickMenuButton(p,pilot.confirmAction()),"Intentional one-way travel remains possible");
                ship.tick();
                chart(friend,ship).clickMenuButton(friend,FlightMenu.CANCEL);
                h.assertTrue(!ship.underway() && ship.fuel()==1,"Cancel keeps the last unit");
                pilot=chart(p,ship);
                guest=chart(friend,ship);
            }
            pilot.getSlot(0).set(spare);
            h.assertTrue(!pilot.fuelPlan().oneWay() && !guest.fuelPlan().reloadForReturn()
                    && guest.fuelPlan().loaded()==2,"Reloading the drive clears the warning on both charts");
        } finally {
            p.closeContainer(); friend.closeContainer();
            p.stopRiding(); friend.stopRiding();
            ship.discard();
            home.setBlockAndUpdate(pad,before);
        }
        h.succeed();
    }

    // The test grid moves between runs. A landing can straddle a paved canal quay or a
    // district roof. Try the center first, then the nearest real deposit within a short walk.
    private static BlockPos landingSample(Level world, BlockPos feet, Block sample) {
        var probe=new BlockPos.MutableBlockPos();
        for (var column:BlockPos.withinManhattan(feet,24)) {
            if (column.getY()!=feet.getY()) continue;
            var chunk=world.getChunkAt(column);
            for (int y=feet.getY()-1;y>=4;y--) {
                probe.set(column.getX(),y,column.getZ());
                if (chunk.getBlockState(probe).is(sample)) return probe.immutable();
            }
        }
        return null;
    }

    @GameTest(maxTicks=100)
    public void twoTravelersReturnWithMoonRock(GameTestHelper h) {
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        var home=p.level();
        var pad=h.absolutePos(new BlockPos(2,1,2)).atY(148);
        var ship=place(h,p,pad);
        var id=ship.getUUID();
        try {
            var menu=chart(p,ship);
            int loaded=home.getServer().getLevel(MARS)==null ? 3 : 4;
            menu.getSlot(0).set(new ItemStack(FUEL,loaded));
            menu.getSlot(1).set(new ItemStack(HULL,2));
            menu.getSlot(2).set(new ItemStack(Items.DIAMOND,17));
            if (home.getServer().getLevel(MOON)==null || home.getServer().getLevel(ORBIT)==null) {
                // Stock flat_all_dimensions omits datapack dimensions. The flight fixture adds both.
                menu.clickMenuButton(p,Port.MOON.ordinal());
                h.assertTrue(ship.check(Port.MOON)==Lander.Check.WORLD && !menu.clickMenuButton(p,menu.confirmAction())
                        && ship.fuel()==loaded,"Missing destination refuses launch without spending fuel");
                System.out.println("Checked missing destinations. Install the Wayfarer test worlds fixture for the round trip.");
                h.succeed();
                return;
            }
            h.assertTrue(ship.check(Port.MOON)==Lander.Check.SUIT,"Unsealed pilot refused • "+ship.check(Port.MOON));
            suit(p); suit(friend);
            friend.snapTo(ship.position().add(3,0,0),0,0);
            ship.interact(friend,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(ship.guest()==friend,"Second seat");
            var guest=chart(friend,ship);
            h.assertTrue(!guest.getSlot(2).mayPickup(friend)&&guest.quickMoveStack(friend,2).isEmpty(),"Passenger cannot remove freight");
            menu.clickMenuButton(p,Port.ORBIT.ordinal());
            h.assertTrue(!menu.clickMenuButton(p,menu.confirmAction()),"Need passenger consent");
            guest.clickMenuButton(friend,guest.confirmAction());
            menu.clickMenuButton(p,Port.MOON.ordinal());
            h.assertTrue(!ship.ready(),"Changing destination invalidates consent");
            guest.clickMenuButton(friend,guest.confirmAction());
            home.setBlockAndUpdate(pad.above(9),Blocks.STONE.defaultBlockState());
            h.assertTrue(!menu.clickMenuButton(p,menu.confirmAction()) && ship.fuel()==loaded,"Blocked ascent refused");
            home.removeBlock(pad.above(9),false);
            h.assertTrue(menu.clickMenuButton(p,menu.confirmAction()),"Begin countdown");
            ship.tick();
            chart(friend,ship).clickMenuButton(friend,FlightMenu.CANCEL);
            h.assertTrue(!ship.underway() && ship.fuel()==loaded,"Either rider can abort for free");

            ship=travel(h,ship,p,friend,Port.ORBIT);
            h.assertTrue(ship.anchor(p) && chart(p,ship).getSlot(1).getItem().getCount()==1,"Foundation costs one cargo panel");
            h.assertTrue(!ship.anchor(p) && !ship.anchor(friend),"Never replace an existing foundation");
            var pack=p.getItemBySlot(EquipmentSlot.CHEST);
            Suit.breathe(p);
            h.assertTrue(Suit.air(pack)==300,"Cabin preserves suit reserve");
            ship=travel(h,ship,p,friend,Port.MOON);
            for (int i=0;i<150 && !ship.onGround();i++) ship.tick();
            h.assertTrue(ship.onGround(),"Assisted lunar touchdown");
            var rock=landingSample(p.level(),ship.blockPosition(),ROCK);
            h.assertTrue(rock!=null && p.level().getBlockState(rock).is(ROCK),"Actual lunar basalt at the landing site");
            var marker=new ItemStack(p.level().getBlockState(rock).getBlock());
            chart(p,ship).getSlot(3).set(marker);
            if(home.getServer().getLevel(MARS)!=null){
                ship=travel(h,ship,p,friend,Port.MARS);
                for(int i=0;i<180 && !ship.onGround();i++)ship.tick();
                h.assertTrue(ship.onGround() && ship.fuel()==1 && Spaceflight.vacuum(p.level()),"Assisted Martian touchdown");
                var soil=landingSample(p.level(),ship.blockPosition(),Mars.OCHRE);
                h.assertTrue(soil!=null && p.level().getBlockState(soil).is(Mars.OCHRE),"Actual ochre at the landing site");
                chart(p,ship).getSlot(4).set(new ItemStack(p.level().getBlockState(soil).getBlock()));
            }
            ship=travel(h,ship,p,friend,Port.HOME);
            for (int i=0;i<160 && !ship.onGround();i++) ship.tick();
            h.assertTrue(ship.onGround() && ship.blockPosition().below().equals(pad),"Back on the original pad");
            h.assertTrue(chart(p,ship).getSlot(3).getItem().is(ROCK.asItem()) && ship.fuel()==0,"Returned with lunar sample");
            h.assertTrue(p.getHealth()==p.getMaxHealth() && friend.getHealth()==friend.getMaxHealth(),"Both travelers landed without injury");
            if(home.getServer().getLevel(MARS)!=null)
                h.assertTrue(chart(p,ship).getSlot(4).getItem().is(Mars.OCHRE.asItem()),"Returned with Mars cargo");
            System.out.println("Wayfarer returned both travelers and their samples.");
        } finally {
            p.closeContainer(); friend.closeContainer();
            p.stopRiding(); friend.stopRiding();
            for (var world : home.getServer().getAllLevels()) {
                if (world.getEntity(id) instanceof Lander craft) craft.discard();
            }
            home.removeBlock(pad,false);
            home.removeBlock(pad.above(9),false);
            var orbit=home.getServer().getLevel(ORBIT);
            var anchor=pad.atY(95);
            if (orbit!=null && orbit.getBlockState(anchor).is(HULL)) orbit.removeBlock(anchor,false);
        }
        h.succeed();
    }
}
