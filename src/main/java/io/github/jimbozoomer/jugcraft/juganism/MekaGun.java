package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One server ray per pulse. Only its two endpoints go to nearby clients. */
public final class MekaGun extends MekaWeapons.Device {
    private static final int RANGE = 20;
    private static final int INTERVAL = 5;
    private static final int MAX_HEAT = 100;
    private static final int STEP = 5;
    private static final String LAST = "jugcraft_beam_time", HEAT = "jugcraft_beam_heat";

    public record Pulse(int shooter, Vec3 start, Vec3 end) implements CustomPacketPayload {
        public static final Type<Pulse> TYPE = new Type<>(Jugcraft.id("meka_beam"));
        static final StreamCodec<RegistryFriendlyByteBuf, Pulse> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Pulse::shooter, Vec3.STREAM_CODEC, Pulse::start, Vec3.STREAM_CODEC, Pulse::end, Pulse::new);

        @Override public Type<Pulse> type() { return TYPE; }
    }

    static void register() { PayloadTypeRegistry.clientboundPlay().register(Pulse.TYPE, Pulse.CODEC); }

    MekaGun(Properties props) { super(props); }

    @Override String controls(ItemStack stack) { return "Hold use in your main hand. Rest to cool the beam."; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72_000; }

    // Work out heat only while the gun is being used. Resting stacks need no ticks or inventory sync.
    private record Cooling(int heat, long elapsed) {}
    private static Cooling cooling(ItemStack stack, long now) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        long last = data.getLongOr(LAST, -1);
        if (last < 0 || now < last) return new Cooling(0, INTERVAL);
        int stored = Math.clamp(data.getIntOr(HEAT, 0), 0, MAX_HEAT);
        long elapsed = now - last;
        return new Cooling(Math.clamp(stored - elapsed / 20 * STEP, 0, MAX_HEAT), elapsed);
    }

    public static int heat(ItemStack stack, long now) { return cooling(stack, now).heat; }

    private static boolean available(Player player, ItemStack stack, int heat) {
        if (heat >= MAX_HEAT) player.sendOverlayMessage(Component.literal("Meka-Gun overheated. Let it cool."));
        else if (!MekaWeapons.ready(player, stack)) player.sendOverlayMessage(Component.literal("Charge the Meka-Gun first."));
        else return true;
        return false;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide() && !available(player, stack, heat(stack, level.getGameTime()))) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player)) return;
        if (!player.isAlive() || player.isSpectator() || player.getMainHandItem() != stack) {
            player.stopUsingItem();
            return;
        }
        long now = level.getGameTime();
        var state = cooling(stack, now);
        if (state.elapsed < INTERVAL) return;
        if (!available(player, stack, state.heat)) {
            player.stopUsingItem();
            return;
        }
        int next = state.heat + STEP;
        MekaWeapons.spend(player, stack);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putLong(LAST, now);
            tag.putInt(HEAT, next);
        });
        fire(player);
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!available(player, stack, next)) player.stopUsingItem();
    }

    private static void fire(ServerPlayer player) {
        var level = player.level();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        int range = 0;
        for (int i = 1; i <= RANGE; i++) {
            var pos = BlockPos.containing(eye.add(look.scale(i)));
            if (!level.hasChunksAt(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) break;
            range = i;
        }
        var end = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(.5),
                e -> e instanceof LivingEntity && e.canBeHitByProjectile() && !e.isPassengerOfSameVehicle(player), .1F);
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            end = hit.getLocation();
            // A protected creature still interrupts the beam.
            if (MekaWeapons.allowed(player, target)) {
                float damage = MekaWeapons.damage(player.getMainHandItem());
                damage = MekaEquipment.deflect(target, damage);
                if (damage > 0) target.hurtServer(level, player.damageSources().playerAttack(player), damage);
            }
        }
        double side = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? .31 : -.31;
        var pulse = new Pulse(player.getId(), eye.add(look.scale(.7)).add(player.getViewVector(1F)
                .cross(new Vec3(0, 1, 0)).normalize().scale(side)).add(0, -.33, 0), end);
        for (var viewer : PlayerLookup.around(level, eye, 48)) {
            if (ServerPlayNetworking.canSend(viewer, Pulse.TYPE)) ServerPlayNetworking.send(viewer, pulse);
        }
    }
}
