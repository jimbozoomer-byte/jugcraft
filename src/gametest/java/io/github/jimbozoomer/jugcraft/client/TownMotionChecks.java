package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.town.TownRoutine.Activity;

/** Sample the same model repeatedly, as the renderer does when a crowd shares it. */
public final class TownMotionChecks {
    private TownMotionChecks() {}

    public static void verify() {
        var rig=new TownsfolkModel(TownsfolkModel.createLayer().bakeRoot());
        var state=new TownsfolkRenderer.State();
        state.speedValue=1;
        for(Activity action:new Activity[]{Activity.KNEAD,Activity.COUNT,Activity.SERVE,Activity.TEND,
                Activity.SWEEP,Activity.LIGHT,Activity.WATCH}) {
            state.activity=action;
            state.walkAnimationSpeed=0;
            float last=0,low=10,high=-10;
            int moving=0,still=0;
            for(int i=0;i<960;i++) {
                state.ageInTicks=i*.25F;
                rig.setupAnim(state);
                float current=action==Activity.WATCH?rig.head.yRot:action==Activity.SWEEP?rig.rightArm.yRot:rig.rightArm.xRot;
                if(!Float.isFinite(current) || i>0 && Math.abs(current-last)>.18F)
                    throw new AssertionError(action+" jump at "+state.ageInTicks);
                if(Math.abs(current-last)<.0001F) still++; else moving++;
                if(Math.abs(rig.head.z-rig.body.z)>.01F) throw new AssertionError(action+" detached neck");
                low=Math.min(low,current);
                high=Math.max(high,current);
                last=current;
            }
            if(still<60 || moving<60 || high-low<.25F) throw new AssertionError(action+" missing rest or movement");
            state.walkAnimationSpeed=.7F;
            state.ageInTicks=28;
            rig.setupAnim(state);
            float arm=rig.rightArm.xRot,neck=rig.head.z;
            state.activity=Activity.NONE;
            rig.setupAnim(state);
            if(Math.abs(arm-rig.rightArm.xRot)>.001F || Math.abs(neck-rig.head.z)>.001F)
                throw new AssertionError(action+" changed the walking pose");
        }
    }
}
