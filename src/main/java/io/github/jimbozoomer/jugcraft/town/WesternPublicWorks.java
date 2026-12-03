package io.github.jimbozoomer.jugcraft.town;

import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;

/** Bounded public-space revisions. All records address existing western journal cells. */
final class WesternPublicWorks {
    final List<DeepsteadShopPlan.Change> changes;
    final String hash;
    private static final class Holder { static final WesternPublicWorks PLAN = new WesternPublicWorks(); }
    static WesternPublicWorks get() { return Holder.PLAN; }

    private WesternPublicWorks() {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var updates = new ArrayList<DeepsteadShopPlan.Change>();
            var positions = new HashSet<BlockPos>();
            for (String part : List.of("western_apartment_lobbies", "western_frontages", "western_wardrobe")) {
                try (var stream = WesternPublicWorks.class.getResourceAsStream("/data/jugcraft/town/"+part+".json.gz")) {
                    byte[] bytes = Objects.requireNonNull(stream, part).readAllBytes();
                    digest.update(bytes);
                    try (var reader = new InputStreamReader(new GZIPInputStream(new ByteArrayInputStream(bytes)), StandardCharsets.UTF_8)) {
                        var root = JsonParser.parseReader(reader).getAsJsonObject();
                        for (var value : root.getAsJsonArray("changes")) {
                            var row = value.getAsJsonArray();
                            var pos = new BlockPos(row.get(0).getAsInt(), row.get(1).getAsInt(), row.get(2).getAsInt());
                            if (!positions.add(pos)) throw new IllegalArgumentException("Duplicate public works cell "+pos);
                            updates.add(new DeepsteadShopPlan.Change(pos, WesternDistrictPlan.parse(row.get(3).getAsString()),
                                    WesternDistrictPlan.parse(row.get(4).getAsString())));
                        }
                    }
                }
            }
            changes = List.copyOf(updates);
            hash = HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) { throw new IllegalStateException("Cannot read western public works", e); }
    }
}
