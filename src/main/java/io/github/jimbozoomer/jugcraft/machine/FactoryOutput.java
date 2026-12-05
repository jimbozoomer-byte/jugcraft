package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import local.peepo.CompanionFilters;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** A shortcut into the existing shared product filter. No parallel recipe lock or client-provided stacks.
 * Empty to single and single to empty only. A companion's multi-product list and stock rules stay in its editor.
 */
public final class FactoryOutput {
    private FactoryOutput() {}
    public static final Identifier EMPTY=Identifier.withDefaultNamespace("air");

    public record Request(int menu,int revision,Identifier product) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Jugcraft.id("line_filter"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of(
                (b,p)->{b.writeVarInt(p.menu); b.writeVarInt(p.revision); b.writeIdentifier(p.product);},
                b->new Request(b.readVarInt(),b.readVarInt(),b.readIdentifier()));
        public Type<Request> type(){return TYPE;}
    }

    public record State(int menu,int revision,Identifier product,boolean editable,String note) implements CustomPacketPayload {
        public static final Type<State> TYPE=new Type<>(Jugcraft.id("line_filter_state"));
        static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.of(
                (b,p)->{b.writeVarInt(p.menu); b.writeVarInt(p.revision); b.writeIdentifier(p.product);
                    b.writeBoolean(p.editable); b.writeUtf(p.note,256);},
                b->new State(b.readVarInt(),b.readVarInt(),b.readIdentifier(),b.readBoolean(),b.readUtf(256)));
        public Type<State> type(){return TYPE;}
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(State.TYPE,State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(p,ctx)->{
            var player=ctx.player();
            if(ServerPlayNetworking.canSend(player,State.TYPE))ServerPlayNetworking.send(player,handle(player,p));
        });
    }

    public static boolean supports(MachineKind k) {
        return k.isProcessor() && !k.isFluidProcessor() && (MachineRecipeTypes.single(k)!=null ||
                MachineRecipeTypes.multi(k)!=null || k==MachineKind.ELECTRIC_FURNACE);
    }

    public static State handle(ServerPlayer player,Request req) {
        var denied=new State(req.menu,-1,EMPTY,false,"Open an editable machine nearby.");
        if(!(player.containerMenu instanceof MachineMenu menu) || menu.containerId!=req.menu ||
                !supports(menu.kind()) || player.isSpectator() || !menu.stillValid(player))return denied;
        var m=menu.controller();
        if(m==null || m.isRemoved() || m.getLevel()!=player.level() || m.companionLocked() ||
                !Authority.mayChange(player.level(),player,m.getBlockPos()))return denied;
        var f=m.companionPort.filter();
        boolean managed=f.stock.enabled();
        for(int i=1;i<9;i++)managed|=!f.get(i).isEmpty();
        Identifier current=BuiltInRegistries.ITEM.getKey(f.get(0).getItem());
        if(managed)return new State(req.menu,f.revision(),current,false,"Multiple products or stock targets. Edit these in the companion filter.");
        String note="";
        if(req.revision>=0) {
            if(req.revision!=f.revision())note="The filter changed. Review the current setting.";
            else if(m.processingProgress()!=0 || f.stock.hasIncoming(m))note="Finish the active job and deliveries first.";
            else if(req.product.equals(current))note="Already selected.";
            else if(!current.equals(EMPTY) && !req.product.equals(EMPTY))note="Clear the previous output first.";
            else if(!BuiltInRegistries.ITEM.containsKey(req.product))note="Unknown product.";
            else {
                var stack=req.product.equals(EMPTY)?ItemStack.EMPTY:new ItemStack(BuiltInRegistries.ITEM.getValue(req.product));
                if(!CompanionFilters.set(m,0,stack))note="This machine cannot filter for that product.";
                else {
                    current=req.product;
                    note=current.equals(EMPTY)?"Automatic choice restored.":"Output filter set.";
                }
            }
        }
        return new State(req.menu,f.revision(),current,true,note);
    }
}
