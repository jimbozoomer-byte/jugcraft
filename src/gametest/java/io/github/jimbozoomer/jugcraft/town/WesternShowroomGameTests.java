package io.github.jimbozoomer.jugcraft.town;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class WesternShowroomGameTests {
    @GameTest public void survivalCommissionsPlaceWithBuyersProfile(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        for (var piece : WesternShowrooms.Piece.values())
            h.assertTrue(!piece.make(p).isEmpty(),"A made-to-order item is missing: "+piece);
        var framed=WesternShowrooms.Piece.CAMEO.make(p);
        var stand=WesternShowrooms.Piece.STATUE.make(p);
        var wall=h.absolutePos(new BlockPos(1,1,1));
        var floor=wall.offset(2,-1,1);
        var level=h.getLevel();
        level.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
        place(p,framed,wall,Direction.EAST);
        place(p,stand,floor,Direction.UP);
        var frames=level.getEntitiesOfClass(ItemFrame.class,new AABB(wall.east()).inflate(.1));
        var statues=level.getEntitiesOfClass(ArmorStand.class,new AABB(floor.above()).inflate(.1));
        h.assertTrue(frames.size()==1 && frames.getFirst().getDirection()==Direction.EAST,"Cameo holds its chosen facing");
        h.assertTrue(statues.size()==1 && statues.getFirst().getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Commission is wearable iron armour");
        for (var head:java.util.List.of(frames.getFirst().getItem(),statues.getFirst().getItemBySlot(EquipmentSlot.HEAD))) {
            h.assertTrue(head.is(Items.PLAYER_HEAD) && head.get(DataComponents.PROFILE)!=null
                    && head.get(DataComponents.PROFILE).partialProfile().id().equals(p.getUUID()),"Placed work retains the commissioning profile");
        }
        h.assertTrue(!WesternTrade.choose(p,"expired-shop-visit",0),"A chat command alone cannot issue a commission");
        h.succeed();
    }
    private static void place(net.minecraft.server.level.ServerPlayer p,ItemStack item,BlockPos surface,Direction face) {
        p.setItemInHand(InteractionHand.MAIN_HAND,item);
        item.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(surface),face,surface,false)));
    }
}
