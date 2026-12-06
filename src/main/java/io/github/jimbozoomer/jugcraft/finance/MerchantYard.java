package io.github.jimbozoomer.jugcraft.finance;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.PersonalWorkshops.Node;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Read-only local market. No claims, inventories, transactions or shop indexes of its own. */
public final class MerchantYard {
    private MerchantYard() {}
    private static final int RADIUS=64, LIMIT=64;

    public record Offer(BlockPos pos,net.minecraft.resources.Identifier icon,String goods,String price,String status) {}

    public record Board(List<Offer> offers,boolean limited) implements CustomPacketPayload {
        public static final Type<Board> TYPE=new Type<>(Jugcraft.id("merchant_yard"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Board> CODEC=StreamCodec.ofMember(Board::write,Board::read);
        @Override public Type<Board> type() { return TYPE; }

        private void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(limited);
            b.writeVarInt(offers.size());
            for(var line:offers) {
                var buf=b;
                buf.writeBlockPos(line.pos);
                buf.writeIdentifier(line.icon);
                buf.writeUtf(line.goods,80);
                buf.writeUtf(line.price,80);
                buf.writeUtf(line.status,16);
            }
        }

        private static Board read(RegistryFriendlyByteBuf b) {
            boolean limited=b.readBoolean();
            int n=b.readVarInt();
            if(n<0 || n>LIMIT) throw new IllegalArgumentException("Bad market list length");
            var lines=new ArrayList<Offer>(n);
            for(int i=0;i<n;i++) lines.add(new Offer(b.readBlockPos(),b.readIdentifier(),b.readUtf(80),b.readUtf(80),b.readUtf(16)));
            return new Board(List.copyOf(lines),limited);
        }
    }

    public static Board snapshot(ServerPlayer reader) {
        var level=reader.level();
        var center=reader.blockPosition();
        var found=new ArrayList<Offer>();
        var chunks=level.getChunkSource();
        for(int x=(center.getX()-RADIUS)>>4;x<=(center.getX()+RADIUS)>>4;x++) {
            for(int z=(center.getZ()-RADIUS)>>4;z<=(center.getZ()+RADIUS)>>4;z++) {
                var chunk=chunks.getChunkNow(x,z);
                if(chunk==null) continue;
                for(var entity:chunk.getBlockEntities().values()) {
                    if(!(entity instanceof Node shop) || center.distSqr(shop.getBlockPos())>RADIUS*RADIUS) continue;
                    var q=shop.quote(reader);
                    if(q!=null) found.add(new Offer(shop.getBlockPos(),shop.kind().equals("energy_vendor")
                        ? Jugcraft.id("jimta_energy_vendor") : BuiltInRegistries.ITEM.getKey(shop.offer.getItem()),q.offered(),q.price(),q.status()));
                }
            }
        }
        found.sort(Comparator.comparingDouble((Offer o)->center.distSqr(o.pos)).thenComparing(Offer::pos));
        return new Board(List.copyOf(found.subList(0,Math.min(LIMIT,found.size()))),found.size()>LIMIT);
    }

    private static int open(ServerPlayer player,boolean bell,BlockPos origin) {
        if(!RateGate.allow(player,"yard_browse",10)) return 0;
        if(bell) player.level().playSound(null,origin,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.5f,1.55f);
        ServerPlayNetworking.send(player,snapshot(player));
        return 1;
    }

    // Consume only an empty main-hand click, including on a neighbor's claim. Never fall
    // through to held items, placement, private inventories or the usual block interaction.
    static InteractionResult read(Player player,Level level,InteractionHand hand,BlockPos pos) {
        if(hand!=InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isShiftKeyDown()
                || !player.isAlive() || player.isSpectator()) return InteractionResult.PASS;
        var id=BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        boolean bell=id.equals(Jugcraft.id("yard_bell"));
        if(!bell && !id.equals(Jugcraft.id("yard_board"))) return InteractionResult.PASS;
        if(player instanceof ServerPlayer sp && player.isWithinBlockInteractionRange(pos,1)) open(sp,bell,pos);
        return InteractionResult.SUCCESS;
    }

    /** Rotate the north-facing stake (7,15) about the chunk center (7.5,7.5). */
    public static BlockPos stake(BlockPos at,Direction facing) {
        int x=at.getX()&~15,z=at.getZ()&~15;
        return switch(facing) {
            case EAST -> new BlockPos(x,at.getY(),z+7);
            case SOUTH -> new BlockPos(x+8,at.getY(),z);
            case WEST -> new BlockPos(x+15,at.getY(),z+8);
            default -> new BlockPos(x+7,at.getY(),z+15);
        };
    }

    private static int align(ServerPlayer p) {
        if(!RateGate.allow(p,"yard_stake",10)) return 0;
        var level=p.level();
        var facing=p.getDirection();
        var pos=stake(p.blockPosition(),facing);
        boolean overworld=level.dimension()==Level.OVERWORLD;
        boolean claimed=LandRegistry.isClaimed(level,pos);
        boolean reserved=overworld && LandRegistry.touchesTown(level,LandRegistry.keyOf(pos));
        boolean allowed=LandRegistry.mayBuild(p,level,pos);
        String land=!overworld ? "Outside Overworld land claims" : reserved ? "Reserved land. Pick a plot outside town and protected regions."
            : !claimed ? "Unclaimed. Check Exchange → Land before building."
            : "Claim of "+LandRegistry.ownerAt(level,pos)+(allowed?" • Claim permits building":" • No build access");
        p.sendSystemMessage(Component.literal(land).withStyle(allowed && !reserved && claimed ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        p.sendSystemMessage(Component.literal("On flat ground, face "+facing.getName()+" and use the printed plan at X "+pos.getX()+", Z "+pos.getZ()+". The stake sits one block above ground. Check the preview and local protections."));
        if(!reserved && allowed) {
            var start=pos.relative(facing);
            for(int i=0;i<3;i++) {
                var mark=i==0?pos:start.relative(i==1?facing.getClockWise():facing.getCounterClockWise(),7);
                level.sendParticles(p,net.minecraft.core.particles.ParticleTypes.END_ROD,true,false,
                    mark.getX()+.5,mark.getY()+.35,mark.getZ()+.5,i==0?12:4,.08,.3,.08,.001);
            }
        }
        return 1;
    }

    private static int guide(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("Merchant Yard  •  One shop per chunk").withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.literal("1. Pick land outside town in Exchange → Land. Each owner claims their own plot. Leave the center for a shared pavilion."));
        p.sendSystemMessage(Component.literal("2. Print a shop at the Blueprint Table. Stand in the plot facing away from the street and run /workshops stake. Place the plan there and supply the build."));
        p.sendSystemMessage(Component.literal("3. Install and stock a Barter Station or Energy Vendor in the counter gap. Set a price and publish. Use the Exchange for sales in Jugs."));
        p.sendSystemMessage(Component.literal("4. Use an empty hand on a service bell or offers board, or type /workshops browse. Visit the vendor to trade."));
        return 1;
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Board.TYPE,Board.CODEC);
        CommandRegistrationCallback.EVENT.register((d,a,e)->d.register(Commands.literal("workshops")
            .executes(c->guide(c.getSource().getPlayerOrException()))
            .then(Commands.literal("stake").executes(c->align(c.getSource().getPlayerOrException())))
            .then(Commands.literal("browse").executes(c->{
                var p=c.getSource().getPlayerOrException();
                return open(p,false,p.blockPosition());
            }))));
    }
}
