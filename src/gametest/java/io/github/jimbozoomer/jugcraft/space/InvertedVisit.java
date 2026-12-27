package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.InvertedChoir.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Server staging for InvertedPairReview. Both clients use the actual foundry,
 * join at the actual rostrum, and receive their own inventory updates. */
public final class InvertedVisit {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static ServerPlayer player(MinecraftServer s,boolean peer){
        return s.getPlayerList().getPlayerByName(peer ? "EchoPeer" : "MusicLead");
    }
    public static boolean tone(Player p){return p.getInventory().countItem(TONE.asItem())==1;}
    public static boolean trophy(Player p){return p.getInventory().countItem(SKYLINE.asItem())==1;}
    public static BlockPos spot(BlockPos c,boolean peer,int z){
        return c.offset(peer ? 1 : -1,1,z);
    }
    private static void move(ServerPlayer p,BlockPos feet){
        p.teleportTo(p.level().getServer().getLevel(MOON),feet.getX()+.5,feet.getY(),feet.getZ()+.5,Set.of(),180,0,true);
    }
    public static BlockPos meet(MinecraftServer s){
        s.setDifficulty(Difficulty.NORMAL,true);
        var w=s.getLevel(MOON);
        var gate=LunarGameTests.find(w,LunarDistricts.Kind.GATE);
        var c=gate.center().north(InvertedPlan.NORTH);
        var loft=c.offset(-15,11,-1);
        w.getChunkAt(c);
        w.getChunkAt(c.south(8));
        w.getChunkAt(loft);
        check(authentic(w,c) && w.getBlockState(loft).is(FOUNDRY),"Missing natural hall or foundry at "+c);
        for(boolean peer:new boolean[]{false,true}){
            var p=player(s,peer);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
            p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
            p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
            p.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
            Suit.charge(p.getItemBySlot(EquipmentSlot.CHEST),Suit.CAPACITY);
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(15); // Keep the first toll's loss visible to both checks.
            move(p,loft.offset(peer ? 1 : -1,0,2));
        }
        return c;
    }
    public static void lineUp(MinecraftServer s,BlockPos c,int z){
        for(boolean peer:new boolean[]{false,true}){
            var p=player(s,peer);
            check(tone(p) && !won(p,c),"The two visitors keep separate salvage");
            move(p,spot(c,peer,z));
        }
    }
    private static BellBelow bell(MinecraftServer s,BlockPos c){
        var bells=s.getLevel(MOON).getEntitiesOfClass(BellBelow.class,new AABB(c.above()));
        check(bells.size()==1,"Exactly one conductor");
        return bells.getFirst();
    }
    public static void firstToll(MinecraftServer s,BlockPos c,UUID lead,UUID guest){
        var b=bell(s,c);
        check(b.getUUID().equals(lead) && lead.equals(guest),"Both clients tracked the same conductor");
        var p=player(s,false);
        var q=player(s,true);
        check(p.getHealth()<p.getMaxHealth() && q.getHealth()==q.getMaxHealth(),"Only the signed traveler took the first toll");
        lineUp(s,c,6);
    }
    public static void strike(MinecraftServer s,BlockPos c){
        var b=bell(s,c);
        var p=player(s,false);
        check(b.phase()==BellBelow.Phase.OPEN,"Expected a lowered mask");
        // Shorten the fight to one blow apiece. The guest finishes with a
        // real mouse attack after the server's damage cooldown has expired.
        check(b.hurtServer(p.level(),p.damageSources().playerAttack(p),b.getHealth()-1f) && b.getHealth()==1f,
                "The first fighter lands a hit at the opening");
        player(s,true).setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND_SWORD));
    }
    public static void receipts(MinecraftServer s,BlockPos c){
        for(boolean peer:new boolean[]{false,true}){
            var p=player(s,peer);
            check(won(p,c) && trophy(p) && tone(p),"One receipt and both souvenirs per visitor");
            win(p,c);
            check(trophy(p),"Replaying a win must not duplicate a trophy");
        }
    }
}
