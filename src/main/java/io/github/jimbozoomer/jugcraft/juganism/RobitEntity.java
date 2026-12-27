package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.mixin.OwnerItemTargetAccess;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A workshop helper bound to one owner and one Chargepad, with no chunk tickets. */
public final class RobitEntity extends AbstractGolem implements ExtendedMenuProvider<Boolean> {
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(RobitEntity.class, EntityDataSerializers.INT);
    public static EntityType<RobitEntity> TYPE;
    public static ExtendedMenuType<RobitMenu, Boolean> MENU;
    public static final int CAPACITY = 100_000, SIZE = 27;
    static final int COLLECTION_COST = 10, MOVE_COST = 2;
    private @Nullable UUID owner;
    private BlockPos pad = BlockPos.ZERO;
    private long je;
    private boolean following, collecting;
    final RobitSmelter smelter = new RobitSmelter();
    final SimpleContainer storage = new SimpleContainer(SIZE);
    private @Nullable Vec3 lastStep;

    static Item register() {
        var id = Jugcraft.id("robit");
        var key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<RobitEntity>of(RobitEntity::new, MobCategory.MISC)
                        .sized(.64f, .65f).eyeHeight(.52f).noLootTable().clientTrackingRange(6).build(key));
        FabricDefaultAttributeRegistry.register(TYPE, Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .32)
                .add(Attributes.KNOCKBACK_RESISTANCE, .95).add(Attributes.STEP_HEIGHT, 1));
        MENU = Registry.register(BuiltInRegistries.MENU, id,
                new ExtendedMenuType<>((sync, inv, paint) -> new RobitMenu(sync, inv, null, paint),
                        net.minecraft.network.codec.ByteBufCodecs.BOOL.cast()));
        return JugcraftRegistry.item("robit", RobitItem::new);
    }

    private RobitEntity(EntityType<? extends RobitEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, RobitSkin.ROBIT.ordinal());
    }

    public RobitSkin skin() { return RobitSkin.byId(entityData.get(SKIN)); }

    boolean paint(ServerPlayer player, RobitSkin skin) {
        if (!allows(player) || !skin.unlocked(player)) return false;
        entityData.set(SKIN, skin.ordinal());
        return true;
    }

    void openPaint(ServerPlayer player) {
        player.openMenu(new ExtendedMenuProvider<Boolean>() {
            @Override public Boolean getScreenOpeningData(ServerPlayer viewer) { return true; }
            @Override public Component getDisplayName() { return RobitEntity.this.getDisplayName(); }
            @Override public @Nullable RobitMenu createMenu(int id, Inventory inv, Player viewer) {
                return allows(viewer) ? new RobitMenu(id, inv, RobitEntity.this, true) : null;
            }
        });
    }

    private Vec3 dockPoint() {
        // The raised contact takes the rear quarter of the pad. Center on the usable plate.
        var front = level().getBlockState(pad).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        return Vec3.atBottomCenterOf(pad).add(front.getStepX() * .125, .0625, front.getStepZ() * .125);
    }
    void install(ServerPlayer player, BlockPos home, long charge) {
        owner = player.getUUID();
        pad = home.immutable();
        je = Math.max(0, charge);
        snapTo(dockPoint().x, dockPoint().y, dockPoint().z, player.getYRot() + 180, 0);
    }

    long energy() { return je; }
    boolean following() { return following; }
    boolean collecting() { return collecting; }
    boolean docked() { return blockPosition().equals(pad) && level().hasChunkAt(pad)
            && ChargepadBlock.isPad(level().getBlockState(pad)) && position().distanceToSqr(dockPoint()) < .20; }

    boolean allows(Player player) {
        return isAlive() && player.isAlive() && player.getUUID().equals(owner) && level() == player.level()
                && !player.isSpectator() && distanceToSqr(player) <= 64 && JugcraftConfig.isFeatureEnabled("machines");
    }

    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!allows(player)) {
            server.sendOverlayMessage(Component.literal("This Robit is paired with another player."));
            return InteractionResult.FAIL;
        }
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            if (!storage.isEmpty() || !smelter.isEmpty())
                server.sendOverlayMessage(Component.literal("Empty Robit's cargo and smelter before packing."));
            else {
                ItemStack shell = shell();
                if (!player.getInventory().add(shell)) server.sendOverlayMessage(Component.literal("Make room for Robit first."));
                else discard();
            }
        } else {
            server.openMenu(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override public Boolean getScreenOpeningData(ServerPlayer player) { return false; }
    @Override public @Nullable RobitMenu createMenu(int id, Inventory inv, Player player) {
        return allows(player) ? new RobitMenu(id, inv, this, false) : null;
    }

    private ItemStack shell() {
        var stack = skin().preview(0);
        if (getCustomName() != null) stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        if (je > 0) stack.set(JugcraftTools.ENERGY, je);
        return stack;
    }

    boolean action(ServerPlayer player, int action) {
        if (!allows(player)) return false;
        switch (action) {
            case RobitMenu.FOLLOW -> {
                following = !following;
                getNavigation().stop();
            }
            case RobitMenu.COLLECT -> collecting = !collecting;
            case RobitMenu.HOME -> {
                if (goHome(player)) player.closeContainer();
                else player.sendOverlayMessage(Component.literal("Home Chargepad unavailable. Check power access and clearance."));
            }
            case RobitMenu.CRAFT -> player.openMenu(new SimpleMenuProvider((id, inv, p) ->
                    new CraftingMenu(id, inv, ContainerLevelAccess.create(player.level(), player.blockPosition())) {
                        @Override public boolean stillValid(Player who) { return allows(who); }
                    }, Component.translatable("container.crafting")));
            case RobitMenu.REPAIR -> player.openMenu(new SimpleMenuProvider((id, inv, p) ->
                    new AnvilMenu(id, inv, ContainerLevelAccess.NULL) {
                        @Override public boolean stillValid(Player who) { return allows(who); }
                    }, Component.translatable("container.repair")));
            default -> { return false; }
        }
        return true;
    }

    boolean goHome(ServerPlayer player) {
        var level = player.level();
        if (level != level() || !player.getUUID().equals(owner) || !level.hasChunkAt(pad)
                || !ChargepadBlock.isPad(level.getBlockState(pad))
                || !Juganism.canModify(player, level, pad, Direction.UP, ItemStack.EMPTY)) return false;
        var dest = dockPoint();
        var bounds = getBoundingBox().move(dest.subtract(position()));
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noCollision(this, bounds)
                || !level.getEntitiesOfClass(RobitEntity.class, bounds, e -> e != this && e.isAlive()).isEmpty()) return false;
        following = false;
        getNavigation().stop();
        snapTo(dest);
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        lastStep = null;
        return true;
    }

    @Override protected void customServerAiStep(ServerLevel world) {
        super.customServerAiStep(world);
        if (owner == null || !JugcraftConfig.isFeatureEnabled("machines")) return;
        if (tickCount % RobitSmelter.INTERVAL != 0) return;
        if (!(world.getPlayerByUUID(owner) instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            getNavigation().stop();
            lastStep = null;
            return;
        }
        if (lastStep != null && position().distanceToSqr(lastStep) > .0025)
            je -= Math.min(je, Math.min(100L, (long)Math.ceil(MOVE_COST * position().distanceTo(lastStep))));
        lastStep = following ? position() : null;
        if (docked()) {
            if (je < CAPACITY && world.getBlockEntity(pad) instanceof ChargepadBlock.Pad charger)
                je += charger.dock(world, player, CAPACITY - je);
            else if (je < CAPACITY && world.getBlockEntity(pad) instanceof ChargerEntity padCharger)
                je += padCharger.dock(world, CAPACITY - je);
        } else if (je == 0) {
            getNavigation().stop();
            if (tickCount % 40 == 0) goHome(player);
            return;
        }
        if (je <= 0) return;
        je -= smelter.step(world, je);
        double distance = distanceToSqr(player);
        if (tickCount % 10 == 0 && following) {
            if (distance < 4 || distance > 32 * 32) getNavigation().stop();
            else getNavigation().moveTo(player, 1.15);
        }
        if (collecting && je >= COLLECTION_COST && tickCount % 10 == 0 && distance <= 24 * 24) {
            for (var item : world.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1.5))) {
                if (collect(player, item)) break;
            }
        }
    }

    boolean collect(ServerPlayer player, ItemEntity drop) {
        if (!collecting || je < COLLECTION_COST || !player.getUUID().equals(owner) || !drop.isAlive()
                || drop.hasPickUpDelay() || drop.level() != level() || player.level() != level()
                || !drop.getBoundingBox().intersects(getBoundingBox().inflate(1.5))) return false;
        var recipient = ((OwnerItemTargetAccess)drop).jugcraft$pickupTarget();
        if (recipient != null && !recipient.equals(owner)) return false;
        var thrower = drop.getOwner();
        if (thrower != null && !thrower.getUUID().equals(owner)) return false;
        var stack = drop.getItem();
        if (stack.isEmpty() || !PersonalStorageMenu.accepts(stack) || stack.is(Juganism.robit)
                || !Juganism.canModify(player, level(), drop.blockPosition(), Direction.UP, ItemStack.EMPTY)) return false;
        int count = stack.getCount();
        ItemStack left = storage.addItem(stack.copy());
        if (left.getCount() >= count) return false;
        if (left.isEmpty()) drop.discard();
        else drop.setItem(left);
        je -= COLLECTION_COST;
        return true;
    }

    @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (var item : storage.removeAllItems()) returnToOwner(level, item);
        for (var item : smelter.removeAllItems()) returnToOwner(level, item);
        if (owner != null) returnToOwner(level, shell());
    }

    private void returnToOwner(ServerLevel level, ItemStack stack) {
        var drop = spawnAtLocation(level, stack);
        if (drop != null && owner != null) drop.setTarget(owner);
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (owner != null) output.store("partner", UUIDUtil.CODEC, owner);
        output.store("chargepad", BlockPos.CODEC, pad);
        output.putString("finish", skin().key);
        output.putLong("je", je);
        output.putBoolean("follow", following);
        output.putBoolean("collect", collecting);
        ContainerHelper.saveAllItems(output, storage.getItems());
        if (!smelter.isEmpty()) smelter.save(output.child("smelter"));
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owner = input.read("partner", UUIDUtil.CODEC).orElse(null);
        pad = input.read("chargepad", BlockPos.CODEC).orElse(BlockPos.ZERO);
        entityData.set(SKIN, RobitSkin.named(input.getStringOr("finish", "robit")).ordinal());
        je = Math.max(0, input.getLongOr("je", 0));
        following = input.getBooleanOr("follow", false);
        collecting = input.getBooleanOr("collect", false);
        storage.clearContent();
        ContainerHelper.loadAllItems(input, storage.getItems());
        smelter.load(input.childOrEmpty("smelter"));
    }
}
