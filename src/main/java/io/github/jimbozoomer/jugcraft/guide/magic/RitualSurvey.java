package io.github.jimbozoomer.jugcraft.guide.magic;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The caller supplies only locally available states. No inventory or hidden block entity data.
 * Anchor is the station position, one above the centre of a horizontal floor. */
public record RitualSurvey(String layout,Identifier station,boolean exactTier,int offerings) {
    public record Issue(BlockPos pos,char symbol,String reason){}
    public record Result(BlockPos anchor,boolean alongX,List<Issue> issues,int stands){}
    public RitualSurvey(MagicRecipes.Card c){
        this(c.layout(),c.station(),c.exactTier(),
                c.needs().stream().filter(n->n.role().equals("Pedestal")).mapToInt(MagicRecipes.Need::count).sum());
    }
    public boolean forge(){return layout.equals("forge");}
    public boolean gate(){return layout.equals("gate");}
    public int size(){return forge()?9:gate()?5:3;}
    public char symbol(boolean upper,int col,int row){
        int x=col-size()/2,z=row-size()/2;
        if(gate())return MagicLayouts.gate(x,4-row);
        if(upper)return x==0&&z==0?'F':forge() && MagicLayouts.stand(x,z)?'S':'*';
        return forge()?MagicLayouts.floor(x,z):MagicLayouts.lapis(x,z)?'B':'R';
    }
    public Identifier material(char c){
        return switch(c){
            case 'F' -> station;
            case 'S' -> Jugcraft.id("forbidden_darkstone_pedestal");
            case 'B' -> Identifier.parse("minecraft:lapis_block");
            case 'R' -> Jugcraft.id("jugtania_livingrock");
            case 'L' -> Jugcraft.id("jugtania_livingwood_log");
            case 'G' -> Jugcraft.id("jugtania_glimmering_livingwood_log");
            default -> Jugcraft.id("forbidden_"+MagicLayouts.stone(c));
        };
    }
    public BlockPos cell(BlockPos anchor,boolean alongX,boolean upper,int col,int row){
        int x=col-size()/2,z=row-size()/2;
        if(gate())return anchor.offset(alongX?x:0,4-row,alongX?0:x);
        return anchor.offset(x,upper?0:-1,z);
    }
    private static boolean tagged(BlockState s,String path){
        return s.is(TagKey.create(Registries.BLOCK,Jugcraft.id("jugtania_"+path)));
    }
    public boolean matches(char c,BlockState s){
        if(c=='.')return s.isAir();
        if(c=='R')return tagged(s,"terra_plate_base");
        if(c=='L')return tagged(s,"livingwood_logs");
        if(c=='G')return tagged(s,"glimmering_livingwood_logs");
        var id=BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if(c=='S' && id.equals(Jugcraft.id("forbidden_magnetized_darkstone_pedestal")))return true;
        if(c=='F' && forge() && !exactTier){
            for(int tier=1;tier<=5;tier++){
                if(station.equals(Jugcraft.id("forbidden_hephaestus_forge_tier_"+tier))){
                    for(int i=tier;i<=5;i++)if(id.equals(Jugcraft.id("forbidden_hephaestus_forge_tier_"+i)))return true;
                    break;
                }
            }
        }
        return id.equals(material(c));
    }
    public BlockPos anchor(BlockPos hit,BlockState state){
        if(gate())return hit;
        var key=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key.equals(station) || forge() && (state.is(Blocks.SMITHING_TABLE) ||
                key.getPath().startsWith("forbidden_hephaestus_forge_tier_"))?hit:hit.above();
    }
    public Result check(BlockPos anchor,Function<BlockPos,BlockState> read){
        var east=check(anchor,true,read);
        if(!gate())return east;
        var south=check(anchor,false,read);
        return south.issues.size()<east.issues.size()?south:east;
    }
    public Result check(BlockPos anchor,boolean alongX,Function<BlockPos,BlockState> read){
        List<Issue> issues=new ArrayList<>();
        int stands=0;
        var centre=read.apply(anchor);
        boolean forming=forge() && centre!=null && (centre.isAir()||centre.is(Blocks.SMITHING_TABLE));
        for(int layer=0;layer<(gate()?1:2);layer++){
            boolean upper=layer==1;
            for(int j=0;j<size();j++)for(int i=0;i<size();i++){
                char c=symbol(upper,i,j);
                if(c=='*' && forming && upper && symbol(false,i,j)!='*')c='.';
                if(c=='*')continue;
                var pos=cell(anchor,alongX,upper,i,j);
                var state=read.apply(pos);
                if(state==null){issues.add(new Issue(pos,c,"Outside loaded area"));continue;}
                if(c=='S' && state.isAir())continue;
                if(matches(c,state)){if(c=='S')stands++;continue;}
                String why=switch(c){
                    case '.' -> "Clear this space";
                    case 'F' -> forming?"Use Mundabitur Dust on a Smithing Table here":"Check station and tier";
                    case 'S' -> "Clear or fit a pedestal";
                    default -> "Needs "+c+" on the diagram";
                };
                issues.add(new Issue(pos,c,why));
            }
        }
        return new Result(anchor,alongX,List.copyOf(issues),stands);
    }
}
