package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.LunarGrove.*;

/** Exercise the same relative tree plans used by both saplings and district generation. */
public final class LunarGroveGameTests {
    @GameTest
    public void everyCrownIsConnectedAndRenewable(GameTestHelper h) {
        for (var tree : LunarTimber.values()) {
            for (int seed = -32; seed < 32; seed++) {
                var crown = crown(tree, seed, true);
                h.assertTrue(crown.equals(crown(tree, seed, true)), "Stable shape across chunk boundaries");
                h.assertTrue(crown.get(BlockPos.ZERO).is(tree.log), "Root at cutting");
                int ripe = 0;
                for (var e : crown.entrySet()) {
                    var p = e.getKey();
                    var s = e.getValue();
                    if (s.is(tree.buds)) {
                        h.assertTrue(crown.get(p.above()).is(tree.leaves), "Attached cluster");
                        if (s.getValue(AGE) == 3) ripe++;
                    }
                    if (s.is(tree.leaves)) {
                        int distance = s.getValue(LeavesBlock.DISTANCE);
                        int nearest = 7;
                        for (Direction side : Direction.values()) {
                            var next = crown.get(p.relative(side));
                            if (next != null && next.is(tree.log)) nearest = 0;
                            else if (next != null && next.is(tree.leaves))
                                nearest = Math.min(nearest, next.getValue(LeavesBlock.DISTANCE));
                        }
                        h.assertTrue(!s.getValue(LeavesBlock.PERSISTENT) && distance == nearest+1 && distance < 7,
                                "Natural leaf has the shortest supported distance");
                    }
                }
                h.assertTrue(ripe > 0, "Visitors can take a cutting from every tree");
            }
        }
        h.succeed();
    }

    @GameTest
    public void blockedCuttingRetriesAcrossAChunkSeamAndBearsAgain(GameTestHelper h) {
        var w = h.getLevel();
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(BlockPos.ZERO);
        var root = new BlockPos((base.getX() & ~15)+15, base.getY()+68, base.getZ());
        for (var tree : LunarTimber.values()) {
            for (int dx : new int[]{-5,5}) for (int dz : new int[]{-5,5}) w.getChunkAt(root.offset(dx,0,dz));
            w.setBlockAndUpdate(root.below(), Spaceflight.DUST.defaultBlockState());
            var cutting = (Cutting) tree.sapling;
            var start = cutting.defaultBlockState();
            h.assertTrue(start.canSurvive(w,root), "Regolith works at home");
            w.setBlockAndUpdate(root,start);
            cutting.performBonemeal(w,w.getRandom(),root,start,BonemealSource.INTERACTION);
            var grown = w.getBlockState(root);
            h.assertTrue(grown.is(cutting) && grown.getValue(STAGE)==1,"Visible second growth stage");
            var expected = crown(tree,Long.hashCode(root.asLong()) ^ Integer.rotateLeft(root.getZ(),11),false);
            var obstruction = root.offset(expected.keySet().stream().max(Comparator.comparingInt(BlockPos::getX)).orElseThrow());
            h.assertTrue(obstruction.getX()>root.getX(),"Fixture spans the seam");
            w.setBlockAndUpdate(obstruction,Blocks.GOLD_BLOCK.defaultBlockState());
            cutting.grow(w,root,grown);
            h.assertTrue(w.getBlockState(obstruction).is(Blocks.GOLD_BLOCK) && w.getBlockState(root).equals(grown)
                    && w.isEmptyBlock(root.above()),"A blocked outer leaf cancels the entire growth attempt");
            w.removeBlock(obstruction,false);
            cutting.grow(w,root,grown);
            BlockPos fruit = null;
            for (var e : expected.entrySet()) {
                BlockPos p = root.offset(e.getKey());
                h.assertTrue(w.getBlockState(p).equals(e.getValue()), "Grown state at "+p+" for "+tree);
                if (e.getValue().is(tree.buds)) fruit = p;
            }
            h.assertTrue(fruit!=null,"Growing clusters");
            player.teleportTo(w,fruit.getX()+.5,fruit.getY()-1,fruit.getZ()+.5,Set.of(),0,0,true);
            for (int round=1;round<=2;round++) {
                for (int i=0;i<3;i++)
                    ((Cluster)tree.buds).performBonemeal(w,w.getRandom(),fruit,w.getBlockState(fruit),BonemealSource.INTERACTION);
                h.assertTrue(w.getBlockState(fruit).getValue(AGE)==3,"Ripe");
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                ChoirGameTests.use(player,fruit);
                h.assertTrue(player.getInventory().countItem(tree.harvest)==1,"Collect one crop");
                player.getInventory().clearContent();
                ChoirGameTests.use(player,fruit);
                h.assertTrue(player.getInventory().countItem(tree.harvest)==0 && w.getBlockState(fruit).getValue(AGE)==0,
                        "A second click cannot duplicate fruit");
            }
            w.removeBlock(fruit.above(),false);
            h.assertTrue(w.isEmptyBlock(fruit),"Removing support clears the hanging fruit");
            for (var p : expected.keySet()) w.removeBlock(root.offset(p),false);
            w.removeBlock(root.below(),false);
            root = root.south(16);
        }
        h.succeed();
    }

