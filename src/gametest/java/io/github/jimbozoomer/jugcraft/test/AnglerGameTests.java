package io.github.jimbozoomer.jugcraft.test;

import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.aquatic.*;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.*;

public final class AnglerGameTests {
    @GameTest public void loadedWatersRespectClimate(GameTestHelper h){
        var waters=FishingWaters.read(h.getLevel().getServer());
        Jugcraft.LOGGER.info("Angler waters {} biomes {} omitted {} species {}",waters.biomes().size(),
                waters.omitted(),waters.habitats().size(),waters.habitats().keySet());
        int frozen=waters.biomes().indexOf("minecraft:frozen_ocean"),jungle=waters.biomes().indexOf("minecraft:jungle");
        h.assertTrue(frozen>=0 && jungle>=0,"Registered biomes");
        var cod=waters.habitats().get("jugcraft:aquatic_atlantic_cod");
        h.assertTrue(cod!=null && cod.get(frozen) && !cod.get(jungle),"Atlantic cod needs cold coastal water");
        h.assertTrue(waters.habitats().get("minecraft:cod").get(jungle),"Vanilla rod pool still present");
        h.assertTrue(waters.omitted()==0 && waters.habitats().size()==38,"All standard rod species indexed");
        h.succeed();
    }

    @GameTest public void recordsFollowOnlyTheirAngler(GameTestHelper h){
        var player=h.makeMockServerPlayerInLevel();var other=h.makeMockServerPlayerInLevel();
        var hook=h.absolutePos(BlockPos.ZERO);
        var heavy=new ItemStack(Items.COD);heavy.set(OwnerFishWeights.WEIGHT,12.5f);
        AnglerLog.record(player,hook,List.of(heavy,new ItemStack(Items.STICK),new ItemStack(Items.COD,2)));
        var log=AnglerLog.book(player);
        h.assertTrue(log.catches().size()==1 && log.catches().getFirst().count()==3 && log.catches().getFirst().best()==12.5f,"Count fish, ignore junk, keep best");
        h.assertTrue(!log.catches().getFirst().water().isEmpty() && AnglerLog.book(other).catches().isEmpty(),"Private habitat and records");
        var json=AnglerLog.Book.CODEC.encodeStart(JsonOps.INSTANCE,log).getOrThrow();
        h.assertTrue(AnglerLog.Book.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow().equals(log),"Versioned book round trip");
        var packet=AnglerLog.page(player);
        var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try{
            AnglerLog.Page.CODEC.encode(b,packet);
            h.assertTrue(b.readableBytes()<65536 && AnglerLog.Page.CODEC.decode(b).equals(packet),"Compact round trip");
        }finally{b.release();}
        h.assertTrue(AnglerLog.page(other).entries().stream().noneMatch(e->e.count()>0),"Never share the cached player's totals");
        h.succeed();
    }
}
