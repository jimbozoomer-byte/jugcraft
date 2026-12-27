package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import static io.github.jimbozoomer.jugcraft.space.Relief.*;

/** Any order, independent of the archive, the district stamp and the other travelers. */
final class ReliefJobs {
    static final int SEAL=1, FOOD=2, SEED=4, GIFT=8;
    static final int COMPLETE=SEAL|FOOD|SEED;
    static void say(ServerPlayer p,String label,Object... args){
        p.sendSystemMessage(Component.translatable("relief.jugcraft."+label,args).withColor(0xadeaff));
    }
    static boolean canReach(ServerPlayer p,BlockPos pos){
        return p.isAlive() && !p.isSpectator() && !Authority.isStandIn(p)
                && p.level().hasChunkAt(pos) && p.level().getWorldBorder().isWithinBounds(pos)
                && p.isWithinBlockInteractionRange(pos,0);
    }
    private static String key(ServerPlayer p,BlockPos c){return "relief/"+p.getStringUUID()+"/"+c.asLong();}
    static int done(ServerPlayer p,BlockPos c){return GuildLedger.of(p.level()).flags(key(p,c));}
    private static void credit(ServerPlayer p,BlockPos c,int bit){
        GuildLedger.of(p.level()).add(key(p,c),bit);
        if(done(p,c)==COMPLETE)say(p,"return");
    }
    static void patch(ServerPlayer p,BlockPos at,ItemStack held){
        var w=p.level();
        var c=at.subtract(ReliefPlan.patch(BlockPos.ZERO));
        if(!canReach(p,at) || !w.getBlockState(at).is(PATCH) || !ReliefCrew.authentic(w,c))return;
        if((done(p,c)&SEAL)!=0){say(p,"sealed");return;}
        if(held!=p.getMainHandItem() || !held.is(Spaceflight.ROCK.asItem()) || held.getCount()<4){
            say(p,"repair");return;
        }
        // The shared hatch stays available. Each visitor seals another section inside it.
        held.consume(4,p);
        w.sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+.5,at.getZ()+1.02,12,.38,.38,.06,.02);
        w.playSound(null,at,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.8f,.8f);
        say(p,"sealed");
        credit(p,c,SEAL);
    }

    static InteractionResult meet(Pleiadian worker,ServerPlayer p,InteractionHand hand){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.SUCCESS;
        var c=worker.ship();
        var w=p.level();
        var held=p.getMainHandItem();
        int flags=done(p,c);
        switch(worker.role()){
            case Pleiadian.PILOT -> {
                if((flags&GIFT)!=0){say(p,"welcome_back");break;}
                if(flags==COMPLETE){
                    if(!p.getInventory().add(new ItemStack(KEEPSAKE))){say(p,"space");break;}
                    credit(p,c,GIFT);
                    say(p,"thanks");
                    w.playSound(null,c,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.NEUTRAL,.7f,1.2f);
                    break;
                }
                say(p,"pilot",Integer.bitCount(flags&COMPLETE));
                if((flags&SEAL)==0)say(p,"repair");
                if((flags&FOOD)==0)say(p,"medic");
                if((flags&SEED)==0)say(p,"gardener");
            }
            case Pleiadian.MEDIC -> {
                if((flags&FOOD)!=0){say(p,"fed");break;}
                if(!held.is(Milkglass.CLOVER) || held.getCount()<2){say(p,"medic");break;}
                var patient=ReliefCrew.patient(w,c);
                if(patient==null){say(p,"patient");break;}
                held.consume(2,p);
                patient.heal(patient.getMaxHealth());
                w.sendParticles(ParticleTypes.HEART,patient.getX(),patient.getEyeY(),patient.getZ(),3,.2,.1,.2,0);
                say(p,"fed");
                credit(p,c,FOOD);
            }
            case Pleiadian.GARDENER -> {
                if((flags&SEED)!=0){say(p,"grow");break;}
                if(!held.is(FRUIT)){say(p,"gardener");break;}
                // Give a rooted cutting. Full inventories must never lose their fruit.
                if(!p.getInventory().add(new ItemStack(POT))){say(p,"space");break;}
                held.consume(1,p);
                say(p,"grow");
                credit(p,c,SEED);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
