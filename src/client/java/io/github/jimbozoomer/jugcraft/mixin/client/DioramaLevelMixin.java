package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.map.DioramaBridge;
import java.util.Map;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets = "dev.diorama.render.MapLevel", remap = false)
public abstract class DioramaLevelMixin implements DioramaBridge.Residents {
    @Shadow @Final private Map<?, ?> tiles;

    @Override public Map<?, ?> jugcraft$residents() { return tiles; }
}
