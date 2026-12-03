package io.github.jimbozoomer.jugcraft.town;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Exact, independently reversible additions outside the original waterfront before-image. */
final class WesternOutdoorWorks {
    record Cell(BlockPos at, BlockState before, BlockState after) {}
    private final boolean lanternHill;
    final String hash;
    final BlockPos origin;
    final List<Cell> cells;
    final Set<Long> occupied;

    enum Site {
        BOARDWALKS, QUAYLIGHTS, GROVE, GARDENS, STREETS, BUSINESSES, READINGLIGHTS, STABLERAILS, LANTERNHILL;
        final String command=name().toLowerCase(java.util.Locale.ROOT);
        private WesternOutdoorWorks plan;
        synchronized WesternOutdoorWorks plan() {
            if (plan==null) plan=new WesternOutdoorWorks(command);
            return plan;
        }
    }

    private WesternOutdoorWorks(String name) {
        lanternHill=name.equals("lanternhill");
        try (var file = WesternOutdoorWorks.class.getResourceAsStream("/data/jugcraft/town/western_"+name+".json.gz")) {
            if (file == null) throw new IllegalArgumentException("Missing "+name);
            byte[] bytes=file.readAllBytes();
            hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            try (var reader=new InputStreamReader(new GZIPInputStream(new ByteArrayInputStream(bytes)),StandardCharsets.UTF_8)) {
                var json=JsonParser.parseReader(reader).getAsJsonObject();
                origin=pos(json.getAsJsonArray("origin"));
                var all=new ArrayList<Cell>();
                var addresses=new HashSet<Long>();
                for (String group:List.of("changes","guards")) {
                    for (var entry:json.getAsJsonArray(group)) {
                        var row=entry.getAsJsonArray();
                        BlockPos at=pos(row);
                        if (!addresses.add(at.asLong()) || all.size()>=8192) throw new IllegalArgumentException("Duplicate or oversized "+name);
                        var before=WesternDistrictPlan.parse(row.get(3).getAsString());
                        var after=group.equals("guards")?before:WesternDistrictPlan.parse(row.get(4).getAsString());
                        all.add(new Cell(at,before,after));
                    }
                }
                cells=List.copyOf(all);
                occupied=Set.copyOf(addresses);
            }
        } catch (Exception e) { throw new IllegalStateException("Cannot read "+name,e); }
    }

    private static BlockPos pos(JsonArray arr) {
        return new BlockPos(arr.get(0).getAsInt(),arr.get(1).getAsInt(),arr.get(2).getAsInt());
    }

    /** Check the whole layout before changing one cell. During recovery both journalled values are valid. */
    String check(ServerLevel level, BlockPos anchor, boolean rollback, boolean recovery) {
        for (var cell:cells) {
            var at=anchor.offset(cell.at());
            String problem=WesternDistrict.protectedProblem(level,at);
            if (problem!=null) return problem;
            var expected=rollback?cell.after():cell.before();
            var target=rollback?cell.before():cell.after();
            var current=level.getBlockState(at);
            // The course gates and operator controls are meant to change state during use.
            boolean fitted=lanternHill && matchesCourseFitting(current,cell.after());
            if (current!=expected && !(recovery && current==target) && !((rollback || recovery) && fitted)) return "Different block at "+at.toShortString()+"; left intact.";
            if (cell.before()==cell.after()) continue;
            if (level.getBlockEntity(at)!=null && !(lanternHill && (rollback || recovery)
                    && current==cell.after() && WesternDistrict.pristineFixture(level,at,current))) return "Block entity at "+at.toShortString()+"; left intact.";
            if (current!=target && !level.getEntitiesOfClass(Entity.class,new AABB(at),e->!e.isSpectator()).isEmpty())
                return "Occupied at "+at.toShortString()+".";
        }
        return null;
    }

    private static boolean matchesCourseFitting(BlockState current,BlockState authored) {
        if (current.getBlock()!=authored.getBlock() || current==authored) return false;
        String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(current.getBlock()).toString();
        String property=switch(id) {
            case "jugcraft:lantern_hill_start_gate" -> "open";
            case "jugcraft:tow_drive_wheel", "jugcraft:tow_stop_lever" -> "powered";
            default -> "";
        };
        var prop=current.getBlock().getStateDefinition().getProperty(property);
        return prop instanceof net.minecraft.world.level.block.state.properties.BooleanProperty flag
                && current.setValue(flag,authored.getValue(flag))==authored;
    }

    void write(ServerLevel level, BlockPos anchor, boolean rollback) {
        List<Cell> ordered=rollback?cells.reversed():cells;
        for (var cell:ordered) {
            if (cell.before()==cell.after()) continue;
            var at=anchor.offset(cell.at());
            BlockState target=rollback?cell.before():cell.after();
            if (level.getBlockState(at)!=target) {
                TownBuilder.set(level,at,target);
                if (level.getBlockState(at)!=target) throw new IllegalStateException("Placement failed at "+at.toShortString());
            }
        }
    }
}
