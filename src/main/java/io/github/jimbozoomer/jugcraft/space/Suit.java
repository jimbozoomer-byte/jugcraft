package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

public final class Suit extends Item {
    public static final int CAPACITY = 720;
    private static final String RESERVE = "jugcraft_customs_reserve";
    private static final String AIR_KEY = "jugcraft_suit_seconds";
    private static final net.minecraft.resources.Identifier GRAVITY = Jugcraft.id("space_gravity");

    Suit(Properties properties) { super(properties); }

    public static boolean sealed(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(HELMET) && p.getItemBySlot(EquipmentSlot.CHEST).is(PACK)
                && p.getItemBySlot(EquipmentSlot.LEGS).is(LEGS) && p.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
    }

    public static int capacity(ItemStack pack) {
        if (!pack.is(PACK)) return CAPACITY;
        var data = pack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(RESERVE, false) ? 2 * CAPACITY : CAPACITY;
    }

    /** Fits a second empty bank. Keep the actual pack, including its charge,
     * enchantments, custom name and any unrelated data. A cylinder always
     * transfers at most one bank, including when filled at a station. */
    static final class Reserve extends Item {
        Reserve(Properties p) { super(p.stacksTo(1)); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            var pack = p.getItemBySlot(EquipmentSlot.CHEST);
            if (!pack.is(PACK) || capacity(pack) > CAPACITY || p.isSpectator()) {
                MoonTown.say(p,pack.is(PACK) ? "fitted" : "wear");
                return InteractionResult.FAIL;
            }
            CustomData.update(DataComponents.CUSTOM_DATA,pack,tag->tag.putBoolean(RESERVE,true));
            p.getItemInHand(hand).consume(1,p);
            p.level().playSound(null,p.blockPosition(),SoundEvents.IRON_TRAPDOOR_CLOSE,p.getSoundSource(),.7f,1.3f);
            MoonTown.say(p,"installed",clock(air(pack)));
            return InteractionResult.SUCCESS;
        }
    }

    public static int air(ItemStack stack) {
        if (!stack.is(PACK)) return 0;
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        var tag = data.copyTag();
        return Math.clamp(tag.getIntOr(AIR_KEY, 0), 0, tag.getBooleanOr(RESERVE,false) ? 2 * CAPACITY : CAPACITY);
    }

