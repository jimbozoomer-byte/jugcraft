package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Optional painted ice. Course timing uses virtual gates on any existing track. */
public final class IceCircuit {

    private IceCircuit() {}

    static void register() {
        strip("ice_race_start");
        strip("ice_race_split");
        RaceCourses.register();
    }

    private static void strip(String name) {
        var id = Jugcraft.id(name);
        var key = ResourceKey.create(Registries.BLOCK, id);
        var block = Registry.register(BuiltInRegistries.BLOCK, key,
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BLUE_ICE).setId(key)));
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        var item = Registry.register(BuiltInRegistries.ITEM, itemKey,
            new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> out.accept(item));
    }
}
