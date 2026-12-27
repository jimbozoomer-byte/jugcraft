package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Private, opt-in. Prepare with the previous mod. Inspect on a separate
 * closed copy using the new mod. Resume on another copy after inspection. */
public final class ChoirBoundaryReview implements FabricClientGameTest {
    private static final Path WORLD=Path.of("world"), MARK=WORLD.resolve(".choir-fixture");
    private static final String FORMAT="choir-boundary-1";

    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static LunarDistricts.Site gate(ServerLevel w,boolean border){
        var site=LunarDistricts.of(w).site(w.getSeed(),border ? 19 : -1,0);
        check(site.kind()==LunarDistricts.Kind.GATE,"Expected Closed Gate");
        return site;
    }
    private static BlockPos heart(ServerLevel w,boolean border){
        var at=gate(w,border).center().north(58);
        check(Math.floorMod(at.getX(),16)==8 && Math.floorMod(at.getZ(),16)==14,"Expected lunar grid");
        return at;
    }
    private static ServerPlayer player(ServerLevel w){return w.getServer().getPlayerList().getPlayers().getFirst();}

    // Names survive registry reorderings. Ignore fence connections and other
    // transient state properties, but count every block including carved air.
    private static String hash(Function<BlockPos,BlockState> read,BlockPos from,BlockPos to){
        try{
            var sum=MessageDigest.getInstance("SHA-256");
            var names=new IdentityHashMap<Block,byte[]>();
            for(var pos:BlockPos.betweenClosed(from,to))sum.update(names.computeIfAbsent(read.apply(pos).getBlock(),
                    block->(BuiltInRegistries.BLOCK.getKey(block)+"\n").getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(sum.digest());
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    private static String oldTown(ServerLevel w){
        var old=gate(w,false);
        var c=heart(w,false);
        var street=old.center();
        check(LunarDistricts.authentic(w,old),"Old lift and crest");
        check(w.getBlockState(c).is(Blocks.GOLD_BLOCK) && w.getBlockState(street.offset(13,1,-20)).is(Blocks.DIAMOND_BLOCK),
                "Both player edits must survive, including the future entrance");
        return hash(w::getBlockState,street.offset(-31,-3,-31),street.offset(31,0,31))
                +hash(w::getBlockState,c.offset(-25,-5,-25),c.offset(25,25,26));
    }
    private static String borderHash(ServerLevel w,boolean before){
        var c=heart(w,true);
        int x=c.getX()>>4,z=c.getZ()>>4;
        // Only request TERRAIN when reopening the prepared world. If the
        // completed chunk was lost, the newer generator must not replace it.
        var north=w.getChunk(x,z-1,before ? ChunkStatus.FEATURES : ChunkStatus.TERRAIN,true);
        check(north.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),"Old northern chunk missing");
        var from=c.offset(-8,-5,-30);
        return hash(north::getBlockState,from,from.offset(15,30,15));
    }
    private static void unopened(ServerLevel w){
        var c=heart(w,true);
        var next=w.getChunk(c.getX()>>4,c.getZ()>>4,ChunkStatus.TERRAIN,true);
        check(!next.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),"The neighboring chunk must still await decoration");
    }
    private static void visit(ServerLevel w,BlockPos feet){
        var p=player(w);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
        p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
        p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
        Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),Suit.CAPACITY);
        p.teleportTo(w,feet.getX()+.5,feet.getY(),feet.getZ()+.5,Set.of(),180,0,true);
    }
    private static void ready(ClientGameTestContext ctx,BlockPos feet){
        ctx.waitFor(mc->mc.level!=null && mc.level.dimension().equals(MOON) && mc.player!=null
                && mc.player.blockPosition().equals(feet) && !mc.player.isCreative(),1200);
        ctx.waitTicks(22);
        // A fresh client profile sees the dispatch even on a copied save.
        if(ctx.computeOnClient(mc->mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.TownDispatchScreen))
            ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
        ctx.waitFor(mc->mc.gui.screen()==null,160);
        ctx.waitTicks(6);
    }
    private static void clearance(ServerLevel w,BlockPos street){
        var p=player(w);
        for(int i=0;i<3;i++)LunarGateGameTests.stamp(p,w,street,i);
        check(Quarantine.cleared(p,street),"Inspection stamps");
    }

