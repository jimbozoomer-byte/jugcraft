package io.github.jimbozoomer.jugcraft.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Exercise real standing-player collision with short strides. No finding alternate paths or jumping. */
public final class AcademyWalkTests {
    private static void start(GameTestHelper h, ServerPlayer p, int x, int y, int z) {
        var at=h.absolutePos(new BlockPos(x,y,z));
        p.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,180,0);
        p.move(MoverType.SELF,new Vec3(0,-.08,0));
    }

    private static void walk(GameTestHelper h, ServerPlayer p, int x, int y, int z) {
        var target=h.absolutePos(new BlockPos(x,y,z));
        for (int step=0;step<1200;step++) {
            double dx=target.getX()+.5-p.getX(), dz=target.getZ()+.5-p.getZ();
            double dist=Math.hypot(dx,dz);
            if (dist<.015 && Math.abs(p.getY()-target.getY())<.16) return;
            var before=p.position();
            double speed=Math.min(1,.18/Math.max(.001,dist));
            p.move(MoverType.SELF,new Vec3(dx*speed,-.13,dz*speed));
            h.assertTrue(!before.equals(p.position()) && Math.abs(p.getY()-target.getY())<11,
                    "Blocked or fell near "+p.blockPosition().subtract(h.absolutePos(BlockPos.ZERO))+" heading for "+x+","+y+","+z);
        }
        h.fail("Could not reach "+x+","+y+","+z);
    }

    @GameTest(structure="jugcraft:academy/winterhold",maxTicks=40)
    public void bridgeHallAndTowerStairs(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(!p.getAbilities().flying && !p.isSpectator(),"A standing Survival player is required");
        start(h,p,68,25,160);
        walk(h,p,68,25,92);
        walk(h,p,65,25,92);
        walk(h,p,65,25,79);
        walk(h,p,68,25,79);
        walk(h,p,68,25,33);
        walk(h,p,62,25,33);
        walk(h,p,62,25,31);
        walk(h,p,62,25,33);
        walk(h,p,68,25,33);
        walk(h,p,68,25,79);
        walk(h,p,71,25,79);
        walk(h,p,71,25,92);
        walk(h,p,68,25,92);
        walk(h,p,68,25,160);
        for (int dx:new int[]{0,82}) {
            int dz=dx==0?0:16;
            start(h,p,22+dx,25,70+dz);
            walk(h,p,22+dx,34,80+dz);
            walk(h,p,22+dx,25,70+dz);
            start(h,p,32+dx,34,81+dz);
            walk(h,p,32+dx,43,71+dz);
            walk(h,p,32+dx,34,81+dz);
        }
        h.succeed();
    }
}
