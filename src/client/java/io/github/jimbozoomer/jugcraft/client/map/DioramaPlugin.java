package io.github.jimbozoomer.jugcraft.client.map;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** The mask layout and injection points belong to the Complete pack's exact pin. */
public final class DioramaPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (!target.startsWith("dev.diorama.")) return true;
        return FabricLoader.getInstance().getModContainer("diorama")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.1.1+26.3"))
                .orElse(false);
    }

    @Override public void onLoad(String pkg) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
