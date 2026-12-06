package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Krampus {
    public static final ResourceKey<Level> HOLLOW = ResourceKey.create(Registries.DIMENSION, Jugcraft.id("krampus_hollow"));
    public static EntityType<WinterCourt> ELF, THIEF, KING;
    private static final Map<String,Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String,Item> ITEMS = new LinkedHashMap<>();

    private Krampus() {}
    public static Block block(String name) { return BLOCKS.get(name); }
    public static Item item(String name) { return ITEMS.get(name); }

    static Item tribute(String name) {
        return BuiltInRegistries.ITEM.getValue(Jugcraft.id("krampus_"+name));
    }

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("crooked_grove"),CrookedGrove.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("lost_carols"),LostCarols.CODEC);
        for (String id : new String[]{"wine_ribbon","ash_mint","black_icing","mourning_planks","black_parcel","plum_parcel"})
            tile(id,Blocks.SPRUCE_PLANKS,0);
        for (String id : new String[]{"bellstone","gilt_bellstone","cloven_tiles","winter_ledger"})
            tile(id,Blocks.DEEPSLATE_BRICKS,0);
        tile("ember_glass",Blocks.SHROOMLIGHT,13);
        tile("ghostlight",Blocks.SHROOMLIGHT,12);
        for (var lord:CourtLord.ALL) if (lord!=CourtLord.KING) tile(lord.altar,Blocks.CHISELED_DEEPSLATE,8);
        for (String id:new String[]{"plum_velvet","rose_marble","sugar_lattice","tin_livery","regiment_check","clockwork_brass",
                "honey_wax","votive_tile","smoked_amber","pine_livery","coal_checker","midnight_post"})
            tile(id,Blocks.DEEPSLATE_TILES,id.equals("smoked_amber")?12:0);
        item("crossing_bell",p->new CrossingBell(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
        item("stolen_ribbon",p->new Seal(p,false,false));
        item("winter_seal",p->new Seal(p.rarity(Rarity.RARE),true,false));
        item("rimeheart",p->new Item(p.rarity(Rarity.RARE)));
        item("midnight_star",p->new Star(p.stacksTo(1).rarity(Rarity.EPIC)));
        item("royal_seal",p->new Seal(p.rarity(Rarity.EPIC),true,true));
        item("black_mark",Item::new);
        item("wayfinder",p->new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)) {
            @Override public InteractionResult use(Level level,Player user,InteractionHand hand) {
                if (user instanceof ServerPlayer sp) Crossing.guide(sp);
                return InteractionResult.SUCCESS;
            }
        });
        item("aurora_bridle",p->new io.github.jimbozoomer.jugcraft.menagerie.AuroraHart.Bridle(p.stacksTo(1).rarity(Rarity.EPIC)));
        for (String id:new String[]{"glass_rose","brass_key","living_wick","false_stamp"})
            item(id,p->new Item(p.rarity(Rarity.RARE)));
        for (var gift:CourtGifts.Favor.values()) item(gift.id,p->new CourtGifts(p,gift));
        item("long_night_crown",CourtGifts.Crown::new);
        ELF = creature("cinder_elf",.65F,1.46F,1.12F,28,.26,4);
        THIEF = creature("bell_thief",.65F,1.46F,1.12F,22,.32,3);
        for (var lord:CourtLord.ALL)
            lord.type=creature(lord.id,lord.width,lord.height,lord.height*.78f,lord.health,lord.speed,lord.damage);
        KING=CourtLord.KING.type;
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
            .register(out -> BLOCKS.values().forEach(b -> out.accept(b)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(out -> ITEMS.values().forEach(i -> out.accept(i)));
        CourtWarning.register();
        Crossing.register();
    }

    private static void tile(String name, Block template, int light) {
        var id = Jugcraft.id("krampus_"+name);
        var key = ResourceKey.create(Registries.BLOCK,id);
        var settings=BlockBehaviour.Properties.ofFullCopy(template).lightLevel(s->light).setId(key);
        boolean invitation=java.util.Arrays.stream(CourtLord.ALL).anyMatch(l->l.altar.equals(name));
        var b=Registry.register(BuiltInRegistries.BLOCK,key,invitation ? new Block(settings) {
            @Override protected InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state,
                    Level world,net.minecraft.core.BlockPos pos,Player p,net.minecraft.world.phys.BlockHitResult hit) {
                if (!p.getMainHandItem().isEmpty() || p.getOffhandItem().getItem() instanceof Seal)
                    return InteractionResult.PASS;
                if (p instanceof ServerPlayer sp)
                    sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("hint.jugcraft.krampus."+name));
                return InteractionResult.SUCCESS;
            }
        } : new Block(settings));
        BLOCKS.put(name,b);
        var ik = ResourceKey.create(Registries.ITEM,id);
        Registry.register(BuiltInRegistries.ITEM,ik,new BlockItem(b,new Item.Properties().useBlockDescriptionPrefix().setId(ik)));
    }

    private static void item(String name, Function<Item.Properties,Item> factory) {
        var key = ResourceKey.create(Registries.ITEM,Jugcraft.id("krampus_"+name));
        ITEMS.put(name,Registry.register(BuiltInRegistries.ITEM,key,factory.apply(new Item.Properties().setId(key))));
    }

    private static EntityType<WinterCourt> creature(String name,float w,float h,float eyes,double hp,double speed,double damage) {
        var key = ResourceKey.create(Registries.ENTITY_TYPE,Jugcraft.id(name));
        var type = Registry.register(BuiltInRegistries.ENTITY_TYPE,key,
            EntityType.Builder.<WinterCourt>of(WinterCourt::new,MobCategory.MONSTER).sized(w,h)
                .eyeHeight(eyes).clientTrackingRange(10).build(key));
        FabricDefaultAttributeRegistry.register(type,WinterCourt.attributes(hp,speed,damage));
        if (name.equals("cinder_elf") || name.equals("bell_thief")) SpawnPlacements.register(type,SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,world,reason,pos,random) ->
                world.getLevel().dimension().equals(HOLLOW) && pos.getY()>=58
                && (Math.abs(pos.getX())>=24 || Math.abs(pos.getZ())>=24)
                && world.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,pos)<=7
                && Monster.checkAnyLightMonsterSpawnRules(t,world,reason,pos,random));
        return type;
    }

    private static final class CrossingBell extends Item {
        CrossingBell(Properties p) { super(p); }
        @Override public InteractionResult use(Level level,Player p,InteractionHand hand) {
            return p instanceof net.minecraft.server.level.ServerPlayer sp ? Crossing.ring(sp) : InteractionResult.SUCCESS;
        }
    }

    private static final class Seal extends Item {
        private final boolean king, crowned;
        Seal(Properties p,boolean king,boolean crowned) { super(p); this.king=king; this.crowned=crowned; }
        @Override public InteractionResult useOn(UseOnContext c) {
            var lord=CourtLord.invitedBy(c.getLevel().getBlockState(c.getClickedPos()).getBlock());
            if (lord==null || king!=(lord==CourtLord.KING)) return InteractionResult.PASS;
            if (c.getPlayer() instanceof net.minecraft.server.level.ServerPlayer p) {
                if (!WinterCourt.call(p,c.getClickedPos(),lord,crowned)) return InteractionResult.FAIL;
                c.getItemInHand().consume(1,p);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Star extends Item {
        Star(Properties p) { super(p); }
        @Override public void inventoryTick(ItemStack stack,ServerLevel world,Entity holder,EquipmentSlot slot) {
            if (slot!=EquipmentSlot.OFFHAND || !(holder instanceof Player player) || player.tickCount%40!=0) return;
            // A duration above 200 ticks prevents the vanilla night vision warning flash while held.
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,300,0,true,false,true));
            player.addEffect(new MobEffectInstance(MobEffects.HASTE,80,0,true,false,true));
        }
    }
}
