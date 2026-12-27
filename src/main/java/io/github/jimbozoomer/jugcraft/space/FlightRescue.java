package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;

public final class FlightRescue {
    static void register() {
        HarborPassage.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, selection) ->
            dispatcher.register(Commands.literal("jugcraft")
                .then(Commands.literal("mayday")
                    .executes(ctx -> evacuate(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("passage")
                    .executes(ctx -> HarborPassage.fromExit(ctx.getSource().getPlayerOrException()) ? 1 : 0))));
    }

    static boolean evacuate(ServerPlayer p) {
        if (!Spaceflight.vacuum(p.level()) || !p.isAlive() || p.isPassenger()) {
            p.sendSystemMessage(Component.literal("Mayday is for stranded travelers outside their ship in orbit, on the Moon, on Mars, on Venus or in the asteroid belt."));
            return false;
        }
        var destination = TeleportTransition.createDefault(p, TeleportTransition.PLACE_PORTAL_TICKET);
        if (Spaceflight.vacuum(destination.newLevel())) return false;
        var exit=FlightReading.last(p);
        var port=Port.at(p.level());
        p.closeContainer();
        p.fallDistance = 0;
        if (p.teleport(destination) == null) return false;
        p.sendSystemMessage(Component.literal("Rescue complete. Your lander and its cargo stayed behind."));
        if (exit!=null) p.sendSystemMessage(Component.literal("Last cabin exit in "+port.title+" • "+exit.toShortString()));
        return true;
    }

    private FlightRescue() {}
}
