package io.github.jimbozoomer.jugcraft.concordance.assay;

import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.equivalence.Assay;
import io.github.jimbozoomer.jugcraft.concordance.equivalence.Material;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Two real transaction slots and 12 read-only, server-synchronized learned patterns. */
public final class AlchemyPatternMenu extends AbstractContainerMenu {
    public static final int GHOST_START=38, PAGE_SIZE=12;
    private final Player owner;
    private final BooleanSupplier access;
    private final ItemStack eye;
    private final SimpleContainer real=new SimpleContainer(2),ghost=new SimpleContainer(PAGE_SIZE);
    private static final int QUOTES=35, QUOTE_SIZE=14;
    private final SimpleContainerData data=new SimpleContainerData(QUOTES+PAGE_SIZE*QUOTE_SIZE);
    private final ItemStack[] quotedInventory=new ItemStack[GHOST_START];
    private long quotedBalance=-1;
    private int transfers,transferTick;
    private String query="",selected="";
    private int page, batch=1;
    private boolean favorites;
    private List<String> cachedIds=List.of(),lastKnown=List.of(),lastFavorites=List.of();
    private Object lastCatalogue;
    private String lastQuery;
    private boolean lastFilter;
    private int lastPage=-1;
    private long lastPolicyRevision=-1;
    public AlchemyPatternMenu(int id,Inventory inv){this(id,inv,()->true,ItemStack.EMPTY);}
    public AlchemyPatternMenu(int id,Inventory inv,BooleanSupplier access,ItemStack eye){
        super(AlchemyPatterns.MENU,id);owner=inv.player;this.access=access;this.eye=eye;
        if(!eye.isEmpty())selected=eye.getOrDefault(AlchemyPatterns.TARGET,"");
        addSlot(new Slot(real,0,29,51){@Override public boolean isActive(){return !eye();}@Override public boolean mayPlace(ItemStack s){return !eye();}});
        addSlot(new Slot(real,1,239,92){@Override public boolean isActive(){return !eye();}@Override public boolean mayPlace(ItemStack s){return false;}});
        addStandardInventorySlots(inv,12,132);
        for(int i=0;i<PAGE_SIZE;i++)addSlot(new Slot(ghost,i,patternX(i),patternY(i)){
            @Override public boolean mayPlace(ItemStack s){return false;}
            @Override public boolean mayPickup(Player p){return false;}
        });
        addDataSlots(data);refresh();
    }
    public static int patternX(int i){return 239+(int)Math.round(42*Math.cos(i*Math.PI/6));}
    public static int patternY(int i){return 92+(int)Math.round(42*Math.sin(i*Math.PI/6));}
    public void search(String s){query=s.substring(0,Math.min(48,s.length())).toLowerCase(Locale.ROOT);page=0;broadcastChanges();}
    private ItemStack target(){var id=Identifier.tryParse(selected);return id==null?ItemStack.EMPTY:new ItemStack(BuiltInRegistries.ITEM.getValue(id));}
    public int page(){return data.get(0);} public int pages(){return Math.max(1,data.get(1));}
    public boolean eye(){return data.get(2)!=0;} public boolean favorites(){return data.get(3)!=0;}
    public long price(){return (data.get(4)&65535L)|((data.get(5)&65535L)<<16);}
    public long balance(){return (data.get(6)&65535L)|((data.get(7)&65535L)<<16);}
    public boolean canMake(){return (data.get(8)&1)!=0;} public boolean isFavorite(){return (data.get(8)&2)!=0;}
    public ItemStack selection(){return new ItemStack(BuiltInRegistries.ITEM.byId((data.get(9)&65535)|((data.get(34)&65535)<<16)));}
    private long number(int i){return (data.get(i)&65535L)|((data.get(i+1)&65535L)<<16);}
    private void put(int i,long n){data.set(i,(int)n&65535);data.set(i+1,(int)(n>>>16));}
    private void putWide(int low,int high,long n){put(low,n);put(high,n>>>32);}
    private long wide(int low,int high){return number(low)|(number(high)<<32);}
    public long gain(){return wide(11,21);} public long stars(){return number(13);}
    public int area(){return Math.clamp(data.get(20),1,5);}
    public int inputStatus(){return data.get(10);}
    public int batchCount(){return data.get(15);}
    public int batch(){return data.get(16);} public long batchCost(){return wide(17,23);} public int formStatus(){return data.get(19);}
    public boolean canDissolve(){return !eye()&&inputStatus()==0;}
    // Menu data travels in signed 16-bit fields. Preserve the complete numerator, denominator
    // and rounded batch cost rather than multiplying a rounded single-item display price.
    private static int quote(int slot){
        if(slot<GHOST_START||slot>=GHOST_START+PAGE_SIZE)throw new IllegalArgumentException("Not a ring slot");
        return QUOTES+(slot-GHOST_START)*QUOTE_SIZE;
    }
    public long unitNumerator(int slot){int i=quote(slot);return wide(i,i+2);}
    public long unitDenominator(int slot){int i=quote(slot);return Math.max(1,wide(i+4,i+6));}
    public int directRoom(int slot){return data.get(quote(slot)+8);}
    public int directCount(int slot){return data.get(quote(slot)+9);}
    public long directCost(int slot){int i=quote(slot);return wide(i+10,i+12);}

