package io.github.jimbozoomer.jugcraft.mixin;

import java.nio.file.Path;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SavedDataStorage.class)
public interface GraveStorageAccess {
    @Invoker("getDataFile") Path jugcraft$graveDataFile(Identifier id);
}
