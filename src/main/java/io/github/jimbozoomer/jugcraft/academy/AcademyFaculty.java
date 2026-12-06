package io.github.jimbozoomer.jugcraft.academy;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.town.JugcraftTown;
import io.github.jimbozoomer.jugcraft.town.TownData;
import io.github.jimbozoomer.jugcraft.town.Townsfolk;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Stable lesson bits and role IDs. All positions are in the unrotated Winterhold template. */
public enum AcademyFaculty {
    STUDENT(1,"student","Jori Fen","relief","Apprentice",Items.COMPASS,Items.MAP,27,25,73,
            27,74,25,75,27,77,24,76),
    VERDANCE(2,"verdance","Sister Valenne Moss","flower","Verdance",Items.DANDELION,Items.POPPY,111,25,90,
            110,90,106,91,109,93,105,92),
    KITCHEN(4,"kitchen","Quartermaster Heda","cookbook","Dining",Items.WHEAT,Items.BREAD,26,18,74,
            26,73,23,74,24,78,23,77),
    ARCHIVE(8,"archive","Keeper Meren Quill","index","Archivist",Items.PAPER,Items.WRITABLE_BOOK,109,25,32,
            110,32,110,30,114,34,110,36),
    TEMPEST(16,"tempest","Tutor Orren Thale","orrery","Tempest",Items.SPYGLASS,Items.CLOCK,157,37,26,
            158,26,155,25,160,27,158,25),
    MAGISTER(32,"magister","Magister Elowen Vey","snow_dome","Arch-Mage",Items.AMETHYST_SHARD,Items.BOOK,68,51,32,
            68,33,66,33,70,36,71,38);

    public static final List<AcademyFaculty> ALL = List.of(values());
    public static final int MASK = ALL.stream().mapToInt(f -> f.bit).reduce(0,(a,b)->a|b);
    public final int bit;
    public final String role, name, marker, title;
    public final Item sample, carried;
    private final BlockPos desk;
    private final List<BlockPos> stops;

    AcademyFaculty(int bit,String key,String name,String marker,String title,Item sample,Item carried,
                   int x,int y,int z,int mx,int mz,int ax,int az,int ex,int ez,int nx,int nz) {
        this.bit=bit;
        this.role="academy_"+key;
        this.name=name;
        this.marker="college_"+marker;
        this.title=title;
        this.sample=sample;
        this.carried=carried;
        desk=new BlockPos(x,y+1,z);
        stops=List.of(new BlockPos(mx,y,mz),new BlockPos(ax,y,az),new BlockPos(ex,y,ez),new BlockPos(nx,y,nz));
    }

    public static AcademyFaculty byRole(String id) {
        if (id.startsWith("academy_")) for (var f : ALL) if (f.role.equals(id)) return f;
        return null;
    }

    private static BlockPos transform(BlockPos ward,BlockState state,BlockPos p) {
        return AcademyWardBlock.offset(ward,state,p.getX()-68,p.getY()-27,p.getZ()-85);
    }

    public BlockPos desk(BlockPos ward,BlockState state) {
        return transform(ward,state,desk);
    }

    public List<BlockPos> route(BlockPos ward,BlockState state) {
        return stops.stream().map(p -> transform(ward,state,p)).toList();
    }

    boolean spawn(ServerLevel level,BlockPos ward,BlockState state,UUID instance) {
        // Older campuses do not have these desks. Never force a chunk to load.
        BlockPos at=desk(ward,state);
        if (!level.hasChunkAt(at) || !BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).equals(Jugcraft.id(marker))) return false;
        UUID id=UUID.nameUUIDFromBytes(("jugcraft:"+role+":"+instance).getBytes(StandardCharsets.UTF_8));
        if (level.getEntity(id)!=null) return true;
        var route=route(ward,state);
        var home=route.getFirst();
        if (!safe(level,home)) return false;
        var teacher=new Townsfolk(JugcraftTown.TOWNSFOLK,level);
        teacher.setUUID(id);
        teacher.setUp(new TownData.Spot(-1,role,null,name+" · "+title,role,home),home);
        teacher.academyRoute(route);
        teacher.setPos(home.getX()+.5,home.getY(),home.getZ()+.5);
        return level.noCollision(teacher) && level.addFreshEntity(teacher);
    }

    public static boolean safe(ServerLevel level,BlockPos p) {
        return level.hasChunkAt(p) && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                && level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP);
    }

    private Component text(String key) {
        return Component.translatable("academy.jugcraft."+role+"."+key);
    }

    public static void journal(ServerPlayer p,Consumer<Component> line) {
        int seen=p.getAttachedOrElse(JugcraftAcademy.LESSONS,0)&MASK;
        line.accept(Component.translatable("academy.jugcraft.roll",Integer.bitCount(seen),ALL.size()));
        for (var f:ALL) {
            line.accept(Component.translatable("academy.jugcraft.entry",f.name,
                    f.text("room"),f.text((seen&f.bit)==0?"question":"answer")));
        }
        if (seen==MASK) line.accept(Component.translatable("academy.jugcraft.coda"));
    }

    public void prompt(ServerPlayer p,BlockPos pos) {
        if (!JugcraftAcademy.active() || p.distanceToSqr(Vec3.atCenterOf(pos))>64
                || !RateGate.allow(p,"academy_desk",8)) return;
        p.setAttached(JugcraftAcademy.VISITED,true);
        p.sendSystemMessage(Component.translatable("academy.jugcraft.entry",name,text("room"),text("question")));
        p.sendSystemMessage(Component.translatable("academy.jugcraft.show"));
    }

    public void consult(ServerPlayer p,Townsfolk teacher) {
        if (!JugcraftAcademy.active() || !teacher.isAlive() || !teacher.role().equals(role)
                || p.level()!=teacher.level() || p.distanceToSqr(teacher)>64 || !RateGate.allow(p,"academy_lesson",8)) return;
        p.setAttached(JugcraftAcademy.VISITED,true);
        int seen=p.getAttachedOrElse(JugcraftAcademy.LESSONS,0);
        if (p.isShiftKeyDown()) {
            p.sendSystemMessage(Component.translatable("academy.jugcraft.hint",name,new ItemStack(sample).getHoverName()));
            AcademySecrets.rumor(p,this);
        } else if ((seen&bit)!=0 || p.getMainHandItem().is(sample) || p.getOffhandItem().is(sample)) {
            int next=seen|bit;
            if (seen!=next) p.setAttached(JugcraftAcademy.LESSONS,next);
            p.sendSystemMessage(Component.translatable("academy.jugcraft.entry",name,text("room"),text("answer")));
            p.sendSystemMessage(Component.translatable("academy.jugcraft.roll",Integer.bitCount(next&MASK),ALL.size()));
            if ((next&MASK)==MASK) p.sendSystemMessage(Component.translatable("academy.jugcraft.coda"));
        } else {
            p.sendSystemMessage(Component.translatable("academy.jugcraft.entry",name,text("room"),text("question")));
            p.sendSystemMessage(Component.translatable("academy.jugcraft.show"));
        }
    }
}
