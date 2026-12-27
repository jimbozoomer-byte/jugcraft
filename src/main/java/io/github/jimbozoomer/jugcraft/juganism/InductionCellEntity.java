package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class InductionCellEntity extends BlockEntity {
    final SimpleEnergyStorage energy;

    InductionCellEntity(BlockPos pos, BlockState state) {
        super(Juganism.inductionCellType, pos, state);
        long limit = ((InductionBlock.Cell)state.getBlock()).capacity;
        energy = new SimpleEnergyStorage(limit, limit, limit, this::setChanged);
    }
    public long stored() { return energy.getAmount(); }
    Component describe() {
        return Component.literal(String.format(java.util.Locale.ROOT, "Cell  %,d / %,d JE", stored(), energy.getCapacity()));
    }
    private void invalidate() {
        if (level instanceof ServerLevel server) InductionPortEntity.invalidate(server);
    }
    @Override public void setRemoved() {
        invalidate();
        super.setRemoved();
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (stored() > 0) builder.set(JugcraftTools.ENERGY, stored());
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        invalidate();
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.setAmount(input.getLongOr("je", 0));
        invalidate();
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("je", stored());
    }
}
