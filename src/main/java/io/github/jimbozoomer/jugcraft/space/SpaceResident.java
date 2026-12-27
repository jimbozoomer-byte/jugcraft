package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Commission each berth once, when its floor and entities can both be saved. */
final class SpaceResident {
    static <T extends Mob> EntityType<T> register(String id,EntityType.Builder<T> builder){
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(id));
        var entity=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,builder.clientTrackingRange(8).noLootTable().build(key));
        var egg=ResourceKey.create(Registries.ITEM,Jugcraft.id(id+"_spawn_egg"));
        var item=Registry.register(BuiltInRegistries.ITEM,egg,new SpawnEggItem(new Item.Properties().setId(egg).spawnEgg(entity)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out->out.accept(item));
        return entity;
    }
    static void place(ServerLevel w,GuildLedger ledger,String key,int index,BlockPos at,Block floor,
                      EntityType<? extends Mob> type,float yaw){
        int bit=1<<index;
        if((ledger.flags(key)&bit)!=0 || !w.isPositionEntityTicking(at)
                || !w.areEntitiesLoaded(ChunkPos.containing(at).pack()) || !w.getBlockState(at.below()).is(floor))return;
        UUID id=UUID.nameUUIDFromBytes((key+"/"+index).getBytes(StandardCharsets.UTF_8));
        if(w.getEntity(id)!=null){ledger.add(key,bit);return;}
        Mob mob=type.create(w,EntitySpawnReason.STRUCTURE);
        if(mob==null)return;
        mob.setUUID(id);
        mob.snapTo(Vec3.atBottomCenterOf(at),yaw,0);
        if(w.noCollision(mob,mob.getBoundingBox())
                && w.getEntities(mob,mob.getBoundingBox(),e->e instanceof LivingEntity && !e.isSpectator()).isEmpty()
                && w.addFreshEntity(mob))ledger.add(key,bit);
    }
    private SpaceResident(){}
}
