package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.menagerie.OwnerAmendmentData;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerAmendments;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;

/** Exercise the real registered renderer across missing, valid and incompatible Base updates. */
public final class WallLanternRenderChecks {
    private WallLanternRenderChecks() {}

    public static void verify(Minecraft client) {
        for (boolean soul : new boolean[]{false, true}) {
            var wall = OwnerAmendments.BLOCKS.get(soul ? "wall_soul_lantern" : "wall_lantern");
            var lantern = (soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState();
            var data = new OwnerAmendmentData(client.player.blockPosition(), wall.defaultBlockState());
            data.setLevel(client.level);
            var renderer = client.getBlockEntityRenderDispatcher()
                    .<OwnerAmendmentData, OwnerAmendmentRenderer.State>getRenderer(data);
            var state = renderer.createRenderState();

            // A freshly created attachment has air until the server supplies its underlying block.
            renderer.extractRenderState(data, state, 0, Vec3.ZERO, null);
            checkEmpty(state);
            for (var invalid : new net.minecraft.world.level.block.state.BlockState[]{
                    Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState()}) {
                data.base = lantern;
                renderer.extractRenderState(data, state, 0, Vec3.ZERO, null);
                if (state.parts.isEmpty() || state.tint.length == 0 || !Float.isFinite(state.sway))
                    throw new AssertionError("Lantern did not recover after a missing base");
                if (data.base.getValue(LanternBlock.HANGING))
                    throw new AssertionError("Rendering changed the stored lantern");

                // Make the stale-motion check deterministic even on a frame with zero swing.
                state.sway = 10;
                data.base = invalid;
                renderer.extractRenderState(data, state, 0, Vec3.ZERO, null);
                checkEmpty(state);
            }
        }
    }

    private static void checkEmpty(OwnerAmendmentRenderer.State state) {
        if (!state.parts.isEmpty() || state.tint.length != 0 || state.sway != 0 || !state.item.isEmpty())
            throw new AssertionError("Missing or incompatible lantern left a stale visual");
    }
}
