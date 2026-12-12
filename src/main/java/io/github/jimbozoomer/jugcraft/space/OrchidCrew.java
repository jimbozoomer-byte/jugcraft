package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;

public final class OrchidCrew {
    public static EntityType<OrchidApothecary> KEEPER;
    public static EntityType<LanternMoth> MOTH;
    public static EntityType<BalloonSheep> SHEEP;
    static void register(){
        KEEPER=SpaceResident.register("orchid_apothecary",EntityType.Builder.of(OrchidApothecary::new,MobCategory.CREATURE)
                .sized(.82f,1.82f).eyeHeight(1.48f));
        MOTH=SpaceResident.register("lantern_moth",EntityType.Builder.of(LanternMoth::new,MobCategory.CREATURE)
                .sized(.55f,.48f).eyeHeight(.29f));
        SHEEP=SpaceResident.register("balloon_sheep",EntityType.Builder.of(BalloonSheep::new,MobCategory.CREATURE)
                .sized(1.05f,1.18f).eyeHeight(.96f));
        FabricDefaultAttributeRegistry.register(SHEEP,Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH,14)
                .add(Attributes.MOVEMENT_SPEED,.20));
        FabricDefaultAttributeRegistry.register(KEEPER,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,24));
        FabricDefaultAttributeRegistry.register(MOTH,Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH,8)
                .add(Attributes.FLYING_SPEED,.28).add(Attributes.MOVEMENT_SPEED,.20));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            ServerLevel world=server.getLevel(Spaceflight.VENUS);
            if(world==null || world.players().isEmpty() || world.getGameTime()%40!=0)return;
            var visited = new java.util.HashSet<BlockPos>();
            for(var player:world.players()){
                BlockPos c=OrchidFlotilla.center(world.getSeed(),player.blockPosition());
                if (c.distSqr(player.blockPosition()) <= 65*65 && visited.add(c)) settle(world, c);
            }
        });
    }
    static void settle(ServerLevel world,BlockPos c){
        GuildLedger ledger=GuildLedger.of(world);
        String key="orchid_flotilla/"+c.asLong();
        if((ledger.flags(key)&31)==31)return;
        SpaceResident.place(world,ledger,key,0,OrchidFlotilla.apothecary(c),OrchidFlotilla.TIMBER,KEEPER,0);
        SpaceResident.place(world,ledger,key,1,OrchidFlotilla.moth(c),OrchidFlotilla.TIMBER,MOTH,90);
        SpaceResident.place(world,ledger,key,2,c.offset(30,-1,0),OrchidFlotilla.TIMBER,MOTH,270);
        SpaceResident.place(world,ledger,key,3,c.offset(31,-1,-26),OrchidFlotilla.TIMBER,SHEEP,110);
        SpaceResident.place(world,ledger,key,4,c.offset(35,-1,-28),OrchidFlotilla.TIMBER,SHEEP,-50);
    }
    private OrchidCrew(){}
}
