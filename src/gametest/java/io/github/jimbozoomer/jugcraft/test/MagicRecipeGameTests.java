package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.magic.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class MagicRecipeGameTests {
    @GameTest public void publicStationIndexSurvivesWire(GameTestHelper h){
        var index=MagicRecipes.collect(h.getLevel().getServer());
        byte[] bytes=MagicRecipeNetwork.encode(index);
        var cards=index.cards();
        Jugcraft.LOGGER.info("Magic catalogue {} skipped {} bytes {}",cards.stream().collect(
                Collectors.groupingBy(MagicRecipes.Card::school,Collectors.counting())),index.skipped(),bytes.length);
        h.assertTrue(index.equals(MagicRecipeNetwork.decode(bytes)),"Lossless standard catalogue");
        h.assertTrue(index.skipped()==0,"All shipped station recipes must be readable");
        h.assertTrue(cards.stream().allMatch(c->!c.method().isBlank()&&!c.needs().isEmpty()),"Every card has an action and inputs");
        h.assertTrue(cards.stream().noneMatch(c->c.id().endsWith("/protection_5")),"Hide levels above the apparatus limit");
        h.assertTrue(cards.stream().anyMatch(c->c.cost().contains("XP points")),"Glyph XP");
        h.assertTrue(cards.stream().anyMatch(c->c.layout().equals("forge")&&c.label().startsWith("Upgrade")),"Tier upgrade");
        h.assertTrue(cards.stream().anyMatch(c->c.layout().equals("gate")&&c.cost().contains("100,000")),"Both pool costs");
        h.assertTrue(cards.stream().anyMatch(c->c.layout().equals("plate")&&c.cost().contains("mana")),"Terra plate");
        h.assertTrue(cards.stream().flatMap(c->c.needs().stream()).anyMatch(n->n.count()>1),"Repeated offerings");
        h.assertTrue(cards.stream().flatMap(c->c.needs().stream()).anyMatch(n->n.options().size()>1),"Tag alternatives");
        boolean rejected=false;
        try{MagicRecipeNetwork.decode(Arrays.copyOf(bytes,bytes.length-1));}catch(RuntimeException e){rejected=true;}
        h.assertTrue(rejected,"Reject truncated reply");
        var big=new MagicRecipes.Index(Collections.nCopies(5000,cards.getFirst()),3);
        var capped=MagicRecipeNetwork.encode(big);
        var read=MagicRecipeNetwork.decode(capped);
        h.assertTrue(capped.length<=800000 && read.cards().size()+read.skipped()==5003,"Bound the reply and report omissions");
        h.succeed();
    }

    @GameTest public void surveyFindsWrongStonesAndBlockedFrames(GameTestHelper h){
        var cards=MagicRecipes.collect(h.getLevel().getServer()).cards();
        h.assertTrue(cards.stream().anyMatch(c->c.station().getPath().endsWith("pure_daisy") && c.output().getPath().equals("snow_block")
                && c.needs().getFirst().options().getFirst().getPath().equals("water_bucket")),"Explain water placement");
        h.assertTrue(cards.stream().anyMatch(c->c.output().getPath().equals("jugtania_brew_flask") && c.cost().contains("6 doses")),"Flask cost");
        BlockPos centre=new BlockPos(-31,121,17);
        for(String type:List.of("gate","plate","forge")){
            var plan=new RitualSurvey(cards.stream().filter(c->c.layout().equals(type)).findFirst().orElseThrow());
            Map<BlockPos,BlockState> placed=new HashMap<>();
            for(boolean upper:List.of(false,true))for(int i=0;i<plan.size();i++)for(int j=0;j<plan.size();j++){
                char c=plan.symbol(upper,i,j);
                if(c=='*'||c=='.')continue;
                var block=BuiltInRegistries.BLOCK.getValue(plan.material(c));
                h.assertTrue(block!=Blocks.AIR,"Registered layout block "+c);
                placed.put(plan.cell(centre,false,upper,i,j),block.defaultBlockState());
            }
            java.util.function.Function<BlockPos,BlockState> read=p->placed.getOrDefault(p,Blocks.AIR.defaultBlockState());
            var good=plan.check(centre,read);
            h.assertTrue(good.issues().isEmpty() && (!plan.gate() || !good.alongX()),"Correct "+type+" "+good);
            if(plan.forge())h.assertTrue(good.stands()==8,"All stands counted");
            BlockPos wrong=plan.gate()?centre.above(2):centre.below();
            placed.put(wrong,Blocks.COBBLESTONE.defaultBlockState());
            var errors=plan.check(centre,read).issues();
            h.assertTrue(errors.size()==1 && errors.getFirst().pos().equals(wrong),"Mark only the wrong cell "+errors);
            h.assertTrue(!plan.check(centre,p->null).issues().isEmpty(),"Unavailable cells cannot count as a match");
        }
        h.succeed();
    }

    @GameTest public void ritualLayersMatchMaterials(GameTestHelper h){
        Map<Character,Integer> counts=new HashMap<>();
        int stands=0;
        for(int z=-4;z<=4;z++)for(int x=-4;x<=4;x++){
            char stone=MagicLayouts.floor(x,z);
            counts.merge(stone,1,Integer::sum);
            if(MagicLayouts.stand(x,z)){
                h.assertTrue(stone=='A',"Every offering sits above a gilded stone");
                stands++;
            }
        }
        h.assertTrue(stands==8 && counts.get('A')==9 && counts.get('C')==4 && counts.get('P')==48,"Forge ring "+counts);
        counts.clear();
        for(int y=0;y<=4;y++)for(int x=-2;x<=2;x++)counts.merge(MagicLayouts.gate(x,y),1,Integer::sum);
        h.assertTrue(counts.get('.')==9 && counts.get('L')==8 && counts.get('F')==1 && counts.get('G')==3,"Gate "+counts);
        h.succeed();
    }
}
