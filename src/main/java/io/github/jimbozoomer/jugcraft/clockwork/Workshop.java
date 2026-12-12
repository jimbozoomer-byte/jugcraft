package io.github.jimbozoomer.jugcraft.clockwork;

import static io.github.jimbozoomer.jugcraft.world.VisitorLanding.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.core.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Iona's bench is shared scenery. The commission, working materials and deliveries are personal. */
public final class Workshop {
    public static final BlockPos CENTER=new BlockPos(400,64,16);
    static final BlockPos GATE=CENTER.offset(0,1,10);
    static final BlockPos BENCH=CENTER.above();
    static final List<String> GIFTS=List.of("tide_world","ember_world","orchard_world","impossible_clock");
    static final List<String> TILES=List.of("tide_mosaic","ember_mosaic","orchard_mosaic","hour_mosaic");
    private static final MeridianSite SITE=new MeridianSite(CENTER,CENTER.below(12),
            WorkshopRoom::plan,Workshop::waiting,Workshop::arrive);
    private static AttachmentType<Book> books;
    private static final Book EMPTY=new Book(0,0,0,0,0,0);
    private Workshop() {}

    public record Book(int core,int sky,int made,int paid,int visits,int lastTrip) {
        public static final Codec<Book> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.intRange(0,2).fieldOf("core").forGetter(Book::core),
                Codec.intRange(0,2).fieldOf("sky").forGetter(Book::sky),
                Codec.intRange(0,7).fieldOf("made").forGetter(Book::made),
                Codec.intRange(0,15).fieldOf("paid").forGetter(Book::paid),
                Codec.INT.fieldOf("visits").forGetter(Book::visits),
                Codec.INT.fieldOf("last_trip").forGetter(Book::lastTrip)).apply(i,Book::new));
        public int outstanding(){return (made==7?15:made)&~paid;}
        public int next(){return Integer.numberOfTrailingZeros(~made);}
        public Book arrive(int trip){
            return lastTrip==trip?this:new Book(core,sky,made,paid,Math.min(Integer.MAX_VALUE-1,visits)+1,trip);
        }
        public Book turn(boolean left,int step){
            return new Book(left?Math.floorMod(core+step,3):core,left?sky:Math.floorMod(sky+step,3),
                    made,paid,visits,lastTrip);
        }
        // Water under two moons, fire under rings, seed under a sun.
        public int design(){return sky==(core+1)%3?core:-1;}
        public Book assemble(){return design()<0?this:new Book(core,sky,made|1<<design(),paid,visits,lastTrip);}
        public Book delivered(int bit){return new Book(core,sky,made,paid|(outstanding()&bit),visits,lastTrip);}
    }

    static void register(){
        books=AttachmentRegistry.<Book>builder().persistent(Book.CODEC).copyOnDeath()
                .syncWith(StreamCodec.composite(ByteBufCodecs.VAR_INT,Book::core,ByteBufCodecs.VAR_INT,Book::sky,
                        ByteBufCodecs.VAR_INT,Book::made,ByteBufCodecs.VAR_INT,Book::paid,
                        ByteBufCodecs.VAR_INT,Book::visits,ByteBufCodecs.VAR_INT,Book::lastTrip,Book::new),
                        AttachmentSyncPredicate.targetOnly()).buildAndRegister(Jugcraft.id("workshop_book"));
    }
    public static Book book(Player p){
        var b=p.getAttached(books);
        return b==null?EMPTY:b;
    }
    public static Component text(String key,Object... args){
        return Component.translatable("message.jugcraft.workshop."+key,args);
    }
    public static boolean within(Vec3 feet){
        return Math.abs(feet.x-CENTER.getX()-.5)<32 && Math.abs(feet.z-CENTER.getZ()-.5)<32
                && feet.y>58 && feet.y<113;
    }
    static void advance(ServerLevel level){SITE.advance(level);}
    static void request(ServerPlayer p){if(waiting(p))SITE.request(p);}
    private static boolean waiting(ServerPlayer p){
        return MeridianVisits.visiting(p) && !Authority.isStandIn(p) && !p.isPassenger() && !p.isVehicle()
                && p.distanceToSqr(Vec3.atCenterOf(HourHall.GATE))<64;
    }
    private static void arrive(ServerPlayer p){
        var landing=Vec3.atBottomCenterOf(CENTER.offset(0,1,7));
        if(!waiting(p)||!safe(p.level(),p,landing)||!move(p,p.level(),landing,180,-13)){
            Hours.tell(p,"blocked");
            return;
        }
        var b=book(p).arrive(MeridianVisits.record(p).visits());
        p.setAttached(books,b);
        p.sendSystemMessage(text(b.made==7?"master":b.visits>1?"again":"welcome",p.getDisplayName(),b.visits));
        status(p);
        claim(p);
    }
    static void status(ServerPlayer p){
        var b=book(p);
        p.sendSystemMessage(text("order"+b.next()));
        if(b.outstanding()!=0)p.sendSystemMessage(text("pending"));
    }
    static int claim(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator()||Authority.isStandIn(p))return 0;
        int n=0;
        for(int i=0;i<GIFTS.size();i++){
            var b=book(p);
            if((b.outstanding()&(1<<i))==0)continue;
            var stack=new ItemStack(Clockwork.BLOCKS.get(GIFTS.get(i)));
            var name=stack.getHoverName();
            var inv=p.getInventory();
            if((inv.getFreeSlot()<0&&inv.getSlotWithRemainingSpace(stack)<0)||!inv.add(stack)){
                p.sendSystemMessage(text("pending"));
                break;
            }
            p.setAttached(books,b.delivered(1<<i));
            p.sendSystemMessage(text("gift",name));
            n++;
        }
        return n;
    }

    static InteractionResult use(ServerPlayer p,BlockPos pos){
        if(!MeridianVisits.visiting(p)||!within(p.position())||Authority.isStandIn(p)
                ||!p.isWithinBlockInteractionRange(pos,0))return InteractionResult.FAIL;
        var hit=p.level().clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(pos),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        if(hit.getType()!=HitResult.Type.BLOCK||!hit.getBlockPos().equals(pos))return InteractionResult.FAIL;
        var state=p.level().getBlockState(pos);
        if(pos.equals(GATE)&&state.is(Clockwork.BLOCKS.get("dial")))
            return Hours.market(p)==1?InteractionResult.SUCCESS:InteractionResult.FAIL;
        var b=book(p);
        int index=pos.getX()-BENCH.getX();
        if(Math.abs(index)>1||!pos.equals(BENCH.offset(index,0,0))
                ||!state.is(Clockwork.BLOCKS.get(Hours.KEYS.get(index+1))))return InteractionResult.FAIL;
        float pitch;
        if(index!=0){
            var next=b.turn(index<0,p.isShiftKeyDown()?-1:1);
            p.setAttached(books,next);
            p.sendOverlayMessage(text("pair",text("core"+next.core),text("sky"+next.sky)));
            pitch=.65F+.2F*(index<0?next.core:next.sky);
        }else if(p.isShiftKeyDown()){
            status(p);
            return InteractionResult.SUCCESS;
        }else{
            var next=b.assemble();
            if(next.made==b.made){
                p.sendSystemMessage(text(b.design()<0?"miss"+b.core:"known"));
                pitch=.5F;
            }else{
                p.setAttached(books,next);
                p.sendSystemMessage(text("story"+b.design()));
                pitch=1.65F;
            }
            claim(p);
            status(p);
        }
        p.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_CHIME,SoundSource.BLOCKS,
                p.getX(),p.getY(),p.getZ(),.7F,pitch,p.getRandom().nextLong()));
        return InteractionResult.SUCCESS;
    }
}
