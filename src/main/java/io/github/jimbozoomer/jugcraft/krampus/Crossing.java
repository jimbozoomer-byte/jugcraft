package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.world.VisitorLanding;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The return address belongs to the visitor. Losing or lending a bell cannot strand someone. */
public final class Crossing {
    private enum Landmark {
        POST("post", "misfit_post"), MILL("mill", "ribbon_mill"), BELFRY("belfry", "silent_belfry");

        final String command;
        final String structure;

        Landmark(String command, String structure) {
            this.command = command;
            this.structure = structure;
        }
    }

    private static final String[] BEARINGS = {"east", "southeast", "south", "southwest",
        "west", "northwest", "north", "northeast"};
    private static AttachmentType<Vec3> home;
    private Crossing() {}

    static void register() {
        home = AttachmentRegistry.<Vec3>builder().persistent(Vec3.CODEC).buildAndRegister(Jugcraft.id("krampus_home"));
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment) -> {
            var trails = Commands.literal("trail")
                .executes(c -> trail(c.getSource().getPlayerOrException(), null) ? 1 : 0);
            for (Landmark site : Landmark.values()) {
                trails.then(Commands.literal(site.command)
                    .executes(c -> trail(c.getSource().getPlayerOrException(), site) ? 1 : 0));
            }
            dispatcher.register(Commands.literal("krampus")
                .then(Commands.literal("home").executes(c->back(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(trails));
        });
    }

    private static boolean tell(ServerPlayer p,String key,Object... args) {
        p.sendSystemMessage(Component.translatable("message.jugcraft.krampus."+key,args));
        return false;
    }

    private static boolean inside(ServerPlayer p) { return p.level().dimension().equals(Krampus.HOLLOW); }

    static InteractionResult ring(ServerPlayer p) {
        boolean done = inside(p) ? (p.isShiftKeyDown() ? trail(p, null) : back(p)) : enter(p);
        return done ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static boolean enter(ServerPlayer p) {
        if (!p.level().dimension().equals(Level.OVERWORLD) || !p.isAlive() || p.isSpectator() || Authority.isStandIn(p)
                || p.isPassenger() || p.isVehicle() || !p.onGround()) return tell(p,"stand");
        if (!RateGate.allow(p,"krampus_enter",60)) return false;
        var hollow=p.level().getServer().getLevel(Krampus.HOLLOW);
        if (hollow==null) return tell(p,"missing");
        var landing=VisitorLanding.nearby(hollow,p,new Vec3(.5,80,.5),true);
        if (landing==null) return tell(p,"blocked");
        var origin=p.position();
        if (!VisitorLanding.move(p,hollow,landing,p.getYRot(),0)) return tell(p,"blocked");
        p.setAttached(home,origin);
        chime(p);
        tell(p,"welcome");
        return true;
    }

    private static boolean back(ServerPlayer p) {
        if (!inside(p) || !p.isAlive()) return tell(p,"outside");
        if (!RateGate.allow(p,"krampus_home",20)) return false;
        var world=p.level().getServer().overworld();
        var from=p.getAttached(home);
        Vec3 target=from==null ? null : VisitorLanding.nearby(world,p,from,false);
        if (target==null) target=VisitorLanding.nearby(world,p,Vec3.atBottomCenterOf(world.getRespawnData().pos()),true);
        if (target==null || !VisitorLanding.move(p,world,target,p.getYRot(),0)) return tell(p,"blocked");
        p.removeAttached(home);
        chime(p);
        return true;
    }

    private static void chime(ServerPlayer p) {
        p.level().playSound(null,p.blockPosition(),SoundEvents.BELL_BLOCK,SoundSource.PLAYERS,.7F,.76F);
    }

    private static boolean trail(ServerPlayer p, @Nullable Landmark site) {
        if (!inside(p)) return tell(p,"outside");
        if (!RateGate.allow(p,"krampus_trail",100)) return false;
        var world = p.level();
        var origin = p.blockPosition();
        BlockPos target;
        if (site == null) {
            target = world.findNearestMapStructure(
                TagKey.create(Registries.STRUCTURE, Jugcraft.id("krampus_hollow")), origin, 3, false);
        } else {
            var key = ResourceKey.create(Registries.STRUCTURE, Jugcraft.id(site.structure));
            var holder = world.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(key);
            if (holder.isEmpty()) return tell(p, "quiet");
            target = world.findNearestMapStructure(HolderSet.direct(holder.get()), origin, 5, false);
        }
        if (target == null) return tell(p, "quiet");
        chime(p);
        int dx = target.getX() - origin.getX(), dz = target.getZ() - origin.getZ();
        int distance = (int)Math.round(Math.hypot(dx, dz));
        String bearing = distance < 8 ? "nearby"
            : BEARINGS[Math.floorMod((int)Math.round(Math.atan2(dz, dx) * 4 / Math.PI), 8)];
        String prefix = "message.jugcraft.krampus.";
        tell(p, "trail", Component.translatable(prefix + (site == null ? "landmark" : site.command)),
            distance, Component.translatable(prefix + bearing), target.getX(), target.getZ());
        return true;
    }
}