    private int inventoryRoom(ItemStack sample){
        int limit=Math.min(Assay.MAX_BATCH,sample.getMaxStackSize()),room=0;
        for(int i=2;i<GHOST_START&&room<limit;i++){
            var slot=slots.get(i);
            var existing=slot.getItem();
            if(slot.mayPlace(sample)&&(existing.isEmpty()||ItemStack.isSameItemSameComponents(existing,sample)))
                room+=Math.max(0,slot.getMaxStackSize(sample)-existing.getCount());
        }
        return Math.min(limit,room);
    }
    private static int affordable(Material material,int limit,long available){
        if(limit<=0||available<=0||material.value().numerator()<=0)return 0;
        if(Assay.form(material,limit)<=available)return limit;
        int low=0,high=limit-1;
        while(low<high){
            int middle=(low+high+1)/2;
            if(Assay.form(material,middle)<=available)low=middle;
            else high=middle-1;
        }
        return low;
    }
    private void updateQuotes(boolean pageChanged,long available){
        // Inventory counts can change in place without incrementing Inventory's change counter.
        // Compare the visible slots cheaply before doing any exact arithmetic or policy work.
        boolean changed=pageChanged||available!=quotedBalance;
        for(int i=2;i<GHOST_START;i++){
            ItemStack current=slots.get(i).getItem();
            if(quotedInventory[i]==null||!ItemStack.matches(current,quotedInventory[i])){
                quotedInventory[i]=current.copy();
                changed=true;
            }
        }
        if(!changed)return;
        quotedBalance=available;
        for(int i=0;i<PAGE_SIZE;i++){
            var sample=ghost.getItem(i);
            var material=AlchemicalWorkshopBlockEntity.material(sample);
            int base=quote(GHOST_START+i);
            int room=material==null||!eye.isEmpty()?0:inventoryRoom(sample);
            int n=material==null?0:affordable(material,room,available);
            putWide(base,base+2,material==null?0:material.value().numerator());
            putWide(base+4,base+6,material==null?1:material.value().denominator());
            data.set(base+8,room);data.set(base+9,n);
            putWide(base+10,base+12,n==0?0:Assay.form(material,n));
        }
    }

    private enum Result { NONE, IN, OUT, CHANGED, ROOM, FUNDS, PROTECTED, FULL, SMALL, BUSY, NO_PAYOUT }
    public int receiptSerial(){return data.get(25)&65535;}
    public boolean receiptError(){return data.get(26)>Result.OUT.ordinal();}
    public Component receipt(){
        int code=data.get(26);
        if(code<=0||code>=Result.values().length)return Component.empty();
        String key = switch (Result.values()[code]) {
            case NONE -> throw new IllegalStateException("No receipt");
            case IN -> "screen.jugcraft.pattern.receipt_in";
            case OUT -> "screen.jugcraft.pattern.receipt_out";
            case CHANGED -> "screen.jugcraft.pattern.receipt_changed";
            case ROOM -> "screen.jugcraft.pattern.receipt_room";
            case FUNDS -> "screen.jugcraft.pattern.receipt_funds";
            case PROTECTED -> "screen.jugcraft.pattern.receipt_protected";
            case FULL -> "screen.jugcraft.pattern.receipt_full";
            case SMALL -> "screen.jugcraft.pattern.receipt_small";
            case NO_PAYOUT -> "screen.jugcraft.pattern.input_4";
            case BUSY -> "screen.jugcraft.pattern.receipt_busy";
        };
        if(receiptError())return Component.translatable(key);
        var stack=new ItemStack(BuiltInRegistries.ITEM.byId((int)number(27)));
        return Component.translatable(key,data.get(29),stack.getHoverName(),String.format("%,d",wide(30,32)));
    }
    private void report(Result result,ItemStack stack,int count,long amount){
        data.set(26,result.ordinal());
        put(27,BuiltInRegistries.ITEM.getId(stack.getItem()));
        data.set(29,count);putWide(30,32,amount);
        data.set(25,(receiptSerial()+1)&65535);
    }
    private void report(Result error){report(error,ItemStack.EMPTY,0,0);}

