package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.space.BellBelow;
import io.github.jimbozoomer.jugcraft.space.InvertedVisit;
import io.github.jimbozoomer.jugcraft.space.Spaceflight;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.BellBelow.Phase.*;

/** Opt-in only. The two clients first share a floor as visitor and fighter,
 * then EchoPeer opts in and strikes the final blow. */
public final class InvertedPairReview extends PairedClients implements FabricClientGameTest {
    private static String read(ClientGameTestContext ctx,String key){
        waitFor(ctx,key);
        try{return Files.readString(Path.of(System.getProperty("pair.review"),key));}
        catch(IOException e){throw new AssertionError(e);}
    }
    private static void at(ClientGameTestContext ctx,BlockPos feet){
        ctx.waitFor(mc->mc.player!=null && mc.level!=null && mc.level.dimension().equals(Spaceflight.MOON)
                && mc.player.blockPosition().equals(feet) && mc.level.hasChunkAt(feet) && !mc.player.isCreative(),1200);
    }
    private static void emptyHand(ClientGameTestContext ctx){
        int slot=ctx.computeOnClient(mc->{
            for(int i=0;i<9;i++)if(mc.player.getInventory().getItem(i).isEmpty())return i;
            throw new AssertionError("No free slot");
        });
        ctx.getInput().pressKey(options->options.keyHotbarSlots[slot]);
        ctx.waitFor(mc->mc.player.getMainHandItem().isEmpty(),120);
    }
    private static void opening(ClientGameTestContext ctx,int id){
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell
                && bell.phase()==OPEN && bell.progress(0)<.45f,340);
    }
    private static void use(ClientGameTestContext ctx,BlockPos target,boolean sneak,int waitForOpening){
        emptyHand(ctx);
        if(sneak){
            ctx.getInput().holdKey(options->options.keyShift);
            ctx.waitFor(mc->mc.player.isCrouching(),120);
            ctx.waitTicks(6);
        }
        try{
            ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(target).add(0,sneak ? .48 : 0,0)));
            ctx.waitFor(mc->mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(target),240);
            if(waitForOpening>=0)opening(ctx,waitForOpening);
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitTicks(6);
        }finally{
            if(sneak)ctx.getInput().releaseKey(options->options.keyShift);
        }
    }
    private static void salvage(ClientGameTestContext ctx,BlockPos c,boolean peer){
        var loft=c.offset(-15,11,-1);
        at(ctx,loft.offset(peer ? 1 : -1,0,2));
        ctx.waitTicks(22);
        use(ctx,loft,false,-1);
        ctx.waitFor(mc->InvertedVisit.tone(mc.player),240);
    }
    private static int observe(ClientGameTestContext ctx,BlockPos c,boolean peer){
        at(ctx,InvertedVisit.spot(c,peer,4));
        var box=new AABB(c.above());
        ctx.waitFor(mc->mc.level.getEntitiesOfClass(BellBelow.class,box).size()==1,240);
        int id=ctx.computeOnClient(mc->mc.level.getEntitiesOfClass(BellBelow.class,box).getFirst().getId());
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(c.above(4))));
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell && bell.phase()==INNER,220);
        ctx.takeScreenshot(peer ? "untouched_visitor" : "inner_warning");
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell && bell.phase()==OPEN,120);
        ctx.waitTicks(4);
        check(ctx.computeOnClient(mc->(mc.player.getHealth()==mc.player.getMaxHealth())==peer),
                "Only the fighter should take damage on the shared brass band");
        return id;
    }
    private static void peer(ClientGameTestContext ctx){
        try{join(ctx);}catch(IOException e){throw new AssertionError(e);}
        var c=BlockPos.of(Long.parseLong(read(ctx,"site")));
        salvage(ctx,c,true);
        mark("salvaged","guest");
        at(ctx,InvertedVisit.spot(c,true,6));
        mark("ready","visitor");
        int id=observe(ctx,c,true);
        float solo=ctx.computeOnClient(mc->((BellBelow)mc.level.getEntity(id)).getMaxHealth());
        mark("witness",ctx.computeOnClient(mc->mc.level.getEntity(id).getStringUUID()));
        at(ctx,InvertedVisit.spot(c,true,6));
        use(ctx,c.south(8),true,id);
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell && bell.getMaxHealth()>solo,160);
        mark("signed","second");
        at(ctx,InvertedVisit.spot(c,true,4));
        ctx.waitFor(mc->mc.level.getEntity(id) instanceof BellBelow bell && bell.getHealth()==1f
                && mc.player.getMainHandItem().is(Items.DIAMOND_SWORD),420);
        ctx.waitTicks(24);
        ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(c.above(3))));
        ctx.waitFor(mc->mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof BellBelow bell
                && bell.getId()==id && bell.phase()==OPEN && bell.progress(0)<.65f,340);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(mc->InvertedVisit.trophy(mc.player),180);
        ctx.takeScreenshot("second_skyline");
        mark("paid","second");
        waitFor(ctx,"done");
        leave(ctx);
    }
    @Override public void runTest(ClientGameTestContext ctx){
        if(Boolean.getBoolean("pair.peer")){peer(ctx);return;}
        try(var w=server(ctx);var connection=w.connect()){
            connection.waitForChunksRender();
            invite(ctx,w);
            var c=w.computeOnServer(InvertedVisit::meet);
            mark("site",Long.toString(c.asLong()));
            salvage(ctx,c,false);
            waitFor(ctx,"salvaged");
            w.runOnServer(s->InvertedVisit.lineUp(s,c,6));
            waitFor(ctx,"ready");
            at(ctx,InvertedVisit.spot(c,false,6));
            use(ctx,c.south(8),true,-1);
            w.runOnServer(s->InvertedVisit.lineUp(s,c,4));
            int id=observe(ctx,c,false);
            UUID lead=ctx.computeOnClient(mc->mc.level.getEntity(id).getUUID());
            UUID guest=UUID.fromString(read(ctx,"witness"));
            w.runOnServer(s->InvertedVisit.firstToll(s,c,lead,guest));
            waitFor(ctx,"signed");
            w.runOnServer(s->InvertedVisit.lineUp(s,c,4));
            at(ctx,InvertedVisit.spot(c,false,4));
            ctx.runOnClient(mc->mc.player.lookAt(Anchor.EYES,Vec3.atCenterOf(c.above(4))));
            opening(ctx,id);
            w.runOnServer(s->InvertedVisit.strike(s,c));
            ctx.waitFor(mc->InvertedVisit.trophy(mc.player),600);
            waitFor(ctx,"paid");
            w.runOnServer(s->InvertedVisit.receipts(s,c));
            ctx.takeScreenshot("first_skyline");
            mark("done","Foundry, spectator safety, shared fight and separate payouts");
            waitFor(ctx,"left");
        }
    }
}
