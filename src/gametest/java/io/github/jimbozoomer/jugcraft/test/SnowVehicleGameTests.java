package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicles;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.*;

public final class SnowVehicleGameTests {
    private static final Input FORWARD=new Input(true,false,false,false,false,false,false);
    private static final Input BACK=new Input(false,true,false,false,false,false,false);
    private static void set(ServerLevel level,BlockPos pos,Block block) { level.setBlock(pos,block.defaultBlockState(),2); }
    private static ServerPlayer player(GameTestHelper h,BlockPos floor) {
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(floor.getX()+3.5,floor.getY()+1,floor.getZ()+.5,0,0);
        return p;
    }
    private static boolean deploy(ServerPlayer p,BlockPos floor,Item kit) {
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(kit));
        var hit=new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        return kit.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit)).consumesAction();
    }
    private static SnowVehicle machine(GameTestHelper h,ServerPlayer p,BlockPos floor,Item kit) {
        h.assertTrue(deploy(p,floor,kit),"The kit deploys on a clear surface");
        h.assertTrue(p.getMainHandItem().isEmpty(),"A successful survival deployment consumes one kit");
        return p.level().getEntitiesOfClass(SnowVehicle.class,new AABB(floor).inflate(2)).getFirst();
    }
    private static void board(GameTestHelper h,ServerPlayer p,SnowVehicle vehicle) {
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        vehicle.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        h.assertTrue(p.getVehicle()==vehicle,"The owner boards the driver's seat");
    }
    private static void run(SnowVehicle machine,ServerPlayer p,Input keys,int ticks) {
        p.setLastClientInput(keys);
        for(int i=0;i<ticks;i++) machine.tick();
    }

    @GameTest public void saddleAndHeadingFollowTheMachine(GameTestHelper h) {
        for (boolean bike : List.of(true, false)) {
            var floor = h.absolutePos(new BlockPos(2, bike ? 85 : 91, 2));
            try (var trail = runway(h.getLevel(), floor, Blocks.SNOW_BLOCK)) {
                var pilot = player(h, floor);
                var vehicle = machine(h, pilot, floor, bike ? SnowVehicles.BIKE_KIT : SnowVehicles.SLED_KIT);
                vehicle.setYRot(90);
                board(h, pilot, vehicle);
                h.assertTrue(pilot.getYRot() == 90, "Boarding immediately aligns the driver");
                var seat = vehicle.getPassengerRidingPosition(pilot).subtract(vehicle.position());
                double rear = (bike ? 2.75 : 3.25) / 16;
                double height = (bike ? 14.0 : 13.0) / 16;
                h.assertTrue(Math.abs(seat.x - rear) < .001 && Math.abs(seat.y - height) < .001
                        && Math.abs(seat.z) < .001, "The hip contact rotates with this machine's saddle");
                vehicle.yRotO = 179;
                vehicle.setYRot(-178);
                vehicle.positionRider(pilot);
                pilot.turn(420, 50);
                h.assertTrue(pilot.getYRot() == -178 && pilot.getYHeadRot() == -178 && pilot.yBodyRot == -178,
                        "Mouse look keeps the rider and helmet aligned through a wrapped turn");
                h.assertTrue(Math.abs(pilot.getYRot() - pilot.yRotO - 3) < .01 && pilot.getXRot() > 0,
                        "Turning smoothly follows the chassis while preserving vertical look");
                pilot.stopRiding();
                float before = pilot.getYRot();
                pilot.turn(100, 0);
                h.assertTrue(Math.abs(pilot.getYRot() - before) > 1, "Dismount immediately restores horizontal look");
                vehicle.discard();
            }
        }
        h.succeed();
    }
    /** The trail extends past the template. Restore even on an assertion failure so adjacent tests keep their terrain. */
    private record Trail(ServerLevel level,BlockPos first,BlockPos last,List<net.minecraft.world.level.block.state.BlockState> original) implements AutoCloseable {
        @Override public void close() {
            int i=0;
            for(var cell:BlockPos.betweenClosed(first,last)) level.setBlock(cell,original.get(i++),2);
        }
    }
    private static Trail runway(ServerLevel level,BlockPos start,Block surface) {
        var first=start.offset(-5,0,-5);var last=start.offset(5,4,56);
        var original=new java.util.ArrayList<net.minecraft.world.level.block.state.BlockState>();
        for(var cell:BlockPos.betweenClosed(first,last)) {
            original.add(level.getBlockState(cell));
            set(level,cell,cell.getY()==start.getY()?surface:Blocks.AIR);
        }
        return new Trail(level,first,last,original);
    }
    @GameTest public void recipesRegisterTwoDistinctSurvivalMachines(GameTestHelper h) {
        var grids=List.of(
            List.of(Items.AIR,Items.IRON_BARS,Items.SADDLE,Items.IRON_INGOT,Items.FURNACE_MINECART,net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("green_dye")),Items.LEATHER,Items.IRON_INGOT,Items.LEATHER),
            List.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_dye")),Items.IRON_BARS,Items.SADDLE,Items.IRON_INGOT,Items.FURNACE_MINECART,Items.IRON_INGOT,Items.SPRUCE_SLAB,Items.LEATHER,Items.SPRUCE_SLAB));
        for(int i=0;i<grids.size();i++) {
            var grid=CraftingInput.of(3,3,grids.get(i).stream().map(ItemStack::new).toList());
            var recipe=h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
            h.assertTrue(recipe.value().assemble(grid).is(i==0?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT),"The shaped recipe yields the intended kit");
        }
        h.succeed();
    }
    @GameTest public void realRidersSteerReverseAndClimbSnow(GameTestHelper h) {
        var l=h.getLevel();
        for(boolean bike:List.of(true,false)) {
            var floor=h.absolutePos(new BlockPos(2,bike?27:35,2));
            try(var trail=runway(l,floor,Blocks.SNOW_BLOCK)) {
                for(int z=4;z<=8;z++) for(int x=-2;x<=2;x++) set(l,floor.offset(x,1,z),Blocks.SNOW_BLOCK);
                var p=player(h,floor); var vehicle=machine(h,p,floor,bike?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT);
                board(h,p,vehicle);
                h.assertTrue(vehicle.is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS),"Deep powder supports the skis/tracks");
                float compression=0;
                for(int tick=0;tick<21;tick++) {
                    run(vehicle,p,FORWARD,1);
                    compression=Math.max(compression,vehicle.suspension(1));
                }
                h.assertTrue(vehicle.getZ()>floor.getZ()+4 && vehicle.getY()>floor.getY()+1.7 && vehicle.moving(),
                        "The rider advances and climbs a full snow step: "+vehicle.position().subtract(Vec3.atLowerCornerOf(floor)));
                h.assertTrue(compression>.6F,"Climbing the snow ledge compresses the suspension");
                run(vehicle,p,FORWARD,23);
                h.assertTrue(vehicle.getY()<floor.getY()+1.1 && vehicle.getZ()>floor.getZ()+9,"The vehicle descends back onto the lower trail");
                float yaw=vehicle.getYRot();
                run(vehicle,p,new Input(true,false,false,true,false,false,false),4);
                h.assertTrue(vehicle.getYRot()>yaw+2,"Right steering turns the machine");
                run(vehicle,p,new Input(true,false,true,false,false,false,false),7);
                float countersteered=vehicle.getYRot();
                run(vehicle,p,new Input(true,false,true,false,false,false,false),1);
                h.assertTrue(vehicle.getYRot()<countersteered,"Countersteering arrests the right-hand yaw and brings it back left");
                run(vehicle,p,BACK,50);
                h.assertTrue(vehicle.getDeltaMovement().z<0,"Reverse braking changes the direction of travel: "+vehicle.getDeltaMovement()+" at "+vehicle.position().subtract(Vec3.atLowerCornerOf(floor)));
                p.stopRiding(); vehicle.discard();
            }
        }
        h.succeed();
    }
    @GameTest public void powderSupportsTheTreadsAndTheRiderCanReconnect(GameTestHelper h) {
        var level=h.getLevel();var floor=h.absolutePos(new BlockPos(2,75,2));
        try(var trail=runway(level,floor,Blocks.POWDER_SNOW)) {
            var pilot=TestPlayers.survivor(h);
            pilot.snapTo(floor.getX()+3.5,floor.getY()+1,floor.getZ()+.5,0,0);
            var vehicle=machine(h,pilot,floor,SnowVehicles.SLED_KIT);board(h,pilot,vehicle);
            run(vehicle,pilot,FORWARD,12);
            h.assertTrue(vehicle.getZ()>floor.getZ()+1.6 && vehicle.getY()>=floor.getY()+.99,"The machine travels across powder without sinking");
            var identity=vehicle.getUUID(); var owner=pilot.getUUID();
            // Vanilla writes the root vehicle with the rider on logout and restores it on rejoin.
            TestPlayers.leave(pilot);
            var playerData=level.getServer().getPlayerList().loadPlayerData(pilot.nameAndId()).orElseThrow();
            h.assertTrue(playerData.getCompound("RootVehicle").isPresent(),"Logout wrote the mount into the player's real save file");
            var back=TestPlayers.again(h,owner);
            try {
                // TestPlayers.again places the connection; vanilla's PrepareSpawnTask.Ready then runs this hook.
                back.loadAndSpawnParentVehicle(TagValueInput.create(ProblemReporter.DISCARDING,level.registryAccess(),playerData));
                h.assertTrue(back.getVehicle() instanceof SnowVehicle found && found.getUUID().equals(identity) && owner.equals(found.owner()),
                        "Reconnect returns the pilot to the same owned snowmobile");
                h.assertTrue(level.getEntitiesOfClass(SnowVehicle.class,new AABB(floor).inflate(15)).stream()
                        .filter(e->e.getUUID().equals(identity)).count()==1,"Rejoining keeps a single vehicle identity");
                var saved=back.getVehicle();back.stopRiding();saved.discard();
            } finally { TestPlayers.leave(back); }
        }
        h.succeed();
    }
    @GameTest public void snowMachinesHaveDistinctLaunchBrakeAndSteeringResponse(GameTestHelper h) {
        var level=h.getLevel();
        var right=new Input(false,false,false,true,false,false,false);
        var brake=new Input(false,false,false,false,true,false,false);
        double firstLaunch=0,firstCruise=0;
        float firstTurn=0;
        for(boolean bike:List.of(true,false)) {
            var floor=h.absolutePos(new BlockPos(2,bike?81:89,2));
            try(var trail=runway(level,floor,Blocks.SNOW_BLOCK)) {
                var pilot=player(h,floor);
                var vehicle=machine(h,pilot,floor,bike?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT);
                board(h,pilot,vehicle);
                run(vehicle,pilot,right,5);
                h.assertTrue(vehicle.steering(1)>.9F && Math.abs(vehicle.getYRot())<.01F,"The rider can turn the bars while parked without spinning the machine");
                run(vehicle,pilot,FORWARD,6);
                double launch=vehicle.getDeltaMovement().horizontalDistance();
                h.assertTrue(vehicle.loadTransfer(1)>.08F,"Launching transfers weight rearward");
                run(vehicle,pilot,FORWARD,30);
                double cruise=vehicle.getDeltaMovement().horizontalDistance();
                run(vehicle,pilot,right,3);
                float turn=vehicle.getYRot();
                if(bike) { firstLaunch=launch; firstCruise=cruise; firstTurn=turn; }
                else {
                    h.assertTrue(firstLaunch>launch+.02,"The bike gets off the line sooner");
                    h.assertTrue(cruise>firstCruise+.08,"The sled has a higher cruising speed");
                    h.assertTrue(firstTurn>turn+1,"The bike can carve a tighter turn");
                }
                double speedBeforeBrake=vehicle.groundSpeed(1);
                run(vehicle,pilot,brake,4);
                h.assertTrue(vehicle.braking() && vehicle.loadTransfer(1)<-.40F && vehicle.groundSpeed(1)<speedBeforeBrake-.04,
                        "Holding the brake scrubs speed and pitches the pilot forward");
                run(vehicle,pilot,brake,42);
                h.assertTrue(vehicle.braking() && !vehicle.moving() && vehicle.signedSpeed(1)==0F,"The brake lamp stays lit at a standstill without engaging reverse");
                run(vehicle,pilot,BACK,6);
                h.assertTrue(!vehicle.braking() && vehicle.signedSpeed(1)<-.1F,"Settled reverse propulsion releases the brake lamp");
                pilot.stopRiding(); vehicle.discard();
            }
        }
        h.succeed();
    }
    @GameTest public void washedOutTailRecoversTractionOnSnow(GameTestHelper h) {
        var level=h.getLevel();
        double snowSlip=0;
        for(boolean ice:List.of(false,true)) {
            var floor=h.absolutePos(new BlockPos(2,ice?97:105,2));
            try(var trail=runway(level,floor,ice?Blocks.PACKED_ICE:Blocks.SNOW_BLOCK)) {
                var pilot=player(h,floor);
                var vehicle=machine(h,pilot,floor,SnowVehicles.SLED_KIT);
                board(h,pilot,vehicle);
                run(vehicle,pilot,FORWARD,8);
                // Seed exactly the same sideways slide on both surfaces; compare the actual collision-resolved movement.
                vehicle.setDeltaMovement(.22,0,.30);
                run(vehicle,pilot,FORWARD,3);
                double slip=Math.abs(vehicle.getDeltaMovement().x);
                if(ice) h.assertTrue(slip>snowSlip+.10,"Ice carries the tail sideways while the skis line back up on snow");
                else {
                    snowSlip=slip;
                    vehicle.setDeltaMovement(.22,0,.30);
                    run(vehicle,pilot,new Input(false,false,false,true,true,false,false),3);
                    var heading=Vec3.directionFromRotation(0,vehicle.getYRot());
                    var right=new Vec3(heading.z,0,-heading.x);
                    h.assertTrue(Math.abs(vehicle.getDeltaMovement().dot(right))>snowSlip+.065,"Braking into a turn releases the rear track");
                    run(vehicle,pilot,FORWARD,17);
                    heading=Vec3.directionFromRotation(0,vehicle.getYRot());
                    h.assertTrue(Math.abs(vehicle.getDeltaMovement().dot(new Vec3(heading.z,0,-heading.x)))<.02,"Releasing the brake on snow brings the tail back into line");
                }
                pilot.stopRiding(); vehicle.discard();
            }
        }
        h.succeed();
    }
    @GameTest public void snowMachinesKeepAngularMomentumWhenTheBarsCenter(GameTestHelper h) {
        var level=h.getLevel();
        var right=new Input(false,false,false,true,false,false,false);
        for(boolean bike:List.of(true,false)) {
            var floor=h.absolutePos(new BlockPos(2,bike?113:119,2));
            try(var trail=runway(level,floor,Blocks.SNOW_BLOCK)) {
                var p=player(h,floor);
                var v=machine(h,p,floor,bike?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT);
                board(h,p,v);
                run(v,p,Input.EMPTY,2);
                v.setDeltaMovement(0,0,.36);
                run(v,p,right,1);
                float initialTurn=v.getYRot();
                run(v,p,right,4);
                float before=v.getYRot();
                run(v,p,right,1);
                h.assertTrue(v.getYRot()-before>initialTurn*1.6F,"Turn rate builds as the chassis takes a set");
                run(v,p,Input.EMPTY,4);
                float centred=v.getYRot();
                h.assertTrue(v.steering(1)==0F,"The bar is centred after releasing steering");
                run(v,p,Input.EMPTY,1);
                h.assertTrue(v.getYRot()>centred+.15F,"Yaw continues after the driver straightens the bars");
                run(v,p,Input.EMPTY,18);
                float settled=v.getYRot();
                run(v,p,Input.EMPTY,1);
                h.assertTrue(Math.abs(v.getYRot()-settled)<.18F,"Residual yaw damps out on a straight trail");
                p.stopRiding(); v.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void brakingAndCoastingDependOnSurfaceAndMass(GameTestHelper h) {
        var level=h.getLevel();
        var surfaces=List.of(Blocks.SNOW_BLOCK,Blocks.PACKED_ICE,Blocks.POWDER_SNOW,Blocks.DIRT);
        var brake=new Input(false,false,false,false,true,false,false);
        double firstCruiseGlide=0;
        for(boolean bike:List.of(true,false)) {
            var floor=h.absolutePos(new BlockPos(2,bike?127:135,2));
            double snowGlide=0,snowStop=0;
            for(var surface:surfaces) try(var trail=runway(level,floor,surface)) {
                var p=player(h,floor);
                var v=machine(h,p,floor,bike?SnowVehicles.BIKE_KIT:SnowVehicles.SLED_KIT);
                board(h,p,v);
                run(v,p,Input.EMPTY,2);
                double glide=stoppingDistance(h,p,v,floor,.42,Input.EMPTY);
                double stop=stoppingDistance(h,p,v,floor,.42,brake);
                h.assertTrue(glide>stop*1.16,"Service braking shortens the glide even on a high-resistance surface");
                if(surface==Blocks.SNOW_BLOCK) {
                    snowGlide=glide; snowStop=stop;
                    double fullGlide=stoppingDistance(h,p,v,floor,bike?.52:.66,Input.EMPTY);
                    double fullStop=stoppingDistance(h,p,v,floor,bike?.52:.66,brake);
                    h.assertTrue(bike?fullStop>=6 && fullStop<=8:fullStop>=10 && fullStop<=13,
                            "Full-speed packed-snow stopping distance is within the machine's tuning range: "+fullStop);
                    h.assertTrue(bike?fullGlide>=12 && fullGlide<=15:fullGlide>=22 && fullGlide<=26,
                            "Changing the brakes preserves the neutral-throttle glide: "+fullGlide);
                    if(bike) firstCruiseGlide=fullGlide;
                    else h.assertTrue(fullGlide>firstCruiseGlide*1.6,"The heavier, faster sled needs a much longer runout");
                    System.out.printf(java.util.Locale.ROOT,"[snow handling] %s packed snow from full speed: glide %.2f brake %.2f blocks%n",bike?"bike":"sled",fullGlide,fullStop);
                } else if(surface==Blocks.PACKED_ICE) {
                    h.assertTrue(glide>snowGlide*1.9 && stop>snowStop*1.8,"Bare ice extends both the coast and the stopping distance");
                    v.setDeltaMovement(.27,0,0);
                    run(v,p,Input.EMPTY,1);
                    h.assertTrue(v.groundSpeed(1)>.20F && Math.abs(v.signedSpeed(1))<.02F,"The dial measures a broadside slide even with stopped forward treads");
                } else h.assertTrue(glide<snowGlide*.65,"Deep powder and ordinary ground both shed speed faster than packed snow");
                System.out.printf(java.util.Locale.ROOT,"[snow handling] %s %s from 8.4 blocks/sec: glide %.2f brake %.2f blocks%n",bike?"bike":"sled",surface,glide,stop);
                p.stopRiding(); v.discard();
            }
        }
        h.succeed();
    }

    private static double stoppingDistance(GameTestHelper h,ServerPlayer p,SnowVehicle v,BlockPos floor,double speed,Input keys) {
        v.snapTo(floor.getX()+.5,floor.getY()+1,floor.getZ()+.5,0,0);
        v.setDeltaMovement(0,0,speed);
        double start=v.getZ();
        for(int tick=0;tick<400;tick++) {
            run(v,p,keys,1);
            h.assertTrue(v.braking()==keys.jump(),"Brake state follows the rider, including holding at rest");
            h.assertTrue(Math.abs(v.groundSpeed(1)-v.getDeltaMovement().horizontalDistance())<.0011,"Speedometer reports collision-resolved ground travel");
            if(tick==5 && speed>.50) {
                float transfer=v.loadTransfer(1);
                h.assertTrue(keys.jump()?transfer<-.47F && transfer>-.87F:transfer>-.22F && transfer<=0,
                        "Front suspension settles gently while coasting and compresses under full service braking: "+transfer);
            }
            if(v.groundSpeed(1)<.00001) {
                double distance=v.getZ()-start;
                h.assertTrue(distance>0 && distance<53,"The machine stops on the measured runway");
                v.setDeltaMovement(0,0,.15);
                run(v,p,BACK,1);
                h.assertTrue(v.braking() && v.getDeltaMovement().z>0,"Back lights the brake while the machine still rolls forward");
                return distance;
            }
        }
        throw new AssertionError("Machine did not stop on its measured runway");
    }
    @GameTest public void packedSnowOffersMoreTractionThanDirt(GameTestHelper h) {
        var l=h.getLevel();double snowSpeed=0;
        for(boolean snow:List.of(true,false)) {
            var floor=h.absolutePos(new BlockPos(2,snow?43:51,2));
            try(var trail=runway(l,floor,snow?Blocks.SNOW_BLOCK:Blocks.DIRT)) {
                var p=player(h,floor);var vehicle=machine(h,p,floor,SnowVehicles.SLED_KIT);board(h,p,vehicle);
                run(vehicle,p,FORWARD,20);
                if(snow) snowSpeed=vehicle.getDeltaMovement().horizontalDistance();
                else h.assertTrue(snowSpeed>1.5*vehicle.getDeltaMovement().horizontalDistance(),"Snow delivers higher running speed than dirt");
                p.stopRiding();vehicle.discard();
            }
        }
        h.succeed();
    }
    @GameTest public void kitsAndSavedSeatsRemainUnderOwnerControl(GameTestHelper h) {
        var l=h.getLevel();var at=h.absolutePos(new BlockPos(2,59,2));
        try(var trail=runway(l,at,Blocks.SNOW_BLOCK)) {
            var owner=player(h,at);var other=player(h,at);
            set(l,at.above(),Blocks.IRON_BLOCK);
            h.assertTrue(!deploy(owner,at,SnowVehicles.BIKE_KIT) && owner.getMainHandItem().is(SnowVehicles.BIKE_KIT),"Blocked deployment leaves the kit untouched");
            set(l,at.above(),Blocks.AIR);
            var bike=machine(h,owner,at,SnowVehicles.BIKE_KIT);
            bike.tick();
            bike.interact(other,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(!bike.isVehicle(),"Another player's interaction cannot take the seat");
            board(h,owner,bike);
            var ride=bike.getPassengerRidingPosition(owner);
            h.assertTrue(Math.abs(ride.y-bike.getY()-.875)<.001 && ride.z<bike.getZ(),"Rider is over the raised bike saddle");
            owner.stopRiding();
            var save=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,l.registryAccess());
            h.assertTrue(bike.save(save),"Parked machine serializes");
            var restored=(SnowVehicle)EntityType.loadEntityRecursive(TagValueInput.create(ProblemReporter.DISCARDING,l.registryAccess(),save.buildResult()),
                    l,EntitySpawnReason.LOAD,EntityProcessor.NOP);
            h.assertTrue(restored!=null && restored.owner().equals(owner.getUUID()) && restored.getUUID().equals(bike.getUUID()),"Reload preserves both the machine and its owner");
            owner.snapTo(at.getX()+3.5,at.getY()+1,at.getZ()+.5,0,0);
            other.setShiftKeyDown(true);
            bike.interact(other,InteractionHand.MAIN_HAND,Vec3.ZERO);
            h.assertTrue(!bike.isRemoved() && other.getInventory().countItem(SnowVehicles.BIKE_KIT)==0,"Only the owner may pack the parked vehicle");
            owner.setShiftKeyDown(true);
            for(int i=0;i<36;i++) owner.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            bike.interact(owner,InteractionHand.OFF_HAND,Vec3.ZERO);
            h.assertTrue(!bike.isRemoved(),"A full inventory leaves the original vehicle parked");
            owner.getInventory().setItem(1,ItemStack.EMPTY);
            bike.interact(owner,InteractionHand.OFF_HAND,Vec3.ZERO);
            bike.interact(owner,InteractionHand.OFF_HAND,Vec3.ZERO);
            h.assertTrue(bike.isRemoved() && owner.getInventory().countItem(SnowVehicles.BIKE_KIT)==1,"Repeated pickup produces one kit");
        }
        h.succeed();
    }
    @GameTest public void foreignClaimsRefuseDeploymentAndTravel(GameTestHelper h) {
        var level=h.getLevel();
        var near=h.absolutePos(new BlockPos(2,67,2));int nextZ=((near.getZ()>>4)+1)<<4;
        var first=new BlockPos((near.getX()&~15)+8,near.getY(),nextZ-4);
        try(var trail=runway(level,first,Blocks.SNOW_BLOCK)) {
            var land=LandRegistry.get(level.getServer());var ledger=Ledger.get(level.getServer()).book();
            var owner=player(h,first);var other=player(h,first);long key=LandRegistry.keyOf(first.south(5));
            h.assertTrue(land.buy(other,ledger,key,Long.MAX_VALUE,0).ok(),"Fixture acquires the next chunk");
            try {
                h.assertTrue(!deploy(owner,first.south(5),SnowVehicles.SLED_KIT) && owner.getMainHandItem().is(SnowVehicles.SLED_KIT),"Another player's land refuses deployment");
                var vehicle=machine(h,owner,first,SnowVehicles.SLED_KIT);board(h,owner,vehicle);run(vehicle,owner,FORWARD,45);
                h.assertTrue(vehicle.getZ()>first.getZ()+1 && vehicle.getBoundingBox().maxZ<=nextZ+.001,"The bow stops before the foreign claim");
                owner.stopRiding();vehicle.discard();
            } finally { land.abandon(other,ledger,key,false,0); }
        }
        h.succeed();
    }
}
