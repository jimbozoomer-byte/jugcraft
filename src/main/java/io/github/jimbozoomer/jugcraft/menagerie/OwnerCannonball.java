package io.github.jimbozoomer.jugcraft.menagerie;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceEffects;
import io.github.jimbozoomer.jugcraft.weapons.TwoHanded;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

/** Original gravity and glancing ricochets, with bounded, individually permission-checked impact work. */
public final class OwnerCannonball extends ThrowableItemProjectile {
    private int bounces,life;
    private UUID firingShip;
    public OwnerCannonball(EntityType<? extends OwnerCannonball> type,Level level){super(type,level);}
    @Override public void setOwner(Entity owner){
        super.setOwner(owner);
        if(firingShip==null && owner instanceof OwnerPlunderer crew)firingShip=crew.shipLink();
    }
    @Override protected Item getDefaultItem(){return OwnerSupplementaries.ITEMS.get("cannonball");}
    @Override protected double getDefaultGravity(){return .035;}
    @Override protected float getAirDrag(){return .99F;}
    @Override public void tick(){
        if(!level().isClientSide()){
            if(++life>300||getDeltaMovement().lengthSqr()>100){discard();return;}
            // A sinking ship releases its crew. Never let a broadside already in flight
            // switch to the looser rules of an independent pirate on its way to impact.
            if(firingShip!=null && (!(getOwner() instanceof OwnerPlunderer crew) || !firingShip.equals(crew.shipLink()))){
                discard();return;
            }
            var end=position().add(getDeltaMovement());
            for(int i=0;i<=8;i++){var p=BlockPos.containing(position().lerp(end,i/8D));if(!level().hasChunkAt(p)||!level().getWorldBorder().isWithinBounds(p)){discard();return;}}
        }super.tick();
    }
    // A pirate ship's own gunners (ship-linked plunderers) never hit their own ship's hull or deck, nor their shipmates
    // (docs/features/pirate-ship-crews.md); another pirate ship's hull is fair game. Players' and galleon crews' shots hit
    // as before.
    @Override protected boolean canHitEntity(Entity target){
        if(getOwner() instanceof OwnerPlunderer crew&&crew.shipLink()!=null){
            var own=crew.shipLink();
            Entity hull=target instanceof PirateShipDeck deck?deck.ship():target;
            if(target instanceof PirateShipDeck&&hull==null)return false;
            if(hull instanceof PirateShip ship&&own.equals(ship.getUUID()))return false;
            if(target instanceof OwnerPlunderer mate&&own.equals(mate.shipLink()))return false;
        }
        return super.canHitEntity(target);
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        if(!(level() instanceof ServerLevel level))return;
        if(hit.getEntity() instanceof PirateShipDeck||hit.getEntity() instanceof PirateShip){
            // A pirate ship's hull (its deck squares pass the blow on): server-side damage from a player or another ship's
            // crew; PirateShip.hurtServer judges claims, towns and its own crew.
            if(getOwner() instanceof ServerPlayer||getOwner() instanceof OwnerPlunderer){
                hit.getEntity().hurtServer(level,damageSources().thrown(this,getOwner()),(float)Math.min(getOwner() instanceof ServerPlayer?40:24,6*getDeltaMovement().lengthSqr()));
            }
            discard();return;
        }
        if(getOwner() instanceof ServerPlayer actor&&hit.getEntity() instanceof LivingEntity target&&ConcordanceEffects.mayHarm(actor,target)&&TwoHanded.allowed(actor,level,target)){
            target.hurtServer(level,damageSources().thrown(this,actor),(float)Math.min(40,6*getDeltaMovement().lengthSqr()));
        }else if(getOwner() instanceof OwnerPlunderer crew&&hit.getEntity() instanceof LivingEntity target&&crew.canAttack(target)){
            // At full speed an NPC cannon used to defeat a diamond player in two hits on Hard.
            // Keep the original force against other mobs and the existing falloff for slow ricochets.
            int limit = target instanceof ServerPlayer ? 11 : 24;
            target.hurtServer(level,damageSources().thrown(this,crew),(float)Math.min(limit,6*getDeltaMovement().lengthSqr()));
        }discard();
    }
    @Override protected void onHitBlock(BlockHitResult hit){
        if(!(level() instanceof ServerLevel level))return;
        if(!(getOwner() instanceof ServerPlayer actor)||!Authority.mayChange(level,actor,hit.getBlockPos())){discard();return;}
        var velocity=getDeltaMovement();var normal=new Vec3(hit.getDirection().getStepX(),hit.getDirection().getStepY(),hit.getDirection().getStepZ());
        if(bounces<3&&(level.getBlockState(hit.getBlockPos()).is(Blocks.SLIME_BLOCK)||Math.abs(velocity.normalize().dot(normal))<Math.cos(Math.toRadians(75)))){
            bounces++;var bounced=velocity.subtract(normal.scale(2*velocity.dot(normal)));setDeltaMovement(bounced);setPos(hit.getLocation().add(normal.scale(.26)));needsSync=true;
            level.playSound(null,blockPosition(),net.minecraft.sounds.SoundEvents.ANVIL_LAND,net.minecraft.sounds.SoundSource.BLOCKS,.35F,1.8F);return;
        }
        double budget=velocity.lengthSqr()*5;int broken=0;
        // No explosive flood-fill: a 3x3x3 impact has a fixed bound and respects containers/claims per cell.
        var cells=new java.util.ArrayList<BlockPos>();for(var p:BlockPos.betweenClosed(hit.getBlockPos().offset(-1,-1,-1),hit.getBlockPos().offset(1,1,1)))cells.add(p.immutable());
        cells.sort(java.util.Comparator.comparingDouble(p->p.distToCenterSqr(hit.getLocation())));
        for(var p:cells){if(budget<=0)break;if(!level.hasChunkAt(p)||!Authority.mayChange(level,actor,p))continue;var state=level.getBlockState(p);float cost=state.getDestroySpeed(level,p);
            if(state.isAir()||!state.getFluidState().isEmpty()||state.hasBlockEntity()||cost<0||state.getBlock().getExplosionResistance()>30)continue;
            cost=Math.max(.5F,cost);if(cost>budget)continue;if(level.destroyBlock(p,true,actor)){budget-=cost;broken++;}
        }
        if(broken==0||budget<1){discard();return;}setDeltaMovement(velocity.scale(Math.min(.85,budget/(velocity.lengthSqr()*5))));setPos(hit.getLocation().add(velocity.normalize().scale(.3)));needsSync=true;
    }
    @Override protected void addAdditionalSaveData(ValueOutput out){
        super.addAdditionalSaveData(out);
        out.putInt("Bounces",bounces);
        out.putInt("FlightAge",life);
        if(firingShip!=null)out.store("FiringShip",UUIDUtil.CODEC,firingShip);
    }
    @Override protected void readAdditionalSaveData(ValueInput in){
        super.readAdditionalSaveData(in);
        bounces=Math.clamp(in.getIntOr("Bounces",0),0,3);
        life=Math.clamp(in.getIntOr("FlightAge",0),0,301);
        firingShip=in.read("FiringShip",UUIDUtil.CODEC).orElse(null);
    }
}
