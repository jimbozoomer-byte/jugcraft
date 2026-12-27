package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.LargeMachineBlock;
import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.chunk.ChunkGenerator;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;

/** A per-world feature in the lunar biome. Spacing is measured in listening court
 * sectors. Only decorate the current chunk, never load a town or repair old terrain. */
public record LunarDistricts(int schema,boolean enabled,int spacing,boolean choir,boolean relief) implements Feature {
    public LunarDistricts(int schema,boolean enabled,int spacing,boolean choir) { this(schema,enabled,spacing,choir,true); }
    public LunarDistricts(int schema,boolean enabled,int spacing) { this(schema,enabled,spacing,true); }
    static final MapCodec<LunarDistricts> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.intRange(1,1).fieldOf("schema").forGetter(LunarDistricts::schema),
        Codec.BOOL.fieldOf("enabled").forGetter(LunarDistricts::enabled),
        Codec.intRange(2,6).fieldOf("spacing").forGetter(LunarDistricts::spacing),
        Codec.BOOL.optionalFieldOf("choir",true).forGetter(LunarDistricts::choir),
        Codec.BOOL.optionalFieldOf("relief",true).forGetter(LunarDistricts::relief)
    ).apply(i,LunarDistricts::new));
    @Override public MapCodec<LunarDistricts> codec(){return CODEC;}
    static final int STREET=10, RADIUS=31;
    public enum Kind {
        BELL("bellmarket",0x4ed9dc), MILK("milkglass",0xffcb62), GATE("closed_gate",0xff766b);
        final String id;
        final int color;
        Kind(String id,int color){this.id=id;this.color=color;}
        public net.minecraft.network.chat.Component title(){
            return net.minecraft.network.chat.Component.translatable("district.jugcraft."+id).withColor(color);
        }
    }
    public record Site(BlockPos center,Kind kind) {
        BlockPos landing(){return center.offset(0,1,4);}
    }
    static LunarDistricts of(ServerLevel moon) {
        var value=moon.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(Jugcraft.id("lunar_districts"));
        return value instanceof LunarDistricts d ? d : new LunarDistricts(1,false,2);
    }
    Site site(long seed,int i,int j) {
        var center=ChoirField.site(seed,i*spacing,j*spacing).atY(STREET);
        Kind kind=switch(Math.floorMod(i+2*j,4)){
            case 0 -> Kind.BELL;
            case 3 -> Kind.GATE;
            default -> Kind.MILK;
        };
        return new Site(center,kind);
    }
    int index(int block){return Math.floorDiv(block-48+spacing*48,spacing*96);}
    Site nearby(long seed,BlockPos at){return site(seed,index(at.getX()),index(at.getZ()));}

    // Preserve old districts when the world designer changes spacing. A
    // portable stamp or bell placed in a different town cannot authorize it.
    static boolean authentic(ServerLevel w,Site site){
        var pad=site.landing();
        if(!w.dimension().equals(Spaceflight.MOON) || !w.hasChunkAt(pad)
            || !w.getBlockState(pad).is(MoonTown.lift(site.kind()))
            || !w.getBlockState(pad.below()).is(MoonTown.crest(site.kind())))return false;
        for(int spacing=2;spacing<=6;spacing++)
            if(new LunarDistricts(1,true,spacing).nearby(w.getSeed(),site.center()).equals(site))return true;
        return false;
    }

    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin) {
        if(!enabled || !world.getLevel().dimension().equals(Spaceflight.MOON)) return false;
        var chunk=ChunkPos.containing(origin);
        // The north hall can cross a district lookup boundary. Locate its parent
        // independently, translating the lookup rather than scanning adjacent sectors.
        boolean extended=choir && InvertedPlan.place(this,world,chunk,origin);
        if(relief){
            extended |= ReliefPlan.place(this,world,chunk,origin);
            extended |= ConvoyPlan.place(this,world,chunk,origin);
            extended |= ReliefBoarding.ground(this,world,chunk,origin);
        }
        Site site=nearby(world.getSeed(),origin);
        BlockPos center=site.center();
        int x0=chunk.x()<<4,z0=chunk.z()<<4;
        if(x0>center.getX()+RADIUS || x0+15<center.getX()-RADIUS ||
           z0>center.getZ()+RADIUS || z0+15<center.getZ()-RADIUS) return extended;

        LunarPlan plan=LunarPlan.forKind(site.kind());
        // Do a full local preflight before excavation. A missing or obstructed
        // column never permits a partial write to that column or another chunk.
        var cursor=new BlockPos.MutableBlockPos();
        boolean[] usable={true},touched={false};
        TownBuilder.eachColumn(chunk,center,(wx,wz,x,z)->{
            if(!usable[0]) return;
            var column=plan.column(x,z);
            if(column==null) return;
            touched[0]=true;
            for(int i=0;i<column.length;i++)
                if(!ChoirField.natural(world,cursor.set(wx,STREET+LunarPlan.BASE+i,wz))){
                    usable[0]=false;
                    break;
                }
        });
        if(!usable[0] || !touched[0]) return extended;
        TownBuilder.eachColumn(chunk,center,(wx,wz,x,z)->{
            var column=plan.column(x,z);
            if(column==null) return;
            for(int i=0;i<column.length;i++){
                var pos=new BlockPos(wx,STREET+LunarPlan.BASE+i,wz);
                var state=choir && site.kind()==Kind.GATE && z<=-20 && x>=11 && x<=15
                        ? InvertedPlan.threshold(x,i+LunarPlan.BASE,z,column[i]) : column[i];
                if(!world.setBlock(pos,state,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE))continue;
                // WorldGenRegion queues a block entity for every machine part.
                // Only the controller can load one. Drop the other pending tags
                // while this is still our generating chunk, keeping the blocks.
                if(column[i].getBlock() instanceof LargeMachineBlock machine && machine.part(column[i])!=0)
                    world.getChunk(pos).removeBlockEntity(pos);
                if(column[i].getBlock() instanceof OrchardApiary)world.scheduleTick(pos,column[i].getBlock(),40+Math.floorMod(wx,31));
                if(column[i].is(StationFittings.GAUGE))world.scheduleTick(pos,StationFittings.GAUGE,1);
            }
        });
        if(ChunkPos.containing(center).equals(chunk)) link(world,site);
        return true;
    }

    private void link(WorldGenLevel w,Site site) {
        // A tower can raise the heightmap. Match both actual Cantors and the
        // buried seal before adding the optional second leg of their lift.
        BlockPos column=site.center().south(2);
        int top=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,column.getX(),column.getZ());
        for(int y=top;y>STREET+LunarArchive.DEPTH+2;y--) {
            BlockPos upper=column.atY(y),lower=upper.below(LunarArchive.DEPTH);
            if(!w.getBlockState(upper).is(CANTOR) || !w.getBlockState(lower).is(CANTOR)
                    || !w.getBlockState(lower.below()).is(LunarArchive.SEAL)) continue;
            if(!w.isEmptyBlock(lower.south(2))) return;
            var lift=MoonTown.lift(site.kind()).defaultBlockState();
            setBlock(w,lower.south(2),lift);
            MoonFissure.street(w,site,lower);
            for(int side:new int[]{-3,3}) {
                var p=upper.offset(side,0,2);
                if(w.isEmptyBlock(p) && !w.isEmptyBlock(p.below()))
                    setBlock(w,p,MoonTown.crest(site.kind()).defaultBlockState());
            }
            return;
        }
    }
}