    public static void charge(ItemStack stack, int seconds) {
        if (!stack.is(PACK)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (seconds <= 0) tag.remove(AIR_KEY);
            else tag.putInt(AIR_KEY, Math.min(seconds, tag.getBooleanOr(RESERVE,false) ? 2 * CAPACITY : CAPACITY));
        });
    }

    public static String clock(int seconds) {
        return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return stack.is(PACK); }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * air(stack) / capacity(stack)); }
    @Override public int getBarColor(ItemStack stack) { return air(stack) <= 90 ? 0xff8253 : 0x63e3ed; }

    public static final class Cylinder extends Item {
        Cylinder(Properties properties) { super(properties); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            var held = p.getItemInHand(hand);
            boolean fill = held.is(CYLINDER);
            var pack = p.getItemBySlot(EquipmentSlot.CHEST);
            if (fill && (!level.dimension().equals(Level.OVERWORLD) || p.isUnderWater())) {
                p.sendOverlayMessage(Component.literal("Fill an empty cylinder in Overworld air."));
                return InteractionResult.FAIL;
            }
            if (!fill && (!pack.is(PACK) || air(pack) == capacity(pack))) {
                p.sendOverlayMessage(Component.literal(pack.is(PACK) ? "Air pack full" : "Wear your EVA life pack first."));
                return InteractionResult.FAIL;
            }
            if (!fill) charge(pack, air(pack) + CAPACITY);
            var replacement = new ItemStack(fill ? AIR : CYLINDER);
            // ItemStack.use writes the transformed stack back after this call.
            // Returning plain success would put the spent last cylinder back
            // over its replacement and leave an empty hand.
            var result = ItemUtils.createFilledResult(held, p, replacement);
            p.level().playSound(null,p.blockPosition(),SoundEvents.BOTTLE_FILL, p.getSoundSource(), .8f, .65f);
            p.sendOverlayMessage(Component.literal(fill ? "Cylinder full • Use again to charge a worn EVA pack" : "EVA pack • " + clock(air(pack)) + " / " + clock(capacity(pack))));
            return InteractionResult.SUCCESS.heldItemTransformedTo(result);
        }
    }

    private static void gravity(ServerPlayer p, double scale) {
        var attr = p.getAttribute(Attributes.GRAVITY);
        if (attr == null) return;
        var old = attr.getModifier(GRAVITY);
        if (old != null && old.amount() == scale - 1) return;
        if (old != null) attr.removeModifier(GRAVITY);
        if (scale != 1) attr.addTransientModifier(new AttributeModifier(GRAVITY, scale - 1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    public static boolean maneuvering(ServerPlayer p) {
        return Spaceflight.microgravity(p.level()) && p.isAlive() && !p.isPassenger() && !p.onGround()
                && !p.isSpectator() && !p.isCreative() && sealed(p) && air(p.getItemBySlot(EquipmentSlot.CHEST))>0;
    }

    private static void thrust(ServerPlayer p) {
        var input = p.getLastClientInput();
        double forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        double side = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        double rise = (input.jump() ? 1 : 0) - (input.shift() ? 1 : 0);
        Vec3 target = new Vec3(-side, rise, forward).normalize().yRot((float)-Math.toRadians(p.getYRot())).scale(.22);
        p.setDeltaMovement(p.getDeltaMovement().lerp(target, .34).add(0, .012, 0));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        p.fallDistance = 0;
    }

    // Remember only the previous reading, per live connection. A pressure
    // transition should be audible even with several minutes left in the pack.
    private static final java.util.Map<ServerPlayer,Atmosphere.Reserve> indoors = new java.util.WeakHashMap<>();

    static void tick(MinecraftServer server) {
        if (server.getTickCount()%20==0) {
            for (var world : server.getAllLevels()) if (vacuum(world)) Atmosphere.of(world).step(world);
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean orbit = Spaceflight.microgravity(p.level());
            boolean vacuum = vacuum(p.level());
            gravity(p, vacuum ? (orbit ? .12 : p.level().dimension().equals(MARS) ? .52 : .28) : 1);
            if (vacuum && server.getTickCount()%20==0) FlightReading.sync(p);
            if (!vacuum || p.isSpectator() || p.isCreative() || !p.isAlive() || p.getVehicle() instanceof Lander) {
                indoors.remove(p);
                continue;
            }
            if (orbit && maneuvering(p)) thrust(p);
            if (server.getTickCount() % 20 == 0) breathe(p);
            if (orbit && p.getY() < p.level().getMinY() + 3) FlightRescue.evacuate(p);
        }
    }

    public static void breathe(ServerPlayer p) {
        if (!vacuum(p.level()) || p.getVehicle() instanceof Lander || p.isSpectator() || p.isCreative()) return;
        var gas=Atmosphere.of(p.level());
        if (gas.safe(p)) {
            var reading=gas.reserve(p);
            var previous=indoors.put(p,reading);
            if (!reading.notifyAfter(previous)) return;
            if (reading.shortage()!=Atmosphere.Shortage.NONE) {
                String advice=reading.seconds()<=10 ? "Seal suit now" : reading.shortage().action;
                p.sendOverlayMessage(Component.literal("Cabin air "+clock(reading.seconds())+" • "+advice));
            } else if (previous!=null) p.sendOverlayMessage(Component.literal("Cabin air supply restored"));
            else p.sendOverlayMessage(Component.literal("Cabin air breathable • Suit supply on standby"));
            return;
        }
        boolean lost=indoors.remove(p)!=null;
        if (lost) p.level().playSound(null,p.blockPosition(),SoundEvents.NOTE_BLOCK_BASS.value(),p.getSoundSource(),1,.55f);
        var pack = p.getItemBySlot(EquipmentSlot.CHEST);
        int remaining = air(pack);
        if (sealed(p) && remaining > 0) {
            charge(pack, --remaining);
            if (remaining == 120 || remaining == 60 || remaining == 30 || remaining == 10)
                p.level().playSound(null,p.blockPosition(),SoundEvents.NOTE_BLOCK_PLING.value(), p.getSoundSource(), 1, .6f);
            if (lost && remaining>120)
                p.sendOverlayMessage(Component.literal("Outside breathable air • Switched to EVA pack " + clock(remaining)));
            else if (remaining <= 120 || remaining % 15 == 0)
                p.sendOverlayMessage(Component.literal("EVA air " + clock(remaining)
                        + (remaining <= 120 ? " • Refill or return to the cabin" : "")));
        } else {
            p.sendOverlayMessage(Component.literal("Vacuum! Seal your suit and refill air, board a lander or use /jugcraft mayday."));
            p.hurtServer(p.level(), p.damageSources().drown(), 2);
        }
    }
}
