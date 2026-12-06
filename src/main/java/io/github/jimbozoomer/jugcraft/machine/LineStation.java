package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.fluid.PumpControl;
import io.github.jimbozoomer.jugcraft.fluid.TankGroup;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** Extra readings for the station panels. Amounts here retain sub-millibucket precision. */
public sealed interface LineStation {
    enum None implements LineStation { INSTANCE }
    record Pump(PumpControl control,boolean signal,boolean tube,boolean unbound,int depth,
                long cost,long rate,String fluid,long drops) implements LineStation {}
    record Exchange(Conversion kind,long spent,long made,long lastTick,int debit,int credit,int before,int after) implements LineStation {}
    record Cell(BlockPos pos,String fluid,long amount,long capacity) {}
    record Bank(List<Cell> cells) implements LineStation {}

    /** On a busy bank most half-second readings change just the tank currently filling.
     * A bit mask includes cell 63. Send full rows on resize or wholesale replacement. */
    record Changed(long mask,List<Cell> rows) implements LineStation {}
    static LineStation delta(LineStation old,LineStation next) {
        if(old.equals(next))return null;
        if(old instanceof Bank a && next instanceof Bank b && a.cells.size()==b.cells.size()) {
            long mask=0;
            var rows=new ArrayList<Cell>();
            for(int i=0;i<a.cells.size();i++) if(!a.cells.get(i).equals(b.cells.get(i))) {
                mask|=1L<<i;
                rows.add(b.cells.get(i));
            }
            if(rows.size()<b.cells.size())return new Changed(mask,List.copyOf(rows));
        }
        return next;
    }
    static LineStation merge(LineStation old,LineStation update) {
        if(update==null)return old;
        if(!(update instanceof Changed diff))return update;
        if(!(old instanceof Bank bank) || Long.bitCount(diff.mask)!=diff.rows.size()
                || Long.SIZE-Long.numberOfLeadingZeros(diff.mask)>bank.cells.size())
            throw new IllegalArgumentException("Meter tank update");
        var cells=new ArrayList<>(bank.cells);
        int row=0;
        for(long mask=diff.mask;mask!=0;mask&=mask-1)
            cells.set(Long.numberOfTrailingZeros(mask),diff.rows.get(row++));
        return new Bank(List.copyOf(cells));
    }
    private static void writeCell(RegistryFriendlyByteBuf b,Cell cell) {
        b.writeBlockPos(cell.pos);
        b.writeUtf(cell.fluid,90);
        b.writeVarLong(cell.amount);
        b.writeVarLong(cell.capacity);
    }
    private static List<Cell> readCells(RegistryFriendlyByteBuf b,int count) {
        if(count<1 || count>TankGroup.MAX_TANKS) throw new IllegalArgumentException("Meter tank count");
        var cells=new ArrayList<Cell>(count);
        while(count-->0) cells.add(new Cell(b.readBlockPos(),b.readUtf(90),b.readVarLong(),b.readVarLong()));
        return List.copyOf(cells);
    }
    static void write(RegistryFriendlyByteBuf b,LineStation station) {
        switch(station) {
            case None n -> b.writeByte(0);
            case Exchange e -> {
                b.writeByte(4);
                b.writeEnum(e.kind);
                b.writeVarLong(e.spent);
                b.writeVarLong(e.made);
                b.writeVarLong(e.lastTick);
                b.writeVarInt(e.debit);
                b.writeVarInt(e.credit);
                b.writeByte(e.before);
                b.writeByte(e.after);
            }
            case Pump p -> {
                b.writeByte(1);
                b.writeEnum(p.control.mode());
                b.writeBoolean(p.control.drain());
                b.writeByte(p.control.mask());
                b.writeBoolean(p.signal);
                b.writeBoolean(p.tube);
                b.writeBoolean(p.unbound);
                b.writeByte(p.depth);
                b.writeVarLong(p.cost);
                b.writeVarLong(p.rate);
                b.writeUtf(p.fluid,90);
                b.writeVarLong(p.drops);
            }
            case Bank group -> {
                b.writeByte(2);
                b.writeByte(group.cells.size());
                for(var cell:group.cells)writeCell(b,cell);
            }
            case Changed diff -> {
                b.writeByte(3);
                b.writeLong(diff.mask);
                for(var cell:diff.rows)writeCell(b,cell);
            }
        }
    }
    static LineStation read(RegistryFriendlyByteBuf b) {
        return switch(b.readUnsignedByte()) {
            case 0 -> None.INSTANCE;
            case 4 -> new Exchange(b.readEnum(Conversion.class),b.readVarLong(),b.readVarLong(),b.readVarLong(),
                    b.readVarInt(),b.readVarInt(),b.readUnsignedByte(),b.readUnsignedByte());
            case 1 -> new Pump(new PumpControl(b.readEnum(PumpControl.Mode.class),b.readBoolean(),b.readUnsignedByte()),
                    b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readUnsignedByte(),
                    b.readVarLong(),b.readVarLong(),b.readUtf(90),b.readVarLong());
            case 2 -> new Bank(readCells(b,b.readUnsignedByte()));
            case 3 -> {
                long mask=b.readLong();
                yield new Changed(mask,readCells(b,Long.bitCount(mask)));
            }
            default -> throw new IllegalArgumentException("Unknown meter panel");
        };
    }
}
