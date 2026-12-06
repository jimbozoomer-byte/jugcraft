package io.github.jimbozoomer.jugcraft.train;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;

/** A reusable layout tool. Only vacant, supported cells are filled. Existing matching pieces can be repaired. */
public final class RailBender extends Item {
    public static SweepingRail RAIL;
    public static java.util.function.Consumer<BlockPos> preview=p->{};
    public RailBender(Properties p) { super(p.stacksTo(1)); }
    public record Lay(BlockPos first,Direction direction,boolean right,boolean large) implements CustomPacketPayload {
        public static final Type<Lay> TYPE=new Type<>(Jugcraft.id("lay_rail_curve"));
        private static final Codec<Lay> CODEC=RecordCodecBuilder.create(i->i.group(
                BlockPos.CODEC.fieldOf("first").forGetter(Lay::first),Direction.CODEC.fieldOf("direction").forGetter(Lay::direction),
                Codec.BOOL.fieldOf("right").forGetter(Lay::right),Codec.BOOL.fieldOf("large").forGetter(Lay::large)).apply(i,Lay::new));
        public static final StreamCodec<RegistryFriendlyByteBuf,Lay> STREAM=ByteBufCodecs.fromCodecWithRegistries(CODEC);
        @Override public Type<Lay> type() { return TYPE; }
    }
    static void register() {
        ResourceKey<Block> key=ResourceKey.create(Registries.BLOCK,Jugcraft.id("sweeping_rail"));
        RAIL=Registry.register(BuiltInRegistries.BLOCK,key,new SweepingRail(BlockBehaviour.Properties.ofFullCopy(Blocks.RAIL)
                .setId(key).noOcclusion().pushReaction(PushReaction.POPPED)));
        PayloadTypeRegistry.serverboundPlay().register(Lay.TYPE,Lay.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Lay.TYPE,(request,context)->{
            ServerPlayer p=context.player();
            if(!RateGate.allow(p,"rail_bender",5))return;
            p.sendOverlayMessage(Component.literal(lay(p,request)));
        });
    }
    @Override public InteractionResult useOn(UseOnContext c) {
        BlockPos pos=c.getClickedPos();
        if(!c.getLevel().getBlockState(pos).is(RAIL)) {
            if(c.getClickedFace()!=Direction.UP)return InteractionResult.FAIL;
            pos=pos.above();
        }
        if(c.getLevel().isClientSide())preview.accept(pos.immutable());
        return InteractionResult.SUCCESS;
    }
    public static int rails(Player p) {
        int n=p.getOffhandItem().is(Items.RAIL)?p.getOffhandItem().getCount():0;
        for(var stack:p.getInventory().getNonEquipmentItems())if(stack.is(Items.RAIL))n+=stack.getCount();
        return n;
    }
    private static void pay(Player p,int count) {
        for(var stack:p.getInventory().getNonEquipmentItems())if(stack.is(Items.RAIL)) {
            int n=Math.min(count,stack.getCount());
            stack.shrink(n);count-=n;
            if(count==0)break;
        }
        if(count>0)p.getOffhandItem().shrink(count);
        p.getInventory().setChanged();
    }
    /** The preview is advisory. Repeat every check on the server when the player commits. */
    public static String obstruction(Level l,BlockPos pos,BlockState wanted) {
        if(!l.isInWorldBounds(pos)||!l.getWorldBorder().isWithinBounds(pos)||!l.hasChunkAt(pos))return "Outside building area";
        var old=l.getBlockState(pos);
        if(!old.isAir()&&old!=wanted)return "Space occupied";
        if(!wanted.canSurvive(l,pos))return "Needs a solid base";
        return "";
    }
    public static String lay(ServerPlayer p,Lay request) {
        ServerLevel l=p.level();
        if(!p.isAlive()||p.isSpectator()||!p.getAbilities().mayBuild||!request.direction.getAxis().isHorizontal()
                ||!(p.getMainHandItem().getItem() instanceof RailBender || p.getOffhandItem().getItem() instanceof RailBender))
            return "Hold the Rail Bender in a building mode.";
        if(!(p.pick(p.blockInteractionRange(),1,false) instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)
            return "Aim at the start again.";
        BlockPos base=hit.getBlockPos();
        if(l.getBlockState(base).is(RAIL)) {
            if(!base.equals(request.first))return "Aim at the first rail again.";
        } else if(hit.getDirection()!=Direction.UP || !base.above().equals(request.first))return "Aim at the first support again.";
        var plan=RAIL.layout(request.first,request.direction,request.right,request.large);
        Map<BlockPos,BlockState> fresh=new LinkedHashMap<>();
        for(var e:plan.entrySet()) {
            var pos=e.getKey();
            String issue=obstruction(l,pos,e.getValue());
            if(!issue.isEmpty())return issue+" at "+pos.toShortString();
            if(l.getBlockState(pos)==e.getValue())continue;
            if(!l.hasChunksAt(pos.offset(-1,0,-1),pos.offset(1,0,1))||!Authority.mayChange(l,p,pos))return "Cannot build at "+pos.toShortString();
            fresh.put(pos,e.getValue());
        }
        if(fresh.isEmpty())return "That curve is already complete.";
        if(!p.isCreative() && rails(p)<fresh.size())return "Bring "+fresh.size()+" ordinary rails.";
        // Delay neighbor notifications and payment until every segment exists. Keep both approaches untouched.
        var placed=new ArrayList<BlockPos>();
        for(var e:fresh.entrySet()) {
            var pos=e.getKey();
            if(!l.getBlockState(pos).isAir()||!l.setBlock(pos,e.getValue(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE)) {
                for(var done:placed)if(l.getBlockState(done)==fresh.get(done))
                    l.setBlock(done,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
                return "The track bed changed. Check the curve again.";
            }
            placed.add(pos);
        }
        if(!p.isCreative())pay(p,placed.size());
        for(var pos:placed)l.updateNeighborsAt(pos,RAIL);
        return "Laid "+placed.size()+" rails. Continue straight from both ends.";
    }
}
