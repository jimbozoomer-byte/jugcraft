package io.github.jimbozoomer.jugcraft.pets;

import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Mob;

/** Filter the whole owned collection before building the selected page's entity portraits. */
final class PetJournal {
    private record Pending(Pets.Query query,String message) {}
    private static final Map<ServerPlayer,Pending> pending=new IdentityHashMap<>();

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Pets.Query.TYPE,(query,context)->{
            var player=context.player();
            if(query.operation().isEmpty()) {
                pending.put(player,new Pending(query,""));
            } else if(RateGate.allow(player,"pet_journal_action",3)) {
                pending.remove(player);
                Pets.send(player,Pets.runQuery(player,query));
            } else {
                pending.put(player,new Pending(query,"Please wait a moment and try that action again."));
            }
        });
        // Coalesce rapid edits to the search field. Always answer the newest text, even if it arrives within the limit.
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%3!=0 || pending.isEmpty()) return;
            var batch=new IdentityHashMap<>(pending);
            pending.clear();
            batch.forEach((player,request)->{
                if(server.getPlayerList().getPlayer(player.getUUID())==player)
                    Pets.send(player,snapshot(player,request.query,request.message));
            });
        });
        ServerPlayerEvents.LEAVE.register(pending::remove);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->pending.clear());
    }

    static boolean mountType(String key) {
        var id=Identifier.tryParse(key);
        if(id==null) return false;
        if(id.getNamespace().equals("jugcraft")) {
            var species=Menagerie.SPECIES.get(id.getPath());
            if(species!=null) return species.mount();
        }
        if(key.equals("minecraft:llama") || key.equals("minecraft:trader_llama")) return true;
        return BuiltInRegistries.ENTITY_TYPE.get(id).map(t->t.is(EntityTypeTags.CAN_EQUIP_SADDLE)).orElse(false);
    }

    private static boolean mount(CompoundTag e) {
        return e.getBooleanOr("journal_mount",false) || mountType(e.getStringOr("type",""));
    }

    static String name(CompoundTag e) {
        String name=e.getStringOr("name","Pet");
        return name.substring(0,Math.min(name.length(),80));
    }

    static String pin(PetRoster roster,CompoundTag entry,String operation) {
        if(operation.equals("unpin")) {
            entry.remove("favorite"); roster.setDirty(); return "Favorite removed.";
        }
        int slot=operation.charAt(3)-'0';
        String owner=entry.getStringOr("owner","");
        for(var other:roster.entries.values()) {
            if(owner.equals(other.getStringOr("owner","")) && other.getIntOr("favorite",0)==slot) other.remove("favorite");
        }
        entry.putInt("favorite",slot); roster.setDirty(); return "Saved in favorite slot "+slot+".";
    }

    private static String normalized(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replace('_',' ').replace('-',' ');
    }

    private static boolean matches(CompoundTag e,String search,Set<String> translated,Map<String,Boolean> speciesMatches) {
        if(search.isEmpty() || normalized(e.getStringOr("name","")).contains(search)) return true;
        String type=e.getStringOr("type","");
        return speciesMatches.computeIfAbsent(type,k->{
            if(translated.contains(k) || normalized(k).contains(search)) return true;
            var id=Identifier.tryParse(k);
            if(id==null) return false;
            var species=id.getNamespace().equals("jugcraft")?Menagerie.SPECIES.get(id.getPath()):null;
            if(species!=null && normalized(species.name()).contains(search)) return true;
            return BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(t->normalized(t.getDescription().getString()).contains(search)).orElse(false);
        });
    }

    static Pets.Snapshot snapshot(ServerPlayer player,Pets.Query query,String message) {
        return snapshot(player,query,message,Pets.PAGE_SIZE);
    }
    static Pets.Snapshot snapshot(ServerPlayer player,Pets.Query query,String message,int pageSize) {
        var roster=PetRoster.get(player.level().getServer());
        long now=player.level().getServer().overworld().getGameTime();
        String owner=player.getUUID().toString();
        var owned=new ArrayList<CompoundTag>();
        // A live ownership change can precede the next enrollment tick.
        for(var record:roster.entries.entrySet()) {
            var e=record.getValue();
            if(!owner.equals(e.getStringOr("owner",""))) continue;
            boolean mine=true;
            if(e.getStringOr("state","ACTIVE").equals("ACTIVE")) {
                for(var level:player.level().getServer().getAllLevels()) {
                    if(level.getEntity(record.getKey()) instanceof Mob mob) {
                        if(!player.getUUID().equals(Pets.owner(mob))) {
                            Pets.reconcileOwner(mob,e,roster); mine=false;
                        }
                        break;
                    }
                }
            }
            if(mine) owned.add(e);
        }
        String category=query.category();
        if(category.equals("AUTO")) {
            category=owned.isEmpty() || owned.stream().anyMatch(e->!mount(e))?"PETS":"MOUNTS";
        } else if(!category.equals("PETS") && !category.equals("MOUNTS")) category="ALL";
        String search=normalized(query.search());
        var translated=new HashSet<>(query.speciesIds());
        var speciesMatches=new HashMap<String,Boolean>();
        var filtered=new ArrayList<CompoundTag>();
        var favorites=new TreeMap<Integer,Pets.Favorite>();
        int located=-1;
        for(var e:owned) {
            boolean mount=mount(e);
            String type=e.getStringOr("type",""), id=e.getStringOr("id","");
            int slot=e.getIntOr("favorite",0);
            if(slot>=1 && slot<=3)
                favorites.putIfAbsent(slot,new Pets.Favorite(slot,id,name(e),type,PetRoster.level(e),mount));
            if(category.equals("PETS") && mount || category.equals("MOUNTS") && !mount) continue;
            String state=e.getStringOr("state","ACTIVE");
            if(state.equals("KNOCKED_OUT") && e.getLongOr("ready",0)<=now) state="STORED";
            if(!query.state().equals("ALL") && !state.equals(query.state())) continue;
            if(!matches(e,search,translated,speciesMatches)) continue;
            if(id.equals(query.locateId())) located=filtered.size();
            filtered.add(e);
        }
        int selected=located>=0?located:Math.clamp(query.offset(),0,Math.max(0,filtered.size()-1));
        int first=selected/pageSize*pageSize;
        var rows=new ArrayList<Pets.Row>();
        for(int i=first;i<Math.min(first+pageSize,filtered.size());i++) {
            var e=filtered.get(i);
            rows.add(Pets.row(player,e,mount(e)));
        }
        return new Pets.Snapshot(rows,message,first,filtered.size(),query.requestId(),owned.size(),List.copyOf(favorites.values()),category);
    }
}
