package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A shareable address on a physical card. The destination is checked again at
 * transfer time. A card grants no build or inventory rights at the far end. */
public final class BerthCard extends Item {
    public static final int SLOT=8;
    private static final String PORT="wayfarer_port", POS="wayfarer_pad";
    public BerthCard(Properties properties) { super(properties.stacksTo(1)); }

    public record Address(Port port,BlockPos pad) {
        public String label() { return port.title+"   "+pad.toShortString(); }

        Vec3 arrival(ServerLevel w) {
            if (Port.at(w)!=port || !w.isInWorldBounds(pad)) return null;
            Vec3 feet=Vec3.atBottomCenterOf(pad.above()).add(0,.02,0);
            // Keep the same clear column required to depart, even for a hover berth.
            AABB box=Spaceflight.LANDER.getDimensions().makeBoundingBox(feet).expandTowards(0,30,0);
            if (box.maxY>=w.getMaxY() || !w.getWorldBorder().isWithinBounds(box)) return null;
            for (int x=(pad.getX()-2)>>4;x<=(pad.getX()+2)>>4;x++)
                for (int z=(pad.getZ()-2)>>4;z<=(pad.getZ()+2)>>4;z++) w.getChunk(x,z);
            if (!w.getBlockState(pad).is(Spaceflight.PAD) || !Port.clear(w,box)) return null;
            return port==Port.ORBIT ? feet : feet.add(0,20,0);
        }
    }

    public static Address read(ItemStack stack) {
        if (!stack.is(Spaceflight.CARD)) return null;
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        var pos=tag.getLong(POS);
        if (pos.isEmpty()) return null;
        String id=tag.getStringOr(PORT,"");
        for (Port port:Port.values()) if (port.name().equals(id)) return new Address(port,BlockPos.of(pos.get()));
        return null;
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var w=ctx.getLevel();
        var port=Port.at(w);
        var at=ctx.getClickedPos();
        if (port==null || !w.getBlockState(at).is(Spaceflight.PAD)) return InteractionResult.PASS;
        if (ctx.getPlayer() instanceof ServerPlayer p) {
            var held=ctx.getItemInHand();
            if (read(held)!=null && !ctx.isSecondaryUseActive()) {
                p.sendOverlayMessage(Component.literal("Sneak and use to replace the saved berth."));
                return InteractionResult.SUCCESS;
            }
            CustomData.update(DataComponents.CUSTOM_DATA,held,t->{
                t.putString(PORT,port.name());
                t.putLong(POS,at.asLong());
            });
            p.sendSystemMessage(Component.literal("Berth recorded • "+new Address(port,at).label()
                    +". Hold it here for a bearing. To fly back, put it in the last cargo slot and select "+port.title+"."));
        }
        return InteractionResult.SUCCESS;
    }
}
