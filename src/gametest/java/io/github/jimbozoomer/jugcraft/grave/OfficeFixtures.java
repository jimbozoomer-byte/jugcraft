package io.github.jimbozoomer.jugcraft.grave;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class OfficeFixtures {
    private OfficeFixtures() {}
    public static void remote(net.minecraft.server.level.ServerPlayer player,BlockPos pos,java.util.UUID id) {
        var level=player.level().getServer().overworld();
        level.setBlockAndUpdate(pos,DeathGraves.MARKER.defaultBlockState());
        GraveMarkers.label(level,pos,id.toString());
        GraveStore.get(level.getServer()).put(new GraveStore.Grave(id,player.getUUID(),
                net.minecraft.core.GlobalPos.of(level.dimension(),pos),java.util.List.of(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3)),true));
    }
    public static void interruptAfterDebit(net.minecraft.server.level.ServerPlayer player) {
        var server=player.level().getServer();
        var store=GraveStore.get(server);
        var owner=player.getUUID();
        var grave=store.owned(owner).getFirst();
        var receipt=java.util.UUID.randomUUID();
        var fee=GraveClaims.fee(grave);
        store.claims.put(owner,new GraveStore.Claim(receipt,grave.id(),fee,
                grave.items().stream().map(net.minecraft.world.item.ItemStack::getCount).toList()));
        store.setDirty();
        if (!io.github.jimbozoomer.jugcraft.town.Jugs.data(server).payForGrave(owner,receipt,fee))
            throw new AssertionError("Debit rejected");
    }
    public static String describe(ServerLevel level,BlockPos pos,java.util.UUID id) {
        var store=GraveStore.get(level.getServer());
        return "matches="+GraveMarkers.matches(level,pos,id)+" retired="+store.retired+" active="+store.markerAt(net.minecraft.core.GlobalPos.of(level.dimension(),pos));
    }
    public static void legacyMarker(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos,DeathGraves.MARKER.defaultBlockState());
        GraveMarkers.label(level,pos,null);
    }
}
