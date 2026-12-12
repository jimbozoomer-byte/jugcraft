package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.say;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.block;

/** The Keeper judges each visitor separately. The room never changes under
 * another player's feet. Only a first win persists. Every attempt is free. */
final class GateKeeper {
    static final Block[] TILES={tile("tide"),tile("star"),tile("crescent")};
    static final Block DOOR=block("eclipse_vault_door",BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR),
        p->new DoorBlock(BlockSetType.SPRUCE,p),DoubleHighBlockItem::new);
    static final Block MASK=block("gatekeeper_effigy",stone().noOcclusion(),Effigy::new);
    private static BlockBehaviour.Properties stone(){
        return BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_BLACKSTONE).lightLevel(s->9);
    }
    private static Block tile(String name){return block(name+"_trial_tile",stone(),Block::new);}
    private static final class Effigy extends StationFittings.Facing {
        private static final VoxelShape SHAPE=Shapes.or(box(2,0,2,14,4,14),box(4,4,4,12,16,12),
                box(0,12,2,16,14,14));
        Effigy(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p){
                int i=(int)Math.floorMod(w.getGameTime()/20,3);
                LunarChoir.tone(p,at,i,true);p.sendOverlayMessage(LunarChoir.glyph(i));
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final Map<ServerPlayer,Trial> live=new HashMap<>();
    static void register(){
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(!live.isEmpty())live.entrySet().removeIf(e->{
                if(e.getKey().level().getServer()==server && e.getValue().tick(e.getKey()))return false;
                e.getValue().bar.removeAllPlayers();return true;
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{
            for(var trial:live.values())trial.bar.removeAllPlayers();
            live.clear();
        });
    }
    static BlockPos pad(BlockPos c,int i){return c.offset((i-1)*5,-3,-20);}
    private static String record(ServerPlayer p,BlockPos c){return "judgment/"+p.getStringUUID()+"/"+c.asLong();}
    static boolean won(ServerPlayer p,BlockPos c){return GuildLedger.of(p.level()).flags(record(p,c))!=0;}
    static Trial active(ServerPlayer p){return live.get(p);}
    static void begin(ServerPlayer p,BlockPos c,Lunaryan keeper,boolean patient){
        if(p.isSpectator() || !p.isAlive() || keeper.role()!=Lunaryan.Role.KEEPER || !keeper.isAlive()
            || keeper.level()!=p.level() || p.distanceToSqr(keeper)>64
            || !keeper.blockPosition().equals(c.offset(0,-2,-24))
            || !authentic(p.level(),new Site(c,Kind.GATE)))return;
        if(!Quarantine.cleared(p,c)){say(p,"need_stamps");return;}
        for(int i=0;i<3;i++)if(!p.level().getBlockState(pad(c,i)).is(TILES[i])){
            say(p,"pad_missing");return;
        }
        var old=live.remove(p);
        if(old!=null)old.bar.removeAllPlayers();
        var trial=new Trial(p,c,keeper,patient);
        live.put(p,trial);
        say(p,patient ? "walk" : "race");
        trial.cue(p);
        trial.bar.addPlayer(p);
    }

    static final class Trial {
        static final int ROUNDS=5;
        private static final BossEvent.BossBarColor[] COLORS={BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarColor.YELLOW,BossEvent.BossBarColor.PURPLE};
        final ServerBossEvent bar=new ServerBossEvent(UUID.randomUUID(),Component.empty(),COLORS[0],BossEvent.BossBarOverlay.PROGRESS);
        final BlockPos center;
        final Lunaryan keeper;
        final boolean patient;
        final int[] notes=new int[ROUNDS];
        int round,elapsed;
        Trial(ServerPlayer p,BlockPos c,Lunaryan keeper,boolean patient){
            this.center=c;this.keeper=keeper;this.patient=patient;
            // Everyone visits all three seals. Never stay on the previous pad.
            notes[0]=p.getRandom().nextInt(3);
            notes[1]=(notes[0]+1+p.getRandom().nextInt(2))%3;
            notes[2]=3-notes[0]-notes[1];
            for(int i=3;i<ROUNDS;i++)notes[i]=(notes[i-1]+1+p.getRandom().nextInt(2))%3;
        }
        int duration(){return 140-20*round;}
        BlockPos target(){return pad(center,notes[round]);}
        void cue(ServerPlayer p){
            int i=notes[round];
            elapsed=0;
            bar.setColor(COLORS[i]);
            bar.setName(Component.translatable("district.jugcraft.round",round+1,LunarChoir.glyph(i),
                Component.translatable("district.jugcraft.pad_"+i)));
            bar.setProgress(1);
            LunarChoir.tone(p,target(),i,true);
        }
        private boolean onPad(ServerPlayer p){
            var feet=p.blockPosition();
            var goal=target();
            return Math.abs(feet.getX()-goal.getX())<=1 && Math.abs(feet.getZ()-goal.getZ())<=1
                && feet.getY()>goal.getY() && feet.getY()<=goal.getY()+3;
        }
        boolean tick(ServerPlayer p){
            if(round>=ROUNDS || p.hasDisconnected() || p.isRemoved() || !p.isAlive() || p.isSpectator() || keeper.isRemoved() || !keeper.isAlive()
                || keeper.level()!=p.level() || p.distanceToSqr(keeper)>15*15
                || p.getY()>=center.getY()+3 || p.getY()<center.getY()-2.5)return false;
            if(elapsed%10==0){
                var at=target();
                if(!p.level().getBlockState(at).is(TILES[notes[round]])){say(p,"pad_missing");return false;}
                p.level().sendParticles(p,ParticleTypes.END_ROD,false,true,
                    at.getX()+.5,at.getY()+1.2,at.getZ()+.5,10,.65,.14,.65,.018);
            }
            elapsed++;
            if(patient){
                if(!onPad(p))return true;
            }else{
                if(elapsed%2==0)bar.setProgress(Math.max(0,1-elapsed/(float)duration()));
                if(elapsed<duration())return true;
                if(!onPad(p)){say(p,"miss");return false;}
            }
            if(!p.level().getBlockState(target()).is(TILES[notes[round]])){say(p,"pad_missing");return false;}
            if(++round<ROUNDS){cue(p);return true;}
            if(!authentic(p.level(),new Site(center,Kind.GATE)) || !Quarantine.cleared(p,center))return false;
            if(!won(p,center)){
                GuildLedger.of(p.level()).add(record(p,center),1);
                Milkglass.give(p,new ItemStack(MASK));say(p,"effigy");
            }
            Milkglass.give(p,new ItemStack(DOOR,2));
            for(var tile:TILES)Milkglass.give(p,new ItemStack(tile,4));
            p.level().playSound(null,p.blockPosition(),SoundEvents.PLAYER_LEVELUP,SoundSource.BLOCKS,.7f,.75f);
            say(p,"passed");
            return false;
        }
    }
}