    @GameTest
    public void joinerySupportsSignsWorkstationsAndNormalDrops(GameTestHelper h) {
        var w=h.getLevel();
        var player=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(1,3,1));
        player.teleportTo(w,pos.getX()+.5,pos.getY(),pos.getZ()+2,Set.of(),180,0,true);
        for (var tree:LunarTimber.values()) {
            h.assertTrue(tree.log.defaultBlockState().is(BlockTags.LOGS),"Logs support leaf decay");
            h.assertTrue(tree.ladder.defaultBlockState().is(BlockTags.CLIMBABLE),"Climbable");
            for (String suffix:List.of("sign","wall_sign","hanging_sign","wall_hanging_sign")) {
                var sign=BuiltInRegistries.BLOCK.getValue(Identifier.parse("jugcraft:"+tree.id+"_"+suffix));
                w.setBlock(pos,sign.defaultBlockState(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                h.assertTrue(w.getBlockEntity(pos) instanceof SignBlockEntity,"Writable "+suffix);
                var drops=Block.getDrops(w.getBlockState(pos),w,pos,w.getBlockEntity(pos));
                h.assertTrue(drops.size()==1 && drops.getFirst().is(BuiltInRegistries.ITEM.getValue(
                        Identifier.parse("jugcraft:"+tree.id+"_"+suffix.replace("wall_","")))),"Drop the placeable "+suffix+" for "+tree+", got "+drops);
                w.removeBlock(pos,false);
            }
            for (var table:List.of(tree.workbench,tree.mapTable)) {
                w.setBlockAndUpdate(pos,table.defaultBlockState());
                var provider=w.getBlockState(pos).getMenuProvider(w,pos);
                h.assertTrue(provider!=null,"Table has a menu");
                var menu=provider.createMenu(1,player.getInventory(),player);
                h.assertTrue(menu!=null && menu.stillValid(player),"Local workstation stays open");
                w.removeBlock(pos,false);
                h.assertTrue(!menu.stillValid(player),"Removing the table closes it");
            }
            var doubleSlab=tree.slab.defaultBlockState().setValue(SlabBlock.TYPE,
                    net.minecraft.world.level.block.state.properties.SlabType.DOUBLE);
            h.assertTrue(Block.getDrops(doubleSlab,w,pos,null).getFirst().getCount()==2,"Both slabs drop");
        }
        h.succeed();
    }

    @GameTest
    public void regolithPotsReturnPlantAndKeepTheirVessel(GameTestHelper h) {
        var w=h.getLevel();
        var player=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(2,2,2));
        player.teleportTo(w,pos.getX()+.5,pos.getY(),pos.getZ()+2,Set.of(),180,0,true);
        w.setBlockAndUpdate(pos.below(),Spaceflight.ROCK.defaultBlockState());
        w.setBlockAndUpdate(pos,LunarMaterials.POT.defaultBlockState());
        for (var tree:LunarTimber.values()) for (var plant:List.of(tree.sapling,tree.flower)) {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(plant));
            ChoirGameTests.use(player,pos);
            h.assertTrue(w.getBlockState(pos).is(LunarMaterials.potted(plant)) && player.getMainHandItem().isEmpty(),
                    "The pot takes exactly one plant");
            var drops=Block.getDrops(w.getBlockState(pos),w,pos,null);
            h.assertTrue(drops.size()==2 && drops.stream().anyMatch(s->s.is(plant.asItem()))
                    && drops.stream().anyMatch(s->s.is(LunarMaterials.POT.asItem())),"Both contents drop");
            ChoirGameTests.use(player,pos);
            h.assertTrue(w.getBlockState(pos).is(LunarMaterials.POT)
                    && player.getInventory().countItem(plant.asItem())==1,"The native pot stays in place");
        }
        h.succeed();
    }

    private static void audit(Map<String,Integer> earth,Set<Block> local,BlockState s) {
        if (s.isAir() || s.is(Blocks.WATER)) return;
        var key=BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if (key.getNamespace().equals("minecraft")) earth.merge(key.toString(),1,Integer::sum);
        else local.add(s.getBlock());
    }

    @GameTest
    public void newCourtsArchivesAndDistrictsUseLocalBlocks(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        for (var kind:LunarDistricts.Kind.values()) {
            var site=LunarGameTests.find(w,kind);
            var court=LunarGameTests.upper(w,site);
            var plan=LunarPlan.forKind(kind);
            for (String area:List.of("court","archive","district")) {
                Map<String,Integer> earth=new TreeMap<>();
                Set<Block> local=new HashSet<>();
                if (area.equals("district")) {
                    int r=LunarDistricts.RADIUS;
                    for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++) {
                        var col=plan.column(x,z);
                        if (col==null) continue;
                        for (int i=0;i<col.length;i++) {
                            var at=site.center().offset(x,i+LunarPlan.BASE,z);
                            audit(earth,local,w.getBlockState(at));
                        }
                    }
                } else {
                    boolean surface=area.equals("court");
                    var center=surface ? court : court.below(LunarArchive.DEPTH);
                    for (var pos:BlockPos.betweenClosed(center.offset(-7,-1,-7),center.offset(7,9,6)))
                        audit(earth,local,w.getBlockState(pos));
                }
                if(Boolean.getBoolean("jugcraft.auditLunarModels"))System.out.println("Local art "+local.stream().map(v->BuiltInRegistries.BLOCK.getKey(v).getPath()).sorted().toList());
                System.out.println("Lunar palette "+kind+" "+area+" local types="+local.size()+" Earth="+earth);
                h.assertTrue(!local.isEmpty() && earth.isEmpty(),kind+" "+area+" Earth blocks "+earth);
            }
        }
        h.succeed();
    }

    @GameTest
    public void visitorsFindEachLocalTreeBearingInNewTerrain(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        for (var kind:LunarDistricts.Kind.values()) {
            var site=LunarGameTests.find(w,kind);
            var tree=LunarTimber.local(kind);
            for (int side:new int[]{-1,1}) {
                int x=side*16,z=-17;
                var root=site.center().offset(x,2,z);
                for (var e:crown(tree,31*x+z,true).entrySet()) {
                    var at=root.offset(e.getKey());
                    h.assertTrue(w.getBlockState(at).equals(e.getValue()),"Generated "+tree+" at "+at+" expected "
                            +e.getValue()+" found "+w.getBlockState(at));
                }
            }
        }
        h.succeed();
    }
}