    /** Called for explicit one-click actions. No client-side item movement or predicted debit. */
    public AlchemyPatterns.Transfer transfer(int slot){return request(slot,false);}
    public AlchemyPatterns.Transfer select(int slot){return request(slot,true);}
    private AlchemyPatterns.Transfer request(int slot,boolean select){
        var sample=slots.get(slot).getItem();
        // A patched stack is never eligible. Avoid sending arbitrary components or consuming
        // a replacement plain item if a protected stack changes before this request arrives.
        boolean plain=!sample.isEmpty()&&ItemStack.isSameItemSameComponents(sample,new ItemStack(sample.getItem()));
        return new AlchemyPatterns.Transfer(containerId,slot,BuiltInRegistries.ITEM.getId(sample.getItem()),plain?sample.getCount():0,select);
    }
    public void transfer(ServerPlayer p,AlchemyPatterns.Transfer request){
        int index=request.slot();
        if(request.menu()!=containerId||p.containerMenu!=this||!stillValid(p)
                ||index<0||index==1||index>=slots.size())return;
        if(request.select()?index<GHOST_START:!eye.isEmpty())return;
        // Allow a burst of distinct clicks delivered together under lag. Bound work per menu per tick.
        int tick=p.level().getServer().getTickCount();
        if(tick!=transferTick){transferTick=tick;transfers=0;}
        if(++transfers>32){
            if(transfers==33){report(Result.BUSY);super.broadcastChanges();}
            return;
        }
        refresh();
        var slot=slots.get(index);
        var sample=slot.getItem();
        if(request.count()==0)report(Result.PROTECTED);
        else if(sample.isEmpty()||request.count()!=sample.getCount()
                ||request.item()!=BuiltInRegistries.ITEM.getId(sample.getItem()))report(Result.CHANGED);
        else if(request.select())selected=BuiltInRegistries.ITEM.getKey(sample.getItem()).toString();
        else if(index>=GHOST_START)withdraw(p,index,sample);
        else dissolve(p,slot,index!=0);
        broadcastChanges();
    }

