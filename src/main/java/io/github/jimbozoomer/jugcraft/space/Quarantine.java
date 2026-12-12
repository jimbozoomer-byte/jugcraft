package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;

/** Inspection belongs to the visitor and this customs hall. The physical stamps
 * stay on their desks so co-op runs, deaths and revisits don't reset a group. */
final class Quarantine {
    private static final int CLEARED=7, CLAIMED=8;
    private static String key(ServerPlayer p,BlockPos center){return p.getStringUUID()+"/"+center.asLong();}
    static boolean cleared(ServerPlayer p,BlockPos center){return (GuildLedger.of(p.level()).flags(key(p,center))&CLEARED)==CLEARED;}
    static void inspect(ServerPlayer p,BlockPos at,int index){
        var w=p.level();
        if(!w.dimension().equals(Spaceflight.MOON) || p.isSpectator() || !p.isAlive())return;
        var delta=SEALS[index];
        var center=at.offset(-delta[0],-delta[1],-delta[2]);
        if(!LunarDistricts.authentic(w,new Site(center,Kind.GATE))
            || !w.getBlockState(at).is(index==3 ? VAULT : INSPECTION[index])){
            say(p,"off_duty");return;
        }
        var data=GuildLedger.of(w);
        String id=key(p,center);
        if(index<3){
            data.add(id,1<<index);
            say(p,"stamp_"+index);
            w.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,.6f+index*.25f);
        }
        if(!cleared(p,center)){
            for(int i=0;i<3;i++)if((data.flags(id)&(1<<i))==0)say(p,"need_"+i);
            return;
        }
        if(index<3){say(p,"clear");return;}
        if((data.flags(id)&CLAIMED)!=0){say(p,"filed");return;}
        if(!p.getInventory().add(new ItemStack(PRIZE))){say(p,"room");return;}
        data.add(id,CLAIMED);
        // The keepsake is guaranteed space. Send a copy of the story home as
        // well, with normal vanilla overflow at the player's feet.
        p.getInventory().placeItemBackInInventory(new ItemStack(RESERVE),net.minecraft.util.Prediction.SERVER_ONLY);
        var letter=new ItemStack(LOG);
        p.getInventory().placeItemBackInInventory(letter,net.minecraft.util.Prediction.SERVER_ONLY);
        w.playSound(null,at,SoundEvents.PLAYER_LEVELUP,SoundSource.BLOCKS,1,.6f);
        say(p,"dispatch");
        say(p,"reserve");
    }
}
