package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.HillSled;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class HillSledGameTests {
    private static final Input NONE = new Input(false,false,false,false,false,false,false);
    private static final Input PUSH = new Input(true,false,false,false,false,false,false);
    private static final Input RIGHT = new Input(false,false,false,true,false,false,false);
    private static final Input BRAKE = new Input(false,true,false,false,false,false,false);

    /** Build above the template and restore each touched snow platform, including upon failure. */
    private static final class Trail implements AutoCloseable {
        final ServerLevel level;
        final BlockPos start;
        final List<BlockPos> cells = new ArrayList<>();
        final List<BlockState> states = new ArrayList<>();

        Trail(GameTestHelper h, int elevation, boolean downhill) {
            level = h.getLevel();
            start = h.absolutePos(new BlockPos(2, elevation, 2));
            for (int z=-5; z<=27; z++) {
                int drop = downhill ? Math.max(0, (z+1)/3) : 0;
                for (int x=-9; x<=9; x++) {
                    var pos = start.offset(x,-drop,z);
                    cells.add(pos);
                    states.add(level.getBlockState(pos));
                    level.setBlock(pos, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
                }
            }
        }
        public void close() {
            for (int i=0; i<cells.size(); i++) level.setBlock(cells.get(i), states.get(i), 2);
        }
    }

    private static ServerPlayer rider(GameTestHelper h, Trail trail) {
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.snapTo(trail.start.getX()+3.5,trail.start.getY()+1,trail.start.getZ()+.5,0,0);
        return player;
    }

    private static HillSled ride(GameTestHelper h, Trail trail, ServerPlayer driver, Item item) {
        var floor = trail.start;
        var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0,.5,0),Direction.UP,floor,false);
        driver.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));
        h.assertTrue(item.useOn(new UseOnContext(driver,InteractionHand.MAIN_HAND,hit)).consumesAction(),
                "The portable sled deploys on a snow surface");
        h.assertTrue(driver.getMainHandItem().isEmpty(), "Survival placement consumes one sled");
        var sled = trail.level.getEntitiesOfClass(HillSled.class, new AABB(floor).inflate(2)).getFirst();
        sled.interact(driver,InteractionHand.MAIN_HAND,Vec3.ZERO);
        h.assertTrue(sled.getFirstPassenger()==driver, "The first rider drives");
        h.assertTrue(sled.is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS), "Both runners stay above powder");
        advance(sled,driver,NONE,2);
        return sled;
    }

    private static void advance(HillSled sled, ServerPlayer driver, Input input, int ticks) {
        driver.setLastClientInput(input);
        for (int i=0; i<ticks; i++) sled.tick();
    }

    @GameTest public void gravityBuildsSpeedDownSnowTerraces(GameTestHelper h) {
        double flatDistance=0;
        for (boolean descending : List.of(false,true)) {
            try (var trail = new Trail(h, descending ? 101 : 86, descending)) {
                var driver = rider(h,trail);
                var sled = ride(h,trail,driver,HillSleds.TOBOGGAN_ITEM);
                double z = sled.getZ();
                sled.setDeltaMovement(0,0,.16);
                advance(sled,driver,NONE,36);
                if (!descending) flatDistance = sled.getZ()-z;
                else {
                    h.assertTrue(sled.getZ()-z > flatDistance+2, "The same free-running sled gains ground downhill: "+(sled.getZ()-z)+" vs "+flatDistance);
                    h.assertTrue(sled.getY() < trail.start.getY()-.5 && sled.getDeltaMovement().z>.18,
                            "Gravity carries the toboggan across successive drops with no forward input");
                }
                sled.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void groomedSnowSlabsRetainTheSnowGlide(GameTestHelper h) {
        var groomed = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("jugcraft","groomed_snow_slab"));
        h.assertTrue(groomed instanceof net.minecraft.world.level.block.SlabBlock, "The course uses a real half-block running surface");
        double fullDistance = 0;
        for (boolean half : List.of(false,true)) {
            try (var trail = new Trail(h, half ? 138 : 145, false)) {
                if (half) for (var cell : trail.cells) trail.level.setBlock(cell, groomed.defaultBlockState(),2);
                var driver = rider(h,trail);
                var sled = ride(h,trail,driver,HillSleds.RUNNER_ITEM);
                double z = sled.getZ();
                sled.setDeltaMovement(0,0,.36);
                advance(sled,driver,NONE,24);
                double distance = sled.getZ()-z;
                if (!half) fullDistance = distance;
                else h.assertTrue(Math.abs(distance-fullDistance)<.08 && distance>6.5,
                        "Groomed half-slabs keep the same carve and glide as snow blocks: "+distance+" vs "+fullDistance);
                sled.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void runnerCarvesBeforeTheTobogganAndBothCanBrake(GameTestHelper h) {
        float runnerTurn=0;
        double runnerSide=0;
        for (boolean runner : List.of(true,false)) {
            try (var trail = new Trail(h, runner ? 67 : 73, false)) {
                var driver = rider(h,trail);
                var sled = ride(h,trail,driver,runner ? HillSleds.RUNNER_ITEM : HillSleds.TOBOGGAN_ITEM);
                double x = sled.getX();
                sled.setDeltaMovement(0,0,.43);
                advance(sled,driver,RIGHT,10);
                if (runner) { runnerTurn = sled.getYRot(); runnerSide=Math.abs(sled.getX()-x); }
                else {
                    h.assertTrue(runnerTurn > sled.getYRot()+12, "Runner bends a visibly tighter arc on the identical entry speed and input");
                    h.assertTrue(runnerSide > Math.abs(sled.getX()-x)+.35, "Runner edges bite sooner, while the toboggan carries its original line");
                }
                double speedBefore = sled.getDeltaMovement().horizontalDistance();
                advance(sled,driver,BRAKE,9);
                h.assertTrue(speedBefore>.10 && sled.getDeltaMovement().horizontalDistance()<.026, "Heel drag stops the sled");
                sled.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void stoppedRidersCanShuffleAwayFromASnowbank(GameTestHelper h) {
        var heelTurn = new Input(false,true,false,true,false,false,false);
        int elevation = 152;
        for (var item : List.of(HillSleds.RUNNER_ITEM,HillSleds.TOBOGGAN_ITEM,HillSleds.KICKSLED_ITEM)) {
            try (var trail = new Trail(h,elevation,false)) {
                elevation += 5;
                for (int x=-3;x<=3;x++) for (int y=1;y<=3;y++) {
                    var pos = trail.start.offset(x,y,4);
                    trail.cells.add(pos);
                    trail.states.add(trail.level.getBlockState(pos));
                    trail.level.setBlock(pos,Blocks.SNOW_BLOCK.defaultBlockState(),2);
                }
                var driver = rider(h,trail);
                var sled = ride(h,trail,driver,item);
                double wall = trail.start.getZ()+4;
                sled.setPos(sled.getX(),sled.getY(),wall-sled.kind().length*.5);
                sled.setDeltaMovement(Vec3.ZERO);
                var start = sled.position();
                advance(sled,driver,heelTurn,3);
                h.assertTrue(sled.getYRot()>.5 && sled.getBoundingBox().maxZ<=wall+.0002,
                        "The first heel steps free a stopped runner tip without clipping the bank");
                for (int i=0;i<160 && sled.getYRot()<135;i++) advance(sled,driver,heelTurn,1);
                h.assertTrue(sled.getYRot()>=135 && start.distanceTo(sled.position())<.8,
                        "A rider turns away in place with heels down on "+sled.kind());
                double z = sled.getZ();
                advance(sled,driver,PUSH,12);
                h.assertTrue(z-sled.getZ()>.6,"The next ordinary push carries the "+sled.kind()+" away from the bank");
                sled.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void kickStrokesAndPassengersUseDifferentSeats(GameTestHelper h) {
        for (var type : List.of(HillSleds.KICKSLED_ITEM,HillSleds.TOBOGGAN_ITEM,HillSleds.RUNNER_ITEM)) {
            try (var trail = new Trail(h,120,false)) {
                var driver = rider(h,trail);
                var sled = ride(h,trail,driver,type);
                var other = rider(h,trail);
                var boarded = sled.interact(other,InteractionHand.MAIN_HAND,Vec3.ZERO);
                if (type == HillSleds.RUNNER_ITEM) h.assertTrue(!other.isPassenger(), "The runner is a single seat");
                else {
                    h.assertTrue(other.getVehicle()==sled && sled.getFirstPassenger()==driver,
                            "The second rider boards without replacing the driver: "+boarded+", "+sled.kind()+", passengers="+sled.getPassengers().size());
                    h.assertTrue(Math.abs(sled.seatForward(driver)-sled.seatForward(other))>.8,"The occupied seats are separately modeled");
                }
                if (type == HillSleds.KICKSLED_ITEM) {
                    h.assertTrue(sled.seatHeight(driver)>sled.seatHeight(other)+.30,"Driver stands behind the chair");
                    advance(sled,driver,PUSH,1);
                    double firstKick = sled.getDeltaMovement().z;
                    advance(sled,driver,PUSH,12);
                    double coast = sled.getDeltaMovement().z;
                    advance(sled,driver,NONE,1);
                    advance(sled,driver,PUSH,1);
                    h.assertTrue(firstKick>.11 && coast<firstKick-.02 && sled.getDeltaMovement().z>coast+.10,
                            "Holding coasts and tapping produces another discrete kick");
                }
                if (other.isPassenger()) other.stopRiding();
                driver.stopRiding();
                sled.discard();
            }
        }
        h.succeed();
    }

    @GameTest public void sledwrightRecipesUseTheActualCraftingTable(GameTestHelper h) {
        var red = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_dye"));
        var wool = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_wool"));
        var inputs = List.of(
                List.of(red,Items.AIR,Items.STRING, Items.SPRUCE_SLAB,Items.SPRUCE_SLAB,Items.SPRUCE_SLAB, Items.IRON_INGOT,Items.AIR,Items.IRON_INGOT),
                List.of(Items.STRING,Items.AIR,Items.LEATHER, wool,Items.AIR,wool, Items.SPRUCE_SLAB,Items.SPRUCE_SLAB,Items.SPRUCE_SLAB),
                List.of(Items.STICK,Items.AIR,Items.STICK, Items.SPRUCE_SLAB,Items.SPRUCE_SLAB,Items.STICK, Items.IRON_INGOT,Items.AIR,Items.IRON_INGOT));
        var outputs = List.of(HillSleds.RUNNER_ITEM,HillSleds.TOBOGGAN_ITEM,HillSleds.KICKSLED_ITEM);
        for (int i=0;i<inputs.size();i++) {
            var grid = CraftingInput.of(3,3,inputs.get(i).stream().map(ItemStack::new).toList());
            var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
            h.assertTrue(recipe.value().assemble(grid).is(outputs.get(i)), "Sled recipe returns "+outputs.get(i));
        }
        h.succeed();
    }
}

