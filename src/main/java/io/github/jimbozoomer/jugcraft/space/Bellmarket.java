package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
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
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** The east keyboard calls, the west answers. Each visitor hears their own
 * demonstration. Repair and adoption persist, a performance can be replayed. */
final class Bellmarket {
    static final Item FRAGMENT=item("cracked_bell_fragment",p->new Item(p.stacksTo(1)));
    static final Item COCOON=item("bell_moth_cocoon",BellMoth.Cocoon::new);
    static final Block BELL=block("split_carillon",BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.waxed().unaffected())
        .noOcclusion().lightLevel(s->10),Instrument::new);
    static final Block NOTICE=block("harbour_air_sign",BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
        .lightLevel(s->11),Notice::new);
    private static final class Notice extends Block {
        Notice(Properties p){super(p);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p)say(p,"refuge");
            return InteractionResult.SUCCESS;
        }
    }
    static final Block[] DOORS={
        door("tide",SoundEvents.NOTE_BLOCK_HARP.value()),
        door("star",SoundEvents.NOTE_BLOCK_CHIME.value()),
        door("crescent",SoundEvents.NOTE_BLOCK_BELL.value())
    };
    private static Block door(String glyph,SoundEvent note){
        String id=glyph+"_chime_door";
        var wood=BlockSetType.SPRUCE;
        var voice=new BlockSetType("jugcraft_"+id,true,true,false,wood.pressurePlateSensitivity(),wood.soundType(),
            SoundEvents.AMETHYST_BLOCK_FALL,note,wood.trapdoorClose(),wood.trapdoorOpen(),
            wood.pressurePlateClickOff(),wood.pressurePlateClickOn(),wood.buttonClickOff(),wood.buttonClickOn());
        return block(id,BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_DOOR).noOcclusion(),
            p->new DoorBlock(voice,p),DoubleHighBlockItem::new);
    }
    private static final int REPAIRED=1,ADOPTED=2;
    private static final Map<ServerPlayer,Duet> playing=new WeakHashMap<>();
    private static String key(ServerPlayer p,BlockPos c){return "duet/"+p.getStringUUID()+"/"+c.asLong();}
    static BlockPos stage(BlockPos c){return c.offset(0,2,23);}
    static BlockPos keyAt(BlockPos c,int side,int i){return c.offset(side*(5+i),2,23);}
    static void register(){
        Bellwater.register();
        BellMoth.register();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(!playing.isEmpty())playing.entrySet().removeIf(e->e.getKey().level().getServer()!=server || !e.getValue().tick(e.getKey()));
        });
    }
    private static boolean installed(ServerLevel w,BlockPos c){
        if(!authentic(w,new Site(c,Kind.BELL)) || !w.hasChunkAt(stage(c)) || !w.getBlockState(stage(c)).is(BELL))return false;
        for(int i=0;i<3;i++)for(int side:new int[]{-1,1}){
            var at=keyAt(c,side,i);
            if(!w.hasChunkAt(at) || !w.getBlockState(at).is(LunarChoir.NOTES[i]))return false;
        }
        return true;
    }
    private static final class Instrument extends Block {
        private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(3,3,3,13,14,13),box(6,14,6,10,16,10));
        Instrument(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){return SHAPE;}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos at,Player player,BlockHitResult hit){
            if(player instanceof ServerPlayer p && p.isAlive() && !p.isSpectator())begin(p,at);
            return InteractionResult.SUCCESS;
        }
    }
    static void begin(ServerPlayer p,BlockPos at){
        BlockPos c=at.offset(0,-2,-23);
        var w=p.level();
        playing.remove(p);
        w.playSound(null,at,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,.65f,.7f);
        if(!authentic(w,new Site(c,Kind.BELL)))return; // A portable bell still rings.
        if(!installed(w,c)){say(p,"restore_keys");return;}
        int flags=GuildLedger.of(w).flags(key(p,c));
        if((flags&REPAIRED)==0){
            if(p.getInventory().countItem(FRAGMENT)==0 && !p.getInventory().add(new ItemStack(FRAGMENT))){
                say(p,"room_fragment");return;
            }
            say(p,"take_fragment");return;
        }
        var duet=new Duet(w,c);
        playing.put(p,duet);
        say(p,"duet",duet.score(),duet.reply());
    }
    static void repair(ServerPlayer p,BlockPos c,ItemStack shard){
        var w=p.level();
        if(p.isSpectator() || !p.isAlive() || !shard.is(FRAGMENT) || !authentic(w,new Site(c,Kind.BELL)))return;
        var ledger=GuildLedger.of(w);
        String id=key(p,c);
        if((ledger.flags(id)&REPAIRED)==0){
            shard.consume(1,p);ledger.add(id,REPAIRED);
            w.playSound(null,p.blockPosition(),SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.35f,1.4f);
        }
        say(p,"repaired");
    }
    static boolean answer(ServerPlayer p,BlockPos at,int i){
        Duet song=playing.get(p);
        if(song==null || !song.near(p))return false;
        if(!at.equals(keyAt(song.center,-1,i))){
            if(at.equals(keyAt(song.center,1,i))){say(p,"other_side",song.reply());return true;}
            return false;
        }
        if(!installed(p.level(),song.center)){playing.remove(p);say(p,"restore_keys");return true;}
        song.elapsed=80; // Players reading the score can start before the last flash.
        if(i!=song.expected()){
            song.cursor=0;
            say(p,"retry",song.reply());
            return true;
        }
        if(++song.cursor<song.notes.length){
            p.sendOverlayMessage(Component.translatable("district.jugcraft.next",song.cursor,LunarChoir.glyph(song.expected())));
            return true;
        }
        var ledger=GuildLedger.of(p.level());String id=key(p,song.center);
        if((ledger.flags(id)&ADOPTED)==0){
            if(!p.getInventory().add(new ItemStack(COCOON))){
                song.cursor--;say(p,"room_last",LunarChoir.glyph(i));return true;
            }
            ledger.add(id,ADOPTED);
            say(p,"hatch");
        }else say(p,"encore");
        playing.remove(p);
        p.level().playSound(null,at,SoundEvents.PLAYER_LEVELUP,SoundSource.BLOCKS,.55f,1.4f);
        for(int x:new int[]{-6,0,6})spark(p,song.center.offset(x,x==0?8:6,22));
        return true;
    }
    private static void spark(ServerPlayer p,BlockPos at){
        p.level().sendParticles(p,ParticleTypes.END_ROD,false,true,at.getX()+.5,at.getY(),at.getZ()+.5,14,.35,.2,.35,.018);
    }

    static final class Duet {
        final BlockPos center;
        final int[] notes;
        int elapsed,cursor;
        Duet(ServerLevel w,BlockPos c){
            center=c;
            var pattern=LunarChoir.phrase(w.getSeed()^0x434152494c4c4f4eL,c);
            // Four notes, all three keys. Answer from the last note to the first.
            notes=pattern;
        }
        int expected(){return notes[notes.length-1-cursor];}
        Component score(){return line(false);}
        Component reply(){return line(true);}
        private Component line(boolean reverse){
            var text=Component.empty();
            for(int i=0;i<notes.length;i++){
                if(i>0)text.append("  /  ");
                text.append(LunarChoir.glyph(notes[reverse ? notes.length-1-i : i]));
            }
            return text;
        }
        boolean near(ServerPlayer p){
            return !p.isRemoved() && p.isAlive() && !p.isSpectator() && p.level().dimension().equals(MOON)
                && p.blockPosition().closerThan(stage(center),19);
        }
        boolean tick(ServerPlayer p){
            if(!near(p) || elapsed>=3600)return false;
            if(elapsed%18==0 && elapsed/18<notes.length){
                int i=notes[elapsed/18];
                LunarChoir.tone(p,keyAt(center,1,i),i,true);
                spark(p,center.offset((i-1)*6,i==1?8:6,22));
                p.sendOverlayMessage(Component.translatable("district.jugcraft.call",elapsed/18+1,LunarChoir.glyph(i)));
            }
            if(elapsed==72)p.sendOverlayMessage(Component.translatable("district.jugcraft.reply",reply()));
            elapsed++;
            return true;
        }
    }
}
