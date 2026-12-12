package io.github.jimbozoomer.jugcraft.grave;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.world.VisitorLanding;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Public passages, personal return points. Entering a doorway never spends currency. */
public final class DeathsOffice {
    public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("deaths_office"));
    static final BlockPos BOOK = new BlockPos(0, 66, 0);
    static final BlockPos REAPER = new BlockPos(0, 65, -2);
    static final BlockPos EXIT = new BlockPos(0, 65, 13);
    private static final Vec3 ARRIVAL = new Vec3(.5, 65, 10.5);
    private static final AttachmentType<GlobalPos> RETURN = AttachmentRegistry.<GlobalPos>builder()
            .persistent(GlobalPos.CODEC).copyOnDeath().buildAndRegister(Jugcraft.id("office_return"));

    private DeathsOffice() {}

    static void register() {
        OfficeGate.register();
        OfficeRoom.register();
        Reaper.register();
        DeathLedger.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(Commands.literal("jugcraft")
                .then(Commands.literal("office")
                        .then(Commands.literal("leave").executes(c -> leave(c.getSource().getPlayerOrException()) ? 1 : 0))
                        .then(Commands.literal("place").requires(s -> Commands.LEVEL_GAMEMASTERS.check(s.permissions()))
                                .executes(c -> OfficeGate.place(c.getSource().getPlayerOrException())))
                        .then(Commands.literal("remove").requires(s -> Commands.LEVEL_GAMEMASTERS.check(s.permissions()))
                                .executes(c -> OfficeGate.remove(c.getSource().getPlayerOrException()))))));
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) ->
                level.dimension() != REALM && !state.is(OfficeGate.BLOCK));
        UseItemCallback.EVENT.register((player, level, hand) ->
                level.dimension() == REALM ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var pos = hit.getBlockPos();
            var state = level.getBlockState(pos);
            if (state.is(OfficeGate.BLOCK)) {
                if (player instanceof ServerPlayer p) travel(p, OfficeGate.base(pos, state));
                return InteractionResult.SUCCESS;
            }
            if (level.dimension() != REALM) return InteractionResult.PASS;
            if (pos.closerThan(BOOK, 2.6)) {
                if (player instanceof ServerPlayer p) DeathLedger.open(p);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 4 != 0) return;
            var office = server.getLevel(REALM);
            if (office != null && !office.players().isEmpty() && server.getTickCount() % 20 == 0) Reaper.attend(office);
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
                if (!p.isAlive() || p.isSpectator()) continue;
                if (p.level() == office && (p.getY() < 62 || Math.abs(p.getX()) > 12 || p.getZ() < -11 || p.getZ() > 16)) {
                    if (!leave(p)) VisitorLanding.move(p, office, ARRIVAL, 180, 0);
                    continue;
                }
                if (p.level() != office && p.getAttached(RETURN) != null) p.removeAttached(RETURN);
                if (p.isOnPortalCooldown()) continue;
                BlockPos pos = p.blockPosition();
                var state = p.level().getBlockState(pos);
                if (OfficeGate.open(state)) travel(p, OfficeGate.base(pos, state));
            }
        });
    }

    public static boolean atDesk(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && p.level().dimension() == REALM
                && p.distanceToSqr(Vec3.atCenterOf(BOOK)) <= 36
                && p.level().getBlockState(BOOK).is(OfficeRoom.LEDGER);
    }

    static boolean travel(ServerPlayer p, BlockPos base) {
        if (!p.isAlive() || p.isSpectator() || p.isOnPortalCooldown() || p.distanceToSqr(Vec3.atCenterOf(base)) > 49) return false;
        if (p.level().dimension() == REALM) return leave(p);
        var office = p.level().getServer().getLevel(REALM);
        if (!OfficeGate.complete(p.level(), base) || office == null || !OfficeRoom.prepare(office)
                || !VisitorLanding.safe(office, p, ARRIVAL)) {
            tell(p, "This passage is incomplete or the office is unavailable.");
            return false;
        }
        p.setAttached(RETURN, GlobalPos.of(p.level().dimension(), base));
        if (!VisitorLanding.move(p, office, ARRIVAL, 180, 0)) {
            p.removeAttached(RETURN);
            return false;
        }
        p.setPortalCooldown(40);
        tell(p, "Speak to the Reaper or open the ledger. Return through the arch or use /jugcraft office leave.");
        return true;
    }

    static boolean leave(ServerPlayer p) {
        if (p.level().dimension() != REALM) return false;
        var server = p.level().getServer();
        GlobalPos home = p.getAttached(RETURN);
        ServerLevel target = home == null ? null : server.getLevel(home.dimension());
        Vec3 feet = null;
        if (target != null && target != p.level() && OfficeGate.complete(target, home.pos())) {
            Direction normal = OfficeGate.normal(target.getBlockState(home.pos()));
            for (Direction side : List.of(normal, normal.getOpposite())) {
                BlockPos at = home.pos().relative(side, 2);
                feet = VisitorLanding.nearby(target, p, Vec3.atBottomCenterOf(at), false);
                if (feet != null && !OfficeGate.open(target.getBlockState(BlockPos.containing(feet)))) break;
                feet = null;
            }
        }
        if (feet == null) {
            target = server.overworld();
            feet = VisitorLanding.nearby(target, p, Vec3.atBottomCenterOf(target.getRespawnData().pos()), true);
        }
        if (feet == null || !VisitorLanding.move(p, target, feet, 0, 0)) {
            tell(p, "No safe return point yet. Your passage is still open.");
            return false;
        }
        p.removeAttached(RETURN);
        p.setPortalCooldown(40);
        return true;
    }

    static void tell(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text));
    }
}
