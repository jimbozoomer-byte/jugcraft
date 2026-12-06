package io.github.jimbozoomer.jugcraft.concordance.sky;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceEffects;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.effect.*;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Free calendar at any desk. Unsealed letters take their date when used.
 * All decisions use the same overworld day as Sky, including after midnight. */
public final class NightLetters {
    private NightLetters() {}
    public static final ResourceKey<VillagerProfession> JOB=ResourceKey.create(Registries.VILLAGER_PROFESSION,Jugcraft.id("astrologer"));
    private static final AttachmentType<Long> LAST=AttachmentRegistry.<Long>builder()
            .persistent(Saved.versioned("last_night_letter",Codec.LONG)).copyOnDeath()
            .buildAndRegister(Jugcraft.id("last_night_letter"));
    public static Item LETTER;
    public static final int DURATION=2400;

    public enum Reading {
        STAG("luck"), MILL("haste"), TIDE("water_breathing"), SWIFT("speed"),
        OWL("night_vision"), LANTERN("slow_falling"), HARE("jump_boost"), SHELL("resistance"), COMET("luck");
        public final String effect;
        Reading(String effect) { this.effect=effect; }
        public int amplifier() { return this==COMET?1:0; }
        public Component nameText() { return text("title."+ordinal()); }
        public Component verse() { return text("verse."+ordinal()); }
        public Component benefit() {
            return text(amplifier()==1?"strong":"benefit",Component.translatable("effect.minecraft."+effect));
        }
    }

    public static Component text(String key,Object... args) {
        return Component.translatable("oriel.jugcraft."+key,args);
    }

    public static Reading reading(long time) {
        var comet=Sky.catalog().pattern("jugcraft:echo_comet");
        return comet!=null && Calendar.today(comet,time) && Sky.inSeason(comet,time)
                ? Reading.COMET : Reading.values()[Calendar.moonPhase(time)];
    }

    public static boolean night(long time) { return Calendar.tickOfDay(time)>=12000; }

    // Eight bits suffice. A chart is an explicitly dated snapshot. No client
    // can submit an omen, benefit, target player, day or weather override.
    public record Chart(long time,int comets,boolean used,boolean enabled) implements CustomPacketPayload {
        public static final Type<Chart> TYPE=new Type<>(Jugcraft.id("night_chart"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Chart> CODEC=StreamCodec.composite(
                ByteBufCodecs.VAR_LONG,Chart::time,ByteBufCodecs.VAR_INT,Chart::comets,
                ByteBufCodecs.BOOL,Chart::used,ByteBufCodecs.BOOL,Chart::enabled,Chart::new);
        @Override public Type<Chart> type() { return TYPE; }
        public long date(int i) { return time+i*(long)Calendar.DAY; }
        public Reading at(int i) { return (comets&(1<<i))!=0?Reading.COMET:Reading.values()[Calendar.moonPhase(date(i))]; }
    }

    public static Chart chart(ServerPlayer p) {
        long t=Sky.time(p.level());
        int mask=0;
        for(int i=0;i<8;i++) if(reading(t+i*Calendar.DAY)==Reading.COMET) mask|=1<<i;
        return new Chart(t,mask,already(p,t),Sky.enabled());
    }

    private static boolean already(ServerPlayer p,long t) {
        return p.getAttachedOrElse(LAST,Long.MIN_VALUE)>=Calendar.day(t);
    }

    private static void show(ServerPlayer p) {
        var chart=chart(p);
        if (ServerPlayNetworking.canSend(p,Chart.TYPE)) ServerPlayNetworking.send(p,chart);
        else p.sendSystemMessage(text("summary",chart.at(0).nameText(),chart.at(0).benefit()));
    }

    private static void open(ServerPlayer p,ItemStack stack) {
        long time=Sky.time(p.level());
        if (!Sky.enabled()) { p.sendSystemMessage(text("disabled")); return; }
        if (!p.isAlive() || p.isSpectator() || !stack.is(LETTER)) return;
        if (!p.level().dimension().equals(Level.OVERWORLD) || !night(time)) {
            p.sendSystemMessage(text("when")); return;
        }
        if (already(p,time)) { p.sendSystemMessage(text("used")); return; }
        Reading r=reading(time);
        var cause=Cause.of(p.getUUID(),Cause.Origin.ITEM,"jugcraft:night_letter",ConcordanceEffects.nextSerial());
        var ledger=new Ledger(new Ledger.Limits(1,EffectKind.STATUS.work,0));
        var spec=new EffectSpec(EffectKind.STATUS,Intent.HELPFUL,r.amplifier(),DURATION,
                "minecraft:"+r.effect,Stacking.STRONGEST,null);
        var ctx=new ConcordanceEffects.Context(p.level(),cause,p,ledger,"night_letter",p.position());
        if (!ConcordanceEffects.apply(ctx,spec,p).applied()) {
            p.sendSystemMessage(text("keep")); return;
        }
        p.setAttached(LAST,Calendar.day(time));
        stack.consume(1,p);
        p.sendSystemMessage(text("summary",r.nameText(),r.benefit()));
        p.sendSystemMessage(r.verse());
        p.level().playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.6f,1.1f);
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Chart.TYPE,Chart.CODEC);
        var item=ResourceKey.create(Registries.ITEM,Jugcraft.id("night_letter"));
        LETTER=Registry.register(BuiltInRegistries.ITEM,item,new Letter(new Item.Properties().setId(item)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out->out.accept(LETTER));
        var desk=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("oriel_desk"));
        if (!(desk instanceof Desk)) throw new IllegalStateException("Register the astrologer's desk first");
        var poi=PoiHelper.register(Jugcraft.id("astrologer"),1,1,desk);
        var levels=new Int2ObjectOpenHashMap<ResourceKey<TradeSet>>();
        for(int i=1;i<=5;i++) levels.put(i,ResourceKey.create(Registries.TRADE_SET,Jugcraft.id("astrologer/level_"+i)));
        Registry.register(BuiltInRegistries.VILLAGER_PROFESSION,JOB,new VillagerProfession(
                Component.translatable("entity.minecraft.villager.jugcraft.astrologer"),
                h->h.value()==poi,h->h.value()==poi,ImmutableSet.of(),ImmutableSet.of(),
                SoundEvents.AMETHYST_BLOCK_CHIME,levels));
    }

    private static final class Letter extends Item {
        Letter(Properties p) { super(p); }
        @Override public InteractionResult use(Level l,Player player,InteractionHand hand) {
            if (player instanceof ServerPlayer p) {
                if (p.isShiftKeyDown()) open(p,p.getItemInHand(hand));
                else show(p);
            }
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext c,TooltipDisplay display,Consumer<Component> lines,TooltipFlag f) {
            lines.accept(text("read"));
            lines.accept(text("when"));
        }
    }

    public static final class Desk extends FacingDecorationBlock {
        public Desk(Properties p,double[] box) { super(p,box); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer p) show(p);
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Bell extends FacingDecorationBlock {
        public Bell(Properties p,double[] box) { super(p,box); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            if (who instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(l,p,pos))
                l.playSound(null,pos,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.65f,1.5f);
            return InteractionResult.SUCCESS;
        }
    }
}
