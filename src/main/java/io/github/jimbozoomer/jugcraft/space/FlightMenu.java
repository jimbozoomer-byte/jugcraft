package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** A shared chart with server-authoritative seats, route consent, fuel and cargo. */
public final class FlightMenu extends AbstractContainerMenu {
    public static final int WIDTH=306, HEIGHT=242, GO=3, ANCHOR=4, CANCEL=5;
    private final Lander ship;
    private final ContainerData data;
    private final Container cargo;
    private static final int FIELDS=12;

    public FlightMenu(int id, Inventory inventory) { this(id,inventory,null); }
    FlightMenu(int id, Inventory inventory, Lander ship) {
        super(Spaceflight.CHART,id);
        this.ship=ship;
        var p=inventory.player;
        cargo=ship==null ? new SimpleContainer(9) : ship.hold;
        for (int i=0;i<9;i++) {
            addSlot(new Slot(cargo,i,132+18*i,113) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return writable() && (getContainerSlot()!=0 || stack.is(Spaceflight.FUEL));
                }
                @Override public boolean mayPickup(Player who) { return writable(); }
                private boolean writable() {
                    return FlightMenu.this.ship==null ? captain() && !busy()
                            : p==ship.pilot() && !ship.underway() && stillValid(p);
                }
            });
        }
        addStandardInventorySlots(inventory,132,149);
        data=ship==null ? new SimpleContainerData(FIELDS) : new ContainerData() {
            public int getCount() { return FIELDS; }
            public void set(int i,int n) {}
            public int get(int i) {
                return switch(i) {
                    case 0 -> port(Port.at(ship.level()));
                    case 1 -> port(ship.target());
                    case 2 -> p==ship.pilot() ? 1 : 0;
                    case 3 -> ship.underway() ? ship.seconds()+1 : 0;
                    case 4 -> ship.check(ship.target()).ordinal();
                    case 5 -> air(ship.pilot());
                    case 6 -> air(ship.guest());
                    case 7 -> ship.ready() ? 1 : 0;
                    case 8 -> ship.getBlockY();
                    case 9 -> ship.approaching() ? 1 : 0;
                    case 10 -> Math.round(ship.getYRot())%360;
                    case 11 -> ship.revision();
                    default -> 0;
                };
            }
        };
        addDataSlots(data);
    }

    private static int port(Port port) { return port==null ? 0 : port.ordinal()+1; }
    private static int air(Player player) {
        if (player==null) return 0;
        if (player.isCreative()) return 1;
        return Suit.sealed(player) ? Suit.air(player.getItemBySlot(EquipmentSlot.CHEST))+3 : 2;
    }
    public Port current() { return data.get(0)==0 ? null : Port.values()[data.get(0)-1]; }
    public Port target() { return data.get(1)==0 ? null : Port.values()[data.get(1)-1]; }
    public boolean captain() { return data.get(2)!=0; }
    public boolean busy() { return data.get(3)>0; }
    public int countdown() { return data.get(3)-1; }
    public Lander.Check check() { return Lander.Check.values()[data.get(4)]; }
    public boolean ready() { return data.get(7)!=0; }
    public Lander.FuelPlan fuelPlan() { return Lander.FuelPlan.read(cargo,target()); }
    public int altitude() { return data.get(8); }
    public boolean approaching() { return data.get(9)!=0; }
    public int confirmAction() { return GO+16*(data.get(11)+1); }
    public int heading() { return Math.floorMod(data.get(10),360); }
    public String crew(boolean guest) {
        int value=data.get(guest ? 6 : 5);
        return switch(value) {
            case 0 -> "Empty";
            case 1 -> "Creative";
            case 2 -> "Unsealed";
            default -> Suit.clock(value-3)+" air";
        };
    }

    @Override public boolean stillValid(Player p) {
        return ship==null || p.isAlive() && !p.isSpectator() && ship.isAlive() && p.getVehicle()==ship;
    }

    @Override public boolean clickMenuButton(Player p,int action) {
        if (ship==null || !stillValid(p) || p.containerMenu!=this) return false;
        var destination=Port.fromButton(action);
        if (destination!=null) ship.select(p,destination);
        else if (action==CANCEL) ship.cancel(p);
        else if (action==confirmAction() && ship.pilot()==p) return ship.launch(p);
        else if (action==confirmAction()) ship.consent(p);
        else if (action==ANCHOR && ship.pilot()==p) {
            boolean placed=ship.anchor(p);
            p.sendSystemMessage(Component.literal(placed ? "Foundation placed below the ship. Extend it into a station."
                    : "Hover above empty space with orbital hull in cargo to place a foundation."));
        } else return false;
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player p,int i) {
        if (!stillValid(p) || i<0 || i>=slots.size() || ship==null || ship.pilot()!=p || ship.underway()) return ItemStack.EMPTY;
        var slot=getSlot(i);
        if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        var stack=slot.getItem();
        var original=stack.copy();
        boolean moved=i<9 ? moveItemStackTo(stack,9,slots.size(),true)
                : stack.is(Spaceflight.CARD) && !getSlot(BerthCard.SLOT).hasItem()
                        ? moveItemStackTo(stack,BerthCard.SLOT,BerthCard.SLOT+1,false)
                : stack.is(Spaceflight.FUEL) && moveItemStackTo(stack,0,1,false) || moveItemStackTo(stack,1,9,false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(p,stack);
        return original;
    }
}
