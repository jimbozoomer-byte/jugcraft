package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.*;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;

/** Opt-in studies. Read a small arrangement, preview privately, print only on use with a canvas. */
public final class DreamWorkshop {
    private DreamWorkshop() {}
    public static final List<String> VOICES=List.of("morel","bonnet","chanterelle","inkcap","oyster","puffball");
    public static final List<String> SKIES=List.of("first_light","open_meadow","high_dunes","salt_coast","snow_peaks",
            "amber_evening","star_field","polar_veil","rain_garden","storm_front");
    public static final List<String> ORDERS=List.of("LMF","LFM","MLF","MFL","FLM","FML");
    public static final Map<String,Block> blocks=new LinkedHashMap<>();
    public static Block stump, prism, loom, panel;

    public static void register() {
        stump=block("listening_stump",Blocks.OAK_PLANKS,5,p->new Station(p,new double[]{1,0,1,15,15,15},ReverieScene.CHOIR,-1));
        prism=block("sky_prism",Blocks.GOLD_BLOCK,7,p->new Station(p,new double[]{1,0,1,15,16,15},ReverieScene.SKY,-1));
        loom=block("folding_loom",Blocks.LOOM,4,p->new Station(p,new double[]{0,0,1,16,16,15},ReverieScene.WEAVE,-1));
        panel=block("folded_weave",Blocks.WOOL.white(),0,FoldedWeave::new);
        FoldedWeave.register(panel);
        for (String name:VOICES) block(name+"_chime",Blocks.OAK_PLANKS,6,p->new ChoirChime(p,VOICES.indexOf(name)));
        for (String name:SKIES) block(name+"_lantern",Blocks.GOLD_BLOCK,13,
                p->new Station(p,new double[]{2,0,2,14,16,14},ReverieScene.SKY,SKIES.indexOf(name)));
        ShadowTheatre.register();
        TideBasin.register();
        DreamDuet.register();
        ReverieScene.register();
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out->blocks.values().forEach(b->out.accept(b.asItem())));
    }
    static Block block(String name,Block parent,int light,java.util.function.Function<BlockBehaviour.Properties,Block> make) {
        var id=Jugcraft.id("reverie_"+name);
        var key=ResourceKey.create(Registries.BLOCK,id);
        var props=BlockBehaviour.Properties.ofFullCopy(parent).lightLevel(s->light).setId(key);
        if (!name.endsWith("_mosaic")) props.noOcclusion();
        if (name.equals("folded_weave")) props.noCollision();
        var b=Registry.register(BuiltInRegistries.BLOCK,key,make.apply(props));
        var item=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix();
        Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(b,item));
        blocks.put(name,b);
        return b;
    }
    public static Component text(String key,Object... values) {
        return Component.translatable("message.jugcraft.reverie."+key,values);
    }
    static InteractionResult say(ServerPlayer p,String key,Object... values) {
        p.sendSystemMessage(text(key,values));
        return InteractionResult.SUCCESS;
    }
    private static int arrangement(Level level,BlockPos pos,Direction front) {
        StringBuilder order=new StringBuilder();
        for (int i=-1;i<=1;i++) {
            var cell=pos.relative(front.getOpposite()).relative(front.getCounterClockWise(),i);
            if (!level.hasChunkAt(cell)) return -1;
            var s=level.getBlockState(cell);
            order.append(s.is(BlockTags.LOGS)?'L':s.is(BlockTags.LEAVES)?'F':
                    s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK)
                    || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.SHROOMLIGHT)?'M':'?');
        }
        return ORDERS.indexOf(order.toString());
    }
    public static int exposure(ServerLevel level,BlockPos pos) {
        // The light engine can trail a newly placed roof by a tick. Inspect the column
        // on exposure only so a skylight works immediately, even under clear glass.
        int top=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,pos.getX(),pos.getZ());
        for (int y=pos.getY()+1;y<top;y++)
            if (!level.getBlockState(new BlockPos(pos.getX(),y,pos.getZ())).propagatesSkylightDown()) return -1;
        var biome=level.getBiome(pos);
        var precipitation=biome.value().getPrecipitationAt(pos,level.getSeaLevel());
        boolean snow=precipitation==Biome.Precipitation.SNOW || biome.is(Biomes.SNOWY_PLAINS)
                || biome.is(Biomes.ICE_SPIKES) || biome.is(Biomes.SNOWY_TAIGA);
        return sky(Math.floorMod(level.getOverworldClockTime(),24000),snow,biome.is(BiomeTags.IS_OCEAN)
                || biome.is(BiomeTags.IS_BEACH),biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS),
                level.isRaining() && precipitation==Biome.Precipitation.RAIN,level.isThundering());
    }
    public static int sky(int tick,boolean snow,boolean coast,boolean desert,boolean rain,boolean thunder) {
        if (rain) return thunder?9:8;
        if (tick>=23000 || tick<1000) return 0;
        if (tick>=11000 && tick<13000) return 5;
        if (tick>=13000) return snow?7:6;
        return snow?4:coast?3:desert?2:1;
    }

    static boolean reach(ServerPlayer p,BlockPos pos) {
        if (!p.isAlive() || p.isSpectator() || Authority.isStandIn(p) || !p.isWithinBlockInteractionRange(pos,0)
                || p.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))>36) return false;
        var world=p.level();
        BlockPos from=p.blockPosition();
        for (int x=Math.min(from.getX(),pos.getX())>>4;x<=Math.max(from.getX(),pos.getX())>>4;x++)
            for (int z=Math.min(from.getZ(),pos.getZ())>>4;z<=Math.max(from.getZ(),pos.getZ())>>4;z++)
                if (!world.hasChunkAt(new BlockPos(x<<4,pos.getY(),z<<4))) return false;
        var hit=world.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(pos),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        return hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(pos);
    }

    static final class Station extends FacingDecorationBlock {
        private final int kind,plate;
        Station(Properties props,double[] shape,int kind,int plate) { super(props,shape);this.kind=kind;this.plate=plate; }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player who,BlockHitResult hit) {
            return who instanceof ServerPlayer p?use(p,pos,state,ItemStack.EMPTY):InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level l,BlockPos pos,Player who,InteractionHand hand,BlockHitResult hit) {
            // A held building block must be able to extend a frieze without opening the replay.
            if (held.getItem() instanceof BlockItem) return InteractionResult.PASS;
            if (hand!=InteractionHand.MAIN_HAND || (!held.isEmpty() && !held.is(PsychedelicPharmacy.item("study_canvas"))))
                return super.useItemOn(held,state,l,pos,who,hand,hit);
            return who instanceof ServerPlayer p?use(p,pos,state,held):InteractionResult.SUCCESS;
        }

        private InteractionResult use(ServerPlayer p,BlockPos pos,BlockState state,ItemStack held) {
            if (!reach(p,pos) || !p.level().getBlockState(pos).equals(state)
                    || !RateGate.allow(p,"reverie_stage",3)) return InteractionResult.FAIL;
            Direction front=state.getValue(FACING);
            if (plate>=0) {
                new ReverieScene(pos,front,kind==ReverieScene.SKY?ReverieScene.REPLAY:kind,plate).show(p);
                return InteractionResult.SUCCESS;
            }
            if (!JugcraftConfig.isFeatureEnabled("agriculture") || !DreamStudies.available(p)
                    || !p.mayBuild() || !Authority.mayChange(p.level(),p,pos)) return say(p,"place");
            var off=p.getOffhandItem();
            boolean copy=kind==ReverieScene.WEAVE && off.is(panel.asItem());
            if (!copy) {
                if (DreamStudies.folio(p).isEmpty()) return say(p,"folio");
                int sight=PsychedelicPharmacy.sight(p);
                if ((kind==ReverieScene.CHOIR || kind==ReverieScene.THEATRE || kind==ReverieScene.TIDE) && sight<1) return say(p,"sight");
                if (kind==ReverieScene.SKY && !Pharmacology.activeProfile(p,PsychedelicPharmacy.MESCALINE)) return say(p,"resonance");
                if (kind==ReverieScene.WEAVE && sight<2) return say(p,"pattern");
            }
            long design;
            ItemStack reward;
            if (kind==ReverieScene.CHOIR) {
                int n=arrangement(p.level(),pos,front);
                if (n<0) return say(p,"garden");
                design=n;
                reward=new ItemStack(blocks.get(VOICES.get(n)+"_chime"));
            } else if (kind==ReverieScene.SKY) {
                int n=exposure(p.level(),pos);
                if (n<0) return say(p,"roof");
                design=n;
                reward=new ItemStack(blocks.get(SKIES.get(n)+"_lantern"));
            } else if (kind==ReverieScene.TIDE) {
                int n=TideBasin.read(p.level(),pos,front);
                if (n<0) return say(p,n==TideBasin.NO_BED?"tide_base":n==TideBasin.PARTIAL?"tide_row":"tide_water");
                long time=p.level().getOverworldClockTime();
                if (!TideBasin.open(time)) return say(p,"tide_wait",TideBasin.remaining(time));
                design=n;
                reward=new ItemStack(TideBasin.prize(n),n==TideBasin.CROWN?1:8);
            } else if (kind==ReverieScene.THEATRE) {
                int n=ShadowTheatre.read(p.level(),pos,front);
                if (n<0) return say(p,"cast");
                design=n;
                reward=new ItemStack(ShadowTheatre.lantern(n));
            } else {
                design=copy?FoldedWeave.pattern(off):FoldedWeave.read(p.level(),pos,front,off.is(Items.FEATHER));
                if (design<0) return say(p,"wool");
                reward=FoldedWeave.stack(design,8);
            }
            new ReverieScene(pos,front,kind,design).show(p);
            if (kind==ReverieScene.CHOIR) ChoirChime.listen(p,(int)design);
            if (held.isEmpty()) return say(p,"preview",reward.getCount(),reward.getHoverName());
            if (!held.is(PsychedelicPharmacy.item("study_canvas"))) return InteractionResult.FAIL;
            if (!room(p,reward)) return say(p,"room");
            var name=reward.getHoverName();
            int count=reward.getCount();
            deliver(p,reward,held);
            ReverieIndex.note(DreamStudies.folio(p),kind,design);
            p.getInventory().setChanged();
            p.sendOverlayMessage(text("printed",count,name));
            return InteractionResult.SUCCESS;
        }
    }

    static void deliver(ServerPlayer p,ItemStack reward,ItemStack held) {
        // Ordinary add prefers the off-hand master. Fill exactly the storage checked
        // by room(), including an eight-panel order split across two partial stacks.
        var inv=p.getInventory();
        for (int pass=0;pass<2 && !reward.isEmpty();pass++) {
            for (int i=0;i<36 && !reward.isEmpty();i++) {
                var s=inv.getItem(i);
                if (pass==0 ? !s.isEmpty() && ItemStack.isSameItemSameComponents(s,reward)
                        && s.getCount()<s.getMaxStackSize() : s.isEmpty()) {
                    int n=Math.min(reward.getCount(),s.isEmpty()?reward.getMaxStackSize():s.getMaxStackSize()-s.getCount());
                    inv.setItem(i,reward.copyWithCount(s.getCount()+n));
                    reward.shrink(n);
                }
            }
        }
        held.consume(1,p);
        p.getInventory().setChanged();
    }

    // Preflight the complete batch. Inventory.add can split a stack before returning false
    // or silently discard creative overflow. Keep the canvas untouched on shortage.
    static boolean room(ServerPlayer p,ItemStack reward) {
        int space=0;
        for (int i=0;i<36;i++) {
            ItemStack s=p.getInventory().getItem(i);
            if (s.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(s,reward)) space+=s.getMaxStackSize()-s.getCount();
        }
        return space>=reward.getCount();
    }
}
