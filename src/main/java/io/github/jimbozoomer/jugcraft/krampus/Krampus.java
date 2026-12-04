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
import net.minecraft.tags.FluidTags;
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

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("crooked_grove"),CrookedGrove.CODEC);
        for (String id : new String[]{"wine_ribbon","ash_mint","black_icing","mourning_planks","black_parcel","plum_parcel"})
            tile(id,Blocks.SPRUCE_PLANKS,0);
        for (String id : new String[]{"bellstone","gilt_bellstone","cloven_tiles","winter_ledger"})
            tile(id,Blocks.DEEPSLATE_BRICKS,0);
        tile("ember_glass",Blocks.SHROOMLIGHT,13);
        tile("ghostlight",Blocks.SHROOMLIGHT,12);
        item("crossing_bell",p->new CrossingBell(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
        item("stolen_ribbon",Item::new);
        item("winter_seal",p->new Seal(p.rarity(Rarity.RARE)));
        item("rimeheart",p->new Item(p.rarity(Rarity.RARE)));
        item("midnight_star",p->new Star(p.stacksTo(1).rarity(Rarity.EPIC)));
        ELF = creature("cinder_elf",.65F,1.46F,1.12F,28,.26,4);
        THIEF = creature("bell_thief",.65F,1.46F,1.12F,22,.32,3);
        KING = creature("krampus",1.24F,3.1F,2.39F,180,.26,9);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS)
            .register(out -> BLOCKS.values().forEach(b -> out.accept(b)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(out -> ITEMS.values().forEach(i -> out.accept(i)));
        Crossing.register();
    }

    private static void tile(String name, Block template, int light) {
        var id = Jugcraft.id("krampus_"+name);
        var key = ResourceKey.create(Registries.BLOCK,id);
        var b = Registry.register(BuiltInRegistries.BLOCK,key,new Block(BlockBehaviour.Properties.ofFullCopy(template)
            .lightLevel(s->light).setId(key)));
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
        if (!name.equals("krampus")) SpawnPlacements.register(type,SpawnPlacementTypes.ON_GROUND,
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
        Seal(Properties p) { super(p); }
        @Override public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().getBlockState(c.getClickedPos()).is(block("gilt_bellstone"))) return InteractionResult.PASS;
            if (c.getPlayer() instanceof net.minecraft.server.level.ServerPlayer p) {
                if (!WinterCourt.call(p,c.getClickedPos())) return InteractionResult.FAIL;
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