    private static int inputReason(ItemStack stack,Material material,long gain,long wallet){
        if(stack.isEmpty())return 1;
        if(material==null||!material.dissolvable())return 2;
        if(gain==0&&!material.formable())return 4;
        return gain>Assay.MAX_BALANCE-wallet?3:0;
    }
    private void dissolve(ServerPlayer p,Slot slot,boolean quick){
        var stack=slot.getItem();
        var material=AlchemicalWorkshopBlockEntity.material(stack);
        long gain=material==null?0:Assay.dissolve(material,Math.min(Assay.MAX_BATCH,stack.getCount()));
        int reason=inputReason(stack,material,gain,Assaying.balance(p));
        if(reason==3){report(Result.FULL);return;}
        if(reason==4){report(Result.NO_PAYOUT);return;}
        if(reason!=0||!slot.mayPickup(p)||quick&&(stack.getItem()==AlchemicalGear.STONE
                ||stack.getItem()==AlchemyStorage.ITEMS.get("transmutation_tablet"))){
            report(Result.PROTECTED);return;
        }
        // A deliberately staged fractional specimen may teach a pattern even at zero payout.
        // Never silently burn such a stack while rapidly clearing inventory.
        if(quick&&gain==0){report(Result.SMALL);return;}
        var specimen=stack.copy();
        long credited=Assaying.dissolve(p,stack,material,false);
        int used=specimen.getCount()-stack.getCount();
        if(used<=0){report(Result.FULL);return;}
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if(AlchemyPatterns.learn(p,specimen))selected=BuiltInRegistries.ITEM.getKey(specimen.getItem()).toString();
        report(Result.IN,specimen,used,credited);
    }
    private void withdraw(ServerPlayer p,int index,ItemStack sample){
        String id=BuiltInRegistries.ITEM.getKey(sample.getItem()).toString();
        var material=AlchemicalWorkshopBlockEntity.material(sample);
        if(material==null||!allowed(sample)||!AlchemyPatterns.known(p).contains(id)){
            report(Result.CHANGED);return;
        }
        // refresh() computed these quotes against the live inventory, catalogue and wallet
        // on this server thread. The client never supplies the price, quantity or output.
        int count=directCount(index);
        if(directRoom(index)==0){report(Result.ROOM);return;}
        long cost=directCost(index);
        if(count==0||cost<=0||!AlchemyPower.pay(p,cost)){report(Result.FUNDS);return;}
        var remaining=sample.copyWithCount(count);
        moveItemStackTo(remaining,2,GHOST_START,false);
        int delivered=count-remaining.getCount();
        long paid=Assay.form(material,delivered);
        if(paid<cost)AlchemyPower.refund(p,cost-paid);
        if(delivered==0){report(Result.ROOM);return;}
        report(Result.OUT,sample,delivered,paid);
    }

