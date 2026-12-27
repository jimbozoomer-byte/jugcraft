package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import static io.github.jimbozoomer.jugcraft.juganism.MinerPlan.*;

/** The client requests operations only. The server resolves the item in each hotbar slot,
 * owns the search cursor and validates the physical device and the actor on every edit. */
public final class CompanionMenu extends AbstractContainerMenu {
    public static final int PULL = 0, PUSH = 1, SCAN = 2, START = 3, RESET = 4, BACK = 5,
            ORE = 6, ADD = 7, MODE = 8, INVERT = 9, FILL = 10, SILKY = 11,
            SIGNAL = 12, AUTO_IN = 13, AUTO_OUT = 14, SAVE = 15, LOAD = 16,
            MOVE = 17, NEAR = 18, CLEAR = 19, SELECT = 20, REFINERY = 29, REMOVE = 30, ZONE = 40, LINK = 52;
    public static final int BACKFILL = 60, FIRST = 66, RESTORE = 72, ERASE = 76, PREVIOUS = 80, NEXT = 81;
    private static final int REPLACE = 82, ROWS = 4, LIST = 78, WIDTH = 2 + MinerLibrary.LENGTH / 2;
    private final SimpleContainerData data = new SimpleContainerData(LIST + ROWS * WIDTH);
    private int page;
    private String pendingName = "";
    private final Player viewer;
    private final InteractionHand hand;
    private final ItemStack remote;
    private final DigitalMinerEntity machine;
    private MinerPlan draft;
    private MinerSurvey preview;
    private int revision, confirmRevision, confirmUntil, matches, selected, kind, message, action;
    private long lastTick = Long.MIN_VALUE;
    private Item sample = Items.AIR;

    CompanionMenu(int id, Inventory inv, DigitalMinerEntity machine, InteractionHand hand) {
        super(Juganism.companionMenu, id);
        this.viewer = inv.player;
        this.machine = machine;
        this.hand = hand;
        remote = hand == null ? ItemStack.EMPTY : viewer.getItemInHand(hand);
        addDataSlots(data);
        if (machine != null) {
            draft = remote.getOrDefault(Juganism.minerPlan, MinerPlan.from(machine));
            revision = remote.getOrDefault(Juganism.minerRevision, machine.revision);
            choose(0);
            showDraft();
            showLibrary();
            refresh();
        }
    }

    @Override public boolean stillValid(Player viewer) {
        if (this.viewer != viewer || !viewer.isAlive() || viewer.isSpectator()) return false;
        if (!(viewer instanceof ServerPlayer server)) return true;
        return machine != null && (hand == null ? machine.stillValid(viewer)
                : viewer.getItemInHand(hand) == remote && MinerCompanion.resolve(server, remote) == machine);
    }

    private final java.util.Map<Item, List<String>> tagNames = new java.util.IdentityHashMap<>();

    private static List<String> tags(Item sample) {
        return sample.builtInRegistryHolder().tags().map(tag -> tag.location().toString()).sorted().limit(128).toList();
    }
    private void choose(int slot) {
        selected = slot;
        sample = viewer.getInventory().getItem(slot).getItem();
        kind = 0;
    }

    private boolean valid(boolean quantum, MinerPlan plan) {
        return !plan.rules().isEmpty() && plan.safeReplacements() && (quantum || plan.rules().size() == 1
                && plan.rules().getFirst().fill().isEmpty() && plan.rules().getFirst().group().isEmpty()
                && (plan.rules().getFirst().equals(ORES) || plan.rules().getFirst().item() instanceof BlockItem b
                && io.github.jimbozoomer.jugcraft.machine.OreDrilling.isOre(b.getBlock().defaultBlockState())));
    }

    private void edit(MinerPlan next) {
        draft = next.clamp((ServerLevel)machine.getLevel(), machine.quantum != null);
        if (hand != null) remote.set(Juganism.minerPlan, draft);
        matches = action = 0;
        preview = null;
        message = 1;
        showDraft();
    }

    private void push(ServerLevel world) {
        if (!machine.ready()) { message = 2; return; }
        if (!valid(machine.quantum != null, draft)) { message = 3; return; }
        int now = world.getServer().getTickCount();
        if (revision != machine.revision && !(action == PUSH && confirmRevision == machine.revision && now < confirmUntil)) {
            action = PUSH;
            confirmRevision = machine.revision;
            confirmUntil = now + 100;
            message = 4;
            return;
        }
        if (!machine.install(world, draft)) { message = 3; return; }
        revision = machine.revision;
        if (hand != null) remote.set(Juganism.minerRevision, revision);
        action = 0;
        message = 5;
    }

