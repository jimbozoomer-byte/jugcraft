package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.item;

/** A moored apothecary airship with an open landing fan and two wicker nursery barges. */
public final class OrchidFlotilla implements Feature {
    static final MapCodec<OrchidFlotilla> CODEC=MapCodec.unit(new OrchidFlotilla());
    static final int SPACING=224;
    static final Block SCORIA=block("venus_scoria",BlockBehaviour.Properties.ofFullCopy(Blocks.BASALT),Block::new);
    static final Block WICKER=block("cloudwillow_wicker",BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_PLANKS),Block::new);
    static final Block TIMBER=block("cloudwillow_deck",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS),Block::new);
    static final Block SILK=block("marigold_lift_silk",BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.YELLOW)),Block::new);
    static final Block BINDING=block("plum_lift_silk",BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.PURPLE)),Block::new);
    static final Block GLASS=block("orchid_greenhouse_glass",BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
            .strength(1.2f,9).noOcclusion(),p->new TransparentBlock(p){});
    static final Block PANE=block("orchid_greenhouse_pane",BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)
            .strength(1.2f,9).noOcclusion(),IronBarsBlock::new);
    static final Block LAMP=block("nectar_harbor_light",BlockBehaviour.Properties.ofFullCopy(Blocks.SHROOMLIGHT)
            .mapColor(MapColor.COLOR_YELLOW).lightLevel(s->14),HarborLight::new);
    static final Block BED=block("perfume_orchid_basket",BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_PLANKS)
            .noOcclusion().randomTicks().strength(.65f),OrchidBasket::new);
    static final Block CUSHION=block("floating_fleece_cushion",BlockBehaviour.Properties.of().strength(.4f)
            .sound(SoundType.WOOL).noOcclusion(),FleeceCushion::new);
    static final Block PERFUMES=QuayWare.make("orchid_perfumer_counter",Block.box(1,0,1,15,16,15),SoundType.BAMBOO);
    static final Block WORKBENCH=block("cloudwillow_riggers_bench",BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE),LunarTimber::workbenchBlock);
    static final Block CANVAS=block("orchid_market_canvas",BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.CYAN)),Block::new);
    static final Block RAIL=block("cloudwillow_rail",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE),FenceBlock::new);
    static final Block GATE=block("cloudwillow_hurdle",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE),
            p->new FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.OAK,p));
    static final Item FLEECE=item("buoyant_fleece",Item::new);
    static final Item NECTAR=item("orchid_nectar",p->new Item(p.food(new net.minecraft.world.food.FoodProperties.Builder()
            .nutrition(3).saturationModifier(.45f).build())));
    static final Item POLLEN=item("lantern_pollen",Item::new);

    private static final class HarborLight extends Block {
        HarborLight(Properties properties){super(properties);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos at,Player player,BlockHitResult hit){
            if(!world.dimension().equals(Spaceflight.VENUS) || !player.getMainHandItem().isEmpty()
                    || !player.getOffhandItem().isEmpty())return InteractionResult.PASS;
            if(world instanceof ServerLevel w && player instanceof ServerPlayer p){
                if(!HarborPassage.publicLight(w,at))return InteractionResult.PASS;
                if(p.isSecondaryUseActive())HarborPassage.reserve(p,at);
                else p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.lights"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    @Override public MapCodec<OrchidFlotilla> codec(){return CODEC;}
    static void register(){
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Jugcraft.id("orchid_flotilla"),CODEC);
        OrchidCrew.register();
    }
    static BlockPos center(long seed,BlockPos at){
        int i=Math.floorDiv(at.getX()+SPACING/2,SPACING), j=Math.floorDiv(at.getZ()+SPACING/2,SPACING);
        RandomSource wind=RandomSource.create(seed ^ 341873128712L*i ^ 132897987541L*j ^ 0x4f52434849444cL);
        return new BlockPos(i*SPACING+wind.nextInt(25)-12,133+wind.nextInt(17),j*SPACING+wind.nextInt(25)-12);
    }
    static BlockPos berth(long seed,BlockPos at){return center(seed,at).offset(0,1,26);}
    static BlockPos apothecary(BlockPos c){return c.offset(0,1,-6);}
    static BlockPos moth(BlockPos c){return c.offset(-29,3,0);}

    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){
        if(!world.getLevel().dimension().equals(Spaceflight.VENUS))return false;
        BlockPos middle=origin.offset(8,0,8), c=center(world.getSeed(),middle);
        if(Math.abs(c.getX()-middle.getX())>57 || Math.abs(c.getZ()-middle.getZ())>43)return false;
        var p=new BlockPos.MutableBlockPos();
        boolean[] placed={false};
        TownBuilder.eachColumn(ChunkPos.containing(origin),c,(wx,wz,x,z)->{
            int ax = Math.abs(x);
            if (ax > 42 || z < -35 || z > 33) return;
            // Only the central hull has a high envelope. Bound each outlying
            // deck separately to skip the open sky and the waterless gaps.
            int bottom, top;
            if (ax >= 22) {
                if (x < 0 && Math.abs(z) > 12) return;
                if (z < -12) { bottom = -6; top = 3; }
                else if (z > 12) { bottom = -3; top = -1; }
                else {
                    int deck = x < 0 ? 2 : -2;
                    bottom = deck - 3;
                    top = deck + 9;
                }
            } else if (ax > 11) {
                if (Math.abs(z) > 2) return;
                bottom = -2;
                top = 3;
            } else {
                bottom = -7;
                top = 23;
            }
            for (int y = bottom; y <= top; y++) {
                BlockState material=material(x,y,z);
                if(material==null)continue;
                p.set(wx,c.getY()+y,wz);
                if(world.isEmptyBlock(p))placed[0]|=world.setBlock(p,material,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return placed[0];
    }

    private static double square(double value){return value*value;}
    private static BlockState nursery(int x,int y,int z,boolean amber){
        int ax=Math.abs(x), az=Math.abs(z);
        double cut=ax+Math.max(0,az-6)*.8;
        if(az>12 || cut>10)return null;
        if(y==0)return (cut>8.7 || az==12 ? WICKER : TIMBER).defaultBlockState();
        if(y<0 && y>=-3 && cut<=10+y && az<=12+y
                && (y==-3 || cut>8+y || az>=11+y))return WICKER.defaultBlockState();
        if(y==1 && (ax==3 || ax==7) && (az==3 || az==7)){
            return BED.defaultBlockState().setValue(OrchidBasket.AMBER,amber ^ z<0)
                    .setValue(OrchidBasket.STAGE,(x+z)%3==0 ? 3 : 1);
        }
        if(ax==8 && az==6 && y>0 && y<=5)return WICKER.defaultBlockState();
        if(az==6 && ax<=8 && y==6)return (ax==8 ? LAMP : TIMBER).defaultBlockState();
        // One high striped sail shades each bed. A break down its middle leaves the aisle open to the sky.
        if(ax>=3 && ax<=8 && az<6 && y==7+(8-ax)/2)
            return ((z+6)%5==0 ? BINDING : amber ? SILK : GLASS).defaultBlockState();
        if(y==1 && ((az==12 && ax<=5 && (amber || ax>1)) || cut>9 && az>2))
            return WICKER.defaultBlockState();
        return null;
    }
    private static BlockState rails(boolean north,boolean east,boolean south,boolean west){
        return RAIL.defaultBlockState().setValue(FenceBlock.NORTH,north).setValue(FenceBlock.EAST,east)
                .setValue(FenceBlock.SOUTH,south).setValue(FenceBlock.WEST,west);
    }
    // The narrow gangplank leads into the south gate. A closed rail protects all four edges.
    private static BlockState shearingRaft(int x,int y,int z){
        int ax=Math.abs(x),az=Math.abs(z);
        if(ax>9 || az>9)return null;
        if(y==0 && (ax<=7 || az<=7))return (ax>=8 || az>=8 ? WICKER : TIMBER).defaultBlockState();
        if(y<0 && y>=-4 && Math.abs(ax-5)<=2 && az<=9-Math.abs(y+2)){
            int width=(y==-4 || y==-1)?1:2;
            if(Math.abs(ax-5)<=width)return (az==4 || az==7 ? BINDING : SILK).defaultBlockState();
        }
        if(y==1 && ax<=7 && az<=7 && (ax==7 || az==7)){
            if(z==7 && x==0)return GATE.defaultBlockState().setValue(FenceGateBlock.FACING,Direction.SOUTH);
            return rails(ax==7 && z> -7,az==7 && x<7,ax==7 && z<7,az==7 && x> -7);
        }
        if(y==1 && z==-5 && (x==-4 || x==-3))return CUSHION.defaultBlockState();
        if(ax==5 && az==5 && y>=1 && y<=4)return RAIL.defaultBlockState();
        if(z==-5 && ax<=5 && y==5)return (ax==5 ? LAMP : CANVAS).defaultBlockState();
        if(y==5 && z>=-4 && z<=-1 && ax<=5)return (ax>3 ? CANVAS : SILK).defaultBlockState();
        return null;
    }
    static BlockState material(int x,int y,int z){
        int ax=Math.abs(x), az=Math.abs(z);
        // A cargo berth extends from the lower nursery. The empty centre gives the full envelope room to launch.
        if(x>=22 && z>=13){
            int beam=Math.abs(x-32);
            if(z<=17 && beam<=1 && y==-2)return TIMBER.defaultBlockState();
            if(z>=18 && z<=31 && beam<=6){
                if(y==-2)return (beam==6 || z==31 ? WICKER : TIMBER).defaultBlockState();
                if(y==-3 && (beam==5 || z==20 || z==27))return WICKER.defaultBlockState();
                if(z==28 && x==37 && y==-1)
                    return io.github.jimbozoomer.jugcraft.agriculture.JugcraftAgriculture.block("mooring_post").defaultBlockState();
                if(z==20 && x==27 && y==-1)return WORKBENCH.defaultBlockState();
                if(z==30 && beam==5 && y==-1)return LAMP.defaultBlockState();
            }
            return null;
        }
        if(x>=22 && z<=-13){
            if(z>=-18 && Math.abs(x-32)<=1 && y==-2)return TIMBER.defaultBlockState();
            if(z>=-17 && Math.abs(x-32)==1 && y==-1)return rails(true,false,true,false);
            return shearingRaft(x-32,y+2,z+26);
        }
        if(ax>=22)return nursery(x-(x<0?-32:32),y-(x<0?2:-2),z,x<0);
        if(ax>8 && az<=2){
            int rise=(ax>=18 ? 2 : ax>=13 ? 1 : 0)*(x<0?1:-1);
            if(y==rise)return (ax%5==0 ? WICKER : TIMBER).defaultBlockState();
            if(az==2 && y==rise+1 && ax%4==0)return LAMP.defaultBlockState();
        }
        if(ax>11)return null;
        if(z>=14 && z<=33){
            int width=z<17 ? 5 : z<20 ? 7 : 9;
            if(ax<=width && (y==0 || y==-1 && (ax==width || z==33 || z%5==0)))
                return (ax==width || z==33 ? WICKER : TIMBER).defaultBlockState();
            if(ax==width && z>=21 && z%7==0 && y==1)return LAMP.defaultBlockState();
        }
        // A pointed wicker hull with layered rubbing strakes and a recessed shop counter.
        double hull=ax+Math.max(0,Math.abs(z+5)-11)*.60;
        if(z<16 && z>=-31 && hull<=9 && y<=0 && y>=-7 && hull<=9+y*.85){
            if(y==0)return (hull>7.8 ? WICKER : TIMBER).defaultBlockState();
            if(y==-7 || hull>7.9+y*.85 || (y==-3 && hull>6.5))return WICKER.defaultBlockState();
        }
        if(az<=1 && ax>=7 && y==0)return TIMBER.defaultBlockState();
        // The apothecary works under an embroidered two-tone canopy, with a glazed back wall,
        // bottle counters at working height and seats lining the port-side waiting area.
        if(z>=-16 && z<=-4 && ax<=5){
            if((z==-15 || z==-5) && ax==5 && y>0 && y<5)return RAIL.defaultBlockState();
            if(y==5+((5-ax)/3) && (z> -16 || ax<=4))
                return (z==-4 || z==-16 || ax==5 ? CANVAS : (z+16)/3%2==0 ? SILK : BINDING).defaultBlockState();
            if(z==-15 && ax<=4 && y>0 && y<=3)
                return (y==1 || ax==4 || x==0 ? TIMBER : GLASS).defaultBlockState();
            if(z==-8 && y==1 && (ax==2 || ax==4))return QuayWare.facing(PERFUMES,Direction.SOUTH);
            if(z==-6 && ax==4 && y==1)return CUSHION.defaultBlockState();
            if(z==-13 && ax==3 && y==4)return LAMP.defaultBlockState();
        }
        if(y==1 && ax==8 && z>=-14 && z<=12 && az>2)return rails(true,false,true,false);
        if(y==1 && ax==4 && (z==4 || z==10))return BED.defaultBlockState()
                .setValue(OrchidBasket.AMBER,x>0).setValue(OrchidBasket.STAGE,3);
        if(y==1 && ax==5 && z>=6 && z<=8)return CUSHION.defaultBlockState();
        if(z==-11 && ax<6 && y==1)return (ax==4 ? LAMP : WICKER).defaultBlockState();
        if(z==-12 && (ax==1 || ax==4) && y==2)return BED.defaultBlockState()
                .setValue(OrchidBasket.AMBER,x<0).setValue(OrchidBasket.STAGE,3);
        if(z==-12 && ax<=5 && y==1)return TIMBER.defaultBlockState();
        if((z==-18 || z==6) && ax==7 && y>=1 && y<=11)
            return (y==3 || y==9 ? LAMP : WICKER).defaultBlockState();
        double shape=square(x/9.5)+square((y-16)/7.0)+square((z+6)/23.0);
        if(y>=8 && shape<=1 && shape>=.72){
            boolean seam=z==-23 || z==-15 || z==-6 || z==3 || z==11 || y==16 && ax>6;
            return (seam ? BINDING : SILK).defaultBlockState();
        }
        if(y==8 && (z==-18 || z==6) && ax<=7)return TIMBER.defaultBlockState();
        if(z==-6 && ax==0 && y>=8 && y<=10)return (y==8?LAMP:WICKER).defaultBlockState();
        return null;
    }
}
