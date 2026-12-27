package io.github.jimbozoomer.jugcraft.space;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Three separate private launches. Prepare with the old mod, then inspect
 * and resume on successive copies of that closed, marked test world. */
public final class MarsBoundaryReview implements FabricClientGameTest {
    private static final Path MARK=Path.of("world",".canal-fixture");
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    // Pick an exact chunk edge through a bridge, a workshop and a theatre.
    // Far enough apart that one site's generation skirt cannot reach another.
    static BlockPos site(ServerLevel w,int k){
        var grid=CanalSites.of(w);
        for(int i=5;i<2000;i++){
            var c=grid.center(w.getSeed(),i,10+k*5);
            int edge=k==0 ? 0 : k==1 ? -23 : -34;
            if(Math.floorMod(c.getX()+edge,16)==0 && CanalSites.variant(w.getSeed(),c)==k)return c;
        }
        throw new AssertionError("No seam for "+k);
    }

    static BlockPos home(ServerLevel w){return CanalSites.of(w).center(w.getSeed(),0,0);}
    // Compare all planned block states, including the air cuts, and
    // the grading weights without relying on a particular world's seed.
    static String fingerprint(CanalPlan plan){
        try{
            var hash=java.security.MessageDigest.getInstance("SHA-256");
            for(int x=-88;x<=88;x++)for(int z=-76;z<=76;z++){
                String row=x+","+z+","+Math.round(plan.weight(x,z)*1e8)+","+plan.column(x,z)+"\n";
                hash.update(row.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return java.util.HexFormat.of().formatHex(hash.digest());
        }catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }

    // Compute this without linking new classes. This phase runs on the previous jar.
    static BlockPos future(ServerLevel w,int index){
        int s=CanalSites.of(w).spacing()*8;
        return new BlockPos(110+s+index*4*s,76,48+s);
    }

    private static void prepare(ServerLevel w){
        for(int i=0;i<2;i++){
            var at=future(w,i);
            var status=i==0 ? ChunkStatus.FEATURES : ChunkStatus.TERRAIN;
            var chunk=w.getChunk(at.getX()>>4,at.getZ()>>4,status,true);
            check(chunk.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)==(i==0),"Station fixture status");
        }
        for(int k=0;k<3;k++)System.out.println("[seam] original plan "+k+" "+fingerprint(CanalPlan.get(k)));
        var c=home(w);
        for(int x=-64;x<=48;x+=16)for(int z=-48;z<=48;z+=16)w.getChunkAt(c.offset(x,0,z));
        w.setBlockAndUpdate(c.above(),Blocks.DIAMOND_BLOCK.defaultBlockState());
        System.out.println("[seam] original port "+c+" bridge "+w.getBlockState(c.offset(0,0,14)));
        for(int k=0;k<3;k++){
            var dest=site(w,k);
            int dx=k==0 ? 0 : k==1 ? -23 : -34;
            int edge=(dest.getX()+dx)>>4;
            int old=k==1 ? edge : edge-1;
            for(int col=0;col<4;col++)for(int row=-2;row<=2;row++)
                w.getChunk(old+(k==1 ? col : -col),(dest.getZ()>>4)+row,ChunkStatus.FEATURES,true);
            var sample=dest.offset(dx+(k==1 ? 0 : -1),0,14);
            var chunk=w.getChunk(old,sample.getZ()>>4,ChunkStatus.FEATURES,true);
            var opposite=w.getChunk(k==1 ? edge-1 : edge,sample.getZ()>>4,ChunkStatus.TERRAIN,true);
            System.out.println("[seam] "+k+" center "+dest+" old "+sample+" "+chunk.getBlockState(sample)
                    +" next "+opposite.getPersistedStatus());
            check(!opposite.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),"Need a half-generated town");
        }
    }

    @Override public void runTest(ClientGameTestContext ctx){
        String phase=System.getProperty("canal.fixture","");
        var props=new Properties();
        props.setProperty("server-ip","127.0.0.1");
        props.setProperty("server-port",System.getProperty("canal.port","25565"));
        props.setProperty("online-mode","false");
        props.setProperty("view-distance","4");
        props.setProperty("simulation-distance","4");
        if(phase.equals("prepare")){
            check(!Files.exists(MARK.getParent()),"Use a fresh test directory");
            try(var server=ctx.worldBuilder().adjustSettings(s->{
                for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
                s.setGenerateStructures(false);
            }).createServer(props);var connection=server.connect()){
                connection.waitForChunksRender();
                server.runOnServer(s->{
                    if(Boolean.getBoolean("canal.farm")){FarmStorageReview.prepare(s.getLevel(Spaceflight.MOON));return;}
                    if(Boolean.getBoolean("canal.roofs")){PyramidUpgrade.prepare(s.getLevel(Spaceflight.MARS));return;}
                    if(Boolean.getBoolean("canal.glass")){GlassUpgrade.prepare(s.getLevel(Spaceflight.MARS));return;}
                    prepare(s.getLevel(Spaceflight.MARS));
                    LunarBoundary.prepare(s.getLevel(Spaceflight.MOON));
                });
            }
        }else{
            check(phase.equals("inspect") || phase.equals("resume"),"Specify canal.fixture");
            try{
                check(!Files.isSymbolicLink(MARK.getParent()) && Files.isRegularFile(MARK)
                        && !Files.readString(MARK).equals(Path.of("").toRealPath().toString()),"Copy the closed fixture first");
            }catch(IOException e){throw new AssertionError(e);}
            var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(ctx,props);
            try(var server=new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(ctx,dedicated);
                var connection=server.connect()){
                connection.waitForChunksRender();
                if(Boolean.getBoolean("canal.farm"))
                    server.runOnServer(s->FarmStorageReview.inspect(s.getLevel(Spaceflight.MOON),phase.equals("resume")));
                else if(Boolean.getBoolean("canal.roofs"))
                    server.runOnServer(s->PyramidUpgrade.inspect(s.getLevel(Spaceflight.MARS),phase.equals("resume")));
                else if(Boolean.getBoolean("canal.glass"))
                    server.runOnServer(s->GlassUpgrade.inspect(s.getLevel(Spaceflight.MARS),phase.equals("resume")));
                else CanalUpgrade.inspect(ctx,server,phase.equals("resume"));
            }
        }
        try{Files.writeString(MARK,Path.of("").toRealPath().toString());}
        catch(IOException e){throw new AssertionError(e);}
    }
}
