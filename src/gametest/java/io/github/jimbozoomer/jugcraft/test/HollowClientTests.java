package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.krampus.Krampus;
import io.github.jimbozoomer.jugcraft.krampus.WinterCourt;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Exercises the actual dimension registry, surface structures, loot, seal and a lost-bell return. */
public final class HollowClientTests implements FabricClientGameTest {
    private static final java.util.List<net.minecraft.world.level.block.Block> MASKS=java.util.stream.Stream
        .of("rose_mask","clockwork_mask","wax_mask","coal_mask").map(Krampus::block).toList();
    public record Site(BoundingBox bounds,BlockPos chest,float front,BlockPos altar) {}

    public static Site find(ServerLevel world,String id) {
        var structure=world.registryAccess().lookupOrThrow(Registries.STRUCTURE)
            .getOrThrow(ResourceKey.create(Registries.STRUCTURE,Jugcraft.id(id)));
        var pos=world.findNearestMapStructure(HolderSet.direct(structure),BlockPos.ZERO,12,false);
        check(pos!=null,"Missing landmark "+id);
        world.getChunkAt(pos);
        var starts=world.structureManager().startsForStructure(pos.getX()>>4,pos.getZ()>>4,structure.value());
        check(!starts.isEmpty(),"No start at "+pos);
        var bounds=starts.getFirst().getPieces().getFirst().getBoundingBox();
        BlockPos chest=null, altar=null;
        float front=0;
        for (int x=bounds.minX();x<=bounds.maxX();x++) for (int z=bounds.minZ();z<=bounds.maxZ();z++) {
            for (int y=bounds.minY();y<=bounds.maxY();y++) {
                var at=new BlockPos(x,y,z);
                var state=world.getBlockState(at);
                if (state.is(Blocks.CHEST)) {
                    chest=at;
                    front=state.getValue(ChestBlock.FACING).toYRot();
                    var box=(ChestBlockEntity)world.getBlockEntity(at);
                    boolean ribbon=false, souvenir=false;
                    for (int i=0;i<box.getContainerSize();i++) {
                        var item=box.getItem(i);
                        if (item.is(Krampus.item("stolen_ribbon"))) ribbon=true;
                        if (item.getItem() instanceof net.minecraft.world.item.BlockItem b
                                && (switch (id) {
                                    case "misfit_post" -> java.util.Set.of("ledger","letterbox","raven");
                                    case "ribbon_mill" -> java.util.Set.of("spindle","imp","bent_fir");
                                    case "silent_belfry","blackpine_hall" -> java.util.Set.of("tower","toll_bell","candelabrum");
                                    case "sugarplum_theatre" -> java.util.Set.of("rose_cloche","vanity","slippers","toy_stage","harp","opera_cake");
                                    case "clockwork_fort" -> java.util.Set.of("parade_clock","drum","turnkey","toy_train","toy_fort","rocker");
                                    case "hollow_waxworks" -> java.util.Set.of("vigil","lantern","dipper","organ","toy_abbey","skull");
                                    case "crooked_depot" -> java.util.Set.of("trap","sorter","chimney","deer","toy_depot","stampdesk");
                                    default -> throw new AssertionError(id);
                                }).contains(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                                        .getKey(b.getBlock()).getPath().replaceFirst("^krampus_",""))) souvenir=true;
                    }
                    check(ribbon && souvenir,"Cache loot missing in "+id+" at "+at+" ribbon="+ribbon+" souvenir="+souvenir);
                }
                for (var mask:MASKS) if (state.is(mask)) altar=at;
                if (state.is(Krampus.block("gilt_bellstone")) && world.getBlockState(at.below()).is(Krampus.block("cloven_tiles")))
                    altar=at;
            }
        }
        check(chest!=null,"Missing chest in "+id);
        Jugcraft.LOGGER.info("Hollow {} at {}, facing {}",id,chest,front);
        return new Site(bounds,chest,front,altar);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(s -> { s.setSeed("42"); s.setGenerateStructures(true); }).create()) {
            var host=world.getServer();
            host.runCommand("difficulty normal");
            host.runCommand("gamemode survival @a");
            host.runCommand("fill 2 220 2 6 220 6 minecraft:stone");
            host.runCommand("tp @a 4.5 221 4.5 0 -85");
            host.runCommand("item replace entity @a weapon.mainhand with jugcraft:krampus_crossing_bell");
            c.waitTicks(30);
            c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            c.waitFor(mc -> mc.player!=null && mc.player.level().dimension().equals(Krampus.HOLLOW),600);
            world.getConnection().waitForChunksRender();
            host.runCommand("item replace entity @a weapon.offhand with jugcraft:krampus_wayfinder");
            for (String suffix : java.util.List.of("", " post", " mill", " belfry", " theatre", " fort", " waxworks", " depot", " hall")) {
                host.runOnServer(server -> {
                    var visitor = server.getPlayerList().getPlayers().getFirst();
                    try {
                        var commands = server.getCommands().getDispatcher();
                        int found = commands.execute("krampus trail" + suffix, visitor.createCommandSourceStack());
                        check(found == 1, "No directions for trail" + suffix);
                        var tracker=visitor.getOffhandItem().get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
                        check(tracker!=null && !tracker.tracked() && tracker.target().orElseThrow().dimension().equals(Krampus.HOLLOW),
                            "Held Wayfinder must remember this Hollow landmark");
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException ex) {
                        throw new AssertionError("Missing trail command", ex);
                    }
                });
                c.waitTicks(102);
            }
            host.runOnServer(s->{
                var w=s.getLevel(Krampus.HOLLOW);
                var p=s.getPlayerList().getPlayers().getFirst();
                check(!w.getBiome(p.blockPosition()).is(net.minecraft.tags.BiomeTags.IS_OVERWORLD),"Separate biome");
                boolean grove=false;
                for (int x=-64;x<64 && !grove;x+=2) for (int z=-64;z<64 && !grove;z+=2) {
                    var top=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,new BlockPos(x,0,z));
                    for (int n=1;n<=4;n++) if (w.getBlockState(top.below(n)).is(Blocks.SPRUCE_LEAVES)) grove=true;
                }
                check(grove,"No crooked evergreens around the Hollow landing");
                var clearing=new BlockPos(32,200,5);
                w.setBlockAndUpdate(clearing.below(),Blocks.SNOW_BLOCK.defaultBlockState());
                var roaming=w.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS,clearing)
                    .getMobsToSpawn(MobCategory.MONSTER).unwrap().stream().map(e->e.value().type()).toList();
                check(!roaming.contains(Krampus.KING),"The boss needs a seal");
                for (var elf:java.util.List.of(Krampus.ELF,Krampus.THIEF)) {
                    check(roaming.contains(elf) && SpawnPlacements.isSpawnPositionOk(elf,w,clearing)
                        && SpawnPlacements.checkSpawnRules(elf,w,EntitySpawnReason.NATURAL,clearing,w.getRandom()),
                        "Elf cannot spawn on snow");
                    check(!SpawnPlacements.checkSpawnRules(elf,s.overworld(),EntitySpawnReason.NATURAL,
                        new BlockPos(4,221,4),w.getRandom()),"Elf escaped the Hollow");
                }
                find(w,"misfit_post");
                find(w,"ribbon_mill");
                check(find(w,"blackpine_hall").altar()!=null,"Royal hall bellstone");
                var site=find(w,"silent_belfry");
                var altar=site.altar();
                check(altar!=null,"Missing bellstone dais");
                p.teleportTo(w,altar.getX()+.5,altar.getY(),altar.getZ()+1.5,java.util.Set.of(),0,0,true);
                var seals=new ItemStack(Krampus.item("winter_seal"),2);
                p.setItemInHand(InteractionHand.MAIN_HAND,seals);
                var hit=new BlockHitResult(Vec3.atCenterOf(altar),net.minecraft.core.Direction.UP,altar,false);
                var use=new UseOnContext(p,InteractionHand.MAIN_HAND,hit);
                check(seals.getItem().useOn(use).consumesAction(),"Call Krampus");
                seals.getItem().useOn(use);
                check(seals.getCount()==1,"Duplicate encounter should not spend another seal");
                check(w.getEntitiesOfClass(WinterCourt.class,p.getBoundingBox().inflate(12),
                    e->e.getType()==Krampus.KING).size()==1,"One Krampus");
                var king=w.getEntitiesOfClass(WinterCourt.class,p.getBoundingBox().inflate(12),
                    e->e.getType()==Krampus.KING).getFirst();
                king.hurtServer(w,w.damageSources().generic(),1000);
                check(w.getEntitiesOfClass(ItemEntity.class,king.getBoundingBox().inflate(4),
                    e->e.getItem().is(Krampus.item("rimeheart"))).size()==1,"One Rimeheart drops");
                p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Krampus.item("midnight_star")));
            });
            host.runCommand("execute as @a at @s run krampus home");
            c.waitFor(mc -> mc.player!=null && mc.player.level().dimension().equals(Level.OVERWORLD)
                && mc.player.position().distanceToSqr(new Vec3(4.5,221,4.5))<1,400);
            c.waitFor(mc -> mc.player.hasEffect(MobEffects.NIGHT_VISION) && mc.player.hasEffect(MobEffects.HASTE),160);
        }
    }

    private static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
}
