package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.pets.PetRoster;
import io.github.jimbozoomer.jugcraft.pets.Pets;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;

/**
 * What the companion stable screen shows (client/PetInventoryScreen, docs/features/pet-inventory-nov2.md): a stored or
 * knocked-out pet's record keeps its health as it went in, and the knockout's recovery is still the server's minute.
 */
public class PetStableGameTests {
    private static net.minecraft.nbt.CompoundTag entry(PetRoster roster,java.util.UUID owner,String name,String type,String state) {
        var e=new net.minecraft.nbt.CompoundTag();
        var id=java.util.UUID.randomUUID();
        e.putString("id",id.toString()); e.putString("owner",owner.toString()); e.putString("name",name);
        e.putString("type",type); e.putString("state",state); roster.entries.put(id,e);
        return e;
    }

    @GameTest public void recallOnlyTargetsTheExactMenu(GameTestHelper h) {
        var player=h.makeMockServerPlayerInLevel();
        var first=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);
        var other=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);
        var items=new net.minecraft.world.SimpleContainer(27);
        var inv=player.getInventory();
        try {
            player.containerMenu=net.minecraft.world.inventory.ChestMenu.threeRows(1,inv,items);
            h.assertTrue(!Pets.viewing(player,first),"An ordinary chest stays open");
            for(int rows:new int[]{1,3}) {
                player.containerMenu=new io.github.jimbozoomer.jugcraft.pets.PetCargoMenu(2,inv,items,rows,first);
                h.assertTrue(Pets.viewing(player,first) && !Pets.viewing(player,other),"Only these saddlebags");
            }
            player.containerMenu=new net.minecraft.world.inventory.HorseInventoryMenu(3,inv,items,other,0);
            h.assertTrue(!Pets.viewing(player,first) && Pets.viewing(player,other),"Only this vanilla mount");
        } finally {
            player.containerMenu=player.inventoryMenu;
        }
        h.succeed();
    }

    @GameTest public void completeJournalFiltersAndLocatesAcrossTheWholeCollection(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        var roster=PetRoster.get(p.level().getServer());
        var theirId=java.util.UUID.randomUUID();
        try {
            for(int i=0;i<243;i++) entry(roster,p.getUUID(),"Snowdrop "+i,"minecraft:wolf","STORED");
            var yak=entry(roster,p.getUUID(),"Silver Cloud","jugcraft:mount_highland_yak","KNOCKED_OUT");
            var id=yak.getStringOr("id","");
            yak.putLong("ready",p.level().getServer().overworld().getGameTime()+1200);
            entry(roster,theirId,"Silver Cloud","jugcraft:mount_highland_yak","STORED");
            // The mock connection never advertised the new support channel.
            var oldOpen=Pets.viewSnapshot(p,"",0,true); var oldPage=Pets.viewSnapshot(p,"",200,false);
            h.assertTrue(oldOpen.category().equals("ALL") && oldOpen.pets().size()==200 && oldOpen.total()==244
                    && oldPage.offset()==200 && oldPage.pets().size()==44 && oldPage.pets().getLast().id().equals(id),
                    "An earlier client opens all companions and can request its next 200-row page without skipping records");
            var page=Pets.runQuery(p,new Pets.Query(33,"","ALL","ALL",10000,"",java.util.List.of(),"",""));
            h.assertTrue(page.total()==244 && page.ownedTotal()==244 && page.offset()==240 && page.pets().size()==4
                    && page.requestId()==33,"The last page includes records beyond index 200 and clamps the offset");
            var located=Pets.runQuery(p,new Pets.Query(34,"","ALL","ALL",0,id,java.util.List.of(),"",""));
            h.assertTrue(located.offset()==240 && located.pets().getLast().id().equals(id),"Locate jumps to the pet's page");
            var found=Pets.runQuery(p,new Pets.Query(35,"sIlVer","MOUNTS","KNOCKED_OUT",0,"",java.util.List.of(),"",""));
            h.assertTrue(found.total()==1 && found.pets().getFirst().mount() && found.pets().getFirst().id().equals(id),"Name, mount and deployment filters combine");
            yak.putLong("ready",p.level().getServer().overworld().getGameTime());
            var ready=Pets.runQuery(p,new Pets.Query(35,"","MOUNTS","STORED",0,"",java.util.List.of(),"",""));
            var recovering=Pets.runQuery(p,new Pets.Query(35,"","MOUNTS","KNOCKED_OUT",0,"",java.util.List.of(),"",""));
            h.assertTrue(ready.total()==1 && ready.pets().getFirst().state().equals("KNOCKED_OUT") && ready.pets().getFirst().recovery()==0
                    && recovering.total()==0,"Recovered pets appear under Stabled with a ready-to-deploy row");
            var matches=Pets.runQuery(p,new Pets.Query(36,"highland yak","MOUNTS","ALL",0,"",java.util.List.of(),"",""));
            h.assertTrue(matches.total()==1,"A renamed mount is searchable by species");
            var translatedQuery=new Pets.Query(37,"monture","ALL","ALL",0,"",java.util.List.of("jugcraft:mount_highland_yak"),"","");
            var bytes=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),p.registryAccess());
            try {
                Pets.Query.CODEC.encode(bytes,translatedQuery);
                var decoded=Pets.Query.CODEC.decode(bytes);
                h.assertTrue(decoded.equals(translatedQuery) && Pets.runQuery(p,decoded).total()==1,"Localized species matches survive the network codec");
            } finally { bytes.release(); }
            var pets=Pets.runQuery(p,new Pets.Query(38,"","PETS","STORED",0,id,java.util.List.of(),"",""));
            h.assertTrue(pets.pets().size()==Pets.PAGE_SIZE && pets.total()==243 && pets.ownedTotal()==244 && pets.offset()==0,
                    "A filtered-out locate target preserves the current filter and the caller's page");
            var updated=Pets.runQuery(p,new Pets.Query(39,"silver","PETS","ALL",0,"",java.util.List.of(),id,"pin2"));
            h.assertTrue(updated.total()==0 && updated.requestId()==39 && updated.favorites().size()==1 && updated.favorites().getFirst().mount()
                    && updated.favorites().getFirst().id().equals(id),"Changing a favorite preserves the requested filter and exposes its cross-page shortcut");
        } finally { roster.entries.values().removeIf(e->e.getStringOr("owner","").equals(p.getUUID().toString()) || e.getStringOr("owner","").equals(theirId.toString())); }
        h.succeed();
    }

    @GameTest public void transferImmediatelyBeforeUnloadRevokesAnOldFavorite(GameTestHelper h) {
        var first=h.makeMockServerPlayerInLevel();
        var second=h.makeMockServerPlayerInLevel();
        var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);
        wolf.tame(first);
        wolf.snapTo(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));
        h.getLevel().addFreshEntity(wolf);
        var e=Pets.enroll(wolf);
        Pets.action(first,wolf.getUUID().toString(),"pin1");
        wolf.tame(second);
        wolf.discard();
        h.runAfterDelay(2,()->{
            try {
                h.assertTrue(e.getStringOr("owner","").equals(second.getUUID().toString()) && !e.contains("favorite"),
                        "Ownership and slots reconcile even if the entity leaves before the next enrollment tick");
                Pets.action(first,wolf.getUUID().toString(),"pin2");
                h.assertTrue(!e.contains("favorite"),"The previous owner cannot pin the unloaded animal");
            } finally { PetRoster.get(first.level().getServer()).entries.remove(wolf.getUUID()); }
            h.succeed();
        });
    }

    @GameTest public void threeFavoriteSlotsPersistAndFollowTheActualOwner(GameTestHelper h) {
        var owner=h.makeMockServerPlayerInLevel(); var stranger=h.makeMockServerPlayerInLevel();
        var roster=PetRoster.get(owner.level().getServer());
        var first=entry(roster,owner.getUUID(),"One","minecraft:horse","STORED");
        var second=entry(roster,owner.getUUID(),"Two","minecraft:donkey","STORED");
        var third=entry(roster,owner.getUUID(),"Three","minecraft:mule","STORED");
        var replacement=entry(roster,owner.getUUID(),"Four","minecraft:horse","STORED");
        var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);
        try {
            var automatic=new Pets.Query(1,"","AUTO","ALL",0,"",java.util.List.of(),"","");
            h.assertTrue(Pets.runQuery(owner,automatic).category().equals("MOUNTS"),"Legacy records for an all-equine collection open the mount tab");
            var owned=java.util.List.of(first,second,third);
            for(int i=0;i<3;i++) Pets.action(owner,owned.get(i).getStringOr("id",""),"pin"+(i+1));
            Pets.action(stranger,first.getStringOr("id",""),"unpin");
            Pets.action(stranger,first.getStringOr("id",""),"pin3");
            h.assertTrue(first.getIntOr("favorite",0)==1,"Another owner cannot overwrite or unpin a favorite");
            Pets.action(owner,replacement.getStringOr("id",""),"pin2");
            Pets.action(owner,first.getStringOr("id",""),"pin3");
            var reloaded=PetRoster.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                    PetRoster.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,roster).getOrThrow()).getOrThrow();
            h.assertTrue(reloaded.entries.get(java.util.UUID.fromString(replacement.getStringOr("id",""))).getIntOr("favorite",0)==2
                    && reloaded.entries.get(java.util.UUID.fromString(first.getStringOr("id",""))).getIntOr("favorite",0)==3
                    && !second.contains("favorite") && !third.contains("favorite"),"Reassigning a slot and moving a favorite survive a save round trip");
            Pets.action(owner,first.getStringOr("id",""),"unpin");
            wolf.tame(owner); wolf.setNoAi(true); wolf.snapTo(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));
            h.getLevel().addFreshEntity(wolf); var record=Pets.enroll(wolf);
            Pets.action(owner,wolf.getUUID().toString(),"pin1");
            h.assertTrue(Pets.runQuery(owner,automatic).category().equals("PETS"),"A mixed collection opens on pets");
            wolf.tame(stranger);
            h.assertTrue(Pets.runQuery(owner,automatic).favorites().size()==1 && !record.contains("favorite")
                    && Pets.runQuery(stranger,automatic).favorites().isEmpty(),"A transferred pet does not take the original owner's favorite slot with it");
        } finally {
            wolf.discard();
            roster.entries.values().removeIf(e->e.getStringOr("owner","").equals(owner.getUUID().toString()) || e.getStringOr("owner","").equals(stranger.getUUID().toString()));
        }
        h.succeed();
    }

	@GameTest(maxTicks = 40)
	public void storedPetsKeepTheirHealthForTheStable(GameTestHelper h) {
		var p = h.makeMockServerPlayerInLevel();
		var pos = h.absolutePos(new BlockPos(1, 2, 1));
		var wolf = EntityTypes.WOLF.create(h.getLevel(), EntitySpawnReason.COMMAND);
		wolf.tame(p);
		wolf.setNoAi(true);
		wolf.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		h.getLevel().addFreshEntity(wolf);
		var entry = Pets.enroll(wolf);
		wolf.setHealth(7.0F);
		float max = wolf.getMaxHealth();
		h.assertTrue(Pets.store(wolf, entry, false), "Recalled");
		h.assertTrue(entry.getFloatOr("health", -1) == 7.0F && entry.getFloatOr("max_health", -1) == max,
				"The record keeps the health it went in with: " + entry.getFloatOr("health", -1) + " / " + entry.getFloatOr("max_health", -1));

		var cat = EntityTypes.CAT.create(h.getLevel(), EntitySpawnReason.COMMAND);
		cat.tame(p);
		cat.setNoAi(true);
		cat.snapTo(pos.getX() + 2.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		h.getLevel().addFreshEntity(cat);
		cat.hurtServer(h.getLevel(), cat.damageSources().generic(), 10000);
		var record = PetRoster.get(h.getLevel().getServer()).entries.get(cat.getUUID());
		h.assertTrue(record != null && record.getStringOr("state", "").equals("KNOCKED_OUT"), "Knocked out, not killed");
		h.assertTrue(record.getFloatOr("health", -1) == record.getFloatOr("max_health", -2) * 0.5F,
				"A knock-out goes into the stable at half health: " + record.getFloatOr("health", -1));
		long left = record.getLongOr("ready", 0) - h.getLevel().getServer().overworld().getGameTime();
		h.assertTrue(left > 1100 && left <= 1200, "The recovery is the server's minute: " + left + " ticks");
		h.assertTrue(Pets.action(p, cat.getUUID().toString(), "summon").contains("recovering"), "and the server refuses an early deploy");
		h.succeed();
	}
}
