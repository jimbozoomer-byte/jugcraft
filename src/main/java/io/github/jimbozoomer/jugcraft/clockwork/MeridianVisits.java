package io.github.jimbozoomer.jugcraft.clockwork;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.pharmacology.Pharmacology;
import io.github.jimbozoomer.jugcraft.pharmacology.PsychedelicPharmacy;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A trip moves the actual player. No inventory, body, experience or effect snapshots to replay. */
public final class MeridianVisits {
    private MeridianVisits() {}
    static final int SECONDS = 180;
    public record Ticket(GlobalPos home, Vec3 feet, float yaw, float pitch, long end) {
        static final Codec<Ticket> CODEC = RecordCodecBuilder.create(i -> i.group(
                GlobalPos.CODEC.fieldOf("home").forGetter(Ticket::home),
                Vec3.CODEC.fieldOf("feet").forGetter(Ticket::feet),
                Codec.FLOAT.fieldOf("yaw").forGetter(Ticket::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(Ticket::pitch),
                Codec.LONG.fieldOf("end").forGetter(Ticket::end)).apply(i,Ticket::new));
    }
    public record Passport(int visits, boolean spent, Optional<Ticket> trip) {
        public static final Codec<Passport> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0,Integer.MAX_VALUE).fieldOf("visits").forGetter(Passport::visits),
                Codec.BOOL.fieldOf("spent").forGetter(Passport::spent),
                Ticket.CODEC.optionalFieldOf("trip").forGetter(Passport::trip)).apply(i,Passport::new));
        Passport packed() { return new Passport(visits,spent,Optional.empty()); }
    }
    private static final java.util.Map<ServerPlayer,Long> retryAfter=new java.util.WeakHashMap<>();
    public static AttachmentType<Passport> PASSPORT;
    private static final Passport EMPTY = new Passport(0,false,Optional.empty());

    public static Passport record(ServerPlayer p) {
        var value = p.getAttached(PASSPORT);
        return value == null ? EMPTY : value;
    }

    static void register() {
        PASSPORT = AttachmentRegistry.<Passport>builder().persistent(Passport.CODEC).copyOnDeath()
                .buildAndRegister(Jugcraft.id("meridian_visits"));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount()%10 == 0) for (var p : server.getPlayerList().getPlayers()) {
                check(p);
                if (inside(p)) ClockworkElf.staff(p.level());
            }
        });
        // Mark first, travel on the next world tick, after the connection or damage callback finishes.
        ServerPlayConnectionEvents.JOIN.register((h,sender,server) -> cancel(h.player));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity,source,base,dealt,blocked) -> {
            if (entity instanceof ServerPlayer p && dealt > 0 && !blocked) cancel(p);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old,p,alive) -> {
            if (record(old).trip.isPresent()) {
                p.setAttached(PASSPORT,record(old));
                cancel(p);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment) ->
            dispatcher.register(Commands.literal("meridian")
                .then(Commands.literal("leave").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    if (!inside(player) && record(player).trip.isEmpty()) return 0;
                    cancel(player);
                    return leave(player) ? 1 : 0;
                }))
                .then(Commands.literal("status").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    var book = record(player);
                    long seconds = book.trip.map(t -> Math.max(0L,(t.end-now(player)+19)/20)).orElse(0L);
                    player.sendSystemMessage(Component.translatable("message.jugcraft.meridian.status",book.visits,seconds));
                    return book.visits;
                }))));
        // The four-chunk market is shared scenery. Keep normal protection in force at the home dial.
        PlayerBlockBreakEvents.BEFORE.register((l,p,pos,state,be) -> !l.dimension().equals(Clockwork.REALM));
        UseBlockCallback.EVENT.register((p,l,hand,hit) -> {
            if (!l.dimension().equals(Clockwork.REALM)) return InteractionResult.PASS;
            if (l.getBlockState(hit.getBlockPos()).is(Clockwork.BLOCKS.get("dial"))) {
                return p instanceof ServerPlayer s ? use(s,hit.getBlockPos()) : InteractionResult.SUCCESS;
            }
            var state = l.getBlockState(hit.getBlockPos());
            if (p.getItemInHand(hand).isEmpty() && (state.is(Clockwork.BLOCKS.get("tower_clock")) || state.is(Clockwork.BLOCKS.get("bell"))
                    || state.is(Clockwork.BLOCKS.get("music_box")) || state.is(Clockwork.BLOCKS.get("orrery")) || state.is(Clockwork.BLOCKS.get("mantel_clock"))))
                return InteractionResult.PASS;
            return InteractionResult.FAIL;
        });
        UseItemCallback.EVENT.register((p,l,hand) -> !l.dimension().equals(Clockwork.REALM)
                || p.getItemInHand(hand).is(Clockwork.watch) || p.getItemInHand(hand).is(net.minecraft.world.item.Items.MILK_BUCKET)
                ? InteractionResult.PASS : InteractionResult.FAIL);
    }

    private static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime(); }
    private static boolean inside(ServerPlayer p) { return p.level().dimension().equals(Clockwork.REALM); }
    private static boolean active(ServerPlayer p) {
        return JugcraftConfig.isFeatureEnabled("agriculture") && Pharmacology.activeProfile(p,PsychedelicPharmacy.DMT);
    }

    public static boolean visiting(ServerPlayer p) {
        return inside(p) && p.isAlive() && !p.isSpectator() && MeridianMarket.within(p.position())
                && record(p).trip.filter(t -> t.end > now(p)).isPresent() && active(p);
    }

    private static void cancel(ServerPlayer p) {
        var book = record(p);
        book.trip.filter(t -> t.end != 0).ifPresent(t -> p.setAttached(PASSPORT,
                new Passport(book.visits,true,Optional.of(new Ticket(t.home,t.feet,t.yaw,t.pitch,0)))));
    }

    private static void check(ServerPlayer p) {
        if (!p.isAlive()) return;
        var book = record(p);
        if (inside(p) || book.trip.isPresent()) {
            if (!visiting(p)) {
                if (retryAfter.getOrDefault(p,0L)>now(p)
                        && inside(p) && MeridianMarket.within(p.position()) && p.onGround()) return;
                cancel(p);
                leave(p);
            } else {
                long ticks = book.trip.orElseThrow().end-now(p);
                if (ticks > 0 && ticks <= 600 && ticks%20 < 10)
                    p.sendOverlayMessage(Component.translatable("message.jugcraft.meridian.countdown",(ticks+19)/20));
            }
        } else if (book.spent && !Pharmacology.activeProfile(p,PsychedelicPharmacy.DMT)) {
            p.setAttached(PASSPORT,new Passport(book.visits,false,Optional.empty()));
        }
    }

    private static InteractionResult refuse(ServerPlayer p,String key) {
        p.sendSystemMessage(Component.translatable("message.jugcraft.meridian."+key));
        return InteractionResult.FAIL;
    }

    static InteractionResult use(ServerPlayer p,@Nullable BlockPos dial) {
        if (inside(p) || record(p).trip.isPresent()) {
            cancel(p);
            return leave(p) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        if (!io.github.jimbozoomer.jugcraft.pharmacology.DreamStudies.available(p)
                || Authority.isStandIn(p) || p.isVehicle() || !p.onGround()) return refuse(p,"stand");
        if (dial != null && (p.distanceToSqr(Vec3.atCenterOf(dial)) > 36 || !Authority.mayChange(p.level(),p,dial)))
            return refuse(p,"permission");
        if (!active(p)) return refuse(p,"dream");
        var old = record(p);
        if (old.spent) return refuse(p,"spent");
        var target = p.level().getServer().getLevel(Clockwork.REALM);
        if (target == null || !MeridianMarket.prepare(target) || !safe(target,p,MeridianMarket.ARRIVAL))
            return refuse(p,"unavailable");
        Ticket trip = new Ticket(GlobalPos.of(p.level().dimension(),p.blockPosition()),p.position(),
                p.getYRot(),p.getXRot(),now(p)+20L*SECONDS);
        p.setAttached(PASSPORT,new Passport(old.visits,true,Optional.of(trip)));
        if (!move(p,target,MeridianMarket.ARRIVAL,180,0)) {
            p.setAttached(PASSPORT,old);
            return refuse(p,"unavailable");
        }
        p.setAttached(PASSPORT,new Passport(Math.min(Integer.MAX_VALUE-1,old.visits)+1,true,Optional.of(trip)));
        p.sendSystemMessage(Component.translatable("message.jugcraft.meridian.welcome",SECONDS));
        return InteractionResult.SUCCESS;
    }

    private static boolean move(ServerPlayer p, ServerLevel level, Vec3 feet, float yaw, float pitch) {
        p.closeContainer();
        p.stopRiding();
        if (!p.teleportTo(level,feet.x,feet.y,feet.z,Set.of(),yaw,pitch,true)) return false;
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        return true;
    }

    private static boolean safe(ServerLevel level,ServerPlayer p,Vec3 feet) {
        BlockPos pos = BlockPos.containing(feet);
        if (!level.isInWorldBounds(pos.below()) || !level.isInWorldBounds(pos.above())
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var floor = level.getBlockState(pos.below());
        if (!floor.isFaceSturdy(level,pos.below(),Direction.UP) || floor.is(Blocks.MAGMA_BLOCK)
                || floor.is(Blocks.CACTUS) || !floor.getFluidState().isEmpty()) return false;
        var box = p.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        if (!level.noCollision(p,box)) return false;
        for (BlockPos cell : BlockPos.betweenClosed(box)) {
            var state = level.getBlockState(cell);
            if (!state.getFluidState().isEmpty() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.NETHER_PORTAL)
                    || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY)) return false;
        }
        return true;
    }

    @Nullable private static Vec3 nearby(ServerLevel level,ServerPlayer p,Vec3 feet,boolean surface) {
        if (!surface && safe(level,p,feet)) return feet;
        BlockPos base = BlockPos.containing(feet);
        for (int r=0; r<=(surface ? 8 : 4); r++) {
            for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++) {
                if (Math.max(Math.abs(x),Math.abs(z)) != r) continue;
                BlockPos at = base.offset(x,0,z);
                if (!level.getWorldBorder().isWithinBounds(at)) continue;
                if (surface) at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at);
                for (int y : new int[]{0,1,-1,2,-2,3,-3}) {
                    Vec3 candidate = Vec3.atBottomCenterOf(at.above(y));
                    if (safe(level,p,candidate)) return candidate;
                }
            }
        }
        return null;
    }

    private static boolean leave(ServerPlayer p) {
        var server = p.level().getServer();
        var book = record(p);
        Ticket ticket = book.trip.orElse(null);
        ServerLevel home = ticket == null ? null : server.getLevel(ticket.home.dimension());
        Vec3 point = home == null || home.dimension().equals(Clockwork.REALM) ? null : nearby(home,p,ticket.feet,false);
        boolean fallback = point == null;
        if (fallback) {
            home = server.overworld();
            point = nearby(home,p,Vec3.atBottomCenterOf(home.getRespawnData().pos()),true);
        }
        if (point == null || !move(p,home,point,ticket==null ? 0 : ticket.yaw,ticket==null ? 0 : ticket.pitch)) {
            // Retain the ticket and retry. Catch a falling visitor even if the home world is temporarily unsafe.
            if (inside(p) && !MeridianMarket.within(p.position()) && safe(p.level(),p,MeridianMarket.ARRIVAL))
                move(p,p.level(),MeridianMarket.ARRIVAL,180,0);
            retryAfter.put(p,now(p)+100);
            p.sendOverlayMessage(Component.translatable("message.jugcraft.meridian.retry"));
            return false;
        }
        retryAfter.remove(p);
        p.setAttached(PASSPORT,book.packed());
        p.sendSystemMessage(Component.translatable("message.jugcraft.meridian."+(fallback ? "spawn" : "home")));
        return true;
    }
}
