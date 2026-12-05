package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

public final class ReverieGameTests {
    static void vision(ServerPlayer p,DrugProfile profile) {
        p.setAttached(Pharmacology.STATE,new DrugState(List.of(new DrugState.Dose(profile.id(),300,250,0,0)),List.of(),0));
        p.addEffect(new MobEffectInstance(profile.marker(),4900,0,false,false,false));
        if (DreamStudies.folio(p).isEmpty()) p.getInventory().setItem(18,new ItemStack(DreamStudies.FOLIO));
    }
    static void use(ServerPlayer p,BlockPos pos) {
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
    }
    static Item canvas() { return PsychedelicPharmacy.item("study_canvas"); }
    private static ServerPlayer place(GameTestHelper h,BlockPos pos,Block b,Direction facing) {
        var p=TestPlayers.survivor(h);
        h.getLevel().setBlockAndUpdate(pos,b.defaultBlockState().setValue(FacingDecorationBlock.FACING,facing));
        var feet=Vec3.atBottomCenterOf(pos.relative(facing,2));
        h.getLevel().setBlockAndUpdate(BlockPos.containing(feet).below(),Blocks.STONE.defaultBlockState());
        p.snapTo(feet.x,feet.y,feet.z,facing.getOpposite().toYRot(),21);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(canvas(),2));
        return p;
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void woolToWallAndBack(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,DreamWorkshop.loom,Direction.NORTH);
        var l=h.getLevel();
        vision(p,PsychedelicPharmacy.LSD);
        for (int i=0;i<9;i++) l.setBlockAndUpdate(pos.offset(1-i%3,0,3-i/3),
                (i==0?Blocks.WOOL.red():Blocks.WOOL.blue()).defaultBlockState());
        use(p,pos);
        var inv=p.getInventory();
        var panel=DreamWorkshop.panel.asItem();
        h.assertTrue(inv.countItem(panel)==8 && inv.countItem(canvas())==1,"One canvas prints eight");
        var cloth=ItemStack.EMPTY;
        for (int i=0;i<36;i++) if (inv.getItem(i).is(panel)) { cloth=inv.getItem(i);inv.setItem(i,ItemStack.EMPTY);break; }
        long pattern=FoldedWeave.pattern(cloth);
        h.assertTrue(FoldedWeave.dye(pattern,0)==DyeColor.RED.getId() && FoldedWeave.dye(pattern,35)==DyeColor.RED.getId()
                && FoldedWeave.dye(pattern,1)==DyeColor.BLUE.getId(),"Read orientation and corner reflection");
        p.setItemInHand(InteractionHand.MAIN_HAND,cloth);
        var target=pos.north();
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        p.setShiftKeyDown(true);
        p.gameMode.useItemOn(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
        p.setShiftKeyDown(false);
        h.assertTrue(l.getBlockEntity(target) instanceof FoldedWeave.Cloth placed && placed.pattern()==pattern
                && l.getBlockState(target).getValue(BlockStateProperties.FACING)==Direction.NORTH,"Placed panel retains its design");
        var tag=l.getBlockEntity(target).saveWithFullMetadata(l.registryAccess());
        var restored=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(target,l.getBlockState(target),tag,l.registryAccess());
        h.assertTrue(restored instanceof FoldedWeave.Cloth saved && saved.pattern()==pattern,"Saved wall pattern");
        var notes=ReverieIndex.swatches(DreamStudies.folio(p).copy());
        h.assertTrue(notes.length==1 && notes[0]==pattern,"Swatch travels in the folio");
        l.destroyBlock(target,true,p);
        var drops=l.getEntitiesOfClass(ItemEntity.class,new AABB(target).inflate(1));
        h.assertTrue(drops.stream().anyMatch(e->e.getItem().is(panel) && FoldedWeave.pattern(e.getItem())==pattern),"Pattern survives breaking");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void noPartialPrintOrFreeDesign(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,DreamWorkshop.loom,Direction.EAST);
        var inv=p.getInventory();
        use(p,pos);
        h.assertTrue(inv.countItem(canvas())==2 && inv.countItem(DreamWorkshop.panel.asItem())==0,"No free design");
        var original=new ItemStack(DreamWorkshop.panel);
        original.set(FoldedWeave.PATTERN,12345L|FoldedWeave.TURN);
        p.setItemInHand(InteractionHand.OFF_HAND,original);
        for (int i=1;i<36;i++) inv.setItem(i,new ItemStack(Items.STONE,64));
        inv.setItem(1,original.copyWithCount(60));
        h.runAfterDelay(5,()->{
            use(p,pos);
            h.assertTrue(inv.getItem(1).getCount()==60 && inv.countItem(canvas())==2,"Insufficient total room leaves batch untouched");
            inv.setItem(2,original.copyWithCount(58));
        });
        h.runAfterDelay(11,()->{
            use(p,pos);
            h.assertTrue(inv.getItem(1).getCount()+inv.getItem(2).getCount()==126 && inv.countItem(canvas())==1
                    && p.getOffhandItem().getCount()==1,"Copy across partial stacks without another vision");
            h.succeed();
        });
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=45)
    public void allSixVoices(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,DreamWorkshop.stump,Direction.WEST);
        vision(p,PsychedelicPharmacy.PSILOCYBIN);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(canvas(),6));
        use(p,pos);
        h.assertTrue(p.getInventory().countItem(canvas())==6,"Missing arrangement preserves canvas");
        String[] orders={"LMF","LFM","MLF","MFL","FLM","FML"};
        for (int i=0;i<orders.length;i++) {
            int n=i;
            h.runAfterDelay(5+5*i,()->{
                for (int j=0;j<3;j++) {
                    Block b=switch(orders[n].charAt(j)) {
                        case 'L'->Blocks.OAK_LOG;
                        case 'M'->Blocks.MOSS_BLOCK;
                        default->Blocks.OAK_LEAVES;
                    };
                    h.getLevel().setBlockAndUpdate(pos.east().south(j-1),b.defaultBlockState());
                }
                use(p,pos);
                var chime=DreamWorkshop.blocks.get(DreamWorkshop.VOICES.get(n)+"_chime");
                h.assertTrue(p.getInventory().countItem(chime.asItem())==1 && p.getInventory().countItem(canvas())==5-n,"Voice "+n);
                h.assertTrue(ReverieIndex.marks(DreamStudies.folio(p))==(2<<n)-1,"Recorded each voice once");
                if (n==5) h.succeed();
            });
        }
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void skyBoundaries(GameTestHelper h) {
        int[][] samples={{23000,0},{999,0},{1000,1},{11000,5},{12999,5},{13000,6},{22999,6}};
        for (var s:samples) h.assertTrue(DreamWorkshop.sky(s[0],false,false,false,false,false)==s[1],"Sky time "+s[0]);
        h.assertTrue(DreamWorkshop.sky(5000,false,false,true,false,false)==2 && DreamWorkshop.sky(5000,false,true,false,false,false)==3
                && DreamWorkshop.sky(5000,true,false,false,false,false)==4 && DreamWorkshop.sky(18000,true,false,false,false,false)==7
                && DreamWorkshop.sky(5000,false,false,false,true,false)==8 && DreamWorkshop.sky(5000,false,false,false,true,true)==9,"Six landscape and weather plates");
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,DreamWorkshop.prism,Direction.NORTH);
        vision(p,PsychedelicPharmacy.MESCALINE);
        h.getLevel().setBlockAndUpdate(pos.above(3),Blocks.STONE.defaultBlockState());
        use(p,pos);
        h.assertTrue(p.getInventory().countItem(canvas())==2,"Roof prevents print");
        h.getLevel().setBlockAndUpdate(pos.above(3),Blocks.GLASS.defaultBlockState());
        h.runAfterDelay(6,()->{
            int n=DreamWorkshop.exposure(h.getLevel(),pos);
            h.assertTrue(n>=0,"Clear sky available");
            use(p,pos);
            h.assertTrue(p.getInventory().countItem(DreamWorkshop.blocks.get(DreamWorkshop.SKIES.get(n)+"_lantern").asItem())==1,"Captured local sky");
            h.assertTrue(ReverieIndex.marks(DreamStudies.folio(p))==(64<<n),"Correct sky recorded");
            h.succeed();
        });
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void cannotPrintThroughWalls(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var p=place(h,pos,DreamWorkshop.loom,Direction.SOUTH);
        var master=new ItemStack(DreamWorkshop.panel);
        p.setItemInHand(InteractionHand.OFF_HAND,master);
        h.getLevel().setBlockAndUpdate(pos.south().above(),Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(pos.south(),Blocks.STONE.defaultBlockState());
        use(p,pos);
        h.assertTrue(p.getMainHandItem().getCount()==2 && p.getInventory().getItem(1).isEmpty(),"Solid wall blocks copying");
        h.succeed();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void pressureChime(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(6,3,6));
        var l=h.getLevel();
        var p=TestPlayers.survivor(h);
        var b=DreamWorkshop.blocks.get("bonnet_chime");
        l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        l.setBlockAndUpdate(pos,b.defaultBlockState());
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        p.applyEffectsFromBlocks(p.position(),p.position()); // Mock connections do not send movement packets.
        h.runAfterDelay(6,()->{
            h.assertTrue(l.getBlockState(pos).getSignal(l,pos,Direction.NORTH)==15,"Walking through rings and powers");
            p.snapTo(pos.getX()+3,pos.getY(),pos.getZ(),0,0);
        });
        h.runAfterDelay(18,()->{
            h.assertTrue(l.getBlockState(pos).getSignal(l,pos,Direction.NORTH)==0,"Release after leaving");
            h.succeed();
        });
    }
}
