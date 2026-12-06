package io.github.jimbozoomer.jugcraft.snowmobile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** One world ledger. Published geometry is immutable. Old editions keep their own records. */
public final class RaceBook extends SavedData {
    public record Best(String uuid,String name,long time) {
        static final Codec<Best> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.STRING.fieldOf("uuid").forGetter(Best::uuid),
            Codec.STRING.fieldOf("name").forGetter(Best::name),
            Codec.LONG.fieldOf("time").forGetter(Best::time)).apply(i,Best::new));
    }
    public static final Codec<RaceBook> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.unboundedMap(Codec.STRING,RaceCourse.CODEC).fieldOf("drafts").forGetter(b->b.drafts),
        Codec.unboundedMap(Codec.STRING,RaceCourse.CODEC).fieldOf("editions").forGetter(b->b.editions),
        Codec.unboundedMap(Codec.STRING,Codec.INT).fieldOf("latest").forGetter(b->b.latest),
        Codec.unboundedMap(Codec.STRING,Best.CODEC.listOf()).fieldOf("times").forGetter(b->b.times),
        Codec.unboundedMap(Codec.STRING,Codec.STRING).fieldOf("signs").forGetter(b->b.signs)
    ).apply(i,RaceBook::new));
    private static final SavedDataType<RaceBook> TYPE=new SavedDataType<>(Jugcraft.id("ice_race_courses"),RaceBook::new,CODEC,null);
    final Map<String,RaceCourse> drafts;
    final Map<String,RaceCourse> editions;
    final Map<String,Integer> latest;
    private final Map<String,List<Best>> times;
    final Map<String,String> signs;

    public RaceBook() { this(Map.of(),Map.of(),Map.of(),Map.of(),Map.of()); }
    private RaceBook(Map<String,RaceCourse> drafts,Map<String,RaceCourse> editions,Map<String,Integer> latest,
                     Map<String,List<Best>> times,Map<String,String> signs) {
        this.drafts=new TreeMap<>(drafts);
        this.editions=new TreeMap<>(editions);
        this.latest=new TreeMap<>(latest);
        this.times=new TreeMap<>(times);
        this.signs=new HashMap<>(signs);
    }
    public static RaceBook get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    boolean open(String id) { return latest.getOrDefault(id,0)>0; }
    String current(String id) { return id+"@"+Math.abs(latest.getOrDefault(id,0)); }
    void draft(String id,RaceCourse course) { drafts.put(id,course);setDirty(); }
    String publish(String id) {
        RaceCourse course=drafts.get(id);
        if (course==null || !course.issue().isEmpty()) throw new IllegalArgumentException("Invalid course draft");
        int edition=Math.abs(latest.getOrDefault(id,0));
        if (!course.equals(editions.get(current(id)))) edition++;
        latest.put(id,edition);
        editions.put(current(id),course);
        drafts.remove(id);
        setDirty();
        return current(id);
    }
    public List<Best> scores(String edition,String type) {
        return times.getOrDefault(edition+"/"+type,List.of());
    }
    boolean finish(String edition,String type,UUID rider,String name,long time) {
        if (time<=0 || !editions.containsKey(edition)) throw new IllegalArgumentException("Invalid race result");
        var rows=new ArrayList<>(scores(edition,type));
        String uuid=rider.toString();
        Best old=rows.stream().filter(b->b.uuid.equals(uuid)).findFirst().orElse(null);
        if (old!=null && time>=old.time && old.name.equals(name)) return false;
        if (old!=null) rows.remove(old);
        rows.add(new Best(uuid,name,old==null?time:Math.min(time,old.time)));
        rows.sort(Comparator.comparingLong(Best::time).thenComparing(Best::uuid));
        times.put(edition+"/"+type,List.copyOf(rows));
        setDirty();
        return old==null || time<old.time;
    }
}
