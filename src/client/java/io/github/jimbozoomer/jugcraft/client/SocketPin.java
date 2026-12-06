package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import io.github.jimbozoomer.jugcraft.machine.MachineBlock;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A local reminder for the face picked in an installed machine. No saved world data,
 * remote reads or block changes. Keep any build drawing underneath it. */
record SocketPin(ResourceKey<Level> dimension,MachineBlock block,BlockPos master,Direction front,
                 BlockPos cell,Direction side,String label,String job,boolean output) {
    private static SocketPin active;
    static void set(SocketPin pin) { if(pin!=null)PipeTrail.clear();active=pin; }
    static SocketPin get() { return active; }
    private static final int GOLD=0xffffc778,BLUE=0xff70dcff;
    private int color(){return output?GOLD:BLUE;}
    static SocketPin visible(Minecraft mc) {
        var p=active;
        if(p==null || mc.level==null || mc.player==null || mc.gui.hud.isHidden() || mc.gui.screen()!=null
                || !mc.player.isHolding(FactoryDiagnostics.DEBUGGER) || !mc.level.dimension().equals(p.dimension)
                || !p.cell.closerToCenterThan(mc.player.position(),48)
                || !mc.level.hasChunkAt(p.cell) || !mc.level.hasChunkAt(p.master)) return null;
        var s=mc.level.getBlockState(p.cell);
        if(!s.is(p.block) || !mc.level.getBlockState(p.master).is(p.block)
                || s.getValue(MachineBlock.FACING)!=p.front || !p.block.masterPos(p.cell,s).equals(p.master)) {
            active=null;
            return null;
        }
        return p;
    }
    void hud(Minecraft mc,GuiGraphicsExtractor g) {
        int width=Math.min(251,g.guiWidth()/2+27),x=g.guiWidth()-width-5;
        g.fill(x,6,x+width,67,0xea101c23);
        g.fill(x,6,x+2,67,color());
        g.text(mc.font,ScreenKit.fit(mc.font,label,width-13),x+7,11,color(),false);
        g.text(mc.font,ScreenKit.fit(mc.font,job,width-13),x+7,22,-1,false);
        String face=side.getName().toUpperCase(Locale.ROOT);
        g.text(mc.font,ScreenKit.fit(mc.font,face+" face   "+cell.toShortString(),width-13),x+7,33,-1,false);
        g.text(mc.font,ScreenKit.fit(mc.font,"Connect at   "+cell.relative(side).toShortString(),width-13),x+7,44,-1,false);
        g.text(mc.font,ScreenKit.fit(mc.font,"Use probe in air to clear mark",width-13),x+7,55,0xffb4cbcc,false);
    }

    // Depth-tested frame hugs just the chosen face. The arrow points with the flow.
    void draw(PoseStack.Pose pose,VertexConsumer out,Vec3 eye,float width) {
        Vec3 normal=new Vec3(side.getStepX(),side.getStepY(),side.getStepZ());
        Vec3 up=side.getAxis().isHorizontal()?new Vec3(0,1,0):new Vec3(0,0,1);
        Vec3 right=normal.cross(up);
        Vec3 center=Vec3.atCenterOf(cell).subtract(eye).add(normal.scale(.514));
        for(int sign:new int[]{-1,1}) {
            Vec3 a=center.add(up.scale(.47*sign)),b=center.add(right.scale(.47*sign));
            LineOutlines.edge(pose,out,a.subtract(right.scale(.47)),a.add(right.scale(.47)),color(),width+2);
            LineOutlines.edge(pose,out,b.subtract(up.scale(.47)),b.add(up.scale(.47)),color(),width+2);
        }
        var near=center.add(normal.scale(.06));
        var far=center.add(normal.scale(.87));
        var tip=output?far:near;
        var base=tip.add(normal.scale(output?-.26:.26));
        LineOutlines.edge(pose,out,near,far,color(),width+2);
        for(int sign:new int[]{-1,1}) {
            LineOutlines.edge(pose,out,tip,base.add(right.scale(.16*sign)),color(),width+2);
            LineOutlines.edge(pose,out,tip,base.add(up.scale(.16*sign)),color(),width+2);
        }
    }
}