    private static List<String> prepare(ClientGameTestContext ctx,TestDedicatedServerContext server){
        var feet=server.computeOnServer(s->{
            var w=s.getLevel(MOON);
            var old=gate(w,false);
            for(int dx=-32;dx<=32;dx+=16)for(int dz=-96;dz<=32;dz+=16)
                w.getChunkAt(old.center().offset(dx,0,dz));
            var c=heart(w,false);
            check(ChoirField.natural(w,c),"Use a version predating the Inverted Choir");
            w.setBlockAndUpdate(c,Blocks.GOLD_BLOCK.defaultBlockState());
            w.setBlockAndUpdate(old.center().offset(13,1,-20),Blocks.DIAMOND_BLOCK.defaultBlockState());
            visit(w,old.landing().above());
            return old.landing().above();
        });
        ready(ctx,feet);
        ctx.takeScreenshot("original_gate");
        return server.computeOnServer(s->{
            var w=s.getLevel(MOON);
            clearance(w,gate(w,false).center());
            visit(w,feet);
            String town=oldTown(w),edge=borderHash(w,true);
            unopened(w);
            System.out.println("[choir] Old district "+gate(w,false).center()+", northern edge "+edge+", undecorated "+heart(w,true));
            return List.of(Long.toString(w.getSeed()),town,edge);
        });
    }

    // Do not link the new entity or fixtures on the older mod's classpath.
    private static final class Upgrade {
        private static BlockPos inspect(ServerLevel w,List<String> saved,boolean resume){
            var old=gate(w,false);
            w.getChunkAt(old.center());
            check(Long.toString(w.getSeed()).equals(saved.getFirst()),"Unexpected seed");
            check(oldTown(w).equals(saved.get(1)),"Existing district floors and old basalt changed");
            check(Quarantine.cleared(player(w),old.center()),"Existing visitor lost clearance");
            check(borderHash(w,false).equals(saved.get(2)),"Old northern edge changed before inspection");
            if(!resume)unopened(w);
            var c=heart(w,true);
            w.getChunkAt(c);
            w.getChunkAt(c.south(8));
            w.getChunkAt(c.north(15));
            check(InvertedChoir.authentic(w,c),"The new hall should generate beside the older chunk");
            check(w.isEmptyBlock(c.north(14).above()) && ChoirField.natural(w,c.north(15).above()),
                    "The excavation must end exactly at the old chunk");
            check(borderHash(w,false).equals(saved.get(2)),"The hall changed its old neighbor");
            var street=gate(w,true).center();
            w.getChunkAt(street);
            if(resume)check(Quarantine.cleared(player(w),street),"New clearance lost on restart");
            else clearance(w,street);
            w.getServer().setDifficulty(Difficulty.NORMAL,true);
            var start=c.offset(13,1,41);
            w.getChunkAt(start);
            visit(w,start);
            return c;
        }

