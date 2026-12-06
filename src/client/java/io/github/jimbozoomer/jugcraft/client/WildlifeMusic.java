package io.github.jimbozoomer.jugcraft.client;

import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Adapt the exported dance channels to the native rigs. Normal walking, resting
 * and action clips take priority. Apply before juvenile scaling and reset on
 * every setupAnim, including when the next animal shares this model. */
final class WildlifeMusic {
    private WildlifeMusic() {}

    static void pose(String name, RecoveredWildlifeRenderer.State s, Map<String,ModelPart> p) {
        if (s.sleeping || s.sitting || s.ridden || s.flying || s.combat>0 || s.actionTime>=0) return;
        float w=s.musicBlend*(1-Mth.clamp(s.walkAnimationSpeed*2.5F,0,1));
        if (w<=0) return;
        float t=s.ageInTicks;
        switch(name) {
            case "recovered/beasts_modelmanedwolf" -> {
                float sway=w*Mth.cos(.25F*t), nod=w*Mth.cos(.5F*t);
                p.get("body").yRot+=.35F*sway;
                p.get("body").xRot+=.16F*nod;
                p.get("left_leg").xRot-=.16F*nod;
                p.get("right_leg").xRot-=.16F*nod;
                p.get("left_arm").xRot-=.32F*nod;
                p.get("right_arm").xRot-=.32F*nod;
                p.get("neck").xRot+=.21F*nod;
                p.get("neck").zRot+=.58F*sway;
                p.get("head").yRot-=.53F*sway;
                p.get("tail").zRot-=.75F*w*Mth.cos(.25F*t+1);
            }
            case "recovered/beasts_modelrainfrog" -> {
                float b=t*.42F;
                p.get("body").yRot+=.24F*w*Mth.cos(b+1);
                p.get("body").xRot+=w*(.22F*Mth.cos(b+3)-.29F);
                float wave=w*(.58F*Mth.cos(b)+.3F);
                p.get("right_arm").zRot+=wave;
                p.get("left_arm").zRot-=wave;
            }
            case "recovered/beasts_modelcockroach" -> {
                float b=t*.5F, feel=w*(.5F*Mth.cos(b-1)-.05F);
                p.get("left_antenna").xRot+=feel;
                p.get("right_antenna").xRot+=feel;
                p.get("abdomen").yRot+=.15F*w*Mth.cos(b);
                p.get("abdomen").zRot+=.15F*w*Mth.cos(b+1);
                p.get("abdomen").y-=3*w*Math.abs(Mth.sin(b*.5F));
                float front=w*(.5F*Mth.cos(b)-.05F), mid=w*(.5F*Mth.cos(b+2)-.05F);
                p.get("right_leg_front").yRot+=front;
                p.get("left_leg_front").yRot+=front;
                p.get("right_leg_mid").yRot+=mid;
                p.get("left_leg_mid").yRot+=mid;
            }
            case "recovered/caves_gingerbreadmanmodel" -> {
                float b=t*.64F, wave=w*(.7F*Mth.cos(b-1)+.3F);
                p.get("right_Arm").zRot+=wave;
                p.get("left_Arm").zRot-=wave;
                p.get("head").xRot-=.38F*w*Mth.cos(b-2);
                p.get("head").yRot-=.5F*w*Mth.cos(b-1);
                p.get("body").yRot-=.15F*w*Mth.cos(b-3);
            }
            case "recovered/caves_gummybearmodel" -> {
                float b=t*.3F, rock=w*Mth.cos(b-2), step=w*(.1F-.3F*Mth.cos(b-1.5F));
                p.get("body").zRot+=.1F*rock;
                p.get("body").y-=5*w*Math.abs(Mth.sin(b));
                p.get("head").zRot+=.1F*rock;
                p.get("head").yRot+=.1F*rock;
                p.get("left_Arm").xRot-=.5F*(w+rock);
                p.get("right_Arm").xRot+=.5F*(rock-w);
                p.get("left_Leg").xRot+=step;
                p.get("right_Leg").xRot+=step;
            }
            case "recovered/caves_grottoceratopsmodel" -> {
                float b=t*.22F, sweep=w*Mth.cos(b+1);
                p.get("body").yRot+=.1F*sweep;
                p.get("tail").yRot+=.5F*sweep;
                p.get("tail2").yRot+=.5F*sweep;
                p.get("neck").y+=1.5F*w*Mth.cos(b*1.5F+1);
                p.get("neck").x+=3*w*Mth.cos(b*1.5F);
            }
            case "recovered/caves_relicheirusmodel" -> {
                float b=t*.23F, curl=.2F*w*(1+Mth.cos(b));
                p.get("tail").xRot+=curl;
                p.get("tail2").xRot+=curl;
                p.get("neck").zRot+=curl-.2F*w;
                p.get("head").zRot+=curl-.2F*w;
                p.get("rarm").zRot+=w*(.9F+.54F*Mth.cos(b-1));
                p.get("larm").zRot-=w*(.9F+.54F*Mth.cos(b+1));
                p.get("rhand").zRot+=w*(.2F+.6F*Mth.cos(b-2));
                p.get("lhand").zRot-=w*(.2F+.6F*Mth.cos(b+2));
                p.get("body").yRot+=.1F*w*Mth.cos(b+1);
            }
            case "recovered/caves_subterranodonmodel" -> {
                float b=t*.26F, turn=.25F*w*Mth.cos(b+1);
                p.get("neck").yRot-=.5F*w*Mth.cos(b);
                p.get("head").yRot-=turn;
                p.get("head").zRot-=turn;
                p.get("jaw").xRot+=w*(.2F+.25F*Mth.cos(b+2));
                p.get("body").yRot+=.4F*turn;
            }
            case "recovered/caves_tremorsaurusmodel" -> {
                float b=t*.19F, nod=w*(.5F*Mth.cos(b+1)+.2F), sweep=w*Mth.cos(b+1);
                p.get("neck").xRot+=nod;
                p.get("neck").yRot+=.35F*w*Mth.cos(b);
                p.get("head").xRot-=nod;
                p.get("head").yRot-=.35F*sweep;
                p.get("larm").yRot+=.6F*sweep-.3F*w;
                p.get("rarm").yRot+=.6F*sweep-.3F*w;
                p.get("larm").zRot+=.3F*(sweep-w);
                p.get("rarm").zRot+=.3F*(sweep+w);
                p.get("body").yRot+=.2F*w*Mth.cos(b-1);
            }
            case "recovered/caves_vallumraptormodel" -> {
                float b=t*.34F, beat=w*Mth.cos(b), wave=w*Mth.cos(b+1);
                p.get("body").yRot+=.1F*wave;
                p.get("rarm").zRot+=.5F*beat;
                p.get("larm").zRot+=.5F*beat;
                p.get("rhand").xRot+=.5F*wave;
                p.get("lhand").xRot-=.5F*wave;
                p.get("neck").xRot+=.25F*wave;
                p.get("head").xRot+=.25F*wave;
                p.get("tail").xRot+=.15F*w*Mth.cos(b+2);
                p.get("rarm").y+=w*(Mth.sin(b)-1);
                p.get("larm").y+=w*(Mth.sin(b)-1);
            }
        }
    }
}
