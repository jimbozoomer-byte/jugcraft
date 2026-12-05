package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.pharmacology.*;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.HitResult;

/** A read-only illustrated field index. Turning a page never queries a remote player or chunk. */
public final class ReverieBook extends Screen implements ScreenKit.Fitted {
    private static final int W=308,H=220,INK=0xff221c35,GOLD=0xffffca79,IVORY=0xfffff1d9,MINT=0xffa9ead5;
    private final int marks;
    private final long[] swatches;
    private final int[] pick=new int[3];
    private int page,x,y;

    private ReverieBook(ItemStack book) {
        super(msg("index"));
        marks=ReverieIndex.marks(book);
        swatches=ReverieIndex.swatches(book);
        if ((marks&63)!=0) pick[0]=Integer.numberOfTrailingZeros(marks&63);
        if ((marks>>6)!=0) pick[1]=Integer.numberOfTrailingZeros(marks>>6);
    }
    private static Component msg(String k,Object... args) { return DreamWorkshop.text(k,args); }
    static void hint(List<Component> lines,Component text) {
        String line="";
        var font=Minecraft.getInstance().font;
        if (font==null) { lines.add(text);return; }
        for (String word:text.getString().split(" ")) {
            if (!line.isEmpty() && font.width(line+" "+word)>200) {
                lines.add(Component.literal(line).withStyle(ChatFormatting.AQUA));
                line="";
            }
            line+=(line.isEmpty()?"":" ")+word;
        }
        if (!line.isEmpty()) lines.add(Component.literal(line).withStyle(ChatFormatting.AQUA));
    }
    static void register() {
        UseItemCallback.EVENT.register((player,level,hand)->{
            if (!level.isClientSide() || hand!=InteractionHand.MAIN_HAND || player.isSpectator()
                    || !player.getMainHandItem().is(DreamStudies.FOLIO)) return InteractionResult.PASS;
            var mc=Minecraft.getInstance();
            if (mc.gui.screen()!=null || mc.hitResult!=null && mc.hitResult.getType()!=HitResult.Type.MISS) return InteractionResult.PASS;
            mc.gui.setScreen(new ReverieBook(player.getMainHandItem()));
            return InteractionResult.SUCCESS;
        });
        ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            if (stack.is(DreamStudies.FOLIO)) hint(lines,msg("open",Integer.bitCount(ReverieIndex.marks(stack))));
        });
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public ScreenRectangle panelArea() { return new ScreenRectangle(x,y,W,H); }
    private boolean saved(int n) { return page==2?swatches.length>0:(marks&(1<<(n+(page==0?0:6))))!=0; }
    private Component label(int n) {
        return switch(page) {
            case 0 -> msg("voice_"+n);
            case 1 -> msg("sky_"+n);
            default -> !saved(n)?msg("sample"):msg((swatches[n]&FoldedWeave.TURN)!=0?"turn":"mirror",n+1);
        };
    }
    @Override protected void init() {
        x=(width-W)/2;y=(height-H)/2;
        for (int i=0;i<3;i++) {
            int n=i;
            var tab=button(8+i*98,25,96,18,msg("tab_"+i),()->{page=n;rebuildWidgets();});
            tab.active=page!=n;
        }
        button(W-25,5,17,16,Component.literal("×"),this::onClose).setTooltip(Tooltip.create(Component.translatable("gui.done")));
        int count=page==0?6:page==1?10:Math.max(1,swatches.length);
        for (int i=0;i<count;i++) {
            int n=i;
            var name=Component.literal(saved(n)?"+  ":"·  ").withStyle(saved(n)?ChatFormatting.GREEN:ChatFormatting.GRAY)
                    .append(label(n).copy().withStyle(i==pick[page]?ChatFormatting.GOLD:ChatFormatting.WHITE));
            var row=button(9,49+i*16,102,15,name,()->{pick[page]=n;rebuildWidgets();});
            row.setTooltip(Tooltip.create(msg(saved(n)?"recorded":"missing")));
        }
    }
    private Button button(int a,int b,int w,int h,Component label,Runnable run) {
        return addRenderableWidget(new Tab(x+a,y+b,w,h,label,run));
    }
    private final class Tab extends Button {
        Tab(int a,int b,int w,int h,Component label,Runnable run) {
            super(a,b,w,h,label,button->run.run(),DEFAULT_NARRATION);
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int a=getX(),b=getY();
            boolean row=a==x+9 && b>=y+49;
            boolean selected=row?(b-y-49)/16==pick[page]:!active;
            boolean focus=active && (isHovered() || isFocused());
            g.fill(a,b,a+width,b+height,selected?0xff56405d:focus?0xff403650:row?0xff2d263f:0xff373049);
            if (selected) {
                if (row) g.fill(a,b,a+2,b+height,GOLD);
                else g.fill(a,b+height-2,a+width,b+height,GOLD);
            }
            if (focus) g.outline(a,b,width,height,MINT);
            int left=row?6:(width-font.width(getMessage()))/2;
            g.text(font,getMessage(),a+left,b+(height-8)/2,selected?GOLD:IVORY,false);
        }
    }
    private void art(GuiGraphicsExtractor g,Identifier id,int a,int b,int w,int h) {
        g.blit(id,x+a,y+b,x+a+w,y+b+h,0,1,0,1);
    }
    private void paragraph(GuiGraphicsExtractor g,Component s,int a,int b,int color) {
        for (var line:font.split(s,174)) {
            g.text(font,line,x+a,y+b,color,false);
            b+=10;
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        super.extractBackground(g,mx,my,delta);
        g.fill(x,y,x+W,y+H,INK);
        g.outline(x+2,y+2,W-4,H-4,0xffb38156);
        g.text(font,title,x+10,y+10,GOLD,false);
        g.text(font,Integer.bitCount(marks)+" / 16",x+225,y+10,MINT,false);
        int n=pick[page];
        g.fill(x+117,y+48,x+299,y+211,0xff322a48);
        g.fill(x+121,y+52,x+295,y+143,0xff171628);
        if (page==2) {
            cloth(g,n,mx,my);
        } else {
            if (saved(n)) {
                if (page==0) {
                    var pair=ReverieClient.SINGERS.get(n);
                    g.blit(pair[1],x+144,y+56,x+201,y+127,1,0,0,1);
                    art(g,pair[1],215,56,57,71);
                    art(g,pair[0],169,53,77,89);
                }
                else for (var id:ReverieClient.SKIES.get(n)) art(g,id,127,53,162,89);
            } else {
                g.item(new ItemStack(page==0?DreamWorkshop.stump:DreamWorkshop.prism),x+200,y+79);
                g.centeredText(font,msg("unprinted"),x+208,y+105,GOLD);
            }
            if (page==0) {
                String order=DreamWorkshop.ORDERS.get(n);
                for (int i=0;i<3;i++) {
                    var item=switch(order.charAt(i)) {case 'L'->Items.OAK_LOG;case 'F'->Items.OAK_LEAVES;default->Items.MOSS_BLOCK;};
                    g.item(new ItemStack(item),x+125+18*i,y+146);
                }
                g.text(font,msg("left"),x+183,y+150,MINT,false);
                paragraph(g,msg("voices"),122,169,IVORY);
            } else {
                g.text(font,label(n),x+123,y+149,GOLD,false);
                paragraph(g,msg("find_"+n),122,162,MINT);
                paragraph(g,msg("skies"),122,186,IVORY);
            }
        }
    }
    private void cloth(GuiGraphicsExtractor g,int n,int mx,int my) {
        long design=saved(n)?swatches[n]:FoldedWeave.SAMPLE;
        for(int i=0;i<36;i++) {
            int a=x+207+14*(i%6),b=y+55+14*(i/6);
            g.fill(a,b,a+14,b+14,FoldedWeave.color(design,i));
        }
        for(int i=0;i<9;i++) {
            int a=x+135+i%3*18,b=y+62+i/3*18;
            var dye=DyeColor.byId(FoldedWeave.dye(design,i/3*6+i%3));
            var wool=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(dye.getName()+"_wool"));
            var stack=new ItemStack(wool);
            g.item(stack,a,b);
            if(mx>=a && mx<a+17 && my>=b && my<b+17) g.setTooltipForNextFrame(stack.getHoverName(),mx,my);
        }
        g.centeredText(font,msg("loom_here"),x+161,y+124,GOLD);
        paragraph(g,msg((design&FoldedWeave.TURN)!=0?"turn_hint":"mirror_hint"),122,149,MINT);
        paragraph(g,msg("swatches"),122,174,IVORY);
    }
}
