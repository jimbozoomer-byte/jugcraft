package io.github.jimbozoomer.jugcraft.town;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A legacy lobby designation retains all paid time and retrieval rights until move-out. */
final class ApartmentLobbies {
    private static final List<BoundingBox> WEST = List.of(
        new BoundingBox(-182,-47,28,-152,-44,64), new BoundingBox(-129,-29,25,-99,-26,61),
        new BoundingBox(-74,-11,45,-44,-8,81));
    private static final List<BoundingBox> INNER = List.of(new BoundingBox(85,1,116,92,4,125));

    static boolean reserved(ServerLevel level, ApartmentBook.Room room) {
        var origin=TownState.get(level).origin();
        if(origin==null) return false;
        var box=BoundingBox.fromCorners(room.lo.subtract(origin),room.hi.subtract(origin));
        return INNER.stream().anyMatch(b->b.intersects(box)) || WesternDistrict.populatedInstallation(level)!=null
            && WEST.stream().anyMatch(b->b.intersects(box));
    }
    /** Check whole floors, including designations away from an individual changed cell. */
    static List<ApartmentBook.Room> cleared(ServerLevel level,BlockPos origin,boolean western) {
        var cleared=new ArrayList<ApartmentBook.Room>();
        long now=System.currentTimeMillis();
        for(var room:ApartmentRentals.data(level).apartments.rooms()) {
            var lo=room.lo.subtract(origin); var hi=room.hi.subtract(origin);
            var box=BoundingBox.fromCorners(lo,hi);
            for(var lobby: western?WEST:INNER) if(lobby.intersects(box)) {
                if(!room.available(now) || !lobby.isInside(lo) || !lobby.isInside(hi))
                    throw new IllegalStateException("Lobby overlaps "+room.id+". Finish its lease and move-out before renovating.");
                cleared.add(room);
            }
        }
        return cleared;
    }
    static void retire(ServerLevel level,List<ApartmentBook.Room> rooms) {
        var wallet=ApartmentRentals.data(level);
        for(var room:rooms) wallet.apartments.remove(room);
        if(!rooms.isEmpty()) wallet.setDirty();
    }
}
