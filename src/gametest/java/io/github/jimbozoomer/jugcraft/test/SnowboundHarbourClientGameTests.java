package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.CandleCenterpieceBlock;
import io.github.jimbozoomer.jugcraft.agriculture.LeafGarlandBlock;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class SnowboundHarbourClientGameTests implements FabricClientGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1800,82,1800);

    @Override public void runTest(ClientGameTestContext client) {
        boolean hidden = client.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = client.worldBuilder().adjustSettings(s -> {
            s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp @p 1800 82 1796 0 0");
            client.waitFor(mc -> mc.player!=null && mc.player.distanceToSqr(1800,82,1796)<2 && mc.level.hasChunkAt(ORIGIN),600);
            server.runOnServer(s -> {
                var level=s.overworld();
                var player=s.getPlayerList().getPlayers().getFirst();
                for (int x=-11;x<=12;x++) for (int z=-5;z<=5;z++) {
                    level.setBlockAndUpdate(ORIGIN.offset(x,-1,z), (z<0 ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
                }
                for (int x=-11;x<=12;x++) for (int y=0;y<=4;y++) {
                    var wall = x%4==0 ? Blocks.STRIPPED_SPRUCE_LOG : y==0 ? Blocks.DEEPSLATE_BRICKS : y==4 ? Blocks.DARK_OAK_PLANKS : Blocks.CALCITE;
                    level.setBlockAndUpdate(ORIGIN.offset(x,y,2),wall.defaultBlockState());
                }
                for (int x=-5;x<=-3;x++) place(player,"cranberry_bead_chain",x,2,1,Direction.NORTH);
                var chain=level.getBlockState(ORIGIN.offset(-4,2,1));
                if (!chain.getValue(LeafGarlandBlock.LEFT) || !chain.getValue(LeafGarlandBlock.RIGHT)) throw new AssertionError("Chain failed to connect");
                place(player,"harbour_window_star",-2,2,1,Direction.NORTH);
                level.setBlockAndUpdate(ORIGIN.offset(-3,0,0),Blocks.DARK_OAK_PLANKS.defaultBlockState());
                var pyramid=place(player,"hearth_candle_pyramid",-3,1,0,Direction.UP);
                use(player,pyramid,new ItemStack(Items.FLINT_AND_STEEL));
                if (!level.getBlockState(pyramid).getValue(CandleCenterpieceBlock.LIT)) throw new AssertionError("Pyramid failed to light");
                use(player,pyramid,ItemStack.EMPTY);
                if (level.getBlockState(pyramid).getValue(CandleCenterpieceBlock.LIT)) throw new AssertionError("Pyramid failed to snuff");
                use(player,pyramid,new ItemStack(Items.FLINT_AND_STEEL));
                var guard=place(player,"gatehouse_nutcracker",0,0,0,Direction.UP);
                use(player,guard.above(),ItemStack.EMPTY);
                if (!level.getBlockState(guard).getValue(BlockStateProperties.OPEN) || !level.getBlockState(guard.above()).getValue(BlockStateProperties.OPEN))
                    throw new AssertionError("Nutcracker jaw did not move from its upper half");
                place(player,"snow_capped_bollard",-1,0,-1,Direction.UP);
                // Seven colour columns. Two rows of each silhouette compare the two saved twinkle states.
                String[] colours={"red","orange","yellow","green","blue","purple","colorful"};
                String[] shapes={"string_lights","tiny_string_lights","cube_string_lights"};
                for (int x=0;x<colours.length;x++) for (int y=0;y<6;y++) {
                    String id="holidayworks_"+colours[x]+"_"+shapes[y/2];
                    var block=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
                    if (block==Blocks.AIR) throw new AssertionError("Missing "+id);
                    var pos=ORIGIN.offset(3+x,y,1);
                    level.setBlockAndUpdate(pos.south(),Blocks.CALCITE.defaultBlockState());
                    place(player,id,3+x,y,1,Direction.NORTH);
                    if (y%2==1) use(player,pos,ItemStack.EMPTY);
                    var state=level.getBlockState(pos);
                    var twinkle=(net.minecraft.world.level.block.state.properties.BooleanProperty)block.getStateDefinition().getProperty("twinkle");
                    if (state.getValue(twinkle)!=(y%2==1) || state.getValue(BlockStateProperties.HORIZONTAL_FACING)!=Direction.WEST)
                        throw new AssertionError("Holidayworks placement or twinkle failed for "+id+" at "+pos);
                }
            });
            server.runCommand("gamemode spectator @p");
            client.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            capture(client,world,"snowbound_quay",1797.56,84.0,1797.15,1798.05,83.37,1801.0);
            capture(client,world,"holidayworks_bulbs",1806.48,85,1796.1,1806.5,85,1801.94);
            server.runOnServer(s -> {
                var level=s.overworld();
                var guard=ORIGIN;
                if (level.getBlockState(guard.above()).getValue(BlockStateProperties.OPEN)) throw new AssertionError("Nutcracker stuck open");
                level.removeBlock(ORIGIN.offset(-4,2,2),false);
                if (!level.getBlockState(ORIGIN.offset(-4,2,1)).isAir() ||
                    level.getBlockState(ORIGIN.offset(-5,2,1)).getValue(LeafGarlandBlock.RIGHT))
                    throw new AssertionError("Detached garland failed to update its neighbour");
                level.removeBlock(guard.above(),false);
                if (!level.getBlockState(guard).isAir()) throw new AssertionError("Nutcracker left an orphan");
            });
        } finally {
            client.runOnClient(mc -> { if (hidden!=mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }

    private static void capture(ClientGameTestContext client, TestSingleplayerContext world, String name,
            double x,double eye,double z,double tx,double ty,double tz) {
        double yaw=-Math.toDegrees(Math.atan2(tx-x,tz-z));
        double pitch=-Math.toDegrees(Math.atan2(ty-eye,Math.hypot(tx-x,tz-z)));
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.3f %.3f %.3f %.3f %.3f",x,eye-1.62,z,yaw,pitch));
        client.waitFor(mc->mc.player!=null && mc.player.distanceToSqr(x,eye-1.62,z)<.04,200);
        client.waitTicks(24);
        WinterPreview.capture(client,name);
    }

    private static BlockPos place(ServerPlayer player,String id,int x,int y,int z,Direction face) {
        var block=BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
        var pos=ORIGIN.offset(x,y,z);
        var support=pos.relative(face.getOpposite());
        ItemStack stack=new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        stack.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).relative(face,.5),face,support,false)));
        if (block==Blocks.AIR || !player.level().getBlockState(pos).is(block)) throw new AssertionError("Failed to place "+id);
        return pos;
    }

    private static void use(ServerPlayer player,BlockPos pos,ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        player.gameMode.useItemOn(player,player.level(),stack,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
    }
}

