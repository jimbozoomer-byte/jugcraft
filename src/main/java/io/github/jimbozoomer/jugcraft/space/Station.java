package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class Station {
    public static final Block SUPPORT=Spaceflight.block("station_life_support",Spaceflight.metal().lightLevel(
            s->s.getValue(LifeSupport.LIT) ? 7 : 0),LifeSupport::new);
    public static final Block HATCH=Spaceflight.block("pressure_bulkhead",Spaceflight.metal().noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE),PressureDoor::new);
    public static final BlockEntityType<LifeSupport.Unit> UNIT=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Jugcraft.id("station_life_support"),FabricBlockEntityTypeBuilder.create(LifeSupport.Unit::new,SUPPORT).build());
    public static final BlockEntityType<PressureDoor.Bellows> BELLOWS=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Jugcraft.id("pressure_bulkhead"),FabricBlockEntityTypeBuilder.create(PressureDoor.Bellows::new,HATCH).build());
    public static final MenuType<PressureMenu> PANEL=Registry.register(BuiltInRegistries.MENU,
            Jugcraft.id("station_pressure"),new MenuType<>(PressureMenu::new,FeatureFlags.DEFAULT_FLAGS));

    static void register() {
        StationFittings.register();
        EnergyStorage.SIDED.registerForBlockEntity((unit,side)->unit.power,UNIT);
        FluidStorage.SIDED.registerForBlockEntity((unit,side)->unit.inputs,UNIT);
    }
    private Station() {}
}
