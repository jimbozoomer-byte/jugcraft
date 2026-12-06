package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.MarketDirectory;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Tabletop lessons. No block entities, polling, inventories or saved reader state. */
public final class MarketStudies {
    private MarketStudies() {}

    public record Read(String subject) implements CustomPacketPayload {
        public static final Type<Read> TYPE=new Type<>(Jugcraft.id("read_market_study"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Read> CODEC=StreamCodec.of(
            (b,r)->b.writeUtf(r.subject,16), b->new Read(b.readUtf(16)));
        @Override public Type<Read> type() { return TYPE; }
    }

    private static String bookId(String subject) {
        return switch (subject) {
            case "bakery" -> "baker_book";
            case "guards" -> "watch_book";
            case "styx" -> "garden_book";
            case "workshop" -> "power_book";
            default -> throw new IllegalArgumentException(subject);
        };
    }

    public static ItemStack book(String subject) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("market_"+bookId(subject))));
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Read.TYPE,Read.CODEC);
        study("directory","",0, .5,0,1.8,15.5,12,14.5);
        for (String subject:new String[]{"bakery","guards","styx","workshop"}) {
            study(bookId(subject),subject,0,1,0,2.8,15,2.5,15.5);
        }
        study("flour_scale","bakery",0,1,0,3,15,13,13);
        study("seed_tray","bakery",0,.5,0,3,15.5,12,13);
        study("windmill","bakery",0,1.5,0,2.5,14.5,15.3,13.5);
        study("gatehouse","guards",0,.5,0,3,15.5,15,13);
        study("compass","guards",0,2,0,3,14,13,13);
        study("beacon","guards",12,3.5,0,3.5,12.5,14,12.5);
        study("specimen","styx",0,3,0,3,13,14,13);
        study("orrery","styx",8,.9,0,2.4,15.1,12.2,13.6);
        study("press","styx",0,1,0,2.5,15,3.5,13.5);
        study("dynamo","workshop",0,1,0,2.5,15,8,13.5);
        study("winding","workshop",0,1,0,2.5,15,10.2,13.5);
        study("pylon","workshop",10,3.5,0,3.5,12.5,14,12.5);
    }

    private static void study(String name,String subject,int light,double... bounds) {
        ChristmasFurnishings.register("market_"+name,Blocks.SPRUCE_PLANKS,
            p->new Study(p.lightLevel(s->light),subject,bounds));
    }

    private static final class Study extends CoquetteDecor.Piece {
        private final String subject;
        Study(Properties p,String subject,double... bounds) {
            super(p,CoquetteDecor.Mount.SURFACE,bounds);
            this.subject=subject;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer reader) {
                if (subject.isEmpty()) MarketDirectory.open(reader,-1);
                else if (ServerPlayNetworking.canSend(reader,Read.TYPE)) ServerPlayNetworking.send(reader,new Read(subject));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