    private int quantity(ServerPlayer p){
        var m=AlchemicalWorkshopBlockEntity.material(target());if(m==null)return 0;
        var out=real.getItem(1);int room=out.isEmpty()?target().getMaxStackSize():ItemStack.isSameItemSameComponents(out,target())?out.getMaxStackSize()-out.getCount():0;
        int n=Math.min(room,batch==0?64:batch);
        return batch==0?affordable(m,n,AlchemyPower.available(p)):n;
    }
    private boolean allowed(ItemStack stack){
        var m=AlchemicalWorkshopBlockEntity.material(stack);
        return m!=null&&m.formable()&&TabletOutputs.allowed(stack)&&(eye.isEmpty()||AlchemyPatterns.building(stack));
    }
    private void refresh(){
        if(!(owner instanceof ServerPlayer p))return;
        var known=AlchemyPatterns.known(p);var starred=AlchemyPatterns.favorites(p);var catalogue=Assaying.catalog();
        long policyRevision=TabletOutputs.revision();
        boolean rebuild=policyRevision!=lastPolicyRevision||known!=lastKnown||starred!=lastFavorites||catalogue!=lastCatalogue||!query.equals(lastQuery)||favorites!=lastFilter;
        if(rebuild){cachedIds=known.stream().filter(id->{
            var key=Identifier.tryParse(id);if(key==null)return false;
            var stack=new ItemStack(BuiltInRegistries.ITEM.getValue(key));
            return allowed(stack)&&(!favorites||AlchemyPatterns.favorites(p).contains(id))
                    &&(id.contains(query)||stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
        }).sorted().toList();lastKnown=known;lastFavorites=starred;lastCatalogue=catalogue;lastQuery=query;lastFilter=favorites;}
        lastPolicyRevision=policyRevision;
        var ids=cachedIds;
        int pages=Math.max(1,(ids.size()+PAGE_SIZE-1)/PAGE_SIZE);page=Math.clamp(page,0,pages-1);
        boolean pageChanged=rebuild||lastPage!=page;
        if(pageChanged)for(int i=0;i<PAGE_SIZE;i++)ghost.setItem(i,page*PAGE_SIZE+i<ids.size()?new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(ids.get(page*PAGE_SIZE+i)))):ItemStack.EMPTY);
        lastPage=page;
        var stack=target();var m=AlchemicalWorkshopBlockEntity.material(stack);
        long cost=m!=null&&allowed(stack)?Assay.form(m,1):0;
        var out=real.getItem(1);
        boolean valid=stillValid(p)&&AlchemyPatterns.known(p).contains(selected)&&cost>0;
        boolean fits=out.isEmpty()||ItemStack.isSameItemSameComponents(out,stack)&&out.getCount()<out.getMaxStackSize();
        data.set(0,page);data.set(1,pages);data.set(2,eye.isEmpty()?0:1);data.set(3,favorites?1:0);
        data.set(4,(int)cost&65535);data.set(5,(int)(cost>>>16));long balance=AlchemyPower.available(p);
        data.set(6,(int)balance&65535);data.set(7,(int)(balance>>>16));
        updateQuotes(pageChanged,balance);
        int itemId=BuiltInRegistries.ITEM.getId(stack.getItem());
        data.set(9,itemId&65535);data.set(34,itemId>>>16);
        var input=real.getItem(0);var inputMaterial=AlchemicalWorkshopBlockEntity.material(input);
        long gain=inputMaterial==null?0:Assay.dissolve(inputMaterial,Math.min(64,input.getCount()));
        int reason=inputReason(input,inputMaterial,gain,Assaying.balance(p));
        data.set(20,eye.getOrDefault(AlchemyPatterns.AREA,3));
        data.set(10,reason);putWide(11,21,gain);put(13,balance-Assaying.balance(p));data.set(16,batch);
        int n=quantity(p);data.set(15,n);long total=m==null?0:Assay.form(m,n);putWide(17,23,total);
        int state=!valid?1:!fits?3:n<=0||total>balance?2:0;data.set(19,state);
        data.set(8,((valid&&(!eye.isEmpty()||state==0))?1:0)|(AlchemyPatterns.favorites(p).contains(selected)?2:0));
    }
    @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player player,int action){
        if(player!=owner||!(player instanceof ServerPlayer p)||!stillValid(p)||action<0||action>10||!RateGate.allow(p,"alchemy_patterns",2))return false;
        refresh();
        switch(action){
            case 0->{if(canDissolve())dissolve(p,slots.get(0),false);}
            case 1->{if(canMake()){
                if(!eye.isEmpty()){eye.set(AlchemyPatterns.TARGET,selected);p.getInventory().setChanged();}
                else {int n=quantity(p);var material=AlchemicalWorkshopBlockEntity.material(target());
                    if(n>0&&material!=null&&AlchemyPower.pay(p,Assay.form(material,n))){var out=real.getItem(1);if(out.isEmpty())real.setItem(1,target().copyWithCount(n));else out.grow(n);}}
            }}
            case 2->page--;
            case 3->page++;
            case 4->{AlchemyPatterns.favorite(p,selected);}
            case 5->{favorites=!favorites;page=0;}
            case 6->batch=1;
            case 7->batch=16;
            case 8->batch=64;
            case 9->batch=0;
            case 10->{if(!eye.isEmpty()){int size=eye.getOrDefault(AlchemyPatterns.AREA,3);eye.set(AlchemyPatterns.AREA,size>=5?1:size+2);p.getInventory().setChanged();}}
        }
        broadcastChanges();return true;
    }
    @Override public void clicked(int slot,int button,ContainerInput input,Player player){
        if(!stillValid(player))return;
        if(slot>=GHOST_START&&slot<GHOST_START+PAGE_SIZE){
            if(player instanceof ServerPlayer p&&input==ContainerInput.PICKUP&&RateGate.allow(p,"alchemy_pattern_select",1)){
                var s=ghost.getItem(slot-GHOST_START);if(!s.isEmpty()){selected=BuiltInRegistries.ITEM.getKey(s.getItem()).toString();broadcastChanges();}
            }return;
        }
        super.clicked(slot,button,input,player);
    }
    @Override public boolean stillValid(Player p){return p==owner&&(!(p instanceof ServerPlayer s)||AlchemicalGear.ready(s)&&access.getAsBoolean());}
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=GHOST_START)return ItemStack.EMPTY;
        var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var s=slot.getItem();var copy=s.copy();
        if(index<2){if(!moveItemStackTo(s,2,GHOST_START,true))return ItemStack.EMPTY;}
        else if(!moveItemStackTo(s,0,1,false))return ItemStack.EMPTY;
        if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();return copy;
    }
    @Override public void removed(Player p){
        super.removed(p);
        if(p instanceof ServerPlayer){
            clearContainer(p,real);
            // A client may have closed this window before its final transfer packets arrive.
            // Vanilla copies our sent slot snapshots to menu zero and would skip those slots.
            // Send the authoritative inventory once, after returning any staged items.
            p.inventoryMenu.sendAllDataToRemote();
        }
    }
}
