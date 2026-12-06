package io.github.jimbozoomer.jugcraft.academy;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Optional practicals. Shared displays are short demonstrations. Completion and listening are per student. */
public final class AcademyPracticals {
    private AcademyPracticals() {}

    // Append only. The order assigns permanent journal bits.
    public static final List<String> SCHOOLS=List.of("radiance","ember","rime","strata","tempest","verdance","echo","hollow");
    private static final AttachmentType<Integer> MARKS=AttachmentRegistry.<Integer>builder()
            .persistent(Saved.versioned("academy_practicals",Codec.INT)).copyOnDeath()
            .buildAndRegister(Jugcraft.id("academy_practicals"));
    private record Listening(BlockPos origin,String dimension,int step,long until) {}
    private static final AttachmentType<Listening> LISTENING=AttachmentRegistry.<Listening>builder()
            .buildAndRegister(Jugcraft.id("academy_listening"));
    private static final List<String> SONG=List.of("note_mid","note_low","note_high","note_mid");
    private static final List<String> NOTES=List.of("note_low","note_mid","note_high");

    static void register() {}
    public static int marks(ServerPlayer p) { return p.getAttachedOrElse(MARKS,0); }

    private static Component say(String key,Object... args) {
        return Component.translatable("academy.jugcraft.practice."+key,args);
    }

    static void journal(ServerPlayer p,Consumer<Component> line) {
        int seen=marks(p);
        line.accept(say("progress",Integer.bitCount(seen)));
        for (int i=0;i<SCHOOLS.size();i++) if ((seen&(1<<i))==0) {
            line.accept(say("route_"+SCHOOLS.get(i)));
            return;
        }
        line.accept(say("complete"));
    }

    private static void finish(ServerPlayer p,String id) {
        int bit=1<<SCHOOLS.indexOf(id);
        int before=marks(p);
        if ((before&bit)!=0) return;
        p.setAttached(MARKS,before|bit);
        p.sendSystemMessage(say("credit",say("name_"+id),Integer.bitCount(before|bit)));
        if ((before|bit)==255) p.sendSystemMessage(say("complete"));
    }

    private static boolean matches(ServerLevel l,BlockPos at,String id,Direction facing) {
        if (!l.hasChunkAt(at)) return false;
        BlockState s=l.getBlockState(at);
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(Jugcraft.id("college_"+id))
                && s.getValue(FacingDecorationBlock.FACING)==facing;
    }

