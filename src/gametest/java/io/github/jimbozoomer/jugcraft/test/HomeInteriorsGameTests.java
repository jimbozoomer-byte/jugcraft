package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.KitchenCabinetBlockEntity;
import io.github.jimbozoomer.jugcraft.agriculture.Seat;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class HomeInteriorsGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(h.absolutePos(at)));
        player.setYRot(180);
        return player;
    }

    private static void use(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        BlockPos absolute = h.absolutePos(pos);
        player.gameMode.useItemOn(player,h.getLevel(),player.getMainHandItem(),InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute),Direction.UP,absolute,false));
    }

    @GameTest(maxTicks = 40)
    public void gramophoneAcceptsAndEjectsARealDisc(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        h.setBlock(pos.below(),Blocks.OAK_PLANKS);
        var p = player(h,pos.south(2));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block("parlor_gramophone")));
        use(h,p,pos.below());
        h.assertTrue(h.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.SOUTH,
                "The horn faces the listener");
        var box = (JukeboxBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.MUSIC_DISC_CAT));
        use(h,p,pos);
        h.assertTrue(p.getMainHandItem().isEmpty() && box.getTheItem().is(Items.MUSIC_DISC_CAT)
                && box.getSongPlayer().isPlaying() && h.getBlockState(pos).getValue(JukeboxBlock.HAS_RECORD),"One playing disc on the platter");
        use(h,p,pos);
        h.assertTrue(box.getTheItem().isEmpty() && !h.getBlockState(pos).getValue(JukeboxBlock.HAS_RECORD),
                "Using the horn again clears the platter");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void ribbonFirNeedsHeadroomAndBreaksAsOne(GameTestHelper h) {
        BlockPos base = new BlockPos(2,2,2);
        h.setBlock(base.below(),Blocks.OAK_PLANKS);
        h.setBlock(base.above(2),Blocks.GLASS);
        var p = player(h,base.south(2));
        Block fir = block("basket_ribbon_fir");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(fir));
        use(h,p,base.below());
        h.assertTrue(h.getBlockState(base).isAir() && p.getMainHandItem().is(fir.asItem()),"Low ceilings preserve the tree item");
        h.setBlock(base.above(2),Blocks.AIR);
        use(h,p,base.below());
        for (int row=0;row<3;row++) h.assertTrue(h.getBlockState(base.above(row)).is(fir),"Tree section "+row);
        p.gameMode.destroyBlock(h.absolutePos(base.above(2)));
        for (int row=0;row<3;row++) h.assertTrue(h.getBlockState(base.above(row)).isAir(),"No orphaned tree section "+row);
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(base)).inflate(4));
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(fir.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                "Breaking the star drops exactly one tree");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void tallKitchenStorageSharesOneInventoryAndReturnsContents(GameTestHelper h) {
        for (String name : new String[]{"red_enamel_fridge","paneled_larder"}) {
            BlockPos base = new BlockPos(name.equals("red_enamel_fridge") ? 1 : 6,2,2);
            h.setBlock(base.below(),Blocks.OAK_PLANKS);
            var p = player(h,base.south(2));
            Block pantry = block(name);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(pantry));
            use(h,p,base.below());
            var abs = h.absolutePos(base);
            var cabinet = (KitchenCabinetBlockEntity) h.getLevel().getBlockEntity(abs);
            h.assertTrue(cabinet!=null && h.getLevel().getBlockEntity(abs.above())==null,"Only the base stores items");
            cabinet.setItem(0,new ItemStack(Items.APPLE,7));
            for (BlockPos door : new BlockPos[]{base,base.above()}) {
                use(h,p,door);
                h.assertTrue(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu menu
                        && menu.getContainer()==cabinet && h.getBlockState(base).getValue(BlockStateProperties.OPEN),
                        name+" opens the shared inventory at "+door);
                p.closeContainer();
                h.assertTrue(!h.getBlockState(base).getValue(BlockStateProperties.OPEN),"Door closes after use");
            }
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(name.equals("red_enamel_fridge")
                    ? Items.IRON_PICKAXE : Items.IRON_AXE));
            p.gameMode.destroyBlock(h.absolutePos(base.above()));
            h.assertTrue(h.getBlockState(base).isAir(),"Top removal clears the base");
            var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(abs).inflate(1.8));
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(Items.APPLE)).mapToInt(d -> d.getItem().getCount()).sum()==7,
                    "Breaking the upper door returns every apple once");
            h.assertTrue(drops.stream().filter(d -> d.getItem().is(pantry.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                    name+" returns one furniture item with its mining tool, got "+drops);
        }
        h.succeed();
    }

    @GameTest(maxTicks = 60)
    public void setteeNeedsBothSpacesSeatsTwoAndDropsOnce(GameTestHelper h) {
        Block seat = block("gingham_settee");
        BlockPos right = new BlockPos(4,2,3), left = right.west();
        var a = player(h,right.south(2));
        var b = player(h,left.south(2));
        h.setBlock(right.below(),Blocks.OAK_PLANKS);
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(seat));
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(right).isAir(),"Both sides need a floor");
        h.setBlock(left.below(),Blocks.OAK_PLANKS);
        h.setBlock(left,Blocks.STONE);
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(left).is(Blocks.STONE) && h.getBlockState(right).isAir(),"Preserve a blocked second cell");
        h.setBlock(left,Blocks.AIR);
        use(h,a,right.below());
        h.assertTrue(h.getBlockState(left).is(seat) && h.getBlockState(right).is(seat),"Place the pair together");
        use(h,a,right);
        use(h,b,left);
        h.assertTrue(a.getVehicle() instanceof Seat && b.getVehicle() instanceof Seat
                && a.getVehicle()!=b.getVehicle(),"Two neighbors sit independently");
        a.stopRiding();
        b.stopRiding();
        a.gameMode.destroyBlock(h.absolutePos(left));
        h.assertTrue(h.getBlockState(right).isAir(),"Breaking a side clears both");
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(left)).inflate(2));
        h.assertTrue(drops.stream().filter(d -> d.getItem().is(seat.asItem())).mapToInt(d -> d.getItem().getCount()).sum()==1,
                "The pair returns one settee");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void televisionSwitchesLightWithPicture(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        var p = player(h,pos.south(2));
        h.setBlock(pos,block("wood_cased_tv"));
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getLightEmission()==0,"Switching off extinguishes the screen");
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getLightEmission()==7,"Switching on lights the screen");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void cabinetsStoreFoodAndTheHearthAndSeatWork(GameTestHelper h) {
        BlockPos pos = new BlockPos(2,2,2);
        var p = player(h,pos.south(2));
        for (String id : new String[]{"cream_base_cabinet","cream_kitchen_drawers"}) {
            h.setBlock(pos,block(id));
            var cupboard = (KitchenCabinetBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
            cupboard.setItem(0,new ItemStack(Items.COOKIE,3));
            h.assertTrue(cupboard.removeItem(0,3).getCount()==3,id+" stores food");
        }
        h.setBlock(pos,block("brick_firebox"));
        use(h,p,pos);
        h.assertTrue(!h.getBlockState(pos).getValue(BlockStateProperties.LIT),"Hearth goes out");
        use(h,p,pos);
        h.assertTrue(h.getBlockState(pos).getValue(BlockStateProperties.LIT),"Hearth relights");
        h.setBlock(pos,block("woven_fireside_pouf"));
        use(h,p,pos);
        h.assertTrue(p.getVehicle() instanceof Seat,"The pouf seats its owner");
        p.stopRiding();
        h.succeed();
    }
}
