package io.github.jimbozoomer.jugcraft.space;

import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.*;

final class CanalUpgrade {
    private static void parcel(ClientGameTestContext ctx,TestDedicatedServerContext server,boolean resume){
        server.runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            var w=s.getLevel(Spaceflight.MOON);
            var c=LunarBoundary.district(w,0).center();
            var a=c.offset(BellmarketPlan.SHED);
            io.github.jimbozoomer.jugcraft.test.WayfarerReview.dress(p);
            PostFixture.move(p,w,a,0,0,1,180,15);
        });
        ctx.waitTicks(60);
        server.runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            var w=s.getLevel(Spaceflight.MOON);
            var c=LunarBoundary.district(w,0).center();
            var a=c.offset(BellmarketPlan.SHED);
            var b=c.offset(BellmarketPlan.QUAY);
            if(!resume){
                PostFixture.pack(p,a);
                PostFixture.send(p,a);
                System.out.println("[seam] closing during a parcel crossing");
                return;
            }
            var box=PostFixture.locker(w,a);
            check(!box.busy(w) && net.minecraft.world.item.ItemStack.matches(box.stack,PostFixture.fruit()),
                    "Interrupted parcel persisted at source");
            check(PostFixture.locker(w,b).stack.isEmpty(),"No duplicate at destination");
            PostFixture.use(p,a,false);
            check(!box.busy(w),"Recheck address after reopening");
            PostFixture.send(p,a);
        });
        if(!resume)return;
        ctx.waitTicks(330);
        server.runOnServer(s->{
            var w=s.getLevel(Spaceflight.MOON);
            var c=LunarBoundary.district(w,0).center();
            check(PostFixture.locker(w,c.offset(BellmarketPlan.SHED)).stack.isEmpty(),"Source emptied");
            check(net.minecraft.world.item.ItemStack.matches(PostFixture.locker(w,c.offset(BellmarketPlan.QUAY)).stack,
                    PostFixture.fruit()),"One named parcel at destination");
            System.out.println("[seam] named parcel recovered and delivered after restart");
        });
    }

    private static void camera(TestDedicatedServerContext server,BlockPos c,double x,double y,double z,float yaw,float pitch){
        server.runOnServer(s->{
            var p=s.getPlayerList().getPlayers().getFirst();
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(s.getLevel(Spaceflight.MARS),c.getX()+x+.5,c.getY()+y,c.getZ()+z+.5,Set.of(),yaw,pitch,true);
        });
    }

    private static double position(ServerLevel w,BlockPos c){
        Martian.staff(w,c);
        var pilots=w.getEntitiesOfClass(Martian.class,new AABB(c).inflate(36),m->m.getType()==Martian.PILOT);
        check(pilots.size()==1 && pilots.getFirst().getUUID().equals(SurveyRun.id(c)),"Exactly one returning pilot");
        return pilots.getFirst().getZ()-c.getZ()-.5;
    }

    private static void verifyPlans(ServerLevel w){
        var used=future(w,0);
        var blank=future(w,1);
        check(PortHistory.predatesSite(w,used),"Skip previously decorated ground");
        check(!PortHistory.predatesSite(w,blank),"Allow untouched terrain even after restart");
        check(!used.equals(ZeroSites.find(w,used,null)) && blank.equals(ZeroSites.find(w,blank,null)),
                "Survey excludes incomplete stations");
        check(!w.getChunkAt(ZeroSites.mast(used)).getBlockState(ZeroSites.mast(used)).is(ZeroWorks.MAST),
                "No partial structure at a skipped station");
        check(w.getChunkAt(ZeroSites.mast(blank)).getBlockState(ZeroSites.mast(blank)).is(ZeroWorks.MAST),
                "Survey leads to generated mast");
        System.out.println("[seam] Station exclusions and terrain upgrade passed");
        // Captured from the December 8 jar with MarsBoundaryReview.prepare.
        String[] original={
            "0461d9f82d83cddeebe550d604c5c375876ee2a09ff4ca36ae121d2de311981b",
            "2a961e119e5dcfa307563e343aa0703602916920735c95fbf12a52ea2378998f",
            "6726602b2ddeabbc07f34288ccacfa5ffada39d283d67ca2a702881396391964"
        };
        boolean match=true;
        for(int k=0;k<3;k++){
            var dest=site(w,k);
            var plan=PortHistory.plan(w,dest);
            String hash=fingerprint(plan);
            System.out.println("[seam] selected "+k+" "+hash);
            match &= original[k].equals(hash);
            check(plan==CanalPlan.original(k),"Keep the old half-town "+k);
            for(int x=-80;x<=80;x++)for(int z=-60;z<=60;z++){
                var column=plan.column(x,z);
                if(column==null)continue;
                for(var entry:column.entrySet()){
                    var at=dest.offset(x,entry.getKey(),z);
                    if(!w.getBlockState(at).is(entry.getValue().getBlock()))
                        throw new AssertionError("Mixed plan at "+at+" expected "+entry.getValue()+" got "+w.getBlockState(at));
                }
            }
        }
        var fresh=CanalSites.of(w).center(w.getSeed(),-9,-7);
        check(PortHistory.plan(w,fresh)==CanalPlan.get(CanalSites.variant(w.getSeed(),fresh))
                && w.getBlockState(fresh.offset(0,4,14)).is(Mars.PAVER),"Unexplored town gets raised bridges");
        check(match,"Original plans must match the previous build");
    }

    static void inspect(ClientGameTestContext ctx,TestDedicatedServerContext server,boolean resume){
        server.runOnServer(s->LunarUpgrade.inspect(s.getLevel(Spaceflight.MOON)));
        server.runOnServer(s->verifyPlans(s.getLevel(Spaceflight.MARS)));
        ctx.waitTicks(20);
        ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
        if(!resume)for(int k=0;k<3;k++){
            int region=k;
            var dest=server.computeOnServer(s->site(s.getLevel(Spaceflight.MARS),region));
            camera(server,dest,k==0 ? 12 : -10,15,34,142,31);
            ctx.waitTicks(90);
            ctx.takeScreenshot("edge_"+k);
            server.runOnServer(s->{
                var w=s.getLevel(Spaceflight.MARS);
                System.out.println("[seam] "+dest+" bridge "+w.getBlockState(dest.offset(0,0,14))
                        +" arch "+w.getBlockState(dest.offset(0,4,14)));
            });
        }
        var c=server.computeOnServer(s->home(s.getLevel(Spaceflight.MARS)));
        camera(server,c,4,2,23,123,19);
        ctx.waitTicks(80);
        server.runOnServer(s->{
            var w=s.getLevel(Spaceflight.MARS);
            check(w.getBlockState(c.above()).is(Blocks.DIAMOND_BLOCK),"Old player marker");
            check(w.getBlockState(c.offset(0,0,14)).is(Mars.ASHLAR),"Original low bridge intact");
            if(resume){
                double z=position(w,c);
                var pilot=MarsPilotReview.pilot(w,c);
                check(pilot.isNoAi() && pilot.hasCustomName() && pilot.getCustomName().getString().equals("Ferrier")
                        && z>21,"Same named pilot still away from landing on restart");
                pilot.setNoAi(false);
            }
            if(!resume){
                var p=s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(c.getX()+.5,c.getY()+1,c.getZ()+5.5);
                check(CanalFarm.operate(p,c.offset(0,-1,6)),"Reopen original channel");
            }
            check(Martian.open(w,c),"Open old market");
        });
        camera(server,c,4,2,23,123,19);
        ctx.waitTicks(25);
        ctx.takeScreenshot(resume ? "returning" : "old_canal");
        double lo=20,hi=20;
        boolean returned=false;
        for(int i=0;i<110;i++){
            double z=server.computeOnServer(s->position(s.getLevel(Spaceflight.MARS),c));
            lo=Math.min(lo,z);
            hi=Math.max(hi,z);
            check(z>16 && z<23,"Old bridge clearance "+z);
            if(lo<19 && hi>21 && Math.abs(z-20)<.01){returned=true;break;}
            ctx.waitTicks(10);
        }
        check(returned,"Old reach navigable in both directions "+lo+".."+hi);
        if(!resume){
            boolean parked=false;
            for(int i=0;i<100 && !parked;i++){
                parked=server.computeOnServer(s->{
                    var w=s.getLevel(Spaceflight.MARS);
                    if(position(w,c)<=21)return false;
                    var pilot=MarsPilotReview.pilot(w,c);
                    pilot.setCustomName(net.minecraft.network.chat.Component.literal("Ferrier"));
                    pilot.setNoAi(true);
                    return true;
                });
                ctx.waitTicks(8);
            }
            check(parked,"Park away from the landing for restart");
        }
        var station=server.computeOnServer(s->future(s.getLevel(Spaceflight.MARS),1));
        PortRestart.run(ctx,server,station,resume);
        parcel(ctx,server,resume);
        System.out.println("[seam] preserved marker, open market, one pilot "+lo+".."+hi+" resume="+resume);
    }
}
