package io.github.jimbozoomer.jugcraft.town;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.server.OperatorRegions;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** A public shaft between two existing city footprints. The independent journal includes the terrain between them. */
final class DeepsteadSquareLift {
    private static final int X=87,Z=97,BOTTOM=-54;
    private static final String ABSENT="absent", INSTALLING="installing", OPEN="open", REMOVING="removing";
    private record Edit(BlockPos local,BlockState expected,BlockState wanted) {}
    private static final class Plan {
        static final List<Edit> SHAFT=read("deepstead_square_lift");
        static final List<Edit> SQUARE=read("deepstead_square_headhouse");
    }
    private static List<Edit> read(String name) {
        try(var stream=DeepsteadSquareLift.class.getResourceAsStream("/data/jugcraft/town/"+name+".json.gz");
            var reader=new InputStreamReader(new GZIPInputStream(Objects.requireNonNull(stream)),StandardCharsets.UTF_8)) {
            var cells=new ArrayList<Edit>();
            for(var value:JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("cells")) {
                var r=value.getAsJsonArray();
                cells.add(new Edit(new BlockPos(r.get(0).getAsInt(),r.get(1).getAsInt(),r.get(2).getAsInt()),
                    r.get(3).isJsonNull()?null:WesternDistrictPlan.parse(r.get(3).getAsString()),WesternDistrictPlan.parse(r.get(4).getAsString())));
            }
            return List.copyOf(cells);
        } catch(Exception e) { throw new IllegalStateException("Cannot load the Deepstead square lift",e); }
    }
    private static final class Record extends SavedData {
        static final Codec<Record> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.STRING.fieldOf("phase").forGetter(r->r.phase),BlockPos.CODEC.fieldOf("origin").forGetter(r->r.origin),
            UpperRoofMove.Cell.CODEC.listOf().fieldOf("cells").forGetter(r->r.cells),
            Codec.BOOL.optionalFieldOf("headhouse",false).forGetter(r->r.headhouse)).apply(i,Record::new));
        String phase; BlockPos origin; List<UpperRoofMove.Cell> cells; boolean headhouse;
        Record() { this(ABSENT,BlockPos.ZERO,List.of(),false); }
        Record(String phase,BlockPos origin,List<UpperRoofMove.Cell> cells,boolean headhouse) {
            this.phase=phase;this.origin=origin;this.cells=cells;this.headhouse=headhouse;
        }
    }
    private static final SavedDataType<Record> TYPE=new SavedDataType<>(Jugcraft.id("deepstead_square_lift"),Record::new,Record.CODEC,null);
    private static Record record(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    static boolean present(ServerLevel level) { return !record(level).phase.equals(ABSENT); }
    static boolean fountainMoved(ServerLevel level) {
        var data=record(level);
        return data.headhouse && data.phase.equals(OPEN);
    }
    static String station(ServerLevel level,BlockPos floor) {
        if(level!=level.getServer().overworld()) return null;
        var data=record(level);
        if(!data.phase.equals(OPEN)) return null;
        var local=floor.subtract(data.origin);
        if(Math.abs(local.getX()-X)>1 || Math.abs(local.getZ()-Z)>1) return null;
        return local.getY()==0?"Town Square":local.getY()==BOTTOM?"Deepstead · High Gallery":null;
    }
    private static final TagKey<Block> COMMON_ORES=TagKey.create(Registries.BLOCK,Identifier.fromNamespaceAndPath("c","ores"));
    private static boolean naturalFill(BlockState state) {
        return state.isAir() || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.ORES) || state.is(COMMON_ORES)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL);
    }
    private static void check(ServerLevel level,BlockPos pos) {
        if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos))
            throw new IllegalStateException("Visit the entire square lift site first.");
        if(LandRegistry.isClaimed(level,pos)||OperatorRegions.protects(level,pos)||ApartmentRentals.protects(level,pos)
                ||TownUpgrades.preservedDecor(level,pos)||level.getBlockEntity(pos)!=null)
            throw new IllegalStateException("Protected block or fixture at "+pos.toShortString());
    }
    static int command(CommandSourceStack source,String action) {
        try {
            String result=run(source.getServer().overworld(),action);
            source.sendSuccess(()->Component.literal(result),false);return 1;
        } catch(IllegalStateException e) { source.sendFailure(Component.literal(e.getMessage()));return 0; }
    }
    private static String run(ServerLevel level,String action) {
        var data=record(level); boolean remove=action.equals("remove"); var origin=TownState.get(level).origin();
        if(origin==null || WesternDistrict.populatedInstallation(level)==null) throw new IllegalStateException("Install the Deepstead waterfront first.");
        if(remove && data.phase.equals(ABSENT)) return "The square lift is absent.";
        if(!data.phase.equals(ABSENT)&&!origin.equals(data.origin)) throw new IllegalStateException("Saved square lift origin differs.");
        if(!remove && data.phase.equals(OPEN) && data.headhouse) return "The square lift and winding house are open.";
        if(!remove && data.phase.equals(REMOVING)) throw new IllegalStateException("Finish removing the lift first.");
        var shaft=new AABB(origin.getX()+X-2,origin.getY()+BOTTOM,origin.getZ()+Z-2,
                origin.getX()+X+3,origin.getY()+5,origin.getZ()+Z+3);
        if(!level.getEntities((net.minecraft.world.entity.Entity)null,shaft,e->!e.isSpectator()).isEmpty())
            throw new IllegalStateException("Move occupants clear of the lift work area.");
        var cells=new ArrayList<>(data.cells);
        if(data.phase.equals(ABSENT)) {
            survey(level,origin,Plan.SHAFT,cells);
        } else {
            for(var cell:cells) {
                var pos=origin.offset(cell.pos());check(level,pos);
                var actual=level.getBlockState(pos);
                if(actual!=cell.after() && (data.phase.equals(OPEN) || actual!=cell.before()))
                    throw new IllegalStateException("Later shaft edit at "+pos.toShortString()+". It was preserved.");
            }
        }
        if(!remove && !data.headhouse) survey(level,origin,Plan.SQUARE,cells);
        // The plaza includes open walking lanes. Check the occupied blocks of the
        // operation so pedestrians elsewhere in the square can pass normally.
        if(!remove || data.headhouse) {
            var bounds=new AABB(80,0,93,97,12,116).move(origin);
            var people=level.getEntities((net.minecraft.world.entity.Entity)null,bounds,e->!e.isSpectator());
            for(var edit:Plan.SQUARE) {
                var box=new AABB(origin.offset(edit.local));
                if(edit.expected!=edit.wanted && people.stream().anyMatch(e->e.getBoundingBox().intersects(box)))
                    throw new IllegalStateException("Move occupants clear of the square work at "+origin.offset(edit.local).toShortString());
            }
        }
        if(action.equals("preview")) return "The lift, winding house and fountain move are clear. Use /jugcraft town minelift apply.";
        data.origin=origin;data.cells=List.copyOf(cells);data.phase=remove?REMOVING:INSTALLING;
        if(!remove)data.headhouse=true;
        data.setDirty();
        level.getDataStorage().saveAndJoin();
        for(var cell:cells) {
            var pos=origin.offset(cell.pos());var target=remove?cell.before():cell.after();
            TownBuilder.set(level,pos,target);
            if(level.getBlockState(pos)!=target) throw new IllegalStateException("Retry minelift "+action+" at "+pos.toShortString());
        }
        if(!level.getServer().saveEverything(true,true,true)) throw new IllegalStateException("World save incomplete. Retry minelift "+action+".");
        data.phase=remove?ABSENT:OPEN;if(remove){data.cells=List.of();data.headhouse=false;}data.setDirty();level.getDataStorage().saveAndJoin();
        return remove?"Square lift removed and original blocks restored.":"The square lift is open to the High Gallery.";
    }

    private static void survey(ServerLevel level, BlockPos origin, List<Edit> plan, List<UpperRoofMove.Cell> cells) {
        for(var edit:plan) {
            var pos=origin.offset(edit.local);check(level,pos);
            var current=level.getBlockState(pos);
            boolean frozenSource=edit.expected!=null && edit.expected.is(Blocks.WATER)
                    && edit.expected.getFluidState().isSource() && current.is(Blocks.ICE);
            if(edit.expected!=null?current!=edit.expected && !frozenSource:!naturalFill(current))
                throw new IllegalStateException("Unexpected terrain or city edit at "+pos.toShortString());
            cells.add(new UpperRoofMove.Cell(edit.local,current,edit.wanted));
        }
    }
}
