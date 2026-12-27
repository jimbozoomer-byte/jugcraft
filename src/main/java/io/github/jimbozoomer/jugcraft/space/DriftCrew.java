package io.github.jimbozoomer.jugcraft.space;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;

/** Provision a new harbor once when its occupants can actually be saved. */
public final class DriftCrew {
    public static EntityType<StoneGrazer> GRAZER;
    public static EntityType<HarborSalvager> SALVAGER;
    public static EntityType<Burrowbee> BEE;
    public static EntityType<GripHare> HARE;
    public static Item NEST;
    static void register(){
        NEST=Spaceflight.item("grip_nest",GripNest::new);
        HARE=SpaceResident.register("grip_hare",EntityType.Builder.of(GripHare::new,MobCategory.CREATURE)
                .sized(.58f,.63f).eyeHeight(.42f));
        FabricDefaultAttributeRegistry.register(HARE,Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH,10).add(Attributes.MOVEMENT_SPEED,.23));
        GRAZER=SpaceResident.register("stone_grazer",EntityType.Builder.of(StoneGrazer::new,MobCategory.CREATURE)
                .sized(1.08f,.87f).eyeHeight(.48f));
        SALVAGER=SpaceResident.register("harbor_salvager",EntityType.Builder.of(HarborSalvager::new,MobCategory.CREATURE)
                .sized(1.35f,1.38f).eyeHeight(1.20f));
        BEE=SpaceResident.register("burrowbee",EntityType.Builder.of(Burrowbee::new,MobCategory.CREATURE)
                .sized(.65f,.40f).eyeHeight(.24f));
        FabricDefaultAttributeRegistry.register(BEE,Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH,8).add(Attributes.MOVEMENT_SPEED,.24));
        FabricDefaultAttributeRegistry.register(GRAZER,Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.19));
        FabricDefaultAttributeRegistry.register(SALVAGER,Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,32).add(Attributes.MOVEMENT_SPEED,.19));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            var w=server.getLevel(Spaceflight.BELT);
            if(w==null || w.players().isEmpty() || w.getGameTime()%40!=0)return;
            var visited = new java.util.HashSet<BlockPos>();
            for(var p:w.players()){
                var c=DriftHarbor.center(w.getSeed(),p.blockPosition());
                if (c.distSqr(p.blockPosition()) < 86*86 && visited.add(c)) settle(w, c);
            }
        });
    }
    static void settle(ServerLevel w,BlockPos c){
        var ledger=GuildLedger.of(w);
        String key="drift_harbor/"+c.asLong();
        // Bits 0–3 are the existing harbor crew. An old port can receive just its
        // two ledge hares. A missing, blocked or unloaded berth remains pending.
        if((ledger.flags(key)&63)==63)return;
        for(int i=0;i<6;i++){
            if((ledger.flags(key)&1<<i)!=0)continue;
            var at=switch(i){
                case 0 -> c.offset(0,1,-8);
                case 3 -> DriftGlasshouse.brood(c);
                case 4,5 -> hareLedge(c,i==5);
                default -> c.offset(i==1?-5:5,1,-4);
            };
            var type=switch(i){case 0 -> SALVAGER;case 3 -> BEE;case 4,5 -> HARE;default -> GRAZER;};
            SpaceResident.place(w,ledger,key,i,at,i==3?DriftBelt.BRECCIA:DriftBelt.DECK,type,i==0?0:90*i);
        }
    }
    static BlockPos hareLedge(BlockPos c,boolean south){
        // Inside the windlasses on the glasshouse's eastern sorting apron.
        return DriftGlasshouse.berth(c).offset(10,0,south?-6:-14);
    }
    private DriftCrew(){}
}
