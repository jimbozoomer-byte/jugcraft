package io.github.jimbozoomer.jugcraft.machine;

import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The controller already being viewed. Four vanilla menu shorts carry the packed block
 * position, including negative coordinates. The final word distinguishes (0,0,0) from no sync. */
public final class MachineAnchor {
    private MachineAnchor() {}
    public static final int WORDS=5;
    public static int word(BlockPos pos,int index) {
        return index==4?1:index<0 || index>3?0:(int)(pos.asLong()>>>(16*index))&65535;
    }
    public static BlockPos read(IntUnaryOperator data,int start) {
        if(data.applyAsInt(start+4)!=1)return null;
        long packed=0;
        for(int i=0;i<4;i++) packed|=(data.applyAsInt(start+i)&65535L)<<(i*16);
        return BlockPos.of(packed);
    }
    /** A player faces into the front of the drawing. Columns go right and rows go away. */
    public static BlockPos at(BlockPos master,Direction front,int columns,int rows,int layers) {
        return master.relative(front.getCounterClockWise(),columns).relative(front.getOpposite(),rows).above(layers);
    }
}
