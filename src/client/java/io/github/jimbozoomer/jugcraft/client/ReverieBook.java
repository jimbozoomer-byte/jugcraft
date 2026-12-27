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
    private GuideAtlas atlas;
    private final int marks;
    private final long[] swatches;
    private final int plays,tides,songs;
    private int play,firstPage,secondPage=3;
    private final int[] pick=new int[6];
    private int page,x,y;

    private ReverieBook(ItemStack book) {
        super(msg("index"));
        songs=ReverieIndex.songs(book);
        if (songs!=0) pick[5]=Integer.numberOfTrailingZeros(songs);
        tides=ReverieIndex.tides(book);
        if (tides!=0) pick[4]=Integer.numberOfTrailingZeros(tides);
        plays=ReverieIndex.plays(book);
        play=plays==0?0:Integer.numberOfTrailingZeros(plays);
        marks=ReverieIndex.marks(book);
        swatches=ReverieIndex.swatches(book);
        if ((marks&63)!=0) pick[0]=Integer.numberOfTrailingZeros(marks&63);
        if ((marks>>6)!=0) pick[1]=Integer.numberOfTrailingZeros(marks>>6);
    }
    private static Component msg(String k,Object... args) { return DreamWorkshop.text(k,args); }
    static void hint(List<Component> lines,Component text) {
        // Creative search indexes tooltip text on a worker. Measuring a new glyph can
        // upload its texture, so only wrap the tooltip on the client render thread.
        var client=Minecraft.getInstance();
        if (client==null || !client.isSameThread()) { lines.add(text);return; }
        String line="";
        var font=client.font;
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
            var book=new ReverieBook(player.getMainHandItem());
            SupplementTrees.contextual("reverie",atlas->SupplementTrees.dream(atlas,book));
            return InteractionResult.SUCCESS;
        });
        ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            if (stack.is(DreamStudies.FOLIO)) hint(lines,msg("open",Integer.bitCount(ReverieIndex.marks(stack)),
                    Integer.bitCount(ReverieIndex.plays(stack)),Integer.bitCount(ReverieIndex.tides(stack)),
                    Integer.bitCount(ReverieIndex.songs(stack))));
        });
    }
    void show(GuideAtlas parent,int study) {
        atlas=parent;
        page=study;
        Minecraft.getInstance().gui.setScreen(this);
    }

    private int discoveries(int study) {
        return switch(study) {
            case 0 -> Integer.bitCount(marks & 63);
            case 1 -> Integer.bitCount((marks >>> 6) & 1023);
            case 2 -> swatches.length;
            case 3 -> Integer.bitCount(plays);
            case 4 -> Integer.bitCount(tides);
            default -> Integer.bitCount(songs);
        };
    }

    private static final int[] TOTALS={6,10,8,ShadowTheatre.PLAYS,TideBasin.CROWN+1,DreamDuet.SONGS.size()};
    boolean collected(int study) { return discoveries(study)==TOTALS[study]; }
    String count(int study) { return discoveries(study)+" / "+TOTALS[study]+(study==2?" swatches saved.":" discovered."); }
    @Override public void onClose() { minecraft.gui.setScreen(atlas); }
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
        button(118,5,92,16,msg(page<3?"next_section":"previous_section"),()->{
            if (page<3) {firstPage=page;page=secondPage;} else {secondPage=page;page=firstPage;}
            rebuildWidgets();
        });
        button(W-25,5,17,16,Component.literal("×"),this::onClose).setTooltip(Tooltip.create(Component.translatable("gui.done")));
        if (page>=3) {
            button(8,25,96,18,msg("tab_3"),()->{page=3;rebuildWidgets();}).active=page!=3;
            button(106,25,96,18,msg("tab_4"),()->{page=4;rebuildWidgets();}).active=page!=4;
            button(204,25,96,18,msg("tab_5"),()->{page=5;rebuildWidgets();}).active=page!=5;
            if (page==3) castButtons();
            else if (page==4) tideButtons();
            else songButtons();
            return;
        }
        for (int i=0;i<3;i++) {
            int n=i;
            var tab=button(8+i*98,25,96,18,msg("tab_"+i),()->{page=n;rebuildWidgets();});
            tab.active=page!=n;
        }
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
            boolean row=page<3 && a==x+9 && b>=y+49;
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
        g.text(font,msg("index"),x+10,y+10,GOLD,false);
        if (page==3) {drawPlay(g);return;}
        if (page==4) {drawTide(g);return;}
        if (page==5) {drawSong(g);return;}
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
    private void songButtons() {
        for (int i=0;i<DreamDuet.SONGS.size();i++) {
            int n=i;
            boolean found=(songs&(1<<n))!=0;
            var label=Component.literal(found?"+ ":"· ").withStyle(found?ChatFormatting.GREEN:ChatFormatting.GRAY)
                    .append(msg("duet_"+DreamDuet.SONGS.get(i).name()));
            button(9,49+i*23,104,21,label,()->{pick[5]=n;rebuildWidgets();}).active=pick[5]!=i;
        }
    }
    private void drawSong(GuiGraphicsExtractor g) {
        int n=pick[5];
        boolean found=(songs&(1<<n))!=0;
        g.text(font,Integer.bitCount(songs)+" / 6",x+225,y+10,MINT,false);
        g.fill(x+117,y+48,x+299,y+211,0xff322a48);
        g.fill(x+121,y+52,x+295,y+125,0xff171628);
        var song=DreamDuet.SONGS.get(n);
        g.item(new ItemStack(found?DreamDuet.box(n):DreamDuet.desk),x+127,y+59);
        g.text(font,msg("duet_"+song.name()),x+151,y+63,GOLD,false);
        if (found) for (int i=0;i<DreamDuet.LENGTH;i++) {
            g.text(font,Integer.toString(song.key(i)+1),x+130+i*13,y+88+(i%2)*16,i%2==0?GOLD:MINT,false);
        }
        else g.centeredText(font,msg("unlearned"),x+208,y+95,MINT);
        paragraph(g,msg("songs_help"),123,131,IVORY);
        if (found) paragraph(g,msg("songs_play"),123,178,MINT);
    }
    private void tideButtons() {
        for (int i=0;i<=TideBasin.CROWN;i++) {
            int n=i;
            boolean found=(tides&(1<<i))!=0;
            var label=Component.literal(found?"+ ":"· ").withStyle(found?ChatFormatting.GREEN:ChatFormatting.GRAY)
                    .append(msg(i==TideBasin.CROWN?"tide_finale":"tide_"+i));
            var b=button(9,49+i*19,104,18,label,()->{pick[4]=n;rebuildWidgets();});
            b.active=pick[4]!=i;
            b.setTooltip(Tooltip.create(msg(found?"recorded":"missing")));
        }
    }
    private void drawTide(GuiGraphicsExtractor g) {
        int n=pick[4];
        boolean parade=n==TideBasin.CROWN;
        g.text(font,Integer.bitCount(tides)+" / 7",x+225,y+10,MINT,false);
        g.fill(x+117,y+48,x+299,y+211,0xff322a48);
        g.fill(x+121,y+52,x+295,y+146,0xff171628);
        var level=net.minecraft.client.Minecraft.getInstance().level;
        if (level!=null) {
            long t=level.getOverworldClockTime();
            g.centeredText(font,msg(TideBasin.open(t)?"ebb":"falling",TideBasin.remaining(t)),x+61,y+194,MINT);
        }
        if ((tides&(1<<n))!=0) {
            art(g,ReverieClient.TIDE.get(0),128,54,160,90);
            art(g,ReverieClient.TIDE.get(1),128,54,160,90);
            if (parade) for (int i=0;i<6;i++) art(g,ReverieClient.GUIDES.get(i),164+(i%3)*30,70+(i/3)*28,27,27);
            else art(g,ReverieClient.GUIDES.get(n),174,65,68,68);
            art(g,ReverieClient.TIDE.get(2),128,54,160,90);
            g.item(new ItemStack(TideBasin.prize(n)),x+275,y+125);
        } else {
            g.item(new ItemStack(TideBasin.basin),x+200,y+75);
            g.centeredText(font,msg("unprinted"),x+208,y+107,GOLD);
        }
        if (parade) for (int i=0;i<6;i++) g.item(new ItemStack(TideBasin.prize(i)),x+126+i*21,y+148);
        else {
            var base=TideBasin.BEDS.get(n);
            g.item(new ItemStack(base),x+124,y+148);
            g.text(font,msg("tide_floor").copy().append("   ").append(base.getName()),x+144,y+152,GOLD,false);
        }
        paragraph(g,msg(parade?"crown_help":"tide_help"),123,168,IVORY);
    }
    private boolean printed() { return (plays&(1<<play))!=0; }
    private void castButtons() {
        for (int i=0;i<9;i++) {
            int slot=i/3,scale=slot==0?9:slot==1?3:1;
            int next=play+(i-ShadowTheatre.actor(play,slot))*scale;
            var choice=button(9+36*(i%3),64+44*slot,35,20,msg("actor_"+ShadowTheatre.CAST.get(i)),
                    ()->{play=next;rebuildWidgets();});
            choice.active=play!=next;
            choice.setTooltip(Tooltip.create(ShadowTheatre.puppet(i).getName()));
        }
        boolean complete=Integer.bitCount(plays)==ShadowTheatre.PLAYS;
        button(9,190,107,18,msg(complete?"all_plays":"next_play"),()->{
            for (int i=0;i<ShadowTheatre.PLAYS;i++) {
                play=(play+1)%ShadowTheatre.PLAYS;
                if (!printed()) break;
            }
            rebuildWidgets();
        }).active=!complete;
    }
    private void drawPlay(GuiGraphicsExtractor g) {
        g.text(font,Integer.bitCount(plays)+" / 27",x+225,y+10,MINT,false);
        g.fill(x+120,y+48,x+300,y+211,0xff322a48);
        g.fill(x+124,y+51,x+296,y+140,0xff171628);
        for (int i=0;i<3;i++) {
            g.text(font,msg("part_"+i),x+10,y+51+i*44,GOLD,false);
            g.item(new ItemStack(ShadowTheatre.puppet(ShadowTheatre.actor(play,i))),x+126+i*19,y+144);
        }
        g.text(font,msg("cast_row"),x+190,y+148,MINT,false);
        if (printed()) {
            art(g,ReverieClient.PAPER,162,66,96,72);
            for (int slot:new int[]{1,2,0}) art(g,ReverieClient.ACTORS.get(ShadowTheatre.actor(play,slot)),162,66,96,72);
            art(g,ReverieClient.FOOT,162,66,96,72);
            g.centeredText(font,ShadowTheatre.lantern(play).getName(),x+209,y+55,GOLD);
        } else {
            g.item(new ItemStack(ShadowTheatre.stage),x+202,y+76);
            g.centeredText(font,msg("unprinted"),x+210,y+102,GOLD);
        }
        paragraph(g,msg("cast_help"),125,164,IVORY);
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