    private void scan(ServerLevel world) {
        if (preview == null || preview.done() || world.getGameTime() == lastTick
                || preview.waiting && world.getGameTime() - lastTick < 20) return;
        lastTick = world.getGameTime();
        int start = preview.cursor();
        var pos = machine.getBlockPos();
        for (int hits = 0; hits < 16 && !preview.done(); hits++) {
            int left = MinerSurvey.QUANTUM_BUDGET - (preview.cursor() - start);
            if (left <= 0 || !preview.seek(world, pos, left)) break;
            var target = preview.target(pos);
            if (ClaimTransfers.allowed(world, pos, target)
                    && Juganism.canModify(viewer, world, target, net.minecraft.core.Direction.UP, ItemStack.EMPTY)) matches++;
            preview.advance();
        }
    }

    private MinerLibrary library() { return MinerLibrary.get((ServerLevel)machine.getLevel()); }

    private void showLibrary() {
        if (machine.quantum == null) return;
        var rows = library().entries(viewer.getUUID());
        page = Math.clamp(page, 0, Math.max(0, rows.size() - 1) / ROWS);
        data.set(74, page);
        data.set(75, rows.size());
        for (int i = 0; i < ROWS; i++) {
            int base = LIST + i * WIDTH;
            int index = page * ROWS + i;
            var entry = index < rows.size() ? rows.get(index) : null;
            String name = entry == null ? "" : entry.name();
            data.set(base, entry == null ? 0 : entry.rules().size() * (entry.inverse() ? -1 : 1));
            data.set(base + 1, name.length());
            for (int j = 0; j < name.length(); j += 2) {
                int second = j + 1 == name.length() ? 0 : name.charAt(j + 1);
                data.set(base + 2 + j / 2, name.charAt(j) | second << 8);
            }
        }
    }

    private boolean confirmed(int button, String name) {
        int now = ((ServerLevel)machine.getLevel()).getServer().getTickCount();
        if (action == button && pendingName.equals(name) && now < confirmUntil) {
            action = 0;
            return true;
        }
        action = button;
        pendingName = name;
        confirmUntil = now + 100;
        return false;
    }

    private void file(String name) {
        if (draft.rules().isEmpty()) { message = 3; return; }
        var book = library();
        var id = viewer.getUUID();
        boolean exists = book.find(id, name) >= 0;
        if (exists && !confirmed(REPLACE, name)) { message = 17; return; }
        if (!exists && book.entries(id).size() >= MinerLibrary.LIMIT) { message = 18; return; }
        action = 0;
        int index = book.store(id, name, draft, exists);
        if (index < 0) { message = 16; return; }
        message = 15;
        page = index / ROWS;
        showLibrary();
    }

    private void useEntry(int button) {
        var book = library();
        var id = viewer.getUUID();
        var rows = book.entries(id);
        boolean remove = button >= ERASE;
        int index = page * ROWS + button - (remove ? ERASE : RESTORE);
        if (index >= rows.size()) return;
        var entry = rows.get(index);
        if (remove) {
            if (!confirmed(button, entry.name())) { message = 19; return; }
            book.erase(id, entry);
            message = 20;
            showLibrary();
        } else {
            edit(entry.apply(draft));
            message = 21;
        }
    }

    private void addRule(Rule rule) {
        if (draft.rules().stream().anyMatch(rule::sameSelector)) { message = 22; return; }
        if (draft.rules().size() >= LIMIT) { message = 7; return; }
        edit(draft.append(rule));
    }

