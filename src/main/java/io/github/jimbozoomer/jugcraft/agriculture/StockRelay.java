package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;

/** A two-limit switch. Reads the mill meter's public signal, never the store behind it.
 * A missing sensor is distinct from an empty tank. Output is only on the arrow side. */
public final class StockRelay extends FacingDecorationBlock implements EntityBlock {
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    public static final IntegerProperty DIAL=IntegerProperty.create("reading",0,16);
    public static StockRelay BLOCK;
    public static BlockEntityType<Node> TYPE;
    public static MenuType<Menu> MENU;

    public static void register(StockRelay block) {
        BLOCK=block;
        var id=Jugcraft.id("stock_relay");
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id,FabricBlockEntityTypeBuilder.create(Node::new,block).build());
        MENU=Registry.register(BuiltInRegistries.MENU,id,new MenuType<>((n,inv)->new Menu(n,null),FeatureFlags.DEFAULT_FLAGS));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out->out.accept(block));
    }
    public StockRelay(Properties p) {
        super(p.lightLevel(s->s.getValue(LIT)?7:0),new double[][]{{1,0,1,15,3,15},{2,3,2,14,11,14},{4,11,4,12,14,12}});
        registerDefaultState(defaultBlockState().setValue(DIAL,0).setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);b.add(LIT,DIAL);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Node(pos,s);}
    @Override protected boolean isSignalSource(BlockState s){return true;}
    @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos pos,Direction side) {
        return s.getValue(LIT) && side==s.getValue(FACING).getOpposite()?15:0;
    }
    @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
        if(!l.isClientSide() && (!old.is(this) || old.getValue(FACING)!=s.getValue(FACING)))l.scheduleTick(pos,this,1);
    }
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos pos,Block changed,Orientation o,boolean moved) {
        if(!l.isClientSide())l.scheduleTick(pos,this,1);
    }
    private static int input(ServerLevel l,BlockPos rear,Direction front) {
        if(!l.hasChunkAt(rear))return -1;
        var s=l.getBlockState(rear);
        if(s.getBlock() instanceof MillFittings.Meter)
            return s.getValue(FACING)==front?MillFittings.Meter.reading(s):-1;
        if(s.is(Blocks.REDSTONE_WIRE))return s.getValue(BlockStateProperties.POWER);
        if(s.getBlock() instanceof DiodeBlock && s.getValue(HorizontalDirectionalBlock.FACING)!=front.getOpposite())return -1;
        if(s.isSignalSource())return Math.clamp(l.getSignal(rear,front.getOpposite()),0,15);
        return -1;
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
        if(!(l.getBlockEntity(pos) instanceof Node n))return;
        var front=s.getValue(FACING);
        var rear=pos.relative(front.getOpposite());
        int value=input(l,rear,front);
        boolean next=n.settings.power(value,s.getValue(LIT));
        var updated=s.setValue(DIAL,value+1).setValue(LIT,next);
        if(updated!=s)l.setBlockAndUpdate(pos,updated);
        // A chunk next door can disappear and return without a neighbor event.
        if((pos.getX()>>4)!=(rear.getX()>>4) || (pos.getZ()>>4)!=(rear.getZ()>>4))l.scheduleTick(pos,this,20);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
        if(player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Node n && n.access(p))
            p.openMenu(new SimpleMenuProvider((id,inv,who)->new Menu(id,n),getName()));
        return InteractionResult.SUCCESS;
    }

    public record Setting(int low,int high,boolean fill) {
        public static final Setting DEFAULT=new Setting(3,12,true);
        public Setting {
            if(low<0 || high>15 || low>=high)throw new IllegalArgumentException("Invalid relay limits");
        }
        public boolean power(int value,boolean previous) {
            if(value<0)return false;
            if(value<=low)return fill;
            if(value>=high)return !fill;
            return previous;
        }
        public Setting edit(int button) {
            return switch(button) {
                case 0 -> low>0?new Setting(low-1,high,fill):this;
                case 1 -> low+1<high?new Setting(low+1,high,fill):this;
                case 2 -> high-1>low?new Setting(low,high-1,fill):this;
                case 3 -> high<15?new Setting(low,high+1,fill):this;
                case 4 -> new Setting(low,high,!fill);
                case 5 -> new Setting(0,5,fill);
                case 6 -> new Setting(3,12,fill);
                case 7 -> new Setting(10,15,fill);
                default -> this;
            };
        }
    }
    public static final class Node extends BlockEntity {
        private Setting settings=Setting.DEFAULT;
        private Node(BlockPos p,BlockState s){super(TYPE,p,s);}
        private boolean access(ServerPlayer p) {
            return !isRemoved() && level==p.level() && p.isAlive() && !p.isSpectator() && p.mayBuild()
                    && !Authority.isStandIn(p) && p.isWithinBlockInteractionRange(worldPosition,0)
                    && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition)==this
                    && Authority.mayChange(level,p,worldPosition);
        }
        @Override protected void saveAdditional(ValueOutput o) {
            super.saveAdditional(o);
            o.putInt("lower_limit",settings.low);
            o.putInt("upper_limit",settings.high);
            o.putBoolean("power_low",settings.fill);
        }
        @Override protected void loadAdditional(ValueInput i) {
            super.loadAdditional(i);
            int low=Math.clamp(i.getIntOr("lower_limit",3),0,14);
            settings=new Setting(low,Math.clamp(i.getIntOr("upper_limit",12),low+1,15),i.getBooleanOr("power_low",true));
        }
    }

    public static final class Menu extends AbstractContainerMenu {
        private final Node node;
        private final DataSlot settings=DataSlot.standalone(),state=DataSlot.standalone();
        private Menu(int id,Node node) {
            super(MENU,id);this.node=node;
            addDataSlot(settings);addDataSlot(state);sample();
        }
        private void sample() {
            if(node==null)return;
            var s=node.getBlockState();
            var a=node.settings;
            settings.set(a.low|(a.high<<4)|(a.fill?256:0));
            state.set(s.getValue(DIAL)|(s.getValue(LIT)?32:0)|(s.getValue(FACING).ordinal()<<6));
        }
        public Setting settings(){
            int a=settings.get();
            return (a&15)<((a>>4)&15)?new Setting(a&15,(a>>4)&15,(a&256)!=0):Setting.DEFAULT;
        }
        public int input(){return (state.get()&31)-1;}
        public boolean on(){return (state.get()&32)!=0;}
        public Direction front(){return Direction.values()[Math.clamp(state.get()>>6,0,5)];}
        @Override public void broadcastChanges(){sample();super.broadcastChanges();}
        @Override public boolean stillValid(Player p){return node==null || p instanceof ServerPlayer sp && node.access(sp);}
        @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
        @Override public boolean clickMenuButton(Player p,int id) {
            if(node==null || !(p instanceof ServerPlayer sp) || p.containerMenu!=this || !stillValid(p))return false;
            var changed=node.settings.edit(id);
            if(changed.equals(node.settings) || !RateGate.allow(sp,"stock_relay",1))return false;
            node.settings=changed;node.setChanged();
            sp.level().scheduleTick(node.getBlockPos(),BLOCK,1);
            broadcastChanges();
            return true;
        }
    }
}
