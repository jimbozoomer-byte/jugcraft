package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

/** The Meridian is a shared destination. All its furnishings have ordinary block items. */
public final class Clockwork {
    public static final ResourceKey<Level> REALM = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("meridian"));
    static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static Item bearing, watch;
    private Clockwork() {}

    public static void register() {
        for (String tile : new String[]{"enamel", "star_tile", "rose_tile", "brass_frame", "cog_tile",
                "lapis_brick", "ivory_brick", "fluted_column", "dial_index", "sun_lens", "moon_lens", "dawn_frieze", "tide_frieze", "eclipse_frieze"}) {
            register(tile, tile.endsWith("_lens") ? 13 : 0, null);
        }
        for (String name:Hours.INLAYS) register(name,3,null);
        for (String name:Hours.GLASS) register(name,13,null);
        for (String name:Hours.KEYS) register(name,8,new double[]{1,0,2,15,15,14});
        for (String name:Hours.BOXES) register(name,10,new double[]{2,0,2,14,16,14});
        for (String name:Workshop.TILES) register(name,5,null);
        for (String name:Workshop.GIFTS) register(name,5,new double[]{1,0,1,15,16,15});
        Workshop.register();
        register("tower_clock",9,null);
        register("dial", 11, new double[]{1,0,1,15,16,15});
        register("orrery", 9, new double[]{1,0,1,15,16,15});
        register("hourglass", 6, new double[]{3,0,3,13,15,13});
        register("telescope", 0, new double[]{1,0,2,15,15,14});
        register("mantel_clock", 0, new double[]{1,0,4,15,15,12});
        register("music_box", 0, new double[]{2,0,2,14,13,14});
        register("star_lantern", 14, new double[]{3,0,3,13,16,13});
        register("prism_lamp", 13, new double[]{2,0,2,14,15,14});
        register("ledger", 0, new double[]{1,0,2,15,6,14});
        register("watch_tray", 0, new double[]{1,0,3,15,4,13});
        register("gear_press", 0, new double[]{1,0,2,15,16,14});
        register("tea_service", 0, new double[]{1,0,2,15,10,14});
        register("moon_blossom", 7, new double[]{2,0,2,14,15,14});
        register("celestial_globe", 0, new double[]{2,0,2,14,16,14});
        register("bell", 0, new double[]{2,0,3,14,16,13});
        register("star_chair", 0, new double[]{2,0,2,14,16,14});
        register("workbench", 0, new double[]{0,0,0,16,16,16});
        bearing = item("bearing", Item::new);
        watch = item("pocket_watch", p -> new Item(p.stacksTo(1)) {
            @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
                return player instanceof ServerPlayer s ? MeridianVisits.use(s, null) : InteractionResult.SUCCESS;
            }
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> {
            BLOCKS.values().forEach(b -> out.accept(b.asItem()));
            out.accept(bearing);
            out.accept(watch);
        });
        ClockworkElf.register();
        HourKeeper.register();
        Hours.register();
        MeridianVisits.register();
    }

    private static Item item(String name, java.util.function.Function<Item.Properties, Item> factory) {
        var key = ResourceKey.create(Registries.ITEM, Jugcraft.id("meridian_" + name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static void register(String name, int light, double[] bounds) {
        var key = ResourceKey.create(Registries.BLOCK, Jugcraft.id("meridian_" + name));
        var props = BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK).strength(1.2F)
                .lightLevel(s -> light).setId(key);
        Block block = name.equals("tower_clock") ? new TowerClock(props) : bounds == null ? new Block(props) : name.equals("music_box") ? new Chimes(props.noOcclusion(),bounds)
                : Hours.BOXES.contains(name) || Hours.KEYS.contains(name) ? new Resonator(props.noOcclusion(),bounds,name)
                : Workshop.GIFTS.contains(name) ? new PocketWorld(props.noOcclusion(),bounds,name)
                : new Furnishing(props.noOcclusion(), bounds, name);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        BLOCKS.put(name, block);
        item(name, p -> new BlockItem(block, p.useBlockDescriptionPrefix()));
    }

    private static class Furnishing extends FacingDecorationBlock {
        private final String name;

        Furnishing(Properties p, double[] bounds, String name) {
            super(p,bounds);
            this.name = name;
        }

        @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!name.equals("gear_press") || hand!=InteractionHand.MAIN_HAND || player.isShiftKeyDown())
                return super.useItemOn(held,state,level,pos,player,hand,hit);
            return MeridianPress.stamp(player,pos,held,player.getOffhandItem());
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (name.equals("dial")) {
                return player instanceof ServerPlayer s ? MeridianVisits.use(s,pos) : InteractionResult.SUCCESS;
            }
            if (name.equals("bell")) {
                if (level instanceof net.minecraft.server.level.ServerLevel server && !server.getBlockTicks().hasScheduledTick(pos,this)) {
                    level.playSound(null,pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(),
                            net.minecraft.sounds.SoundSource.BLOCKS,.7F,.7F);
                    server.scheduleTick(pos,this,10);
                }
                return InteractionResult.SUCCESS;
            }
            if (name.equals("mantel_clock") || name.equals("orrery")) {
                if (player instanceof ServerPlayer s) {
                    long time=s.level().getServer().overworld().getOverworldClockTime();
                    int phase=Math.floorMod(Math.floorDiv(time,24000L),8);
                    s.sendSystemMessage(name.equals("orrery")
                            ? net.minecraft.network.chat.Component.translatable("message.jugcraft.meridian.phase",phase+1,(8-phase)%8)
                            : TowerClock.time(s));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        @Override protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                net.minecraft.util.RandomSource random) {
            if (name.equals("bell")) level.playSound(null,pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                    net.minecraft.sounds.SoundSource.BLOCKS,.38F,1.4F);
        }
    }

    // One short music-box phrase, stored in block state so an unloaded chunk can finish it.
    private static final class Chimes extends Furnishing {
        private static final int[] NOTES={0,7,12,9,4,7,2,0};
        private static final int[] BEATS={6,6,10,4,8,6,10};
        private static final net.minecraft.world.level.block.state.properties.IntegerProperty NOTE =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("note",0,NOTES.length-1);

        Chimes(Properties p,double[] bounds) { super(p,bounds,"music_box"); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(NOTE);
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof net.minecraft.server.level.ServerLevel server && state.getValue(NOTE)==0)
                play(state,server,pos);
            return InteractionResult.SUCCESS;
        }

        @Override protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                net.minecraft.util.RandomSource random) {
            if (state.getValue(NOTE)!=0) play(state,level,pos);
        }

        private void play(BlockState state,net.minecraft.server.level.ServerLevel level,BlockPos pos) {
            int i=state.getValue(NOTE);
            level.playSound(null,pos,net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                    net.minecraft.sounds.SoundSource.BLOCKS,.55F,(float)Math.pow(2,NOTES[i]/12.0));
            level.setBlock(pos,state.setValue(NOTE,(i+1)%NOTES.length),Block.UPDATE_CLIENTS);
            if (i<BEATS.length) level.scheduleTick(pos,this,BEATS[i]);
        }
    }
}
