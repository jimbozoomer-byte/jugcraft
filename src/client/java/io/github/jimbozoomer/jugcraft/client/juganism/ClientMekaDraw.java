package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import io.github.jimbozoomer.jugcraft.juganism.MekaWeapons;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.UseDuration;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

public record ClientMekaDraw() implements RangeSelectItemModelProperty {
    private static final MapCodec<ClientMekaDraw> CODEC = MapCodec.unit(new ClientMekaDraw());
    private static final UseDuration ELAPSED = new UseDuration(false);

    public static void register() {
        RangeSelectItemModelProperties.ID_MAPPER.put(Jugcraft.id("meka_draw"), CODEC);
    }

    @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        float elapsed = ELAPSED.get(stack, level, owner, seed);
        int draw = MekaWeapons.drawTicks(stack);
        return (Upgrade.AUTO_FIRE.count(stack) > 0 ? elapsed % draw : elapsed) / draw;
    }

    @Override public MapCodec<ClientMekaDraw> type() { return CODEC; }
}
