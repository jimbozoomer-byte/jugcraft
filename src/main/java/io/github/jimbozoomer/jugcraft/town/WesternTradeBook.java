package io.github.jimbozoomer.jugcraft.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/** Lives in the same save as the wallet. Expiring a display lease never takes its merchant's Exchange goods. */
final class WesternTradeBook {
    static final long WEEK = 7L*24*60*60*1000;
    static final int RENT = 200;
    static final List<String> STALLS = List.of("Pine", "Crimson", "Blue");
    record Lease(UUID owner, String tenant, long expires, List<Long> lots) {
        static final Codec<Lease> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Lease::owner),
            Codec.STRING.fieldOf("tenant").forGetter(Lease::tenant),
            Codec.LONG.fieldOf("expires").forGetter(Lease::expires),
            Codec.LONG.listOf().fieldOf("lots").forGetter(Lease::lots)).apply(i,Lease::new));
    }
    static final Codec<WesternTradeBook> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.unboundedMap(Codec.STRING,Lease.CODEC).optionalFieldOf("stalls", Map.of()).forGetter(b -> b.stalls),
        Codec.unboundedMap(Codec.STRING,Codec.unboundedMap(UUIDUtil.STRING_CODEC,Codec.intRange(1,2000)))
                .optionalFieldOf("pledges",Map.of()).forGetter(b -> b.pledges),
        Codec.STRING.listOf().optionalFieldOf("completed",List.of()).forGetter(b -> List.copyOf(b.completed))).apply(i,WesternTradeBook::new));
    private final java.util.Set<String> completed = new java.util.HashSet<>();
    private final Map<String,Lease> stalls = new HashMap<>();
    private final Map<String,Map<UUID,Integer>> pledges = new HashMap<>();

    WesternTradeBook() {}
    private WesternTradeBook(Map<String,Lease> stalls, Map<String,Map<UUID,Integer>> pledges,List<String> completed) {
        this.completed.addAll(completed);
        this.stalls.putAll(stalls);
        pledges.forEach((key,values) -> this.pledges.put(key,new HashMap<>(values)));
    }
    Lease lease(String stall,long now) {
        var lease = stalls.get(stall);
        return lease!=null && lease.expires()>now ? lease : null;
    }
    String mine(UUID owner,long now) {
        for (String stall:STALLS) {
            Lease live=lease(stall,now);
            if(live!=null && live.owner().equals(owner)) return stall;
        }
        return null;
    }
    boolean rent(Jugs.Data wallet,UUID owner,String tenant,String stall,long now) {
        if (!STALLS.contains(stall) || lease(stall,now)!=null || mine(owner,now)!=null || !wallet.take(owner,RENT)) return false;
        stalls.put(stall,new Lease(owner,tenant,now+WEEK,List.of()));
        wallet.setDirty();
        return true;
    }
    void exhibit(Jugs.Data wallet,String stall,Lease lease,long lot,List<Long> liveLots) {
        var fresh=new ArrayList<>(lease.lots().stream().filter(liveLots::contains).toList());
        fresh.add(lot);
        stalls.put(stall,new Lease(lease.owner(),lease.tenant(),lease.expires(),List.copyOf(fresh)));
        wallet.setDirty();
    }
    boolean release(Jugs.Data wallet,UUID owner,String stall,Lease quoted,long now) {
        var live=lease(stall,now);
        if (live==null || !live.equals(quoted) || !live.owner().equals(owner)) return false;
        stalls.remove(stall);
        wallet.setDirty();
        return true;
    }
    enum Works {
        LIGHTS("Exchange reading lamps",1000,WesternOutdoorWorks.Site.READINGLIGHTS),
        RAILS("Stable hitching rails",750,WesternOutdoorWorks.Site.STABLERAILS);
        final String title;
        final int goal;
        final WesternOutdoorWorks.Site site;
        Works(String title,int goal,WesternOutdoorWorks.Site site){this.title=title;this.goal=goal;this.site=site;}
    }
    int funding(Works work) {return pledges.getOrDefault(work.name(),Map.of()).values().stream().mapToInt(Integer::intValue).sum();}
    int share(Works work,UUID player) {return pledges.getOrDefault(work.name(),Map.of()).getOrDefault(player,0);}
    boolean pledge(Jugs.Data wallet,UUID player,Works work,int amount) {
        if(completed(work) || amount<=0 || amount>work.goal-funding(work) || !wallet.take(player,amount)) return false;
        pledges.computeIfAbsent(work.name(),k -> new HashMap<>()).merge(player,amount,Integer::sum);
        wallet.setDirty();
        return true;
    }
    boolean refund(Jugs.Data wallet,UUID player,Works work) {
        int share=share(work,player);
        if(completed(work) || share<=0 || wallet.balance(player)>TownShops.get().maxBalance-share) return false;
        pledges.get(work.name()).remove(player);
        wallet.add(player,share);
        wallet.setDirty();
        return true;
    }
    boolean completed(Works work) {return completed.contains(work.name());}
    void built(Jugs.Data wallet,Works work) {
        if (funding(work) == work.goal && completed.add(work.name())) {
            pledges.remove(work.name());
            wallet.setDirty();
        }
    }
}
