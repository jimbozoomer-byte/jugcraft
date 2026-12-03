package io.github.jimbozoomer.jugcraft.town;

import java.util.ArrayList;
import java.util.HashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class WesternOutdoorGameTests {
    @GameTest public void publicFrontageMatchesTheOriginalJournal(GameTestHelper h) {
        var edits=WesternPublicWorks.get().changes;
        var revised=WesternDistrictPlan.waterfrontWithShops().withChanges(edits);
        h.assertTrue(revised.size()==WesternDistrictPlan.waterfront().size(),"All before-image indices survive");
        var stage=new BlockPos(-161,-47,133);
        boolean supportsMime=false;
        int clock=0, posts=0;
        for (var change:edits) {
            String block=BuiltInRegistries.BLOCK.getKey(change.replacement().getBlock()).getPath();
            if(block.equals("customs_clock_tile")) clock++;
            if(block.equals("victorian_gas_lamp_post") || block.equals("victorian_opal_lamp_post")) posts++;
            if(change.local().equals(stage)) supportsMime=change.replacement().is(Blocks.DARK_OAK_PLANKS);
        }
        h.assertTrue(clock==50 && posts==140,"Two complete clock dials and twenty seven-cell standards");
        h.assertTrue(supportsMime && DistrictResidents.post(23).local().equals(stage.above()),"Mime stands on the parquet stage");
        h.succeed();
    }

    @GameTest public void mimeUsesTheParkResidentAndGreetsVisitors(GameTestHelper h) {
        var post=DistrictResidents.post(23);
        var stage=h.absolutePos(new BlockPos(1,2,1));
        var mime=DistrictResidents.create(h.getLevel(),post,stage);
        h.assertTrue(mime!=null && mime.skin().equals("park_mime") && mime.role().equals("park_mime")
                && mime.home().equals(stage) && mime.getMainHandItem().isEmpty(),"Park resident spawns in costume at the stage");
        var origin=stage.subtract(post.local());
        mime.civicPost=post.id();
        mime.setUUID(DistrictResidents.identity(post,origin,"park-test"));
        h.assertTrue(DistrictResidents.belongsToInstallation(mime,origin,"park-test")
                && !DistrictResidents.belongsToInstallation(mime,origin,"other-install"),"One performer belongs to this installation");
        var visitor=h.makeMockServerPlayerInLevel();
        h.assertTrue(mime.talkTo(visitor,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction()
                && visitor.containerMenu==visitor.inventoryMenu,"A visitor receives a mime greeting");
        h.succeed();
    }

    @GameTest public void surveyedOutdoorPlansProtectEditsAndRestoreEveryCell(GameTestHelper h) {
        var level=h.getLevel();
        var anchor=h.absolutePos(new BlockPos(1500,140,1500));
        for(var site:WesternOutdoorWorks.Site.values()) {
            var plan=site.plan();
            var original=new ArrayList<BlockState>();
            var chunks=new HashSet<net.minecraft.world.level.ChunkPos>();
            for(var cell:plan.cells) {
                var pos=anchor.offset(cell.at());
                var chunk=net.minecraft.world.level.ChunkPos.containing(pos);
                if(chunks.add(chunk)) level.getChunk(chunk.x(),chunk.z());
                original.add(level.getBlockState(pos));
            }
            try {
                for(var cell:plan.cells) TownBuilder.set(level,anchor.offset(cell.at()),cell.before());
                String problem=plan.check(level,anchor,false,false);
                h.assertTrue(problem==null,"Survey accepts the reference: "+problem);
                var changed=plan.cells.stream().filter(c->c.before()!=c.after()).findFirst().orElseThrow();
                var target=anchor.offset(changed.at());
                TownBuilder.set(level,target,Blocks.DIAMOND_BLOCK.defaultBlockState());
                h.assertTrue(plan.check(level,anchor,false,false)!=null && level.getBlockState(target).is(Blocks.DIAMOND_BLOCK),
                        "A later player block prevents applying the whole route");
                TownBuilder.set(level,target,changed.after());
                h.assertTrue(plan.check(level,anchor,false,false)!=null && plan.check(level,anchor,false,true)==null,
                        "Only a recorded interrupted operation accepts a mix of source and target states");
                plan.write(level,anchor,false);
                problem=plan.check(level,anchor,true,false);
                h.assertTrue(problem==null,"Completed route matches the rollback target: "+problem);
                if (site==WesternOutdoorWorks.Site.LANTERNHILL) {
                    var shelfPos=anchor.offset(-127,-22,70);
                    var shelf=(net.minecraft.world.Container)level.getBlockEntity(shelfPos);
                    h.assertTrue(shelf!=null,"The sledwright has a functional display shelf");
                    shelf.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD));
                    h.assertTrue(plan.check(level,anchor,true,false)!=null,"Rollback retains an occupied display shelf");
                    h.assertTrue(shelf.getItem(0).is(net.minecraft.world.item.Items.EMERALD),"The stored cargo remains on its shelf");
                    shelf.removeItem(0,1);
                    var wheel=anchor.offset(-152,-46,139);
                    var state=level.getBlockState(wheel);
                    level.setBlock(wheel,state.cycle(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED),3);
                    h.assertTrue(plan.check(level,anchor,true,false)==null,"A stopped goblin wheel and empty shelf can be taken down");
                }
                plan.write(level,anchor,true);
                h.assertTrue(plan.check(level,anchor,false,false)==null,"Every surveyed state restored");
            } finally {
                for(int i=plan.cells.size()-1;i>=0;i--) TownBuilder.set(level,anchor.offset(plan.cells.get(i).at()),original.get(i));
            }
        }
        h.succeed();
    }
}