    boolean submit(ServerPlayer player, MinerEdit change) {
        if (change.menu() != containerId || machine == null || !stillValid(player) || machine.quantum == null) return false;
        if (change.kind() != MinerEdit.FILE || action != REPLACE) action = 0;
        var world = (ServerLevel)machine.getLevel();
        String text = change.value().strip();
        if (change.kind() == MinerEdit.FILE) file(text);
        else if (change.kind() == MinerEdit.FILTER) {
            var id = Identifier.tryParse(text);
            String group = change.group();
            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)
                    || !(BuiltInRegistries.ITEM.getValue(id) instanceof BlockItem block)
                    || !MinerPlan.selectable(block)
                    || !(group.isEmpty() || group.equals("*") || tags(block).contains(group))) {
                message = 23;
            } else addRule(new Rule(block, group));
        } else {
            int value;
            try { value = Integer.parseInt(text); } catch (NumberFormatException e) { value = Integer.MIN_VALUE; }
            if (change.kind() == MinerEdit.RADIUS && value >= 0 && value <= MinerPlan.RADIUS)
                edit(draft.zone(value, draft.low(), draft.high()));
            else if (change.kind() == MinerEdit.LOW && value >= world.getMinY() && value <= draft.high())
                edit(draft.zone(draft.radius(), value, draft.high()));
            else if (change.kind() == MinerEdit.HIGH && value >= draft.low() && value <= world.getMaxY())
                edit(draft.zone(draft.radius(), draft.low(), value));
            else message = 24;
        }
        broadcastChanges();
        return true;
    }

    private void change(ServerLevel world, int button) {
        boolean quantum = machine.quantum != null;
        if (button == PULL) {
            edit(MinerPlan.from(machine));
            revision = machine.revision;
            if (hand != null) remote.set(Juganism.minerRevision, revision);
            message = 6;
        } else if (button == PUSH) push(world);
        else if (button == SCAN) {
            if (!valid(quantum, draft)) { message = 3; return; }
            preview = new MinerSurvey();
            preview.configure(draft.clamp(world, quantum));
            matches = 0;
            message = 0;
        } else if (button == ORE && !quantum) edit(draft.filter(List.of(ORES)));
        else if (button == ORE || button == REFINERY && quantum) addRule(button == ORE ? ORES : REFINERY_ORES);
        else if (quantum && (button == PREVIOUS || button == NEXT)) {
            page += button == PREVIOUS ? -1 : 1;
            showLibrary();
            message = 0;
        } else if (quantum && button >= RESTORE && button < ERASE + ROWS) useEntry(button);
        else if (quantum && button >= FIRST && button < FIRST + draft.rules().size()) {
            var list = new ArrayList<>(draft.rules());
            list.addFirst(list.remove(button - FIRST));
            edit(draft.filter(list));
        } else if (quantum && button >= BACKFILL && button < BACKFILL + draft.rules().size() && !draft.on(INVERSE)) {
            if (!MinerPlan.filler(sample) || sample != viewer.getInventory().getItem(selected).getItem()) { message = 8; return; }
            var list = new ArrayList<>(draft.rules());
            var rule = list.get(button - BACKFILL);
            var next = rule.fill().orElse(null) == sample ? new Rule(rule.item(), rule.group()) : rule.replacing(sample);
            list.set(button - BACKFILL, next);
            edit(draft.filter(list));
        } else if (button == ADD || button == FILL) {
            if (button == FILL && quantum && MinerPlan.filler(sample)) {
                edit(draft.settings(draft.flags(), draft.replacement() == sample ? Items.AIR : sample));
            } else if (button == ADD && sample instanceof BlockItem) {
                if (draft.rules().size() == LIMIT) { message = 7; return; }
                var options = tags(sample);
                if (kind >= 2 + options.size()) { message = 23; return; }
                String group = !quantum || kind == 0 ? "" : kind == 1 ? "*" : options.get(kind - 2);
                if (quantum) addRule(new Rule(sample, group));
                else edit(draft.filter(List.of(new Rule(sample, ""))));
            } else message = 8;
        } else if (button == MODE && quantum) {
            kind = (kind + 1) % (2 + tags(sample).size());
            showDraft();
        } else if (button == CLEAR) edit(draft.filter(List.of()));
        else if (button >= SELECT && button < SELECT + 9) {
            choose(button - SELECT);
            showDraft();
        } else if (button >= REMOVE && button < REMOVE + draft.rules().size()) {
            var list = new ArrayList<>(draft.rules());
            list.remove(button - REMOVE);
            edit(draft.filter(list));
        } else if (button >= ZONE && button < ZONE + 12) {
            int idx = button - ZONE;
            int delta = switch (idx % 4) { case 0 -> -10; case 1 -> -1; case 2 -> 1; default -> 10; };
            edit(switch (idx / 4) {
                case 0 -> draft.zone(draft.radius() + delta, draft.low(), draft.high());
                case 1 -> draft.zone(draft.radius(), Math.min(draft.low() + delta, draft.high()), draft.high());
                default -> draft.zone(draft.radius(), draft.low(), Math.max(draft.low(), draft.high() + delta));
            });
        } else if (button >= LINK && button < LINK + 6 && quantum) {
            int delta = (button - LINK) % 2 == 0 ? -1 : 1;
            int p = draft.power(), i = draft.input(), o = draft.output();
            edit(switch ((button - LINK) / 2) {
                case 0 -> draft.links(Math.floorMod(p + delta + 1, 17) - 1, i, o);
                case 1 -> draft.links(p, Math.floorMod(i + delta + 1, 33) - 1, o);
                default -> draft.links(p, i, Math.floorMod(o + delta + 1, 33) - 1);
            });
        } else if (button == SILKY || quantum && (button == INVERT || button == SIGNAL || button == AUTO_IN || button == AUTO_OUT)) {
            int toggle = switch (button) {
                case INVERT -> INVERSE;
                case AUTO_IN -> IMPORT;
                case AUTO_OUT -> EXPORT;
                case SIGNAL -> draft.on(IGNORE) ? IGNORE : draft.on(HIGH) ? HIGH | IGNORE : HIGH;
                default -> SILK;
            };
            edit(draft.settings(draft.flags() ^ toggle, draft.replacement()));
        } else if (hand != null && button == SAVE) {
            remote.set(Juganism.savedPlan, draft);
            message = 9;
        } else if (hand != null && button == LOAD && remote.has(Juganism.savedPlan)) {
            edit(remote.get(Juganism.savedPlan));
        }
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer server) || !stillValid(player) || !(machine.getLevel() instanceof ServerLevel world))
            return false;
        if (button != action) action = 0;
        if (button == START || button == RESET) {
            message = machine.operate(server, button == START ? DigitalMinerMenu.START : DigitalMinerMenu.RESET,
                    ItemStack.EMPTY) ? 0 : machine.status == DigitalMinerEntity.Status.NO_FILTER ? 3 : 2;
        } else if (button == BACK && hand == null) {
            server.openMenu(machine);
            return true;
        } else if ((button == MOVE || button == NEAR) && hand != null && machine.quantum != null) {
            int now = world.getServer().getTickCount();
            if (action == button && now < confirmUntil) {
                action = 0;
                message = MinerRelocation.jump(server, machine, remote, button == NEAR);
            } else {
                message = 10;
                action = button;
                confirmUntil = now + 100;
            }
        } else change(world, button);
        refresh();
        return true;
    }

    private void put(int i, int n) { data.set(i, n & 65535); data.set(i + 1, n >>> 16); }
    private int number(int i) { return (data.get(i) & 65535) | (data.get(i + 1) << 16); }
    private void showDraft() {
        data.set(0, draft.radius());
        data.set(1, draft.low());
        data.set(2, draft.high());
        data.set(3, draft.flags());
        data.set(4, draft.power());
        data.set(5, draft.input());
        data.set(6, draft.output());
        put(7, Item.getId(draft.replacement()));
        data.set(9, draft.rules().size());
        for (int i = 0; i < draft.rules().size(); i++) {
            var rule = draft.rules().get(i);
            put(10 + 3 * i, Item.getId(rule.item()));
            put(56 + i * 2, Item.getId(rule.fill().orElse(Items.AIR)));
            data.set(68 + i, rule.fill().isPresent() ? 1 : 0);
            data.set(12 + 3 * i, rule.sameSelector(REFINERY_ORES) ? -1 : rule.group().isEmpty() ? 0
                    : rule.group().equals("*") ? 1 : 2 + tags(rule.item()).indexOf(rule.group()));
        }
        data.set(76, machine.getLevel().getMinY());
        data.set(77, machine.getLevel().getMaxY());
        data.set(28, selected);
        data.set(29, kind);
        put(30, Item.getId(sample));
    }
    private void refresh() {
        data.set(32, hand == null ? 0 : 1);
        data.set(33, machine.quantum == null ? 0 : 1);
        data.set(34, machine.status.ordinal());
        data.set(35, machine.enabled ? 1 : 0);
        put(36, (int)machine.energy().getAmount());
        put(38, machine.mined);
        data.set(40, machine.survey.progress());
        put(41, matches);
        data.set(43, preview == null ? -1 : preview.progress());
        data.set(44, preview != null && preview.waiting ? 1 : 0);
        put(45, machine.quantum == null ? DigitalMinerEntity.RATE * (draft.on(SILK) ? 12 : 1) : draft.rate(machine.quantum.rates()));
        data.set(47, machine.duration());
        data.set(48, (int)(Chargeable.energy(remote) / MinerCompanion.FARE));
        data.set(49, machine.quantum == null ? 0 : machine.getItem(QuantumMining.SPEED).getCount());
        data.set(50, machine.quantum == null ? 0 : machine.getItem(QuantumMining.ECONOMY).getCount());
        data.set(51, message);
        data.set(52, machine.getItem(DigitalMinerEntity.STONE).isEmpty() ? 0 : 1);
        data.set(53, machine.getItem(DigitalMinerEntity.ANCHOR).isEmpty() ? 0 : 1);
        data.set(54, machine.survey.done() ? 1 : 0);
        data.set(55, machine.quantum == null ? 1 : machine.survey.plan.rules().size());
    }

    public boolean remote() { return data.get(32) != 0; }
    public boolean quantum() { return data.get(33) != 0; }
    public boolean running() { return data.get(35) != 0; }
    public String status() { return DigitalMinerEntity.Status.values()[data.get(34)].name().replace('_', ' '); }
    public int charge() { return number(36); }
    public int mined() { return number(38); }
    public int progress() { return data.get(40); }
    public int found() { return number(41); }
    public int scan() { return (short)data.get(43); }
    public boolean waiting() { return data.get(44) != 0; }
    public int rate() { return number(45); }
    public int ticks() { return data.get(47); }
    public int jumps() { return data.get(48); }
    public int speed() { return data.get(49); }
    public int economy() { return data.get(50); }
    public int message() { return data.get(51); }
    public int lowest() { return field(76); }
    public int highest() { return field(77); }
    public int page() { return field(74); }
    public int lists() { return field(75); }
    public int entrySize(int i) { return field(LIST + i * WIDTH); }
    public String entryName(int i) {
        int base = LIST + i * WIDTH;
        var text = new StringBuilder();
        for (int j = 0; j < field(base + 1); j++)
            text.append((char)(field(base + 2 + j / 2) >> (j % 2) * 8 & 127));
        return text.toString();
    }
    public boolean custom(int i) { return data.get(68 + i) != 0; }
    public ItemStack override(int i) { return Item.byId(number(56 + 2 * i)).getDefaultInstance(); }
    public boolean stone() { return data.get(52) != 0; }
    public boolean anchor() { return data.get(53) != 0; }
    public boolean complete() { return data.get(54) != 0; }
    public int activeRules() { return data.get(55); }
    public int field(int i) { return (short)data.get(i); }
    public int size() { return data.get(9); }
    public int selected() { return data.get(28); }
    public ItemStack hotbar(int i) { return viewer.getInventory().getItem(i); }
    public ItemStack filler() { return Item.byId(number(7)).getDefaultInstance(); }
    public ItemStack filter(int i) { return Item.byId(number(10 + 3 * i)).getDefaultInstance(); }
    public boolean inverse() { return (data.get(3) & INVERSE) != 0; }
    public boolean silk() { return (data.get(3) & SILK) != 0; }
    public boolean importing() { return (data.get(3) & IMPORT) != 0; }
    public boolean exporting() { return (data.get(3) & EXPORT) != 0; }
    public String signal() { return (data.get(3) & IGNORE) != 0 ? "Ignore" : (data.get(3) & HIGH) != 0 ? "High" : "Low"; }

    public String mode(int i) {
        int type = i < 0 ? data.get(29) : data.get(12 + i * 3);
        if (type == -1) return "Refinery ores";
        if (type == 0) return "Exact";
        Item item = Item.byId(number(i < 0 ? 30 : 10 + 3 * i));
        if (type == 1) return BuiltInRegistries.ITEM.getKey(item).getNamespace() + ":*";
        // Server validation always reads current tags. Only cache client display labels.
        var list = machine == null ? tagNames.computeIfAbsent(item, CompanionMenu::tags) : tags(item);
        return type >= 2 && type - 2 < list.size() ? "#" + list.get(type - 2) : "Missing tag";
    }
    @Override public void broadcastChanges() {
        if (viewer instanceof ServerPlayer server && stillValid(server)) {
            scan((ServerLevel)machine.getLevel());
            refresh();
        }
        super.broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