        private static void walk(ClientGameTestContext ctx,float yaw,BlockPos to){
            ctx.runOnClient(mc->{mc.player.setYRot(yaw);mc.player.setXRot(0);});
            ctx.getInput().holdKey(o->o.keyUp);
            try{
                ctx.waitFor(mc->mc.player.position().distanceToSqr(Vec3.atBottomCenterOf(to))<.56,360);
            }catch(AssertionError error){
                throw new AssertionError("Walking toward "+to+" stopped at "+ctx.computeOnClient(mc->mc.player.position()),error);
            }finally{ctx.getInput().releaseKey(o->o.keyUp);}
            ctx.waitTicks(9);
            check(ctx.computeOnClient(mc->mc.player.blockPosition().equals(to)),"Walked past "+to);
        }
        static void run(ClientGameTestContext ctx,TestDedicatedServerContext server,List<String> saved,boolean resume){
            var c=server.computeOnServer(s->inspect(s.getLevel(MOON),saved,resume));
            ready(ctx,c.offset(13,1,41));
            ctx.takeScreenshot("new_north_arch");
            walk(ctx,180,c.offset(13,1,14));
            walk(ctx,90,c.offset(0,1,14));
            walk(ctx,180,c.offset(0,1,9));
            var pad=c.south(8);
            int empty=ctx.computeOnClient(mc->{
                for(int i=0;i<9;i++)if(mc.player.getInventory().getItem(i).isEmpty())return i;
                throw new AssertionError("No free hotbar slot");
            });
            ctx.getInput().pressKey(o->o.keyHotbarSlots[empty]);
            ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty(),100);
            ctx.getInput().holdKey(o->o.keyShift);
            try{
                ctx.waitFor(mc->mc.player.isCrouching(),100);
                ctx.waitTicks(6);
                ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(pad).add(0,.48,0)));
                ctx.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pad),120);
                ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
                ctx.waitTicks(6);
            }finally{ctx.getInput().releaseKey(o->o.keyShift);}
            var box=new AABB(c.above());
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(BellBelow.class,box).size()==1,120);
            ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(c.above(4))));
            ctx.waitTicks(8);
            ctx.takeScreenshot("first_visit_across_the_boundary");
            walk(ctx,0,c.offset(0,1,12));
            ctx.waitFor(mc->mc.level.getEntitiesOfClass(BellBelow.class,box).isEmpty(),120);
            server.runOnServer(s->{
                var w=s.getLevel(MOON);
                check(player(w).blockPosition().equals(c.offset(0,1,12)),"Client and server disagree on the exit");
                check(borderHash(w,false).equals(saved.get(2)),"The occupied hall changed its neighbor");
                check(!InvertedChoir.won(player(w),c),"Walking away did not earn a prize");
                System.out.println("[choir] Existing town, old edge, new hall, stamps, walk and voluntary exit verified. Resume "+resume);
            });
        }
    }

    @Override public void runTest(ClientGameTestContext ctx){
        String phase=System.getProperty("choir.fixture","");
        boolean prepare=phase.equals("prepare"),resume=phase.equals("resume");
        check(prepare || resume || phase.equals("inspect"),"Specify choir.fixture");
        var props=new Properties();
        props.setProperty("server-ip","127.0.0.1");
        props.setProperty("server-port",System.getProperty("choir.port"));
        props.setProperty("online-mode","false");
        props.setProperty("view-distance","4");
        props.setProperty("simulation-distance","4");
        try{
            List<String> saved;
            String here=Path.of("").toRealPath().toString();
            if(prepare){
                check(!Files.exists(WORLD,LinkOption.NOFOLLOW_LINKS),"Use a fresh test directory");
                try(var server=ctx.worldBuilder().adjustSettings(s->{
                    for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
                    s.setGenerateStructures(false);
                }).createServer(props);var connection=server.connect()){
                    connection.waitForChunksRender();
                    saved=prepare(ctx,server);
                }
            }else{
                check(!Files.isSymbolicLink(WORLD) && Files.isRegularFile(MARK,LinkOption.NOFOLLOW_LINKS)
                        && Files.isRegularFile(WORLD.resolve("level.dat"),LinkOption.NOFOLLOW_LINKS),"Missing closed test-world copy");
                var lines=Files.readAllLines(MARK);
                check(lines.size()==6 && lines.get(0).equals(FORMAT) && lines.get(1).equals(resume ? "inspect" : "prepare")
                        && !here.equalsIgnoreCase(lines.get(2)),"Copy the closed prior fixture before starting");
                saved=lines.subList(3,6);
                var dedicated=net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil.start(ctx,props);
                try(var server=new net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl(ctx,dedicated);
                    var connection=server.connect()){
                    connection.waitForChunksRender();
                    Upgrade.run(ctx,server,saved,resume);
                }
            }
            Files.write(MARK,List.of(FORMAT,phase,here,saved.get(0),saved.get(1),saved.get(2)));
        }catch(IOException e){throw new AssertionError(e);}
    }
}
