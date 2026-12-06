package io.github.jimbozoomer.jugcraft.guide;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** The first advancement is the permanent edition key. Never reuse it for a different stamp. */
public final class JournalHonours {
    private JournalHonours() {}

    private static final Map<String,String> TITLES=Map.ofEntries(
        Map.entry("root","Shaftwright"),
        Map.entry("magnet_dynamo","Spark Keeper"),
        Map.entry("steel","Master Founder"),
        Map.entry("deposit_drill","Deep Delver"),
        Map.entry("conveyor","Quartermaster"),
        Map.entry("advanced_solar_panel","Sun Catcher"),
        Map.entry("cotton","Glasshouse Gardener"),
        Map.entry("tank_gauge","Tide Keeper"),
        Map.entry("diesel_generator","Steamwright"),
        Map.entry("silicon_boule","Circuit Sage"),
        Map.entry("nouveau_root","Spell Scribe"),
        Map.entry("nouveau_source_jar","Source Keeper"),
        Map.entry("nouveau_magebloom_crop","Bloom Tender"),
        Map.entry("nouveau_potion_jar","Wayfarer"),
        Map.entry("concordance_first_light_mastered","Dawn Weaver"),
        Map.entry("concordance_assay_mastered","Star Reader"),
        Map.entry("long_night/root","Snow Walker"),
        Map.entry("long_night/theatre","House Herald"),
        Map.entry("long_night/glass_slippers","Gift Bearer"),
        Map.entry("long_night/heart","Winter Courtier")
    );

    // Only the chosen, server-approved title travels to tracking clients.
    private static final AttachmentType<List<String>> ALBUM=AttachmentRegistry.<List<String>>builder()
            .persistent(Saved.versioned("journal_album",Codec.STRING.listOf()))
            .syncWith(ByteBufCodecs.stringUtf8(96).apply(ByteBufCodecs.list(128)),AttachmentSyncPredicate.targetOnly())
            .copyOnDeath().buildAndRegister(Jugcraft.id("journal_album"));
    private static final AttachmentType<String> WORN=AttachmentRegistry.<String>builder()
            .persistent(Saved.versioned("journal_title",Codec.STRING))
            .syncWith(ByteBufCodecs.stringUtf8(96),AttachmentSyncPredicate.all())
            .copyOnDeath().buildAndRegister(Jugcraft.id("journal_title"));

    static void register() { /* Register attachments before loading any player. */ }
    public static String key(FieldJournal.Path p) {return p.goals().getFirst().id();}
    public static String title(String key) {return TITLES.getOrDefault(key,"");}
    public static String worn(Entity player) {return player.getAttachedOrElse(WORN,"");}
    public static List<String> stamps(Entity player) {return player.getAttachedOrElse(ALBUM,List.of());}

    static void collect(ServerPlayer player,FieldJournal.Snapshot progress) {
        var old=stamps(player);
        var earned=new ArrayList<>(old);
        for(var path:FieldJournal.paths()) {
            String id=key(path);
            if(!TITLES.containsKey(id) || earned.contains(id)) continue;
            if(path.goals().stream().allMatch(g->progress.count(g)>=g.total())) earned.add(id);
        }
        if(earned.size()!=old.size()) player.setAttached(ALBUM,List.copyOf(earned));
    }

    static void wear(ServerPlayer player,String key) {
        if(key.isEmpty()) player.removeAttached(WORN);
        else if(TITLES.containsKey(key) && stamps(player).contains(key)) player.setAttached(WORN,key);
    }
}