package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.nbt.visitors.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.level.storage.LevelResource;

/** Finish a partially explored port with its original street plan. A feature
 * worker cannot safely ask for neighboring chunks. Take one immutable census
 * before generation starts, even on a fresh save where the list is empty. */
final class PortHistory extends SavedData {
    private static final Pattern REGION=Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");
    private static final SavedDataType<PortHistory> TYPE=new SavedDataType<>(Jugcraft.id("original_ports"),
            ()->new PortHistory(List.of(),false,Optional.empty()),RecordCodecBuilder.create(i->i.group(
                    Codec.LONG.listOf().fieldOf("centers").forGetter((PortHistory h)->h.centers.stream().sorted().toList()),
                    Codec.BOOL.optionalFieldOf("surveyed_glass",false).forGetter((PortHistory h)->h.glass),
                    Codec.LONG.listOf().optionalFieldOf("stepped_ports")
                            .forGetter((PortHistory h)->h.stepped.map(set->set.stream().sorted().toList()))
            ).apply(i,PortHistory::new)),null);
    private static final Map<ServerLevel,PortHistory> ACTIVE=Collections.synchronizedMap(new WeakHashMap<>());
    private final Set<Long> centers;

    private final boolean glass;
    // Absent means this save predates regional pyramids. An empty list means
    // the survey already ran, including on a brand new world.
    private final Optional<Set<Long>> stepped;
    private PortHistory(Collection<Long> sites,boolean glass,Optional<List<Long>> markets){
        centers=Set.copyOf(sites);
        this.glass=glass;
        stepped=markets.map(Set::copyOf);
    }

    static void register(){
        ServerLevelEvents.LOAD.register((server,w)->{
            if(!w.dimension().equals(Spaceflight.MARS))return;
            var data=w.getDataStorage();
            var history=data.get(TYPE);
            if(history==null || !history.glass || history.stepped.isEmpty()){
                history=survey(w,history);
                data.set(TYPE,history);
                // Commit even an empty census before the first new chunks can
                // reach disk. Otherwise a crash could misclassify them as old.
                data.saveAndJoin();
                Jugcraft.LOGGER.info("Retaining {} earlier Martian sites and {} stepped market towns",
                        history.centers.size(),history.stepped.orElseThrow().size());
            }
            ACTIVE.put(w,history);
        });
        ServerLevelEvents.UNLOAD.register((server,w)->ACTIVE.remove(w));
    }

    static CanalPlan plan(ServerLevel w,BlockPos at){
        var history=ACTIVE.get(w);
        int k=CanalSites.variant(w.getSeed(),at);
        if(history!=null){
            if(history.centers.contains(at.asLong()))return CanalPlan.original(k);
            if(history.stepped.orElseThrow().contains(at.asLong()))return CanalPlan.market(k);
        }
        return CanalPlan.get(k);
    }

    // A future outlying site overlapping an old feature chunk would have
    // half a tunnel. Leave the site unused and route charts to the next one.
    static boolean predatesSite(ServerLevel w,BlockPos site){
        var history=ACTIVE.get(w);
        return history!=null && history.centers.contains(site.asLong());
    }

    private static PortHistory survey(ServerLevel w,PortHistory previous){
        var grid=CanalSites.of(w);
        var root=w.getServer().getWorldPath(LevelResource.ROOT);
        var folder=DimensionType.getStorageFolder(w.dimension(),root).resolve("region");
        // The earliest saves have no ledger. Later ones already distinguish
        // flat bridges from raised markets. A new census must never relabel
        // those streets, an existing film studio or a glass crossing.
        Set<Long> old=previous==null ? new HashSet<>() : new HashSet<>(previous.centers);
        Set<Long> markets=new HashSet<>();
        if(Files.notExists(folder) || !grid.enabled())return new PortHistory(old,true,Optional.of(List.of()));
        try(var regions=Files.newDirectoryStream(folder,"r.*.*.mca")){
            for(var file:regions){
                var match=REGION.matcher(file.getFileName().toString());
                if(!match.matches())continue;
                int x=Integer.parseInt(match.group(1))*32,z=Integer.parseInt(match.group(2))*32;
                surveyRegion(w,grid,file,x,z,old,previous==null ? old : markets,
                        previous==null,previous==null || !previous.glass);
            }
        }catch(IOException e){
            throw new UncheckedIOException("Could not survey existing Mars terrain in "+folder,e);
        }
        return new PortHistory(old,true,Optional.of(List.copyOf(markets)));
    }

