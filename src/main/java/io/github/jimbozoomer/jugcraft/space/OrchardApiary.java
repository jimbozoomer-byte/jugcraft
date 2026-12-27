package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** The colony lives in the block. A worker represents one trip, so unloading
 * the orchard can interrupt a flight without losing or duplicating a colony. */
final class OrchardApiary extends Block {
    static final IntegerProperty COMB = IntegerProperty.create("comb",0,3);
    static final EnumProperty<Direction> FACE = HorizontalDirectionalBlock.FACING;
    static final Block HOLLOW = box("silverbee_hollow");
    static final Block HIVE = box("silverbee_hive");
    static final Item HONEY = item("silver_comb",Item::new);
    static final Block TART = MoonDairy.serving("honey_pear_tart",9,.8f);
    static final Block RACK = block("pear_ripening_shelf",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS),Block::new);

    private static Block box(String name) {
        return block(name,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                .lightLevel(s -> s.getValue(COMB)*2),OrchardApiary::new);
    }

    static void register(){Silverbee.register();}

    private OrchardApiary(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(COMB,0).setValue(FACE,Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(COMB,FACE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos pos,Direction side){
        return s.getValue(COMB)*5;
    }

    @Override protected void onPlace(BlockState s,Level w,BlockPos at,BlockState old,boolean moving){
        super.onPlace(s,w,at,old,moving);
        if(w instanceof ServerLevel server && s.getValue(COMB)<3 && (!old.is(this) || old.getValue(COMB)==3))
            server.scheduleTick(at,this,20+server.getRandom().nextInt(40));
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState old, ServerLevel w, BlockPos pos, boolean moved) {
        // A replacement can have exactly the same state before the next entity tick.
        Silverbee.cancel(w,pos);
        super.affectNeighborsAfterRemoval(old,w,pos,moved);
    }

    @Override protected void tick(BlockState s,ServerLevel w,BlockPos at,RandomSource random){
        if(s.getValue(COMB)==3)return;
        Silverbee.launch(w,at,s);
        w.scheduleTick(at,this,360+random.nextInt(120));
    }

    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
        if(level instanceof ServerLevel w && player instanceof ServerPlayer p && !p.isSpectator()
                && w.getBlockState(at).equals(s) && Authority.mayChange(w,p,at)){
            int filled=s.getValue(COMB);
            if(filled==3){
                if(w.setBlockAndUpdate(at,s.setValue(COMB,0))){
                    w.scheduleTick(at,this,40);
                    Milkglass.give(p,new ItemStack(HONEY,2));
                    w.playSound(null,at,SoundEvents.BEEHIVE_SHEAR,SoundSource.BLOCKS,.7f,1.25f);
                    MoonTown.say(p,"comb_taken");
                }
            } else {
                String result=Silverbee.launch(w,at,s);
                MoonTown.say(p,result,filled);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
