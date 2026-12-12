package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Read only the last surveyed pin. No terrain query, search or server request
 * belongs on the render path. Ordinary chart use still validates old pins. */
public record ChartBearing(String name,double yaw,int metres) {
    public static ChartBearing held(ItemStack main,ItemStack off,double x,double z){
        var first=read(main,x,z);
        return first!=null ? first : read(off,x,z);
    }

    private static ChartBearing read(ItemStack stack,double x,double z){
        var data=stack.get(DataComponents.CUSTOM_DATA);
        if(data==null)return null;
        BlockPos pos;
        if(stack.getItem() instanceof RiverMarket.Chart)pos=pin(data,RiverMarket.Chart.MARK);
        else if(stack.getItem() instanceof MarsDestination.Chart chart)pos=chart.target(data);
        else return null;
        if(pos==null)return null;
        double dx=pos.getX()+.5-x,dz=pos.getZ()+.5-z;
        return new ChartBearing(stack.getHoverName().getString(),
                Math.toDegrees(Math.atan2(-dx,dz)),(int)Math.round(Math.hypot(dx,dz)));
    }

    static BlockPos pin(CustomData data,String key){
        return data.copyTag().getLong(key).map(BlockPos::of).orElse(null);
    }

    /** Positive angles point to the player's right, including across north. */
    public double turn(double facing){return Mth.wrapDegrees(yaw-facing);}
}