    private static void ring(ServerLevel l,BlockPos pos,String note) {
        l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.7f,
                switch(note){case "note_low" -> .65f; case "note_mid" -> .97f; default -> 1.30f;});
    }

    private static void answer(ServerLevel l,ServerPlayer p,BlockPos pos,String id,Direction facing) {
        ring(l,pos,id);
        p.sendSystemMessage(say(id));
        Listening a=p.getAttached(LISTENING);
        if (a==null) return;
        if (l.getGameTime()>a.until || !l.dimension().toString().equals(a.dimension)
                || !pos.closerThan(a.origin,5) || !matches(l,a.origin,"lab_echo",facing)) {
            p.removeAttached(LISTENING);
            p.sendSystemMessage(say("replay"));
            return;
        }
        if (!SONG.get(a.step).equals(id)) {
            p.removeAttached(LISTENING);
            p.sendSystemMessage(say("retry"));
        } else if (a.step+1==SONG.size()) {
            p.removeAttached(LISTENING);
            p.sendSystemMessage(say("voice"));
            finish(p,"echo");
        } else p.setAttached(LISTENING,new Listening(a.origin,a.dimension,a.step+1,a.until));
    }

    public static final class Aid extends FacingDecorationBlock {
        private final String id;
        public Aid(Properties p,double[] box,String id) { super(p,box); this.id=id; }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            if (world instanceof ServerLevel l && player instanceof ServerPlayer p && !p.isSpectator() && AcademySecrets.allowed(p,pos)) {
                if (NOTES.contains(id)) answer(l,p,pos,id,s.getValue(FACING));
                else {
                    p.sendSystemMessage(say("route_"+id));
                    p.sendSystemMessage(say("help_"+id));
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Ask a vanilla furnace for the duration at this position, including item components.
     * The temporary reader never enters the world and has no inventory or tick. */
    private static final class FuelReader extends FurnaceBlockEntity {
        FuelReader(BlockPos pos) { super(pos,Blocks.FURNACE.defaultBlockState()); }
        int duration(ServerLevel l,ItemStack stack) { return getBurnDuration(l,stack); }
    }

    private static boolean harvest(ServerLevel l,ServerPlayer p,BlockPos pos) {
        int total=0,ripe=0;
        for (BlockPos q:BlockPos.betweenClosed(pos.offset(-3,-2,-3),pos.offset(3,1,3))) {
            if (!l.hasChunkAt(q)) continue;
            BlockState s=l.getBlockState(q);
            if (s.getBlock() instanceof CropBlock crop) {
                total++;
                if (crop.isMaxAge(s)) ripe++;
            }
        }
        p.sendSystemMessage(say("crops",ripe,total));
        return ripe>0;
    }

    private static void play(ServerLevel l,BlockPos pos,ServerPlayer p) {
        // Each note is also written, so the lesson can be played without sound.
        p.setAttached(LISTENING,new Listening(pos.immutable(),l.dimension().toString(),0,l.getGameTime()+1200));
        p.sendSystemMessage(say("song"));
    }

    /** The four notes use scheduled block ticks. No per-tick listeners or queued player references. */
    public static final class Carillon extends Instrument {
        private static final net.minecraft.world.level.block.state.properties.IntegerProperty BEAT=
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("beat",0,3);
        public Carillon(Properties p,double[] box) {
            super(p,box,"echo");
            registerDefaultState(defaultBlockState().setValue(BEAT,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(BEAT);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            if (!s.getValue(LIT)) return;
            int beat=s.getValue(BEAT)+1;
            if (beat==SONG.size()) {
                l.setBlockAndUpdate(pos,s.setValue(BEAT,0).setValue(LIT,false));
            } else {
                ring(l,pos,SONG.get(beat));
                l.setBlockAndUpdate(pos,s.setValue(BEAT,beat));
                l.scheduleTick(pos,this,9);
            }
        }
    }

    public static class Instrument extends FacingDecorationBlock {
        private final String id;
        public Instrument(Properties p,double[] box,String id) {
            super(p.lightLevel(s -> s.getValue(LIT)?12:1),box);
            this.id=id;
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            if (s.getValue(LIT)) l.setBlockAndUpdate(pos,s.setValue(LIT,false));
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level world,BlockPos pos,Player player,
                                                         InteractionHand hand,BlockHitResult hit) {
            if (player.isShiftKeyDown()) return super.useItemOn(stack,s,world,pos,player,hand,hit);
            return use(s,world,pos,player,stack);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            return use(s,world,pos,player,player.getOffhandItem());
        }
        private InteractionResult use(BlockState s,Level world,BlockPos pos,Player player,ItemStack stack) {
            if (world instanceof ServerLevel l && player instanceof ServerPlayer p && !p.isSpectator() && AcademySecrets.allowed(p,pos)) {
                boolean solved=demonstrate(l,pos,s,p,stack);
                if (solved) finish(p,id);
                else if (!id.equals("echo")) p.sendSystemMessage(say("help_"+id));
                if (!s.getValue(LIT)) {
                    l.setBlockAndUpdate(pos,s.setValue(LIT,true));
                    if (id.equals("echo")) ring(l,pos,SONG.getFirst());
                    l.scheduleTick(pos,this,id.equals("echo")?9:120);
                    if (!id.equals("echo")) l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.36f,solved?1.48f:.79f);
                }
            }
            return InteractionResult.SUCCESS;
        }
        private boolean demonstrate(ServerLevel l,BlockPos pos,BlockState s,ServerPlayer p,ItemStack sample) {
            Direction front=s.getValue(FACING);
            switch (id) {
                case "radiance" -> {
                    if (!(sample.getItem() instanceof BlockItem item)) return false;
                    int light=item.getBlock().defaultBlockState().getLightEmission();
                    p.sendSystemMessage(say("light",sample.getHoverName(),light));
                    return light>=12;
                }
                case "ember" -> {
                    if (sample.isEmpty()) return false;
                    int ticks=new FuelReader(pos).duration(l,sample);
                    p.sendSystemMessage(say("fuel",sample.getHoverName(),ticks,ticks/200));
                    return ticks>=1600;
                }
                case "rime" -> {
                    if (sample.is(Items.ICE)) p.sendSystemMessage(say("melt"));
                    if (sample.is(Items.PACKED_ICE) || sample.is(Items.BLUE_ICE)) {
                        p.sendSystemMessage(say("solid"));
                        return true;
                    }
                    return false;
                }
                case "strata" -> {
                    boolean left=matches(l,pos.relative(front.getClockWise()),"arch_left",front);
                    boolean right=matches(l,pos.relative(front.getCounterClockWise()),"arch_right",front);
                    if (left && right) p.sendSystemMessage(say("span"));
                    return left && right;
                }
                case "tempest" -> {
                    if (!l.canSeeSky(pos.above())) return false;
                    p.sendSystemMessage(say(l.isThundering()?"thunder":l.isRaining()?"rain":"clear"));
                    return true;
                }
                case "verdance" -> { return harvest(l,p,pos); }
                case "echo" -> { play(l,pos,p); return false; }
                case "hollow" -> {
                    if (s.getValue(LIT) && sample.is(Items.WATER_BUCKET)) {
                        p.sendSystemMessage(say("water"));
                        return true;
                    }
                    return false;
                }
                default -> throw new IllegalStateException(id);
            }
        }
    }
}
