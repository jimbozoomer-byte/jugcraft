package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.assay.AlchemyPatternMenu;
import io.github.jimbozoomer.jugcraft.concordance.assay.AlchemyPatterns;
import java.text.NumberFormat;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import static io.github.jimbozoomer.jugcraft.concordance.assay.AlchemyPatternMenu.GHOST_START;

/** The two dials share a wallet. Inventory changes and the prices shown on hover come from the server. */
public final class AlchemyPatternScreen extends AbstractContainerScreen<AlchemyPatternMenu> {
    private static final Identifier PANEL = Jugcraft.id("textures/gui/alchemy/tablet.png");
    private static final int INK = 0xFFF5F0DE, MUTED = 0xFFBCC4CE, GOLD = 0xFFFFD482,
        MINT = 0xFF85E4CB, LILAC = 0xFFD8ABFF, WARN = 0xFFFFAB78;
    private static final int[] COUNTS = {1, 16, 64, 0};
    private static KeyMapping dissolveKey;
    private final NumberFormat numbers = NumberFormat.getIntegerInstance();
    private final Key[] batches = new Key[4];
    private EditBox search;
    private Key dissolve, quick, make, favorite, filter, previous, next, area;
    private String sent = "";
    private int debounce, receiptSerial, receiptTicks;
    private boolean instant, keyHeld, consumedLeft;
    private Component receipt = Component.empty();

