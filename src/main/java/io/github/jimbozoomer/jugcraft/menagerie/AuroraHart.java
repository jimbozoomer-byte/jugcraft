package io.github.jimbozoomer.jugcraft.menagerie;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** One bridle calls one companion. Pet storage, recovery, cargo and steering are shared with other mounts. */
public final class AuroraHart extends MenagerieAnimal {
    public static final String ID="mount_aurora_hart";
    private static final DustParticleOptions MINT=new DustParticleOptions(0x65ffd0,.8f);
    private static final DustParticleOptions LILAC=new DustParticleOptions(0xb58aff,.7f);

    AuroraHart(EntityType<? extends Animal> type,Level level,Menagerie.Species species) {
        super(type,level,species);
    }

    static AttributeSupplier.Builder hartAttributes(Menagerie.Species s) {
        return MenagerieAnimal.attributes(s).add(Attributes.MOVEMENT_SPEED,.36)
            .add(Attributes.JUMP_STRENGTH,.63).add(Attributes.SAFE_FALL_DISTANCE,6)
            .add(Attributes.STEP_HEIGHT,1.1);
    }

    @Override public boolean canFallInLove() { return false; }
    @Override public boolean canMate(Animal other) { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel world,AgeableMob mate) { return null; }

    @Override public InteractionResult mobInteract(Player p,InteractionHand hand) {
        var held=p.getItemInHand(hand);
        if (ownedBy(p) && held.is(Items.GOLDEN_CARROT)) {
            if (getHealth()>=getMaxHealth()) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp) {
                if (!Authority.mayChange(sp.level(),sp,blockPosition())) return InteractionResult.FAIL;
                heal(12);
                held.consume(1,sp);
                sp.level().sendParticles(ParticleTypes.HEART,getX(),getY()+1.8,getZ(),4,.4,.25,.4,.01);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(p,hand);
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() || !isVehicle() || tickCount%3!=0 || getDeltaMovement().horizontalDistanceSqr()<.015) return;
        level().addParticle(tickCount%2==0?MINT:LILAC,getX()+(random.nextDouble()-.5)*.7,
            getY()+.18,getZ()+(random.nextDouble()-.5)*.7,0,.012,0);
    }

    public static final class Bridle extends Item {
        public Bridle(Properties p) { super(p); }

        @Override public InteractionResult useOn(UseOnContext c) {
            if (!(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            ServerLevel world=p.level();
            BlockPos base=c.getClickedPos();
            if (world.getBlockState(base).is(Blocks.SNOW)) base=base.below();
            BlockPos feet=base.above();
            if (p.isSpectator() || !p.mayUseItemAt(feet,Direction.UP,c.getItemInHand())
                    || !Authority.mayChange(world,p,feet)) return InteractionResult.FAIL;
            var mount=Menagerie.TYPES.get(ID).create(world,EntitySpawnReason.EVENT);
            if (!(mount instanceof AuroraHart hart)) return InteractionResult.FAIL;
            double y=world.getBlockState(feet).getCollisionShape(world,feet).isEmpty()?0:
                world.getBlockState(feet).getCollisionShape(world,feet).max(Direction.Axis.Y);
            hart.snapTo(Vec3.atBottomCenterOf(feet).add(0,y,0),p.getYRot(),0);
            var bounds=hart.getBoundingBox();
            if (bounds.maxY>world.getMaxY()+1.0 || !world.getBlockState(base).isFaceSturdy(world,base,Direction.UP)
                    || (y>0 && !world.getBlockState(feet).is(Blocks.SNOW))
                    || !world.getWorldBorder().isWithinBounds(bounds) || !world.noCollision(hart)
                    || world.containsAnyLiquid(bounds) || !world.getEntities(hart,bounds,Entity::isAlive).isEmpty()) {
                p.sendOverlayMessage(Component.translatable("message.jugcraft.hart.space"));
                return InteractionResult.FAIL;
            }
            hart.tame(p.getUUID());
            hart.saddle();
            if (!world.addFreshEntity(hart)) return InteractionResult.FAIL;
            c.getItemInHand().consume(1,p);
            world.playSound(null,feet,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.NEUTRAL,1.4f,.72f);
            world.sendParticles(ParticleTypes.END_ROD,hart.getX(),hart.getY()+1,hart.getZ(),30,.7,1,.7,.025);
            p.sendSystemMessage(Component.translatable("message.jugcraft.hart.welcome"));
            return InteractionResult.SUCCESS;
        }
    }
}
