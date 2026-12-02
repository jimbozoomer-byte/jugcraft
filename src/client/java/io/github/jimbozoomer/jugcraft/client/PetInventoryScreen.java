package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.pets.Pets;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;


/** Two-page companion collection. The server owns all actions and favorites. */
public final class PetInventoryScreen extends Screen implements ScreenKit.Fitted {
    private static final int GOLD = 0xFFF4D58D, IVORY = 0xFFF1EADB, MUTED = 0xFFCEC1AA;
    private static final int DARK = 0xFF19171A, METAL = 0xFF75634D, LEATHER = 0xFF3C302D;
    private static final int ROW = 24;
    private static final String[] STATES = {"ALL", "ACTIVE", "STORED", "KNOCKED_OUT"};
    private static final String[] STATE_LABELS = {"All states", "Deployed", "Stabled", "Recovering"};
    private static final String[] ORDERS = {"Follow", "Stay", "Defend", "Passive"};
    private static final Item[] ICONS = {Items.LEAD, Items.CAMPFIRE, Items.SHIELD, Items.WHITE_TULIP};
    private static final String[] ORDER_HELP = {"Travel beside you.", "Hold this position.", "Protect you from hostile mobs.", "Avoid fighting."};
    private static final Identifier CLEARING = Jugcraft.id("textures/gui/pet_journal/clearing.png");
    private static final Identifier SEAL = Jugcraft.id("textures/gui/pet_journal/seal.png");
    private static int nextRequestId;

    private Pets.Snapshot data;
    private final boolean supportsCollection;
    private String tab, search = "", selectedId = "", findOnArrival = "";
    private int stateIndex, requestId, debounce, selected;
    private String speciesTerm = "";
    private List<String> matchingSpecies = List.of();
    private long receivedAt = System.currentTimeMillis();
    private float scroll;
    private int left, top, panelW, panelH, listX, listW, listY, listH, detailX, detailW;
    private int stageY, stageH, footerY, slotsY, slotH, orderW, orderH;
    private EditBox searchBox;
    private JournalButton filter, petsTab, mountsTab, previous, next, action;
    private final JournalButton[] orders = new JournalButton[4];
    private final JournalButton[] favorites = new JournalButton[3], pins = new JournalButton[3];

