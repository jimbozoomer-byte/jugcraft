package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Four preserved angles of light. A late visitor may read a friend's sunset
 * without moving the glass. Copies at home cycle through all four views. */
final class SunsetGlass extends Block {
    static final IntegerProperty LIGHT=IntegerProperty.create("light_angle",0,3);
    static final Block EYE=Spaceflight.block("polished_martian_eye",rock(MapColor.COLOR_CYAN)
            .lightLevel(s->s.getValue(LIGHT)==2 ? 15 : 6),SunsetGlass::new);
    static final Block PRINT=Spaceflight.block("mesa_afterimage",rock(MapColor.TERRACOTTA_RED)
            .lightLevel(s->s.getValue(LIGHT)==2 ? 10 : 2),SunsetGlass::new);
    private SunsetGlass(Properties props){
        super(props);
        registerDefaultState(defaultBlockState().setValue(LIGHT,0));
    }
    static void register(){}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LIGHT);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos at,Player user,BlockHitResult hit){
        if(user instanceof ServerPlayer p && !p.isSpectator()){
            var w=p.level();
            var grid=CanalSites.of(w);
            var c=grid.nearest(w.getSeed(),at);
            boolean original=this==EYE && w.dimension().equals(Spaceflight.MARS) && grid.enabled()
                    && CanalSites.variant(w.getSeed(),c)==0 && FaceMesa.eye(c).equals(at);
            int phase=state.getValue(LIGHT);
            if(!original || phase!=2 || p.isSecondaryUseActive()){
                if(!Authority.mayChange(w,p,at) || !w.getBlockState(at).equals(state))return InteractionResult.FAIL;
                phase=(phase+(p.isSecondaryUseActive() ? 3 : 1))%4;
                w.setBlockAndUpdate(at,state.setValue(LIGHT,phase));
            }
            w.playSound(null,at,SoundEvents.NOTE_BLOCK_CHIME.value(),SoundSource.BLOCKS,.8f,.6f+.18f*phase);
            if(original && phase==2)project(p,at,c);
            else tell(p,(original ? "mirror_" : "print_")+phase);
        }
        return InteractionResult.SUCCESS;
    }
    private static void project(ServerPlayer p,BlockPos at,BlockPos c){
        var w=p.level();
        var entrance=c.offset(0,7,-12);
        var start=Vec3.atCenterOf(at).add(0,2,0);
        var end=Vec3.atCenterOf(entrance);
        // A private line of glints over the city. Never load terrain to draw it.
        for(int i=0;i<=24;i++){
            double t=i/24.;
            var pt=start.lerp(end,t).add(0,10*t*(1-t)*4,0);
            w.sendParticles(p,ParticleTypes.END_ROD,false,false,pt.x,pt.y,pt.z,3,.08,.14,.08,.01);
        }
        tell(p,"mirror_2",entrance.getX(),entrance.getY(),entrance.getZ());
        var ledger=GuildLedger.of(w);
        String key="afterimage/"+c.asLong()+"/"+p.getStringUUID();
        if(ledger.flags(key)==0){
            ledger.set(key,1);
            Milkglass.give(p,new ItemStack(PRINT));
            tell(p,"print");
        }
    }
}
