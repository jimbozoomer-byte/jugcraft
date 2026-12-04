package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.Gson;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The model remembers its paper skyline. Reading uses the visitor's own advancement progress. */
public final class BlackpineAtlas extends CoquetteDecor.Piece {
    public static final IntegerProperty PAGE=IntegerProperty.create("page",0,7);
    public record Page(String icon,String title,String group,String note,String trail,List<String> cells,int count,String goal) {}
    public record Contents(List<Page> stops,List<Page> goods,List<Page> goals) {}

    // Load the small static catalogue only when someone actually reads the book.
    private static final class Library {
        static final Contents DATA=load();
        private static Contents load() {
            try(var in=new InputStreamReader(Objects.requireNonNull(BlackpineAtlas.class.getResourceAsStream(
                "/data/jugcraft/blackpine_atlas.json")),StandardCharsets.UTF_8)) {
                return new Gson().fromJson(in,Contents.class);
            } catch(java.io.IOException e) { throw new IllegalStateException("Cannot read Blackpine Atlas",e); }
        }
    }
    public static Contents contents() { return Library.DATA; }

    public record Read(int page,List<Integer> counts) implements CustomPacketPayload {
        public static final Type<Read> TYPE=new Type<>(Jugcraft.id("blackpine_atlas"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Read> CODEC=StreamCodec.ofMember(Read::write,Read::read);
        @Override public Type<Read> type() { return TYPE; }
        private void write(RegistryFriendlyByteBuf b) {
            b.writeVarInt(page);
            b.writeVarInt(counts.size());
            for(int n:counts)b.writeVarInt(n);
        }
        private static Read read(RegistryFriendlyByteBuf b) {
            int page=b.readVarInt(),size=b.readVarInt();
            if(page<0 || page>7 || size!=contents().goals.size()) throw new IllegalArgumentException("Mismatched atlas edition");
            var counts=new java.util.ArrayList<Integer>(size);
            for(int i=0;i<size;i++)counts.add(b.readVarInt());
            return new Read(page,List.copyOf(counts));
        }
    }

    public static int open(ServerPlayer p,int page) {
        if(!RateGate.allow(p,"read_atlas",5)) return 0;
        var advancements=p.level().getServer().getAdvancements();
        var counts=contents().goals.stream().map(entry->{
            var holder=advancements.get(Jugcraft.id("long_night/"+entry.goal));
            if(holder==null)return -1;
            var progress=p.getAdvancements().getOrStartProgress(holder);
            if(progress.isDone())return entry.count;
            int n=0;
            for(String ignored:progress.getCompletedCriteria())n++;
            return n;
        }).toList();
        ServerPlayNetworking.send(p,new Read(page,counts));
        return 1;
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Read.TYPE,Read.CODEC);
        ChristmasFurnishings.register("blackpine_atlas",Blocks.SPRUCE_PLANKS,BlackpineAtlas::new);
    }

    private BlackpineAtlas(Properties p) {
        super(p,CoquetteDecor.Mount.SURFACE,new double[][]{{0,0,1,16,3,14},{2,3,5,14,11,13}});
        registerDefaultState(defaultBlockState().setValue(PAGE,0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(PAGE);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if(player instanceof ServerPlayer reader) {
            if(!reader.isShiftKeyDown()) open(reader,state.getValue(PAGE));
            else if(reader.mayBuild() && io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(reader.level(),reader,pos)) {
                level.setBlockAndUpdate(pos,state.cycle(PAGE));
                level.playSound(null,pos,SoundEvents.BOOK_PAGE_TURN,SoundSource.BLOCKS,.65f,1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
