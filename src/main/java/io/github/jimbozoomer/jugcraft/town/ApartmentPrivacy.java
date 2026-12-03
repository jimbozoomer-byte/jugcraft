package io.github.jimbozoomer.jugcraft.town;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/** Lock the private interior. Shared stairs and lift lobbies remain accessible on multi-tenant floors. */
final class ApartmentPrivacy {
    static boolean lockedDoor(ServerPlayer p,BlockPos pos) {
        if(p.isSpectator() || !(p.level().getBlockState(pos).getBlock() instanceof DoorBlock)) return false;
        var inside=ApartmentRentals.at(p.level(),p.blockPosition());
        for(var face:Direction.Plane.HORIZONTAL) {
            var room=ApartmentRentals.at(p.level(),pos.relative(face));
            if(room!=null && room!=inside && room.deniesEntry(p.getUUID(),System.currentTimeMillis())) {
                p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The tenant has locked this apartment."));
                return true;
            }
        }
        return false;
    }
    static void register() {
        // Weak player keys release old connections on logout and server shutdown.
        var outside=new WeakHashMap<ServerPlayer,Vec3>();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var p:server.getPlayerList().getPlayers()) {
                if(p.level()!=server.overworld() || p.isSpectator()) { outside.remove(p); continue; }
                var room=ApartmentRentals.at(p.level(),p.blockPosition());
                if(room==null || !room.deniesEntry(p.getUUID(),System.currentTimeMillis())) {
                    outside.put(p,p.position()); continue;
                }
                Vec3 previous=outside.get(p);
                if(previous==null || previous.distanceToSqr(p.position())>64 || !safe(p,room,previous)) {
                    previous=exit(p,room);
                }
                if(previous!=null && p.teleportTo(p.level(),previous.x,previous.y,previous.z,Set.of(),p.getYRot(),p.getXRot(),true)) {
                    p.setDeltaMovement(Vec3.ZERO); p.resetFallDistance(); outside.put(p,previous);
                }
            }
        });
    }
    private static Vec3 exit(ServerPlayer p,ApartmentBook.Room room) {
        // Most leases end exactly at the public wall. Recover logins and stale
        // positions through a real doorway, even when its door is shut.
        int doorY=room.lo.getY();
        for(var face:Direction.Plane.HORIZONTAL) {
            boolean alongX=face.getAxis()==Direction.Axis.Z;
            int min=alongX?room.lo.getX():room.lo.getZ(),max=alongX?room.hi.getX():room.hi.getZ();
            for(int i=min;i<=max;i++) {
                var edge=new BlockPos(alongX?i:face==Direction.WEST?room.lo.getX():room.hi.getX(),doorY,
                        alongX?(face==Direction.NORTH?room.lo.getZ():room.hi.getZ()):i);
                var door=edge.relative(face);
                var at=Vec3.atBottomCenterOf(door.relative(face));
                if(p.level().hasChunkAt(door) && p.level().getBlockState(door).getBlock() instanceof DoorBlock && safe(p,room,at)) return at;
            }
        }
        for(int y:new int[]{Math.clamp(p.blockPosition().getY(),room.lo.getY(),room.hi.getY()),room.lo.getY()}) {
            for(int x=room.lo.getX()-1;x<=room.hi.getX()+1;x++) {
                for(int z:new int[]{room.lo.getZ()-1,room.hi.getZ()+1}) {
                    var at=Vec3.atBottomCenterOf(new BlockPos(x,y,z));if(safe(p,room,at)) return at;
                }
            }
            for(int z=room.lo.getZ();z<=room.hi.getZ();z++) {
                for(int x:new int[]{room.lo.getX()-1,room.hi.getX()+1}) {
                    var at=Vec3.atBottomCenterOf(new BlockPos(x,y,z));if(safe(p,room,at)) return at;
                }
            }
        }
        return null;
    }
    private static boolean safe(ServerPlayer player,ApartmentBook.Room room,Vec3 at) {
        ServerLevel level=player.level(); var pos=BlockPos.containing(at);
        if(room.contains(pos)||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                || !level.getFluidState(pos).isEmpty() || ApartmentRentals.at(level,pos)!=null) return false;
        return level.noCollision(player,player.getBoundingBox().move(at.subtract(player.position())));
    }
}
