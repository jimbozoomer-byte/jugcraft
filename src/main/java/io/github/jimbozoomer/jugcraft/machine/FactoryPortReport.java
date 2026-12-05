package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.machine.form.FormMachineBlock;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/** One local inspection on demand. Respect the clicked part and its controller, including on a claim boundary. */
public final class FactoryPortReport {
    private FactoryPortReport() {}

    public static InteractionResult inspect(Player user, BlockHitResult hit) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        String report=read(player,hit.getBlockPos(),hit.getDirection());
        if (report.isEmpty()) return InteractionResult.FAIL;
        player.sendOverlayMessage(Component.literal(report));
        return InteractionResult.SUCCESS;
    }

    private static boolean allowed(ServerPlayer player,BlockPos pos) {
        return !player.isSpectator() && player.level().hasChunkAt(pos) && Authority.mayChange(player.level(),player,pos);
    }

    public static String read(ServerPlayer player, BlockPos pos, Direction face) {
        ServerLevel level=player.level();
        if (!allowed(player,pos)) return "";
        var state=level.getBlockState(pos);
        String label=face.getName().toUpperCase(Locale.ROOT);
        if (state.getBlock() instanceof FormMachineBlock form) {
            // Port labels are fixed geometry. Do not inspect the linked inventory or load its chunk.
            var port=form.portAt(state,face);
            if (port==null) return label+" · Casing, no socket here";
            var origin=form.masterPos(pos,state);
            if (!allowed(player,origin)) return "";
            return label+" · "+port.name()+" · "+port.kind().name().toLowerCase(Locale.ROOT).replace('_',' ')+power(level,pos,face);
        }
        if (!(state.getBlock() instanceof MachineBlock block) || !allowed(player,block.masterPos(pos,state))) return "";
        var machine=MachineBlock.machineAt(level,pos,state);
        if (machine==null) return label+" · Missing controller";
        Direction front=state.getValue(MachineBlock.FACING);
        String relative=SideConfig.Face.of(face,front).name().toLowerCase(Locale.ROOT);
        String items="";
        if (machine.kind().isProcessor() && !machine.kind().isFluidProcessor()) {
            var mode=machine.sides().mode(face,front);
            boolean input=mode.input() && machine.kind().outputSlot()>0;
            String out=machine.sides().eject()?"push":"pull out";
            items=" · Items "+(mode.output()?(input?"in + ":"")+out:input?"in":"off");
        } else if (machine.getSlotsForFace(face).length>0) {
            items=" · Item slots";
        }
        String fluid=FluidStorage.SIDED.find(level,pos,face)==null?"":" · Fluid";
        String power=power(level,pos,face);
        return label+" ("+relative+")"+items+fluid+(power.isEmpty()?" · No JE socket":power);
    }

    private static String power(ServerLevel level,BlockPos pos,Direction face) {
        var energy=EnergyStorage.SIDED.find(level,pos,face);
        return energy==null?"":" · "+energy.getAmount()+"/"+energy.getCapacity()+" JE";
    }
}
