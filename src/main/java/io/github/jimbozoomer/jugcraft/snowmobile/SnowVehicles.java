package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Ground vehicles with one registered kit per machine. Owners can fold a parked vehicle into their inventory. */
public final class SnowVehicles {
    public static final String BIKE_ID="tracked_snowbike", SLED_ID="twin_ski_snowmobile";
    public static EntityType<SnowVehicle> BIKE,SLED;
    public static EntityType<Snowcat> CREW,COACH;
    public static Item CREW_KIT,COACH_KIT;
    public static Item BIKE_KIT,SLED_KIT;

    private SnowVehicles() {}
    public static void register() {
        BIKE=vehicle(BIKE_ID,.60F,1.21F);
        SLED=vehicle(SLED_ID,1.06F,1.16F);
        BIKE_KIT=kit(BIKE_ID+"_kit",BIKE,SnowVehicle::assign);
        SLED_KIT=kit(SLED_ID+"_kit",SLED,SnowVehicle::assign);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(out->{out.accept(BIKE_KIT);out.accept(SLED_KIT);});
        CREW=cat("crew_snowcat",3.5F,3.81F);
        COACH=cat("expedition_snowcoach",3.625F,3.875F);
        CREW_KIT=kit("crew_snowcat_kit",CREW,Snowcat::assign);
        COACH_KIT=kit("expedition_snowcoach_kit",COACH,Snowcat::assign);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(out->{out.accept(CREW_KIT);out.accept(COACH_KIT);});
        HillSleds.register();
        IceSkiff.register();
        LanternHillBoard.register();
        GoblinRopeTow.register();
        LanternHillRaces.register();
    }

    private static EntityType<Snowcat> cat(String name,float width,float height) {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.of(Snowcat::new,MobCategory.MISC)
                        .sized(width,height).clientTrackingRange(12).updateInterval(1).noLootTable().build(key));
    }

    private static EntityType<SnowVehicle> vehicle(String name,float width,float height) {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
                EntityType.Builder.<SnowVehicle>of(SnowVehicle::new,MobCategory.MISC)
                        .sized(width,height).clientTrackingRange(12).updateInterval(1).noLootTable().build(key));
    }

    static <T extends Entity> Item kit(String name,EntityType<T> type,BiConsumer<T,UUID> assign) {
        var key=ResourceKey.create(Registries.ITEM,Jugcraft.id(name));
        return Registry.register(BuiltInRegistries.ITEM,key,new Kit<>(type,assign,new Item.Properties().stacksTo(1).setId(key)));
    }

    static boolean clearToTravel(ServerLevel level,UUID owner,AABB area) {
        var first=BlockPos.containing(area.minX+1e-5,area.minY,area.minZ+1e-5);
        var last=BlockPos.containing(area.maxX-1e-5,area.maxY-1e-5,area.maxZ-1e-5);
        if(!level.getWorldBorder().isWithinBounds(area) || level.isOutsideBuildHeight(first) || level.isOutsideBuildHeight(last)
                || !level.hasChunksAt(first,last)) return false;
        // Claims are per chunk. Check each touched column once, including both edges of the skis.
        for(int cx=first.getX()>>4;cx<=(last.getX()>>4);cx++) for(int cz=first.getZ()>>4;cz<=(last.getZ()>>4);cz++)
            if(!LandRegistry.mayBuildFor(owner,level,new BlockPos(cx<<4,first.getY(),cz<<4))) return false;
        return true;
    }

    static boolean mayHandle(ServerPlayer player,AABB area) {
        var level=player.level();
        if(!clearToTravel(level,player.getUUID(),area)) return false;
        for(var at:BlockPos.betweenClosed(BlockPos.containing(area.minX+1e-5,area.minY-.01,area.minZ+1e-5),
                BlockPos.containing(area.maxX-1e-5,area.maxY-1e-5,area.maxZ-1e-5)))
            if(!Authority.mayChange(level,player,at)) return false;
        return true;
    }

    private static final class Kit<T extends Entity> extends Item {
        private final EntityType<T> type;
        private final BiConsumer<T,UUID> assign;
        Kit(EntityType<T> type,BiConsumer<T,UUID> assign,Properties properties) {
            super(properties); this.type=type; this.assign=assign;
        }

        @Override public InteractionResult useOn(UseOnContext use) {
            if(use.getClickedFace()!=Direction.UP) return InteractionResult.PASS;
            if(use.getLevel().isClientSide()) return InteractionResult.SUCCESS;
            if(!(use.getPlayer() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator()) return InteractionResult.FAIL;
            var level=owner.level();
            var ground=use.getClickedPos();
            if(!level.hasChunkAt(ground) || !level.getFluidState(ground).isEmpty()) return InteractionResult.FAIL;
            var machine=type.create(level,EntitySpawnReason.SPAWN_ITEM_USE);
            if(machine==null) return InteractionResult.FAIL;
            var state=level.getBlockState(ground);
            machine.snapTo(ground.getX()+.5,ground.getY()+1,ground.getZ()+.5,owner.getYRot(),0);
            var surface=state.getCollisionShape(level,ground,CollisionContext.of(machine));
            double height=surface.isEmpty()?0:surface.max(Direction.Axis.Y);
            if(height==0 && (!(state.getBlock() instanceof SnowLayerBlock)
                    || level.getBlockState(ground.below()).getCollisionShape(level,ground.below()).isEmpty())) return InteractionResult.FAIL;
            machine.snapTo(ground.getX()+.5,ground.getY()+height,ground.getZ()+.5,owner.getYRot(),0);
            // A long coach centered on the click would overlap a player standing at normal reach.
            // Keep the clicked support under the rear half and move the center forward only as needed.
            if(machine instanceof Snowcat cat && machine.getBoundingBox().intersects(owner.getBoundingBox())){
                double yaw=Math.toRadians(owner.getYRot());
                double dx=-Math.sin(yaw),dz=Math.cos(yaw);
                double x=machine.getX(),z=machine.getZ(),y=machine.getY();
                for(double offset=.25;offset<=(cat.coach()?3:2);offset+=.25){
                    machine.snapTo(x+offset*dx,y,z+offset*dz,owner.getYRot(),0);
                    if(!machine.getBoundingBox().intersects(owner.getBoundingBox()))break;
                }
            }
            assign.accept(machine,owner.getUUID());
            var area=machine.getBoundingBox();
            boolean publicLaunch = machine instanceof HillSled && LanternHillRaces.isLaunchPad(level, ground)
                    && clearToTravel(level, owner.getUUID(), area);
            if(!(publicLaunch || mayHandle(owner,area)) || level.containsAnyLiquid(area) || !level.noCollision(machine,area)
                    || !level.getEntities(machine,area,e->!e.isSpectator() && e.isPickable()).isEmpty()
                    || !level.addFreshEntity(machine)) {
                if(machine instanceof Snowcat)owner.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("hint.jugcraft.snowcat_clear"));
                return InteractionResult.FAIL;
            }
            use.getItemInHand().consume(1,owner);
            return InteractionResult.SUCCESS;
        }
    }
}
