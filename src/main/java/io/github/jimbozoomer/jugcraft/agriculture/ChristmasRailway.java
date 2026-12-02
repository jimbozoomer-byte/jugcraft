package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A wind-up railway on one six-cell mat and the matching candy cottage from the owner's shelf. */
public final class ChristmasRailway extends MultiDecorationBlock implements EntityBlock {
    public static final String TRAIN = "christmas_toy_railway";
    public static final String HOUSE = "snow_roofed_candy_house";
    public static final int LAP_TICKS = 320;
    private static final int[][] CELLS = box(3, 1, 2);
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    private static final Map<Direction,VoxelShape[]> MAT = shapesOf(CELLS, new double[]{.25,0,.25,47.75,1,31.75});
    private static final Map<Direction,VoxelShape[]> OUTLINE = shapesOf(CELLS,
            new double[]{.25,0,.25,47.75,1,31.75}, new double[]{2,1,4,46,10.4,12},
            new double[]{2,1,20,46,10.4,28}, new double[]{1,1,11,10,10.4,21}, new double[]{38,1,11,47,10.4,21});
    public static BlockEntityType<Clockwork> CLOCKWORK;

    private ChristmasRailway(Properties properties) { super(properties); }

    public static void register() {
        var train = new ChristmasRailway(properties(TRAIN));
        registerItem(TRAIN, train);
        registerItem(HOUSE, new FacingDecorationBlock(properties(HOUSE), new double[]{1,0,2,15,15,14}));
        CLOCKWORK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id(TRAIN),
                FabricBlockEntityTypeBuilder.create(Clockwork::new, train).build());
        PlayerBlockBreakEvents.BEFORE.register((level,player,pos,state,entity)->{
            var above=pos.above();
            var display=level.getBlockState(above);
            return !display.is(train) || train.mayChangeWhole(level,train.masterPos(above,display),display.getValue(FACING),player);
        });
    }

    private static Properties properties(String id) {
        return Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion().strength(.65F)
                .pushReaction(PushReaction.IMMOVEABLE).setId(ResourceKey.create(Registries.BLOCK, Jugcraft.id(id)));
    }

    private static void registerItem(String id, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, Jugcraft.id(id), block);
        var key = ResourceKey.create(Registries.ITEM, Jugcraft.id(id));
        var item = Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(tab -> tab.accept(item));
    }

    @Override public int[][] cells() { return CELLS; }
    @Override public IntegerProperty partProperty() { return PART; }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE.get(state.getValue(FACING))[part(state)];
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MAT.get(state.getValue(FACING))[part(state)];
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var foot = context.getClickedPos();
        var facing = context.getHorizontalDirection().getOpposite();
        for (int i=0; i<CELLS.length; i++) {
            var pos=partPos(foot,facing,i);
            if (!level.hasChunkAt(pos) || !level.getFluidState(pos).isEmpty()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
                    || !level.isUnobstructed(defaultBlockState().setValue(FACING,facing).setValue(PART,i),pos,CollisionContext.empty())) return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override public boolean mayChangeWhole(Level level, BlockPos master, Direction facing, Player player) {
        for (int i=0;i<CELLS.length;i++) if (!level.hasChunkAt(partPos(master,facing,i))) return false;
        return super.mayChangeWhole(level,master,facing,player);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (direction==Direction.DOWN && !canSurvive(state,level,pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,level,ticks,pos,direction,neighborPos,neighbor,random);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level,pos,state,placer,stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Clockwork clock) {
            clock.started=level.getGameTime();
            clock.setChanged();
            level.sendBlockUpdated(pos,state,state,Block.UPDATE_CLIENTS);
        }
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return part(state)==MASTER ? new Clockwork(pos,state) : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var master=masterPos(pos,state);
        if (!level.hasChunkAt(master) || !(level.getBlockEntity(master) instanceof Clockwork clock)) return InteractionResult.PASS;
        if (!mayChangeWhole(level,master,state.getValue(FACING),player)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            clock.toggle(level.getGameTime());
            level.playSound(null,pos,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.45F,clock.running?1.2F:.85F);
            level.gameEvent(player,GameEvent.BLOCK_CHANGE,pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Persist the instant and position of the last start or stop. No server ticker or moving entities. */
    public static final class Clockwork extends BlockEntity {
        private boolean running=true;
        private long started;
        private int parked;
        public Clockwork(BlockPos pos, BlockState state) { super(CLOCKWORK,pos,state); }

        public float phase(long tick, float partial) {
            int elapsed = running ? Math.floorMod(tick-started,LAP_TICKS) : 0;
            return ((parked+elapsed)%LAP_TICKS + (running ? partial : 0)) / LAP_TICKS;
        }

        private void toggle(long tick) {
            if (running) parked=(parked+Math.floorMod(tick-started,LAP_TICKS))%LAP_TICKS;
            started=tick;
            running=!running;
            setChanged();
            if (level!=null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putBoolean("running",running); out.putLong("started",started); out.putInt("parked",parked);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            running=in.getBooleanOr("running",true); started=in.getLongOr("started",0); parked=Math.floorMod(in.getIntOr("parked",0),LAP_TICKS);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveCustomOnly(registries); }
    }
}