    static void registerKey() {
        dissolveKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jugcraft.tablet_dissolve",
            InputConstants.UNKNOWN.getValue(), PartyClient.CATEGORY));
    }

    public AlchemyPatternScreen(AlchemyPatternMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 318, 236);
    }

    private static Component ui(String key, Object... args) {
        return Component.translatable("screen.jugcraft.pattern." + key, args);
    }

    private void press(int id) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void dissolveInput() {
        if (menu.canDissolve() && menu.getSlot(0).hasItem()) ClientPlayNetworking.send(menu.transfer(0));
    }

    private Key key(int x, int y, int w, int h, String label, int color, Runnable action) {
        return addRenderableWidget(new Key(leftPos+x, topPos+y, w, h, ui(label), color, action));
    }

    @Override protected void init() {
        String saved = search == null ? sent : search.getValue();
        super.init();
        search = addRenderableWidget(new EditBox(font, leftPos+187, topPos+30, 119, 16, ui("search")));
        search.setMaxLength(48);
        search.setHint(ui("search"));
        search.setValue(saved);
        search.setResponder(s -> debounce = 4);
        search.setTextColor(INK);
        dissolve = key(12,80,57,18,"learn",LILAC,this::dissolveInput);
        quick = key(73,80,99,18,"quick_off",WARN,() -> { instant = !instant; refresh(); });
        quick.toggle = true;
        quick.setTooltip(Tooltip.create(ui("quick_help")));
        area = key(65,80,104,18,"area",MINT,() -> press(10));
        area.setTooltip(Tooltip.create(ui("area_help")));
        filter = key(187,50,18,16,"all",GOLD,() -> press(5));
        favorite = key(288,50,18,16,"favorite",GOLD,() -> press(4));
        filter.symbol = "≡";
        favorite.symbol = "☆";
        previous = key(187,135,18,16,"previous",MINT,() -> press(2));
        next = key(288,135,18,16,"next",MINT,() -> press(3));
        for (int i=0; i<batches.length; i++) {
            int id = 6+i;
            batches[i] = key(187+i*30,191,29,16,"batch_"+i,MINT,() -> press(id));
        }
        make = key(187,210,119,16,"make",MINT,() -> press(1));
        key(12,211,62,15,"guide",GOLD,() -> {
            if (minecraft.player != null) minecraft.player.closeContainer();
            minecraft.gui.setScreen(new AlchemyStorageManualScreen());
        });
        addRenderableWidget(new Key(leftPos+78,topPos+211,94,15,Component.translatable("screen.jugcraft.alchemy.gem_controls"),GOLD,() -> {
            if (minecraft.player != null) minecraft.player.closeContainer();
            minecraft.gui.setScreen(new GemAbilitiesScreen());
        }));
        refresh();
    }

    private Component binding() {
        return dissolveKey.isUnbound() ? ui("bind_hint") : ui("bound",dissolveKey.getTranslatedKeyMessage());
    }

    private Component payout() {
        return ui("input_"+menu.inputStatus(),numbers.format(menu.gain()));
    }

    private void refresh() {
        boolean eye = menu.eye();
        area.visible = eye;
        area.setMessage(ui("area",menu.area(),menu.area()));
        dissolve.visible = quick.visible = !eye;
        dissolve.active = menu.canDissolve();
        quick.selected = instant;
        quick.setMessage(ui(instant ? "quick_on" : "quick_off"));
        favorite.active = !menu.selection().isEmpty();
        favorite.selected = menu.isFavorite();
        favorite.symbol = favorite.selected ? "★" : "☆";
        favorite.setMessage(ui(favorite.selected ? "unfavorite" : "favorite"));
        filter.selected = menu.favorites();
        filter.setMessage(ui(filter.selected ? "favorites" : "all"));
        filter.symbol = filter.selected ? "★" : "≡";
        previous.active = menu.page() > 0;
        next.active = menu.page()+1 < menu.pages();
        make.active = menu.canMake();
        make.setMessage(ui(eye ? "choose" : "make"));
        for (int i=0; i<batches.length; i++) {
            batches[i].visible = !eye;
            batches[i].selected = menu.batch() == COUNTS[i];
        }
    }

    @Override protected void containerTick() {
        super.containerTick();
        refresh();
        if (receiptTicks > 0) receiptTicks--;
        if (receiptSerial != menu.receiptSerial()) {
            receiptSerial = menu.receiptSerial();
            receipt = menu.receipt();
            receiptTicks = 90;
        }
        if (debounce > 0 && --debounce == 0 && !sent.equals(search.getValue())) {
            sent = search.getValue();
            ClientPlayNetworking.send(new AlchemyPatterns.Search(menu.containerId,sent));
        }
    }

    @Override public boolean keyPressed(KeyEvent event) {
        int k = event.input();
        if (event.hasControlDown() && k == InputConstants.KEY_F) {
            setFocused(search);
            search.moveCursorToEnd(false);
            search.setHighlightPos(0);
            return true;
        }
        if (search.isFocused() && k != InputConstants.KEY_ESCAPE && k != InputConstants.KEY_TAB) {
            // Printable characters arrive in charTyped after keyPressed. Do not pass the
            // initial key to vanilla's inventory-close or hotbar handlers.
            if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) setFocused(null);
            else search.keyPressed(event);
            return true;
        }
        if (!menu.eye() && !dissolveKey.isUnbound() && dissolveKey.matches(event)) {
            if (!keyHeld) dissolveInput();
            keyHeld = true;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public boolean keyReleased(KeyEvent event) {
        if (dissolveKey.matches(event)) keyHeld = false;
        return super.keyReleased(event);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (!search.isMouseOver(event.x(),event.y()) && search.isFocused()) setFocused(null);
        if (!menu.eye() && event.button() >= InputConstants.MOUSE_BUTTON_4 && dissolveKey.matchesMouse(event)) {
            dissolveInput();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            consumedLeft = false;
            boolean direct = !menu.eye() && event.hasShiftDown();
            if (direct || menu.getCarried().isEmpty()) {
                for (var slot : menu.slots) {
                    if (slot.index < 2 || (slot.index < GHOST_START && !(instant && direct))) continue;
                    if (!isHovering(slot.x,slot.y,16,16,event.x(),event.y())) continue;
                    if (slot.hasItem()) ClientPlayNetworking.send(direct ? menu.transfer(slot.index) : menu.select(slot.index));
                    consumedLeft = true;
                    return true;
                }
            }
        }
        return super.mouseClicked(event,twice);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && consumedLeft) {
            consumedLeft = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xA5080B18);
        g.blit(RenderPipelines.GUI_TEXTURED,PANEL,leftPos,topPos,0,0,318,236,318,236,318,236);
        var selected = menu.selection();
        if (menu.eye()) {
            g.fill(leftPos+10,topPos+39,leftPos+62,topPos+79,0xFF211C34);
            if (!selected.isEmpty()) {
                g.item(selected,leftPos+29,topPos+51);
                g.item(selected,leftPos+239,topPos+92);
            }
        }
        if (!selected.isEmpty()) for (int i=GHOST_START; i<menu.slots.size(); i++) {
            var slot = menu.getSlot(i);
            if (ItemStack.isSameItemSameComponents(slot.getItem(),selected))
                g.outline(leftPos+slot.x-2,topPos+slot.y-2,20,20,GOLD);
        }
    }

    private void line(GuiGraphicsExtractor g, Component s, int x, int y, int w, int color) {
        g.text(font,BookArt.fit(font,s.getString(),w),x,y,color,false);
    }

    private void center(GuiGraphicsExtractor g, Component s, int y, int color) {
        String label = BookArt.fit(font,s.getString(),120);
        g.text(font,label,247-font.width(label)/2,y,color,false);
    }

    private String unit(int slot) {
        long denominator = menu.unitDenominator(slot);
        return numbers.format(menu.unitNumerator(slot)) + (denominator == 1 ? "" : "/" + numbers.format(denominator));
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
        boolean eye = menu.eye();
        var selected = menu.selection();
        line(g,ui(eye ? "build" : "title"),30,10,144,INK);
        String balance = ui("balance",numbers.format(menu.balance())).getString();
        g.text(font,balance,305-font.width(balance),10,GOLD,false);
        line(g,ui(eye ? "palette" : "offering"),13,31,154,LILAC);
        if (eye) {
            line(g,ui("target"),65,45,104,MUTED);
            line(g,selected.isEmpty() ? ui("pick") : selected.getHoverName(),65,63,104,INK);
            line(g,ui("area_help"),13,101,158,MUTED);
        } else {
            var input = menu.getSlot(0).getItem();
            line(g,input.isEmpty() ? ui("stage") : input.getHoverName(),65,46,104,INK);
            line(g,menu.canDissolve() ? ui("yield",numbers.format(menu.gain())) : payout(),
                65,63,104,menu.canDissolve() ? LILAC : MUTED);
            line(g,instant ? ui("instant_warning") : dissolveKey.isUnbound() ? ui("stage_hint") : binding(),13,101,159,instant ? WARN : MUTED);
        }
        line(g,receiptTicks > 0 ? receipt : Component.translatable("container.inventory"),12,119,160,
            receiptTicks > 0 ? (menu.receiptError() ? WARN : MINT) : GOLD);
        center(g,ui("page",menu.page()+1,menu.pages()),154,MUTED);
        if (selected.isEmpty()) {
            center(g,ui(menu.getSlot(GHOST_START).hasItem() ? "pick" : "empty"),168,MINT);
            center(g,ui(eye ? "area_help" : "shift_hint"),180,MUTED);
        } else {
            center(g,!eye && menu.canMake() ? Component.literal(menu.batchCount()+" × ").append(selected.getHoverName())
                : selected.getHoverName(),168,INK);
            center(g,eye ? ui("cost",numbers.format(menu.price()+8)) :
                menu.canMake() ? ui("batch_cost",numbers.format(menu.batchCost())) : ui("form_"+menu.formStatus()),
                180,menu.canMake() ? MINT : WARN);
        }
    }

    @Override protected void extractTooltip(GuiGraphicsExtractor g,int mx,int my) {
        if (hoveredSlot != null && hoveredSlot.index >= GHOST_START && hoveredSlot.hasItem()) {
            int slot = hoveredSlot.index;
            var lines = new ArrayList<>(getTooltipFromContainerItem(hoveredSlot.getItem()));
            lines.add(ui("unit",unit(slot)).copy().withStyle(ChatFormatting.GOLD));
            lines.add(ui("select_hint").copy().withStyle(ChatFormatting.GRAY));
            if (!menu.eye()) {
                int n = menu.directCount(slot);
                lines.add(n > 0 ? ui("direct",n,numbers.format(menu.directCost(slot))).copy().withStyle(ChatFormatting.AQUA)
                    : ui(menu.directRoom(slot)==0 ? "receipt_room" : "receipt_funds").copy().withStyle(ChatFormatting.RED));
            }
            g.setComponentTooltipForNextFrame(font,lines,mx,my);
            return;
        }
        if (instant && hoveredSlot != null && hoveredSlot.index >= 2 && hoveredSlot.hasItem()) {
            var lines = new ArrayList<>(getTooltipFromContainerItem(hoveredSlot.getItem()));
            lines.add(ui("instant_warning").copy().withStyle(ChatFormatting.GOLD));
            g.setComponentTooltipForNextFrame(font,lines,mx,my);
            return;
        }
        super.extractTooltip(g,mx,my);
        Component tip = null;
        if (filter.isHovered()) tip = ui(menu.favorites() ? "show_all" : "show_favorites");
        else if (favorite.isHovered()) tip = favorite.getMessage();
        else if (dissolve.visible && (dissolve.isHovered() || isHovering(65,43,104,32,mx,my)))
            tip = Component.empty().append(payout()).append("\n").append(binding()).append("\n").append(ui("learn_help"));
        else if (make.isHovered()) tip = menu.eye() ? ui("build_help") :
            Component.empty().append(ui("form_"+menu.formStatus())).append("\n").append(ui("make_help"));
        else if (isHovering(178,6,130,16,mx,my))
            tip = ui("sources",numbers.format(menu.balance()-menu.stars()),numbers.format(menu.stars()));
        else if (isHovering(187,166,119,23,mx,my) && !menu.selection().isEmpty()) tip = menu.selection().getHoverName();
        else if (receiptTicks > 0 && isHovering(12,118,160,10,mx,my)) tip = receipt;
        if (tip != null) g.setTooltipForNextFrame(font,tip,mx,my);
    }

    /** Use native button focus, narration and key activation with colors from the two dials. */
    private static final class Key extends Button {
        final int accent;
        boolean selected, toggle;
        String symbol;
        Key(int x,int y,int w,int h,Component label,int accent,Runnable action) {
            super(x,y,w,h,label,b -> action.run(),DEFAULT_NARRATION);
            this.accent = accent;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int x=getX(), y=getY(), w=getWidth(), h=getHeight();
            boolean hover=active && (isHovered() || isFocused());
            int edge = !active ? 0xFF484958 : hover ? INK : selected ? accent : 0xFF707786;
            g.fill(x,y+1,x+w,y+h-1,edge);
            g.fill(x+1,y,x+w-1,y+h,edge);
            g.fillGradient(x+1,y+1,x+w-1,y+h-1,selected ? accent : hover ? 0xFF455269 : 0xFF313847,
                selected ? accent : 0xFF1C202D);
            if (active && !selected) g.fill(x+3,y+h-2,x+w-3,y+h-1,accent);
            var font=Minecraft.getInstance().font;
            int inset = toggle ? 13 : 0;
            if (toggle) {
                int cy = y+h/2;
                g.fill(x+5,cy-4,x+15,cy+4,0xFF121823);
                g.outline(x+5,cy-4,10,8,selected ? 0xFF121823 : 0xFF9199A6);
                if (selected) g.fill(x+7,cy-2,x+13,cy+2,accent);
            }
            String label=symbol == null ? BookArt.fit(font,getMessage().getString(),w-4-inset) : symbol;
            g.text(font,label,x+(w+inset-font.width(label))/2,y+(h-8)/2,
                !active ? 0xFF969DAC : selected ? 0xFF111B25 : hover ? INK : accent,false);
        }
    }
}
