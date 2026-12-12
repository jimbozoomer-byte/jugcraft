package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Read-only telemetry. The marker button has a separate permission check on the server. */
public final class PressureMenu extends AbstractContainerMenu {
    public static final int WIDTH=256, HEIGHT=196;
    private static final int FIELDS=15;
    private final LifeSupport.Unit unit;
    private final ContainerData data;

    public PressureMenu(int id,Inventory inv) { this(id,inv,null); }
    PressureMenu(int id,Inventory inv,LifeSupport.Unit unit) {
        super(Station.PANEL,id);
        this.unit=unit;
        data=unit==null ? new SimpleContainerData(FIELDS) : new ContainerData() {
            public void set(int index,int value) {}
            public int getCount() { return FIELDS; }
            public int get(int i) {
                var w=unit.getLevel();
                BlockPos hole=unit.opening==null ? BlockPos.ZERO : unit.opening;
                return switch(i) {
                    case 0 -> w==null || !Spaceflight.vacuum(w) ? -1 : unit.seal.ordinal();
                    case 1 -> unit.volume;
                    case 2 -> unit.air & 65535;
                    case 3 -> unit.air >>> 16;
                    case 4 -> unit.demand;
                    case 5 -> unit.made;
                    case 6 -> (int)unit.power.getAmount();
                    case 7 -> unit.water.millibuckets();
                    case 8 -> unit.draw;
                    case 9 -> unit.opening==null ? 0 : 1;
                    case 10 -> hole.getX() & 65535;
                    case 11 -> hole.getX() >> 16;
                    case 12 -> hole.getY();
                    case 13 -> hole.getZ() & 65535;
                    case 14 -> hole.getZ() >> 16;
                    default -> 0;
                };
            }
        };
        addDataSlots(data);
    }

    private int pair(int lo) { return data.get(lo)&65535 | data.get(lo+1)<<16; }
    public boolean vacuum() { return data.get(0)>=0; }
    public Atmosphere.Seal seal() { return vacuum() ? Atmosphere.Seal.values()[data.get(0)] : Atmosphere.Seal.WAITING; }
    public int volume() { return data.get(1); }
    public int air() { return pair(2); }
    public int demand() { return data.get(4); }
    public int made() { return data.get(5); }
    public int power() { return data.get(6); }
    public int water() { return data.get(7); }
    public int draw() { return data.get(8); }
    public BlockPos opening() { return data.get(9)==0 ? null : new BlockPos(pair(10),data.get(12),pair(13)); }
    public int pressure() { return volume()>0 ? air()/volume() : 0; }
    public int spare() { return Math.max(0,air()-volume()*Atmosphere.SAFE); }
    public boolean safe() { return seal()==Atmosphere.Seal.CLOSED && volume()>0 && air()>=volume()*Atmosphere.SAFE+demand(); }

    @Override public boolean stillValid(Player p) {
        return unit==null || !unit.isRemoved() && p.isAlive() && unit.getLevel()==p.level()
                && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(unit.getBlockPos()))<=64;
    }
    @Override public boolean clickMenuButton(Player p,int id) {
        if (id!=0 || !(p instanceof ServerPlayer sp) || unit==null || !stillValid(p) || p.containerMenu!=this) return false;
        unit.locate(sp);
        return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int i) { return ItemStack.EMPTY; }
}