    // Only read the Anvil location table to skip empty slots. Minecraft reads
    // the status tag itself, including externally stored or compressed chunks.
    // No chunk tickets, block writes, terrain generation or player data reads.
    private static void surveyRegion(ServerLevel w,CanalSites grid,Path file,int x,int z,Set<Long> old,Set<Long> towns,
                                     boolean includeStations,boolean includeGlass) throws IOException{
        byte[] header;
        try(var stream=Files.newInputStream(file)){header=stream.readNBytes(4096);}
        if(header.length==0)return;
        if(header.length!=4096)throw new EOFException("Incomplete region header "+file);
        var slots=ByteBuffer.wrap(header).asIntBuffer();
        Map<BlockPos,List<ChunkPos>> candidates=new HashMap<>();
        for(int i=0;i<1024;i++){
            if(slots.get(i)==0)continue;
            var chunk=new ChunkPos(x+i%32,z+i/32);
            var middle=chunk.getMiddleBlockPosition(CanalSites.STREET);
            if(includeGlass){
                var cut=GlassCut.nearest(grid,middle);
                if(!old.contains(cut.asLong()) && GlassCut.overlaps(cut,middle))
                    candidates.computeIfAbsent(cut,key->new ArrayList<>()).add(chunk);
            }
            if(includeStations){
                var zero=ZeroSites.nearest(grid,middle);
                if(!old.contains(zero.asLong()) && ZeroSites.overlaps(zero,middle))
                    candidates.computeIfAbsent(zero,key->new ArrayList<>()).add(chunk);
            }
            var site=grid.nearest(w.getSeed(),middle);
            if(old.contains(site.asLong()) || towns.contains(site.asLong()) || Math.abs(middle.getX()-site.getX())>88
                    || Math.abs(middle.getZ()-site.getZ())>76)continue;
            candidates.computeIfAbsent(site,key->new ArrayList<>()).add(chunk);
        }
        candidates.forEach((site,chunks)->{
            // A complete central chunk usually settles a town in one read.
            chunks.sort(Comparator.comparingDouble(c->site.distSqr(c.getMiddleBlockPosition(CanalSites.STREET))));
            var plan=site.getY()==CanalSites.STREET ? (includeStations
                    ? CanalPlan.original(CanalSites.variant(w.getSeed(),site))
                    : CanalPlan.market(CanalSites.variant(w.getSeed(),site))) : null;
            for(var chunk:chunks)if((plan==null || touches(plan,site,chunk)) && decorated(w,chunk)){
                (plan==null ? old : towns).add(site.asLong());
                break;
            }
        });
    }

    private static boolean touches(CanalPlan plan,BlockPos site,ChunkPos chunk){
        var start=chunk.getWorldPosition().subtract(site);
        for(int i=0;i<16;i++)for(int j=0;j<16;j++)
            if(plan.weight(start.getX()+i,start.getZ()+j)>0)return true;
        return false;
    }

    private static boolean decorated(ServerLevel w,ChunkPos chunk){
        var scan=new CollectFields(new FieldSelector(StringTag.TYPE,"Status"));
        w.getChunkSource().chunkScanner().scanChunk(chunk,scan).join();
        // Keep the old plan on ambiguous data. A mere terrain skirt
        // without a placed settlement must still be eligible for a new town.
        if(!(scan.getResult() instanceof CompoundTag tag))return true;
        var status=ChunkStatus.byName(tag.getStringOr("Status","minecraft:full"));
        return status==null || status.isOrAfter(ChunkStatus.FEATURES);
    }
}