    public PetInventoryScreen(Pets.Snapshot data) {
        super(Component.literal("Companion Journal"));
        this.data = data;
        supportsCollection = ClientPlayNetworking.canSend(Pets.Query.TYPE);
        tab = "MOUNTS".equals(data.category()) ? "MOUNTS" : "PETS";
    }
	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Pets.JournalSupport.TYPE, (packet, context) -> {});
		ClientPlayNetworking.registerGlobalReceiver(Pets.View.TYPE, (packet, context) -> {
			var mc = Minecraft.getInstance();
			var data = Pets.JSON.fromJson(packet.json(), Pets.Snapshot.class);
			if (mc.gui.screen() instanceof PetInventoryScreen screen) {
				screen.update(data);
			} else if (data.requestId() == 0) {
				mc.gui.setScreen(new PetInventoryScreen(data));
			}
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
				Button open = Button.builder(Component.literal("Pets"), b -> ClientPlayNetworking.send(new Pets.Action("", "open")))
						.bounds(4, 4, 42, 18).build();
				open.setTooltip(Tooltip.create(Component.literal("Open your companion journal")));
				Screens.getWidgets(screen).add(open);
			}
		});
	}

    @Override public boolean isPauseScreen() { return false; }

    @Override public ScreenRectangle panelArea() { return new ScreenRectangle(left, top, panelW, panelH); }

    @Override
    protected void init() {
        panelW = Math.min(540, width - 8);
        panelH = Math.min(328, height - 8);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        listX = left + 6;
        listW = Math.max(100, panelW * 35 / 100);
        detailX = listX + listW + 5;
        detailW = left + panelW - 6 - detailX;
        stageY = top + 26;
        footerY = top + panelH - 22;
        listY = stageY + 21;
        listH = footerY - 20 - listY;
        slotH = Mth.clamp((panelH - 140) / 4, 18, 32);
        slotsY = footerY - 4 - 3 * slotH;
        stageH = slotsY - stageY - 31;
        orderW = detailW >= 225 ? 32 : 23;
        orderH = Math.min(29, (stageH - 23) / 2);
        int filterW = Math.min(60, listW / 2);
        searchBox = addRenderableWidget(new EditBox(font, listX + 2, stageY + 2, listW - filterW - 6, 16, text("Search collection")));
        searchBox.setMaxLength(48);
        searchBox.setHint(text("Search"));
        searchBox.setEditable(supportsCollection);
        searchBox.setValue(search);
        searchBox.setResponder(value -> {
            search = value;
            findOnArrival = "";
            debounce = 5;
            refreshButtons();
        });
        filter = button(listX + listW - filterW, stageY + 1, filterW, 18, STATE_LABELS[stateIndex], b -> {
            stateIndex = (stateIndex + 1) % STATES.length;
            changeCollection();
        });
        filter.setTooltip(hint("Filter by deployment status"));
        filter.active = supportsCollection;
        previous = button(listX, footerY - 18, 18, 15, "<", b -> changePage(-1));
        previous.setTooltip(hint("Previous page"));
        next = button(listX + listW - 18, footerY - 18, 18, 15, ">", b -> changePage(1));
        next.setTooltip(hint("Next page"));
        petsTab = button(listX, footerY, 63, 18, "Pet journal", b -> switchTab("PETS"));
        mountsTab = button(listX + 64, footerY, 42, 18, "Mounts", b -> switchTab("MOUNTS"));
        mountsTab.active = supportsCollection;
        int orderX = detailX + detailW - 2 * orderW - 7;
        for (int i = 0; i < 4; i++) {
            int index = i;
            orders[i] = button(orderX + (i % 2) * (orderW + 2), stageY + 20 + (i / 2) * (orderH + 2),
                    orderW, orderH, ORDERS[i], b -> act(Pets.MODES.get(index)));
            orders[i].icon = ICONS[i].getDefaultInstance();
        }
        int pinW = detailW < 220 ? 33 : 43;
        for (int i = 0; i < 3; i++) {
            int slot = i + 1, y = slotsY + i * slotH;
            favorites[i] = button(detailX + 2, y + 1, detailW - pinW - 5, slotH - 2, "Empty slot " + slot, b -> jump(slot));
            favorites[i].slot = slot;
            pins[i] = button(detailX + detailW - pinW - 3, y + (slotH - 15) / 2, pinW, 15, "Pin slot " + slot, b -> toggle(slot));
        }
        JournalButton refresh = button(detailX, footerY, Math.min(47, detailW / 3), 18, "Refresh", b -> request(data.offset(), selectedId, "", ""));
        refresh.setTooltip(hint("Refresh the collection (R)"));
        int actionWidth = Math.min(115, detailW - 50);
        action = button(detailX + detailW - actionWidth, footerY, actionWidth, 18, "Deploy", b -> primary());
        action.primary = true;
        JournalButton close = button(left + panelW - 23, top + 5, 16, 15, "Done", b -> onClose());
        close.display = "×";
        close.setTooltip(hint("Close the journal (Esc)"));
        choose(selected);
    }

    private static Component text(String label) { return Component.literal(label); }
    private static Tooltip hint(String message) { return Tooltip.create(text(message)); }

    private JournalButton button(int x, int y, int w, int h, String label, Button.OnPress onPress) {
        return addRenderableWidget(new JournalButton(x, y, w, h, text(label), onPress));
    }

    private void switchTab(String newTab) {
        if (newTab.equals(tab)) return;
        tab = newTab;
        changeCollection();
    }

    private void changeCollection() {
        scroll = 0;
        request(0, "", "", "");
    }

    private List<String> translatedSpecies() {
        String term = search.strip().toLowerCase(Locale.ROOT);
        if (term.isEmpty()) return List.of();
        if (term.equals(speciesTerm)) return matchingSpecies;
        speciesTerm = term;
        matchingSpecies = BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
                .filter(e -> e.getValue().getDescription().getString().toLowerCase(Locale.ROOT).contains(term))
                .map(e -> e.getKey().identifier().toString()).limit(4096).toList();
        return matchingSpecies;
    }

    private void request(int offset, String locate, String petId, String op) {
        debounce = 0;
        findOnArrival = locate;
        if (!supportsCollection) {
            if (!op.isEmpty()) ClientPlayNetworking.send(new Pets.Action(petId, op));
            else ClientPlayNetworking.send(new Pets.Action(Integer.toString(Math.max(0, offset)), "page"));
            return;
        }
        requestId = ++nextRequestId;
        ClientPlayNetworking.send(new Pets.Query(requestId, search, tab, STATES[stateIndex], Math.max(offset, 0),
                locate, translatedSpecies(), petId, op));
        refreshButtons();
    }

    private void update(Pets.Snapshot next) {
        if (next.requestId() != 0 && next.requestId() != requestId) return;
        if (next.requestId() == 0 && busy()) return;
        if (supportsCollection && next.requestId() == 0 && (!search.isEmpty() || stateIndex != 0 || !tab.equals(next.category()))) {
            request(data.offset(), selectedId, "", "");
            return;
        }
        String keep = findOnArrival.isEmpty() ? selectedId : findOnArrival;
        int oldOffset = data.offset();
        data = next;
        requestId = next.requestId();
        previews.clear();
        receivedAt = System.currentTimeMillis();
        findOnArrival = "";
        if (oldOffset != next.offset()) scroll = 0;
        int index = 0;
        for (int i = 0; i < data.pets().size(); i++) {
            if (data.pets().get(i).id().equals(keep)) { index = i; break; }
        }
        choose(index);
    }

    @Override public void tick() {
        super.tick();
        if (debounce > 0 && --debounce == 0) changeCollection();
        refreshAction();
    }

    private boolean busy() { return debounce > 0 || requestId != 0 && requestId != data.requestId(); }

    private void changePage(int direction) {
        request(data.offset() + direction * pageSize(), "", "", "");
    }

    private int pageSize() { return supportsCollection ? Pets.PAGE_SIZE : 200; }

    private Pets.@Nullable Row chosen() {
        return data.pets().isEmpty() ? null : data.pets().get(selected);
    }

    private Pets.@Nullable Favorite favorite(int slot) {
        for (Pets.Favorite favorite : data.favorites()) if (favorite.slot() == slot) return favorite;
        return null;
    }

    private void jump(int slot) {
        Pets.Favorite target = favorite(slot);
        if (target == null) return;
        tab = target.mount() ? "MOUNTS" : "PETS";
        stateIndex = 0;
        searchBox.setValue("");
        request(0, target.id(), "", "");
    }

    private void toggle(int slot) {
        Pets.Favorite entry = favorite(slot);
        Pets.Row pet = chosen();
        if (entry != null) request(data.offset(), selectedId, entry.id(), "unpin");
        else if (pet != null) act("pin" + slot);
    }

    private void choose(int index) {
        selected = Mth.clamp(index, 0, Math.max(0, data.pets().size() - 1));
        Pets.Row pet = chosen();
        selectedId = pet == null ? "" : pet.id();
        int y = selected * ROW;
        scroll = Mth.clamp(scroll, y + ROW - listH, y);
        scroll = Mth.clamp(scroll, 0, maxScroll());
        refreshButtons();
    }

    private void refreshButtons() {
        if (action == null) return;
        Pets.Row pet = chosen();
        filter.setMessage(text(STATE_LABELS[stateIndex]));
        petsTab.lit = tab.equals("PETS");
        mountsTab.lit = tab.equals("MOUNTS");
        previous.visible = next.visible = data.total() > pageSize();
        previous.active = !busy() && data.offset() > 0;
        next.active = !busy() && data.offset() + data.pets().size() < data.total();
        for (int i = 0; i < 4; i++) {
            orders[i].visible = pet != null;
            orders[i].active = !busy() && pet != null && !pet.ownOrders();
            orders[i].lit = pet != null && Pets.MODES.get(i).equals(pet.mode());
            orders[i].setTooltip(hint(pet != null && pet.ownOrders() ? "This companion uses its own Orders menu." : ORDERS[i] + " (" + (i+1) + ") · " + ORDER_HELP[i]));
        }
        for (int i = 0; i < 3; i++) {
            int slot = i + 1;
            Pets.Favorite fav = favorite(slot);
            favorites[i].setMessage(text(fav == null ? "Empty slot " + slot : fav.name()));
            favorites[i].active = fav != null && !busy();
            favorites[i].favorite = fav;
            favorites[i].setTooltip(fav == null ? null : hint("Show " + fav.name() + " in the journal"));
            pins[i].setMessage(text((fav == null ? "Pin slot " : "Unpin slot ") + slot));
            pins[i].display = fav == null ? "Pin" : "Unpin";
            pins[i].active = supportsCollection && !busy() && (fav != null || pet != null);
            pins[i].setTooltip(hint(!supportsCollection ? "Favorites require the journal update on this server." : fav != null ? "Remove " + fav.name() + " from favorites" :
                    pet != null ? "Pin " + pet.name() + " in slot " + slot : "Select a companion to pin"));
        }
        refreshAction();
    }

    private int recoveryLeft(Pets.Row pet) {
        return Math.max(0, pet.recovery() - (int)((System.currentTimeMillis() - receivedAt) / 1000));
    }

    private String status(Pets.Row pet) {
        return switch (pet.state()) {
            case "ACTIVE" -> "Deployed";
            case "KNOCKED_OUT" -> recoveryLeft(pet) > 0 ? "Recovering " + clock(recoveryLeft(pet)) : "Recovered";
            default -> "Stabled";
        };
    }

    private static String clock(int seconds) { return "%d:%02d".formatted(seconds / 60, seconds % 60); }

    private void refreshAction() {
        if (action == null) return;
        Pets.Row pet = chosen();
        action.visible = pet != null;
        if (pet == null) return;
        boolean out = pet.state().equals("ACTIVE");
        int wait = recoveryLeft(pet);
        String label = out ? "Recall to stable" : wait > 0 ? "Recovering " + clock(wait) : "Deploy";
        if (!action.getMessage().getString().equals(label)) action.setMessage(text(label));
        action.active = !busy() && (out || wait == 0);
    }

    private void primary() {
        if (chosen() != null && action.active) act(chosen().state().equals("ACTIVE") ? "recall" : "summon");
    }

    private void act(String operation) {
        if (!busy() && chosen() != null) request(data.offset(), selectedId, selectedId, operation);
    }

    private float maxScroll() { return Math.max(0, data.pets().size() * ROW - listH); }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (x >= listX && x < listX + listW && y >= listY && y < listY + listH) {
            scroll = Mth.clamp(scroll - (float) dy * ROW, 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(x,y,dx,dy);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event,doubleClick)) return true;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || busy() || event.x() < listX || event.x() >= listX + listW ||
                event.y() < listY || event.y() >= listY + listH) return false;
        int index = (int)((event.y() - listY + scroll) / ROW);
        if (index < data.pets().size()) {
            setFocused(null);
            choose(index);
            if (doubleClick) primary();
        }
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.input();
        if (searchBox.isFocused()) {
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                setFocused(null);
                if (debounce > 0) changeCollection();
                return true;
            }
            return super.keyPressed(event);
        }
        if (busy()) return super.keyPressed(event);
        if (key == InputConstants.KEY_UP) choose(selected - 1);
        else if (key == InputConstants.KEY_DOWN) choose(selected + 1);
        else if (key == InputConstants.KEY_HOME) choose(0);
        else if (key == InputConstants.KEY_END) choose(data.pets().size() - 1);
        else if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
            int dir = key == InputConstants.KEY_PAGEUP ? -1 : 1;
            if ((dir < 0 && selected == 0 && previous.active) ||
                    (dir > 0 && selected == data.pets().size() - 1 && next.active)) changePage(dir);
            else choose(selected + dir * Math.max(1,listH / ROW));
        } else if (key == InputConstants.KEY_R) request(data.offset(), selectedId, "", "");
        else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) primary();
        else if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_4 && orders[key-InputConstants.KEY_1].active)
            act(Pets.MODES.get(key-InputConstants.KEY_1));
        else return super.keyPressed(event);
        return true;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int right = left + panelW, bottom = top + panelH;
        g.fill(left, top, right, bottom, DARK);
        g.fillGradient(left + 2, top + 2, right - 2, bottom - 2, 0xFF423832, 0xFF231E22);
        ScreenKit.bevel(g,left,top,panelW,panelH,0xFFB8A27C,0xFF514739);
        g.outline(left+2,top+2,panelW-4,panelH-4, METAL);
        g.fillGradient(left+4,top+3,right-4,stageY-3,0xFF493F3E,0xFF201D20);
        g.fill(left+4,stageY-3,right-4,stageY-2,METAL);
        g.blit(RenderPipelines.GUI_TEXTURED,SEAL,left+5,top+2,0,0,23,23,36,36,36,36);
        g.text(font,getTitle(),left+31,top+9,GOLD,true);
        String count = data.ownedTotal() + " collected";
        g.text(font,count,right-28-font.width(count),top+9,MUTED,false);
        drawList(g,mx,my);
        drawStage(g,mx,my);
        int ribbonY = slotsY - 12;
        g.fillGradient(detailX,ribbonY,detailX+detailW,slotsY,0xFF523F2B,0xFF312722);
        g.fill(detailX,ribbonY,detailX+detailW,ribbonY+1,METAL);
        g.centeredText(font,"Favorite companions",detailX+detailW/2,ribbonY+2,GOLD);
        for (int i = 0; i < 3; i++) {
            int y = slotsY + i*slotH;
            g.fillGradient(detailX,y,detailX+detailW,y+slotH-1,0xFF4B392C,0xFF2D2523);
            ScreenKit.bevel(g,detailX,y,detailW,slotH-1,0xFF71604B,0xFF28201F);
        }
        if (data.message() != null && !data.message().isBlank()) {
            String msg = data.message();
            int x = left+6, y = footerY-17;
            if (!previous.active && !next.active) {
                g.fill(x,y,x+listW,y+14,DARK);
                g.text(font,ScreenKit.fit(font,msg,listW-4),x+2,y+3,GOLD,false);
                if (hover(mx,my,x,y,listW,14)) g.setTooltipForNextFrame(font,text(msg),mx,my);
            } else if (hover(mx,my,detailX,footerY,detailW,18)) g.setTooltipForNextFrame(font,text(msg),mx,my);
        }
        super.extractRenderState(g,mx,my,delta);
    }

    private void drawList(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(listX-1,stageY-1,listX+listW+1,footerY-2,METAL);
        g.fill(listX,stageY,listX+listW,footerY-3,DARK);
        g.fillGradient(listX,stageY,listX+listW,listY-1,0xFF443B36,0xFF252023);
        g.enableScissor(listX,listY,listX+listW,listY+listH);
        int start = (int)scroll / ROW;
        int cardW = listW - (maxScroll()>0 ? 4 : 0);
        for (int i=start; i<data.pets().size(); i++) {
            int y = listY+i*ROW-Math.round(scroll);
            if (y >= listY+listH) break;
            Pets.Row pet = data.pets().get(i);
            boolean pick = i==selected, over = hover(mx,my,listX,Math.max(y,listY),cardW,Math.min(y+ROW,listY+listH)-Math.max(y,listY));
            int fill = pick ? 0xFF354861 : over ? 0xFF433B36 : 0xFF2D2828;
            g.fillGradient(listX+1,y,listX+cardW-1,y+ROW-1,fill,pick?0xFF252D3C:0xFF1D1A1D);
            if (pick) g.outline(listX+1,y,cardW-2,ROW-1,0xFF829DD5);
            int px = listX+4;
            drawPortrait(g,pet.id(),pet.type(),pet.preview(),pet.mount(),px,y+2,19);
            String level = Integer.toString(pet.level());
            int bw = font.width(level)+3;
            g.fill(px+20-bw,y+13,px+20,y+23,0xFF99794A);
            g.fill(px+21-bw,y+14,px+19,y+22,0xFF332820);
            g.text(font,level,px+22-bw,y+14,GOLD,false);
            int tx=px+24, tw=listX+cardW-4-tx;
            g.text(font,ScreenKit.fit(font,pet.name(),tw),tx,y+3,GOLD,false);
            g.text(font,ScreenKit.fit(font,species(pet.type()),tw),tx,y+13,MUTED,false);
            if (over) g.setTooltipForNextFrame(font,text(pet.name()+" · "+status(pet)),mx,my);
        }
        g.disableScissor();
        if (maxScroll()>0) {
            int barH = Math.max(9, listH*listH/(data.pets().size()*ROW));
            int y = listY+Math.round((listH-barH)*scroll/maxScroll());
            g.fill(listX+listW-3,y,listX+listW-1,y+barH,0xFFAD9571);
        }
        if (data.pets().isEmpty()) {
            String label = busy() ? "Searching…" : "No matches";
            if (!busy() && data.ownedTotal()==0) label="No companions yet";
            g.text(font,ScreenKit.fit(font,label,listW-8),listX+5,listY+7,MUTED,false);
        }
        String range = data.total()==0?"0":(data.offset()+1)+"–"+(data.offset()+data.pets().size())+" / "+data.total();
        g.centeredText(font,range,listX+listW/2,footerY-14,MUTED);
    }

    private void drawStage(GuiGraphicsExtractor g, int mx, int my) {
        int x=detailX, y=stageY, w=detailW, h=stageH;
        g.blit(RenderPipelines.GUI_TEXTURED,CLEARING,x,y,0,0,w,h,320,144,320,144);
        ScreenKit.bevel(g,x-1,y-1,w+2,h+2,0xFFA79570,0xFF161619);
        Pets.Row pet = chosen();
        if (pet == null) {
            String label = data.ownedTotal()==0 ? "Your stable is empty" : busy() ? "Searching…" : "No matching companions";
            g.text(font,ScreenKit.fit(font,label,w-10),x+6,y+7,GOLD,true);
            String help = data.ownedTotal()==0 ? "Tame a companion to add it to your journal." : "Try another tab, search or status.";
            int ty = y+21;
            for(var line:font.split(text(help),w-18)) {
                g.text(font,line,x+7,ty,IVORY,true);
                ty+=10;
            }
            return;
        }
        g.text(font,ScreenKit.fit(font,pet.name(),w-10),x+6,y+4,GOLD,true);
        String kind = species(pet.type())+" · Lv "+pet.level()+" · "+status(pet);
        g.text(font,ScreenKit.fit(font,kind,w-10),x+6,y+14,IVORY,true);
        int ex=x+w-2*orderW-10;
        Mob mob = visual(pet.id(),pet.type(),pet.preview());
        if (mob != null) {
            int modelHeight = h-24, modelWidth=ex-x-8;
            int size = Math.max(5,(int)Math.min(modelHeight*.86/Math.max(.75,mob.getBbHeight()),modelWidth*.70/Math.max(.8,mob.getBbWidth())));
            float centerX = (x + 4 + ex - 2) * .5F;
            float centerY = (y + 24 + y + h - 2) * .5F;
            // Keep quadrupeds upright when the pointer moves down to the favorites or footer.
            float lookX = centerX + 53 + Mth.clamp((mx - centerX) * .14F, -22, 22);
            float lookY = centerY - 6 + Mth.clamp((my - centerY) * .06F, -5, 5);
            renderModel(g,mob,pet.mount(),x+4,y+24,ex-2,y+h-2,size,lookX,lookY);
        }
        int vitalsY=y+h+3, half=w/2;
        float hp=pet.maxHealth()>0?pet.health()/pet.maxHealth():0;
        String hpLabel=pet.health()<0?"HP unknown":"HP "+number(pet.health())+(pet.maxHealth()>0?"/"+number(pet.maxHealth()):"");
        boolean max=pet.level()>=20;
        int xp=pet.xp()%Pets.XP_PER_LEVEL;
        meter(g,x,vitalsY,half-2,hp,0xFF98565A,hpLabel);
        meter(g,x+half+2,vitalsY,w-half-2,max?1:(float)xp/Pets.XP_PER_LEVEL,0xFF577A91,max?"Bond full":"Bond "+xp+"/"+Pets.XP_PER_LEVEL);
        if (hover(mx,my,x+half,vitalsY,w-half,12)) g.setTooltipForNextFrame(font,text("Bond grows when you travel together."),mx,my);
    }

    private static boolean hover(int mx,int my,int x,int y,int w,int h) {
        return mx>=x && mx<x+w && my>=y && my<y+h;
    }

    private static String number(float value) {
        return value==(int)value ? Integer.toString((int)value) : String.format(Locale.ROOT,"%.1f",value);
    }

    private void meter(GuiGraphicsExtractor g,int x,int y,int w,float ratio,int color,String label) {
        g.fill(x,y,x+w,y+12,0xFF242024);
        g.fill(x+1,y+9,x+w-1,y+11,0xFF514B46);
        g.fill(x+1,y+9,x+1+Math.round((w-2)*Mth.clamp(ratio,0,1)),y+11,color);
        g.text(font,ScreenKit.fit(font,label,w-4),x+3,y,IVORY,false);
    }

    private final java.util.Map<String,java.util.Optional<Mob>> previews = new java.util.HashMap<>();

    private @Nullable Mob visual(String id,String type,String json) {
        return previews.computeIfAbsent(id+json, ignored -> {
            var entry = new net.minecraft.nbt.CompoundTag();
            entry.putString("Claim",id+json);
            entry.putString("Type",type);
            var preview = net.minecraft.nbt.CompoundTag.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                    com.google.gson.JsonParser.parseString(json)).result().orElseGet(net.minecraft.nbt.CompoundTag::new);
            entry.put("Preview",preview);
            return java.util.Optional.ofNullable(local.peepo.client.TransportCratePreview.mob(entry));
        }).orElse(null);
    }

    private static String species(String type) {
        Identifier id=Identifier.tryParse(type);
        return id!=null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                ? BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription().getString() : "Companion";
    }

    private void drawPortrait(GuiGraphicsExtractor g,String id,String type,String preview,boolean mount,int x,int y,int side) {
        g.fillGradient(x,y,x+side,y+side,0xFF605C4D,0xFF292A2B);
        g.outline(x,y,side,side,METAL);
        Mob mob=visual(id,type,preview);
        if (mob!=null) {
            int size=Math.max(4,(int)(side*.80/Math.max(1,Math.max(mob.getBbWidth(),mob.getBbHeight()))));
            renderModel(g,mob,mount,x+1,y+1,x+side-1,y+side-1,size,x+side/2F+60,y+side/2F-6);
        }
    }

    private record ModelBounds(float width, float height, float centerY) {}
    private final java.util.Map<String,java.util.Optional<ModelBounds>> mountBounds = new java.util.HashMap<>();

    /** The inventory renderer centers the collision box. A horse's neck, ears and tack extend beyond it. */
    private void renderModel(GuiGraphicsExtractor g,Mob mob,boolean mount,int x1,int y1,int x2,int y2,
                             int normalSize,float lookX,float lookY) {
        int size = normalSize;
        float centerOffset = .0625F;
        if (mount) {
            float entityScale = Math.max(.01F,mob.getScale());
            float bodyHeight = mob.getBbHeight() / entityScale;
            float bodyWidth = mob.getBbWidth() / entityScale;
            ModelBounds bounds = new ModelBounds(bodyWidth * 1.95F, bodyHeight * 1.62F, bodyHeight * .66F);
            if (mob instanceof io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal animal) {
                bounds = mountBounds.computeIfAbsent(animal.model(),this::readMountBounds).orElse(bounds);
            }
            int w = x2-x1, h = y2-y1;
            float margin = Math.max(1,Math.min(w,h)*.075F);
            size = Math.max(1,(int)Math.min((w-2*margin)/bounds.width(),(h-2*margin)/bounds.height()));
            centerOffset = bounds.centerY() - bodyHeight*.5F;
        }
        InventoryScreen.extractEntityInInventoryFollowsMouse(g,x1,y1,x2,y2,size,centerOffset,lookX,lookY,mob);
    }

    private java.util.Optional<ModelBounds> readMountBounds(String model) {
        var path=Jugcraft.id("geckolib/models/entity/menagerie/"+model+".geo.json");
        var resource=Minecraft.getInstance().getResourceManager().getResource(path);
        if(resource.isEmpty()) return java.util.Optional.empty();
        try (var reader=resource.get().openAsReader()) {
            var geometries=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("minecraft:geometry");
            var desc=geometries.get(0).getAsJsonObject().getAsJsonObject("description");
            float w=desc.get("visible_bounds_width").getAsFloat(), h=desc.get("visible_bounds_height").getAsFloat();
            var center=desc.getAsJsonArray("visible_bounds_offset");
            if(w>0 && h>0 && Float.isFinite(w) && Float.isFinite(h) && center!=null && center.size()==3) {
                float y=center.get(1).getAsFloat();
                if (Float.isFinite(y)) return java.util.Optional.of(new ModelBounds(w,h,y));
            }
        } catch (java.io.IOException | RuntimeException ignored) {
            // Resource packs may supply geometry without a usable viewing box.
        }
        return java.util.Optional.empty();
    }

    private final class JournalButton extends Button {
        private String display;
        private boolean lit, primary;
        private int slot;
        private @Nullable ItemStack icon;
        private Pets.@Nullable Favorite favorite;

        JournalButton(int x,int y,int w,int h,Component label,OnPress onPress) {
            super(x,y,w,h,label,onPress,DEFAULT_NARRATION);
        }

        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int x=getX(), y=getY(), w=getWidth(), h=getHeight();
            boolean over=active && (isHovered() || isFocused());
            if (slot>0) {
                int side=Math.min(22,h-2), ix=x+2, iy=y+(h-side)/2;
                if (favorite==null) {
                    g.fill(ix,iy,ix+side,iy+side,0xFF302822);
                    g.outline(ix,iy,side,side,METAL);
                    g.centeredText(font,Integer.toString(slot),ix+side/2,iy+(side-8)/2,0xFFB79B73);
                } else {
                    String preview = "{}";
                    for (Pets.Row row:data.pets()) if (row.id().equals(favorite.id())) { preview=row.preview(); break; }
                    drawPortrait(g,favorite.id(),favorite.type(),preview,favorite.mount(),ix,iy,side);
                }
                int tx=ix+side+5, tw=w-side-10;
                boolean second= favorite!=null && h>=23;
                g.text(font,ScreenKit.fit(font,getMessage().getString(),tw),tx,y+(second?2:(h-8)/2),GOLD,false);
                if (second) g.text(font,ScreenKit.fit(font,species(favorite.type())+" · Lv "+favorite.level(),tw),tx,y+13,MUTED,false);
                if (over) g.outline(x,y,w,h,GOLD);
                return;
            }
            int face=primary?0xFF752F37:lit?0xFF655332:0xFF403B39;
            if (!active) face=0xFF29272A;
            if (over) face=lit?0xFF77623C:primary?0xFF8B4047:0xFF544A44;
            g.fillGradient(x,y,x+w,y+h,face,0xFF201C20);
            ScreenKit.bevel(g,x,y,w,h,lit||over?GOLD:METAL,0xFF171519);
            if (isFocused()) g.outline(x+1,y+1,w-2,h-2,GOLD);
            if (icon!=null) {
                boolean label=h>=27 && w>=30;
                int iconY=y+(label?1:(h-16)/2);
                g.item(icon,x+(w-16)/2,iconY);
                if (label) {
                    String word=getMessage().getString();
                    float scale=.75F;
                    g.pose().pushMatrix();
                    g.pose().scale(scale,scale);
                    g.text(font,word,Math.round((x+w*.5F)/scale-font.width(word)*.5F),Math.round((y+h-8)/scale),IVORY,true);
                    g.pose().popMatrix();
                }
            } else {
                String label=display==null?getMessage().getString():display;
                g.centeredText(font,ScreenKit.fit(font,label,w-3),x+w/2,y+(h-8)/2,active||lit?GOLD:0xFFB5A692);
            }
        }
    }
}
