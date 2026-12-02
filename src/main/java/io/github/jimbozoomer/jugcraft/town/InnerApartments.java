package io.github.jimbozoomer.jugcraft.town;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.server.OperatorRegions;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Three private upper galleries in South Square Inn, reached by the existing public lift. */
final class InnerApartments {
    static final int NEW=1, INSTALLING=2, OPEN=3;
    private static final String HOUSE="south_square_inn_jetties";
    private record Plan(List<WesternDistrictPlan.Room> rooms,Map<BlockPos,DeepsteadShopPlan.Change> changes) {}
    private static final class Holder { static final Plan DATA=read(); }

    private static Plan read() {
        try(var stream=InnerApartments.class.getResourceAsStream("/data/jugcraft/town/inner_apartments.json.gz");
            var reader=new InputStreamReader(new GZIPInputStream(Objects.requireNonNull(stream)),StandardCharsets.UTF_8)) {
            var root=JsonParser.parseReader(reader).getAsJsonObject();
            var rooms=new ArrayList<WesternDistrictPlan.Room>();
            for(var e:root.getAsJsonArray("rooms")){
                var r=e.getAsJsonObject();
                int[] b=r.getAsJsonArray("bounds").asList().stream().mapToInt(v->v.getAsInt()).toArray();
                var d=r.getAsJsonArray("door");
                rooms.add(new WesternDistrictPlan.Room(r.get("id").getAsString(),b,new BlockPos(d.get(0).getAsInt(),d.get(1).getAsInt(),d.get(2).getAsInt())));
            }
            var changes=new LinkedHashMap<BlockPos,DeepsteadShopPlan.Change>();
            for(var entry:root.getAsJsonArray("changes")){
                var e=entry.getAsJsonArray(); var pos=new BlockPos(e.get(0).getAsInt(),e.get(1).getAsInt(),e.get(2).getAsInt());
                changes.put(pos,new DeepsteadShopPlan.Change(pos,WesternDistrictPlan.parse(e.get(3).getAsString()),WesternDistrictPlan.parse(e.get(4).getAsString())));
            }
            return new Plan(List.copyOf(rooms),Collections.unmodifiableMap(changes));
        } catch(Exception e){ throw new IllegalStateException("Cannot load South Square Inn apartments",e); }
    }
    static int command(CommandSourceStack source,boolean apply) {
        var level=source.getServer().overworld();
        try {
            var result=install(level,apply);
            source.sendSuccess(()->Component.literal(result),false);
            return 1;
        } catch(IllegalStateException conflict) {
            source.sendFailure(Component.literal(conflict.getMessage())); return 0;
        }
    }
    static void buildNew(ServerLevel level,TownState town) {
        if(town.apartmentPhase!=NEW || town.origin()==null) return;
        if(!level.isPositionEntityTicking(town.origin().offset(90,1,118))) return;
        try { install(level,true); }
        catch(IllegalStateException conflict) { /* Recheck once this building is fully built and clear. */ }
    }
    private static void protect(ServerLevel level,BlockPos pos) {
        if(!level.hasChunkAt(pos) || !TownState.get(level).built(ChunkPos.containing(pos).pack()))
            throw new IllegalStateException("Visit the entire South Square Inn first.");
        if(LandRegistry.isClaimed(level,pos)||OperatorRegions.protects(level,pos)||TownUpgrades.preservedDecor(level,pos))
            throw new IllegalStateException("Protected block at "+pos.toShortString());
    }
    private static String install(ServerLevel level,boolean apply) {
        var town=TownState.get(level); var origin=town.origin();
        if(origin==null) throw new IllegalStateException("No original town has been placed.");
        if(town.apartmentPhase==OPEN) return "South Square Inn apartments are open.";
        if(!town.newJettyFloors()&&!town.raised(HOUSE))
            throw new IllegalStateException("Install the South Square Inn upper floors and lift first.");
        var plan=Holder.DATA;
        var cleared=ApartmentLobbies.cleared(level,origin,false);
        if(!ApartmentRentals.validateInstallRooms(level,origin,plan.rooms))
            throw new IllegalStateException("An existing rental overlaps an upper gallery. Its designation has been preserved.");
        var house=UpperTown.jetties().stream().filter(h->h.id().equals(HOUSE)).findFirst().orElseThrow();
        for(var room:plan.rooms) {
            int[] b=room.bounds();
            for(var local:BlockPos.betweenClosed(new BlockPos(b[0],b[1],b[2]),new BlockPos(b[3],b[4],b[5]))) {
                var pos=origin.offset(local); protect(level,pos);
                if(plan.changes.containsKey(local)) continue;
                var expected=house.changes().get(local);
                if(expected==null) expected=house.baseline(local);
                if(level.getBlockState(pos)!=expected)
                    throw new IllegalStateException("Upper gallery contains a later edit at "+pos.toShortString());
            }
        }
        for(var c:plan.changes.values()) {
            var pos=origin.offset(c.local()); protect(level,pos);
            var designation=ApartmentRentals.at(level,pos);
            var actual=level.getBlockState(pos);
            if(town.apartmentPhase==INSTALLING && actual==c.replacement() && (designation==null || cleared.contains(designation)
                    || designation.generated && plan.rooms.stream().anyMatch(room->room.id().equals(designation.id)))) continue;
            if(designation!=null&&!cleared.contains(designation)) throw new IllegalStateException("Existing rental at "+pos.toShortString());
            if(actual!=c.previous() || level.getBlockEntity(pos)!=null)
                throw new IllegalStateException("Existing fixture or edit at "+pos.toShortString());
            if(!c.replacement().getCollisionShape(level,pos).isEmpty() &&
                    !level.getEntities((net.minecraft.world.entity.Entity)null,new AABB(pos),e->!e.isSpectator()).isEmpty())
                throw new IllegalStateException("Move the occupant from "+pos.toShortString());
        }
        if(!apply) return "Three upper apartments and the South Square Inn lobby are clear. Use /jugcraft town apartments apply.";
        town.apartmentPhase=INSTALLING; town.setDirty(); level.getDataStorage().saveAndJoin();
        ApartmentLobbies.retire(level,cleared);
        for(var change:plan.changes.values()) {
            var pos=origin.offset(change.local());
            if(level.getBlockState(pos)!=change.replacement()) TownBuilder.set(level,pos,change.replacement());
            if(level.getBlockState(pos)!=change.replacement()) throw new IllegalStateException("Retry apartments apply at "+pos.toShortString());
        }
        if(!level.getServer().saveEverything(true,true,true)) throw new IllegalStateException("World save incomplete. Retry apartments apply.");
        if(!ApartmentRentals.installRooms(level,origin,plan.rooms)) throw new IllegalStateException("Cannot open these room designations.");
        town.apartmentPhase=OPEN; town.setDirty(); level.getDataStorage().saveAndJoin();
        return "South Square Inn lobby and three upstairs apartments are open.";
    }
}
