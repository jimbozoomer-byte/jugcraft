package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/** A bearing to a recorded location, never a claim that the pad still exists
 * or the path is clear. No terrain query or network operation on the HUD path. */
public record ChartBearing(String name,double yaw,int metres,@Nullable Integer deckY) {
    /** Surveyed Mars pins retain priority in either hand. Otherwise use the
     * first card for this world. Cargo and the ship's route are independent. */
    public static ChartBearing local(Port here,ItemStack main,ItemStack off,double x,double z){
        if(here==Port.MARS){
            var survey=held(main,off,x,z);
            if(survey!=null)return survey;
        }
        var first=berth(here,main,x,z);
        return first!=null ? first : berth(here,off,x,z);
    }

    private static ChartBearing berth(Port here,ItemStack card,double x,double z){
        var address=BerthCard.read(card);
        if(address==null || address.port()!=here)return null;
        var pad=address.pad();
        return toward(card,pad,x,z,pad.getY()+1);
    }

    /** Relative to ship or walker feet, never the pilot's seat or camera. */
    public int riseFrom(double feetY){
        return deckY==null ? 0 : (int)Math.round(deckY-feetY);
    }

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
        return pos==null ? null : toward(stack,pos,x,z,null);
    }

    private static ChartBearing toward(ItemStack stack,BlockPos pos,double x,double z,@Nullable Integer deckY){
        double dx=pos.getX()+.5-x,dz=pos.getZ()+.5-z;
        return new ChartBearing(stack.getHoverName().getString(),
                Math.toDegrees(Math.atan2(-dx,dz)),(int)Math.round(Math.hypot(dx,dz)),deckY);
    }

    static BlockPos pin(CustomData data,String key){
        return data.copyTag().getLong(key).map(BlockPos::of).orElse(null);
    }

    /** Positive angles point to the player's right, including across north. */
    public double turn(double facing){return Mth.wrapDegrees(yaw-facing);}
}
