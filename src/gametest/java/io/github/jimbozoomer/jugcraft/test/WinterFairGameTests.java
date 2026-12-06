package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.WinterFair;
import io.github.jimbozoomer.jugcraft.lineage.Gift;
import io.github.jimbozoomer.jugcraft.lineage.Line;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import io.github.jimbozoomer.jugcraft.lineage.StableCare;
import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieItems;
import net.minecraft.world.item.context.UseOnContext;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WinterFairGameTests {
    private static final BlockPos DESK = new BlockPos(2, 2, 2);
    private static final BlockPos PEN = DESK.south(2);
    private static Line line(int n, String gift) {
        return Line.of(new int[]{n,n,n,n,n,n,n,n}, Map.of(gift,2), "", 3);
    }

    private static ServerPlayer visitor(GameTestHelper h) {
        var p = TestPlayers.survivor(h);
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(DESK.north())));
        return p;
    }

    private static WinterFair.Standings desk(GameTestHelper h) {
        h.setBlock(DESK, BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_desk")));
        return (WinterFair.Standings) h.getLevel().getBlockEntity(h.absolutePos(DESK));
    }

    private static int count(ServerPlayer p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(Jugcraft.id(id)));
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void fairJudgesOnlyTheSelectedAdultAndPersistsLocalScores(GameTestHelper h) {
        var p = visitor(h);
        var board = desk(h);
        var cow = h.spawn(EntityTypes.COW, PEN);
        var id = cow.getUUID();
        cow.setAttached(Lineage.LINE, line(4, "heavy_hide"));
        cow.setAge(-40);
        board.enter(p,id);
        cow.setAge(0);
        h.setBlock(DESK.south(), Blocks.STONE);
        h.setBlock(DESK.south().above(), Blocks.STONE);
        board.enter(p,id);
        h.setBlock(DESK.south(), Blocks.AIR);
        h.setBlock(DESK.south().above(), Blocks.AIR);
        board.enter(p,UUID.randomUUID());
        h.assertTrue(board.card(p,"").scores().isEmpty(), "No judging babies, hidden or changed entrants");
        h.assertTrue(board.card(p,"").grades().equals(List.of(8,8,8,8)), "Preview all four classes "+board.card(p,""));
        board.enter(p,id);
        var card = board.card(p,"");
        h.assertTrue(card.earned()==31 && card.scores().size()==4, "Four ribbons and a cup");
        var registries = h.getLevel().registryAccess();
        var saved = board.saveWithoutMetadata(registries);
        h.setBlock(DESK, Blocks.AIR);
        board = desk(h);
        h.assertTrue(board.card(p,"").scores().isEmpty(), "Each desk has its own board");
        board.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        cow.setAttached(Lineage.LINE,line(1,"heavy_hide"));
        board.enter(p,id);
        h.assertTrue(board.card(p,"").scores().equals(card.scores()), "Reloaded personal best survives weaker entry");
        h.setBlock(DESK, Blocks.AIR);
        board = desk(h);
        cow.setAttached(Lineage.LINE,line(5,"heavy_hide"));
        board.enter(p,id);
        for(int i=0;i<5;i++) h.assertTrue(count(p,WinterFair.prize(i))==1,"No duplicate awards on a new board");
        var gold = new ItemStack(Items.GOLD_INGOT);
        h.assertTrue(board.replace(p,gold) && gold.isEmpty() && count(p,"fair_champion")==2,"Paid replacement");
        p.setPos(p.position().add(0,0,12));
        h.assertTrue(!board.replace(p,new ItemStack(Items.GOLD_INGOT)), "Refuse remote orders");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void wildlifeBrushAndJudgingRespectTheKeeper(GameTestHelper h) {
        var p = visitor(h);
        var board = desk(h);
        var a = h.spawn(Menagerie.TYPES.get("wildlife_hedgehog"), PEN);
        a.setAge(0);
        a.setAttached(Lineage.LINE,line(5,"hearth_fleece"));
        p.setShiftKeyDown(true);
        var hand = InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(Items.BRUSH));
        a.tame(UUID.randomUUID());
        StableCare.brush(p,h.getLevel(),hand,a);
        h.assertTrue(board.card(p,"").grades().isEmpty() && p.getItemInHand(hand).getDamageValue()==0,
                "A stranger cannot show or groom this pet");
        a.tame(p.getUUID());
        h.assertTrue(board.card(p,"").animal().equals(a.getUUID()),"Keeper can enter their animal "+board.card(p,""));
        StableCare.brush(p,h.getLevel(),hand,a);
        StableCare.brush(p,h.getLevel(),hand,a);
        h.assertTrue(count(p,"fair_hearth_fleece")==3 && p.getItemInHand(hand).getDamageValue()==1,
                "Highest yield gives three bundles once per day");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void directBirthAndNetReleaseKeepTheLineAndBrushDate(GameTestHelper h) {
        var p=visitor(h);
        var l=h.getLevel();
        var type=Menagerie.TYPES.get("wildlife_hedgehog");
        var a=h.spawn(type,PEN);
        var b=h.spawn(type,PEN.east());
        for(var parent:List.of(a,b)) {
            parent.setAge(0);
            parent.setAttached(Lineage.LINE,line(5,"hearth_fleece"));
        }
        a.spawnChildFromBreeding(l,b);
        var pos=h.absolutePos(PEN);
        var young=l.getEntitiesOfClass(MenagerieAnimal.class,new AABB(pos).inflate(3),e->e.getType()==type && e.isBaby());
        h.assertTrue(young.size()==1,"One young hedgehog");
        var child=young.getFirst();
        var line=Lineage.line(child);
        h.assertTrue(line.generation()==4 && line.gifts().containsKey("hearth_fleece"),"Natural direct birth inherits a line");
        child.setAge(0);
        child.setAttached(Lineage.SHORN,l.getGameTime());
        a.discard();
        b.discard();
        var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(Menagerie.item("wildlife_capture_net")));
        h.assertTrue(MenagerieItems.capture(child,p,hand) && child.isRemoved(),"Catch hedgehog");
        ItemStack caught=ItemStack.EMPTY;
        for(int i=0;i<36;i++){
            var slot=p.getInventory().getItem(i);
            if(slot.is(Menagerie.item("wildlife_hedgehog"))) caught=p.getInventory().removeItemNoUpdate(i);
        }
        p.setItemInHand(hand,caught);
        l.setBlockAndUpdate(pos.below(),Blocks.GRASS_BLOCK.defaultBlockState());
        var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);
        h.assertTrue(caught.getItem().useOn(new UseOnContext(p,hand,hit)).consumesAction(),"Release captured hedgehog");
        var released=l.getEntitiesOfClass(MenagerieAnimal.class,new AABB(pos).inflate(3),e->e.getType()==type);
        h.assertTrue(released.size()==1 && line.equals(Lineage.line(released.getFirst()))
                && released.getFirst().getAttachedOrElse(Lineage.SHORN,-1L)==l.getGameTime(),
                "Capture preserves the exact line and cannot reset the daily yield");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void joinedRugsAndReversibleScoreCards(GameTestHelper h) {
        var p=visitor(h);
        var l=h.getLevel();
        var pos=h.absolutePos(DESK);
        for(int i=0;i<3;i++) l.setBlockAndUpdate(pos.east(i).below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
        var rug=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_snail_rug")).defaultBlockState();
        l.setBlockAndUpdate(pos,rug);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(rug.getBlock()));
        var below=pos.east().below();
        p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(below),Direction.UP,below,false)));
        var east=net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST;
        var west=net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST;
        h.assertTrue(l.getBlockState(pos).getValue(east) && l.getBlockState(pos.east()).getValue(west),"Both internal borders disappear");
        l.setBlockAndUpdate(pos.east(),BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_hart_rug")).defaultBlockState());
        h.assertTrue(!l.getBlockState(pos).getValue(east),"Restore border against another collection");
        var counter=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_counter")).defaultBlockState();
        l.setBlockAndUpdate(pos,counter);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        l.getBlockState(pos).useWithoutItem(l,p,hit);
        h.assertTrue(!l.getBlockState(pos).equals(counter),"Advance scoreboard");
        p.setShiftKeyDown(true);
        l.getBlockState(pos).useWithoutItem(l,p,hit);
        h.assertTrue(l.getBlockState(pos).equals(counter),"Reverse scoreboard");
        var roof=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_canopy")).defaultBlockState();
        var post=(net.minecraft.world.level.block.state.properties.BooleanProperty)roof.getBlock().getStateDefinition().getProperty("post");
        l.setBlockAndUpdate(pos.above(),roof);
        l.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_pole")).defaultBlockState());
        h.assertTrue(l.getBlockState(pos.above()).getValue(post),"Pole reaches the cloth");
        l.removeBlock(pos,false);
        h.assertTrue(!l.getBlockState(pos.above()).getValue(post),"Clear the aisle when the pole goes away");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void everyNewKindCanActuallyPassOnItsGift(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(PEN);
        var rng=RandomSource.create(19);
        l.setBlockAndUpdate(pos.below(),Blocks.SAND.defaultBlockState());
        for(var gift:List.of(Gift.WINTER_VELVET,Gift.HEARTH_FLEECE,Gift.SUNNY_DOWN,Gift.PEARL_FLAKE)) {
            for(String id:gift.kinds) {
                var type=BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
                var a=(Animal)type.create(l,EntitySpawnReason.COMMAND);
                var b=(Animal)type.create(l,EntitySpawnReason.COMMAND);
                for(var parent:List.of(a,b)) {
                    h.assertTrue(Lineage.bred(parent) && StableCare.harvest(parent)==gift,"Registered "+id);
                    parent.setPos(Vec3.atBottomCenterOf(pos));
                    parent.setAge(0);
                    parent.setAttached(Lineage.LINE,line(5,gift.id));
                    l.addFreshEntity(parent);
                }
                a.spawnChildFromBreeding(l,b);
                a.discard();
                b.discard();
                for(int i=0;i<800 && !l.isEmptyBlock(pos);i++) l.getBlockState(pos).randomTick(l,pos,rng);
                var young=l.getEntitiesOfClass(Animal.class,new AABB(pos).inflate(3),e->e.getType()==type && e.isBaby());
                h.assertTrue(young.size()==1 && Lineage.line(young.getFirst()).generation()==4
                        && Lineage.line(young.getFirst()).gifts().containsKey(gift.id),"Inherited "+id);
                young.forEach(Animal::discard);
            }
        }
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=60)
    public void familyEggSurvivesSilkTouchRelocationAndHatchesOnce(GameTestHelper h) {
        var p=visitor(h);
        var l=h.getLevel();
        h.setBlock(PEN.below(),Blocks.SAND);
        var type=Menagerie.TYPES.get("wildlife_ostrich");
        var a=h.spawn(type,PEN);
        var b=h.spawn(type,PEN.east());
        for(var parent:List.of(a,b)) {
            parent.setAge(0);
            parent.tame(p.getUUID());
            parent.setAttached(Lineage.LINE,line(5,"sunny_down"));
        }
        a.spawnChildFromBreeding(l,b);
        a.discard();
        b.discard();
        var from=h.absolutePos(PEN);
        var egg=l.getBlockState(from);
        var pick=new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(l.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);
        var drops=Block.getDrops(egg,l,from,l.getBlockEntity(from),p,pick);
        h.assertTrue(drops.size()==1 && drops.getFirst().has(DataComponents.CUSTOM_DATA),"Recover a single family egg");
        l.removeBlock(from,false);
        var to=from.east();
        l.setBlockAndUpdate(to.below(),Blocks.SAND.defaultBlockState());
        var stack=drops.getFirst();
        l.setBlockAndUpdate(to,egg);
        egg.getBlock().setPlacedBy(l,to,egg,p,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(to),Direction.UP,to,false);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(stack.getItem()));
        h.assertTrue(!new BlockPlaceContext(p,InteractionHand.MAIN_HAND,p.getMainHandItem(),hit).getClickedPos().equals(to),
                "No mixing loose eggs into family clutches");
        var rng=RandomSource.create(12);
        for(int i=0;i<600 && !l.isEmptyBlock(to);i++) l.getBlockState(to).randomTick(l,to,rng);
        var young=l.getEntitiesOfClass(MenagerieAnimal.class,new AABB(to).inflate(2),e->e.getType()==type);
        h.assertTrue(l.isEmptyBlock(to) && young.size()==1 && young.getFirst().isBaby(),"One hatchling");
        var baby=young.getFirst();
        h.assertTrue(p.getUUID().equals(baby.owner()) && Lineage.line(baby).generation()==4
                && Lineage.line(baby).gifts().containsKey("sunny_down"),"Shared keeper and line survive relocation");
        h.succeed();
    }
}
