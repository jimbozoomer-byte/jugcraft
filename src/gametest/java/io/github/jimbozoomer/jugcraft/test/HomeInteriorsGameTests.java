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
