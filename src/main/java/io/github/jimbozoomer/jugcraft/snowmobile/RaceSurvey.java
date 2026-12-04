package io.github.jimbozoomer.jugcraft.snowmobile;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.jimbozoomer.jugcraft.server.ServerUtilities;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.snowmobile.RaceCourses.*;

/** All edits happen in saved drafts. The wand samples existing surfaces without placing blocks. */
final class RaceSurvey {
    private static final String MARK="JugcraftRaceSurvey";
    private static final Map<UUID,Tool> tools=new HashMap<>();
    private static final Map<UUID,Preview> previews=new HashMap<>();
    private static final class Tool {
        final String id;
        Vec3 left;
        int index=-1;
        boolean replace;
        String edge="";
        RaceCourse original;
        Tool(String id) { this.id=id; }
    }
    private record Preview(String id,boolean draft,long until,RacePreview sent) {}
    static void clear(UUID id) { tools.remove(id);previews.remove(id);RaceEditor.clear(id); }
    static void clearAll() { tools.clear();previews.clear();RaceEditor.clearAll(); }
    private RaceSurvey() {}

    private static boolean wand(ItemStack s) {
        return s.is(Items.BLAZE_ROD) && s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getBooleanOr(MARK,false);
    }
    private static int fail(ServerPlayer p,String reason) { say(p,reason);return 0; }
    private static int ok(ServerPlayer p,String text) { say(p,text);return 1; }

    static void register() {
        RaceEditor.register();
        UseItemCallback.EVENT.register((player,world,hand)->{
            if (!wand(player.getItemInHand(hand))) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p && ServerUtilities.op(p.createCommandSourceStack())) {
                Tool tool=tools.get(p.getUUID());
                if (tool==null) say(p,"Use /icerace edit <id> to survey a published course, or /icerace wand <id> to resume a draft.");
                else RaceEditor.open(p,tool.id,-1);
            }
            return InteractionResult.SUCCESS;
        });
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            if (wand(player.getItemInHand(hand))) {
                if (player instanceof ServerPlayer p && ServerUtilities.op(p.createCommandSourceStack())) mark(p,hit);
                return InteractionResult.SUCCESS;
            }
            if (!(player instanceof ServerPlayer p) || hand!=InteractionHand.MAIN_HAND || !p.getMainHandItem().isEmpty()
                    || p.isShiftKeyDown() || !(world.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity))
                return InteractionResult.PASS;
            RaceBook book=RaceBook.get(p.level().getServer());
            String id=book.signs.get(signKey(dimension(p),hit.getBlockPos()));
            if (id==null) return InteractionResult.PASS;
            RaceBoard.open(p,book,book.current(id));
            return InteractionResult.SUCCESS;
        });
        AttackBlockCallback.EVENT.register((p,w,hand,pos,side)->wand(p.getItemInHand(hand))?InteractionResult.FAIL:InteractionResult.PASS);
        PlayerBlockBreakEvents.AFTER.register((world,player,pos,state,entity)->{
            if (!(entity instanceof SignBlockEntity) || !(player instanceof ServerPlayer p)) return;
            var book=RaceBook.get(p.level().getServer());
            if (book.signs.remove(signKey(dimension(p),pos))!=null) book.setDirty();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,env)->{
            var root=Commands.literal("icerace").executes(c->help(c.getSource().getPlayerOrException()));
            for (String action:List.of("help","list","auto","stop","hide","unbind")) {
                var node=Commands.literal(action).executes(c->simple(c.getSource().getPlayerOrException(),action));
                if (action.equals("unbind")) node.requires(ServerUtilities::op);
                root.then(node);
            }
            for (String action:List.of("create","wand","editor","edit","undo","publish","discard","close","open","bind",
                    "loop","sprint","bounds","laps","height","flip","move","left","right","start","insert","remove","board","info","show","select")) {
                var node=Commands.literal(action);
                if (!List.of("board","info","show","select").contains(action)) node.requires(ServerUtilities::op);
                var id=Commands.argument("course",StringArgumentType.word()).suggests((c,b)->{
                    var book=RaceBook.get(c.getSource().getServer());
                    var ids=new TreeSet<>(book.latest.keySet());
                    if (ServerUtilities.op(c.getSource())) ids.addAll(book.drafts.keySet());
                    return SharedSuggestionProvider.suggest(ids,b);
                });
                com.mojang.brigadier.Command<CommandSourceStack> run=c->{
                    int number=switch(action) {
                        case "laps","flip","move","left","right","start","insert","remove","height" -> IntegerArgumentType.getInteger(c,"number");
                        case "info" -> c.getNodes().getLast().getNode().getName().equals("page")
                                ? IntegerArgumentType.getInteger(c,"page") : 1;
                        case "board" -> c.getNodes().getLast().getNode().getName().equals("edition")
                                ? IntegerArgumentType.getInteger(c,"edition") : 0;
                        default -> 0;
                    };
                    return command(c.getSource().getPlayerOrException(),action,StringArgumentType.getString(c,"course"),number,
                        action.equals("height")?DoubleArgumentType.getDouble(c,"blocks"):0,
                        action.equals("bounds") && BoolArgumentType.getBool(c,"enabled"));
                };
                switch(action) {
                    case "bounds" -> id.then(Commands.argument("enabled",BoolArgumentType.bool()).executes(run));
                    case "laps","flip","move","left","right","start","insert","remove" ->
                        id.then(Commands.argument("number",IntegerArgumentType.integer(1,action.equals("laps")?99:RaceCourse.MAX_GATES)).executes(run));
                    case "height" -> id.then(Commands.argument("number",IntegerArgumentType.integer(1,RaceCourse.MAX_GATES))
                        .then(Commands.argument("blocks",DoubleArgumentType.doubleArg(.5,32)).executes(run)));
                    case "info" -> id.executes(run).then(Commands.argument("page",IntegerArgumentType.integer(1)).executes(run));
                    case "board" -> id.executes(run).then(Commands.argument("edition",IntegerArgumentType.integer(1)).executes(run));
                    default -> id.executes(run);
                }
                root.then(node.then(id));
            }
            dispatcher.register(root);
        });
    }

    private static int help(ServerPlayer p) {
        say(p,"Ice racing   /   /icerace list, info <id>, show <id>, board <id> [edition]");
        say(p,"Drive through the start in the marked direction. Follow the gates in order. Use select <id> for shared starts, auto to clear selection, stop to abandon a time and hide to end the preview.");
        if (ServerUtilities.op(p.createCommandSourceStack())) {
            say(p,"Build with /icerace create <id>. Face forward and use the wand on the left edge, then the right. Repeat at each bend. The first gate starts the clock. Use the wand in the air to edit gates and publish.");
            say(p,"Use /icerace loop <id> or sprint <id> (last gate finishes). Set laps <id> <count> and bounds <id> true for continuous track limits. Limits are on by default. Use false for gates only.");
            say(p,"Use /icerace show <id> to inspect. Fix gates with flip, move, insert after, remove or height <id> <gate> <blocks>. Undo removes the last gate.");
            say(p,"Publish with /icerace publish <id>. Look at a sign and use bind <id>. Other tools include wand, edit, discard, close and open. Changed layouts get a fresh board.");
        }
        return 1;
    }

    private static int simple(ServerPlayer p,String action) {
        var book=RaceBook.get(p.level().getServer());
        switch(action) {
            case "help": return help(p);
            case "auto": select(p,null);return ok(p,"Automatic course detection restored.");
            case "stop": stop(p);return ok(p,"Timer cleared. Cross a start to race again.");
            case "hide": hide(p);return ok(p,"Gate preview hidden.");
            case "unbind": return bind(p,book,null);
            case "list":
                if (book.latest.isEmpty()) say(p,"No courses have been published.");
                for (String id:book.latest.keySet()) {
                    RaceCourse c=book.editions.get(book.current(id));
                    var entry=Component.literal(id+(book.open(id)?"":" (closed)")+"   /   "+summary(c)
                        +"\n"+c.dimension()+" "+point(c.gates().getFirst().middle())+"\n")
                        .append(link("Board","board "+id)).append(" ").append(link("Show","show "+id))
                        .append(" ").append(link("Info","info "+id));
                    if (book.open(id)) entry.append(" ").append(link("Select","select "+id));
                    p.sendSystemMessage(entry);
                }
                if (ServerUtilities.op(p.createCommandSourceStack()) && !book.drafts.isEmpty())
                    say(p,"Drafts   /   "+String.join(", ",book.drafts.keySet()));
                return 1;
            default: return 0;
        }
    }

    private static int bind(ServerPlayer p,RaceBook book,String id) {
        var hit=p.pick(6,1,false);
        if (!(hit instanceof BlockHitResult block) || hit.getType()!=HitResult.Type.BLOCK ||
                !(p.level().getBlockEntity(block.getBlockPos()) instanceof SignBlockEntity))
            return fail(p,"Look directly at a sign within six blocks.");
        String key=signKey(dimension(p),block.getBlockPos());
        if (id==null) book.signs.remove(key);
        else book.signs.put(key,id);
        book.setDirty();
        return ok(p,id==null?"Board unlinked.":"Sign linked to "+id+". Use it with an empty hand. Its lettering is unchanged.");
    }

    static int command(ServerPlayer p,String action,String id,int number,double height,boolean enabled) {
        if (!id.matches("[a-z0-9_-]{1,32}")) return fail(p,"Use up to 32 lowercase letters, digits, underscores or hyphens.");
        var book=RaceBook.get(p.level().getServer());
        boolean op=ServerUtilities.op(p.createCommandSourceStack());
        var live=book.editions.get(book.current(id));
        var draft=op?book.drafts.get(id):null;
        switch(action) {
            case "create":
                if (live!=null || draft!=null) return fail(p,"Name in use. Resume with wand or edit.");
                book.draft(id,new RaceCourse(dimension(p),List.of(),true,1,true));
                return equip(p,id,-1,false);
            case "edit":
                if (draft==null && live==null) return fail(p,"Unknown course.");
                if (draft==null) book.draft(id,live);
                return equip(p,id,-1,false);
            case "board":
                String edition=number==0?book.current(id):id+"@"+number;
                if (!book.editions.containsKey(edition)) return fail(p,"Unknown published edition.");
                RaceBoard.open(p,book,edition);return 1;
            case "select":
                if (!book.open(id)) return fail(p,"Choose an open course.");
                select(p,id);return ok(p,"Timing only "+id+". Use /icerace auto to reset.");
            case "bind":
                if (live==null) return fail(p,"Publish the course first.");
                return bind(p,book,id);
            case "open","close":
                if (live==null) return fail(p,"No published course.");
                book.latest.put(id,Math.abs(book.latest.get(id))*(action.equals("open")?1:-1));
                book.setDirty();
                return ok(p,id+(book.open(id)?" is open.":" is closed. Records are preserved."));
            case "show","info":
                var c=draft!=null?draft:live;
                if (c==null) return fail(p,"No such course.");
                say(p,id+"   /   "+(draft!=null?"Draft":book.current(id))+"   /   "+summary(c)+"   /   "+c.dimension());
                if (action.equals("show")) {
                    if (!dimension(p).equals(c.dimension())) return fail(p,"Visit the course dimension first.");
                    previews.put(p.getUUID(),new Preview(id,draft!=null,Long.MAX_VALUE,null));
                    preview(p);
                    return ok(p,"Use /icerace hide to end this preview. Green starts, amber marks gates, red finishes. Blue edges show limits when enabled. White arrows point forward.");
                }
                int pages=Math.max(1,(c.gates().size()+7)/8);
                int page=Math.clamp(number,1,pages);
                for (int i=(page-1)*8;i<Math.min(page*8,c.gates().size());i++) {
                    var g=c.gates().get(i);
                    say(p,String.format(Locale.ROOT,"%d   %s   %s   %.1f wide   %.1f high   %s",
                        i+1,gateName(c,i),point(g.middle()),g.width(),g.height(),heading(g.forward())));
                }
                var footer=Component.literal("Page "+page+" / "+pages+"  ");
                if (page>1) footer.append(link("Previous","info "+id+" "+(page-1))).append(" ");
                if (page<pages) footer.append(link("Next","info "+id+" "+(page+1))).append(" ");
                footer.append(link("Show","show "+id));
                if (draft!=null) footer.append(" ").append(link("Edit gates","editor "+id));
                if (live!=null) footer.append(" ").append(link("Board","board "+id));
                p.sendSystemMessage(footer);
                if (!c.issue().isEmpty()) say(p,c.issue());
                return 1;
            default: break;
        }
        if (draft==null) return fail(p,"Start a draft with /icerace create "+id+" or edit an existing course with /icerace edit "+id+".");
        var gates=new ArrayList<>(draft.gates());
        boolean loop=draft.loop(), bounded=draft.bounded();
        int laps=draft.laps();
        int i=number-1;
        if (List.of("remove","move","left","right","start","insert","flip","height").contains(action) && (i<0 || i>=gates.size()))
            return fail(p,"Use an existing gate number from /icerace info "+id+".");
        switch(action) {
            case "editor":
                if (!dimension(p).equals(draft.dimension())) return fail(p,"Visit the course dimension first.");
                Tool current=tools.get(p.getUUID());
                if (current==null || !current.id.equals(id)) tools.put(p.getUUID(),new Tool(id));
                return RaceEditor.open(p,id,-1);
            case "left","right": {
                if (equip(p,id,i,true)==0) return 0;
                tools.get(p.getUUID()).edge=action;
                return ok(p,"Mark only the "+action+" edge of gate "+number+".");
            }
            case "wand": return equip(p,id,-1,false);
            case "move":
                if (equip(p,id,i,true)==0) return 0;
                return ok(p,"Mark left then right to replace gate "+number+".");
            case "insert": return equip(p,id,i+1,false);
            case "discard":
                book.drafts.remove(id);book.setDirty();hide(p);tools.remove(p.getUUID());
                return ok(p,"Discarded this unpublished draft. Published times are unchanged.");
            case "publish":
                if (!draft.issue().isEmpty()) return fail(p,draft.issue());
                String edition=book.publish(id);hide(p);tools.remove(p.getUUID());
                return ok(p,"Opened "+edition+". Use /icerace board "+id+" or look at a sign and use /icerace bind "+id+".");
            case "loop": loop=true;break;
            case "sprint": loop=false;laps=1;break;
            case "laps": loop=true;laps=number;break;
            case "bounds": bounded=enabled;break;
            case "undo":
                if (gates.isEmpty()) return fail(p,"There are no gates to remove.");
                gates.removeLast();break;
            case "start":
                if (!loop) return fail(p,"Only a loop can move its starting gate. Switch to loop first.");
                Collections.rotate(gates,-i);break;
            case "remove": gates.remove(i);break;
            case "flip": gates.set(i,gates.get(i).flipped());break;
            case "height":
                var g=gates.get(i);gates.set(i,new RaceCourse.Gate(g.left(),g.right(),height));break;
            default: return 0;
        }
        var changed=new RaceCourse(draft.dimension(),gates,loop,laps,bounded);
        book.draft(id,changed);
        tools.put(p.getUUID(),new Tool(id));
        show(p,id,true);
        return ok(p,"Draft saved   /   "+id+"   /   "+summary(changed));
    }

    private static int equip(ServerPlayer p,String id,int index,boolean replace) {
        var book=RaceBook.get(p.level().getServer());
        if (!dimension(p).equals(book.drafts.get(id).dimension())) return fail(p,"Visit the course dimension first.");
        var tool=new Tool(id);tool.index=index;tool.replace=replace;tool.original=book.drafts.get(id);
        tools.put(p.getUUID(),tool);
        if (!p.getInventory().contains(RaceSurvey::wand)) {
            var stack=new ItemStack(Items.BLAZE_ROD);
            var tag=new CompoundTag();tag.putBoolean(MARK,true);
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
            stack.set(DataComponents.CUSTOM_NAME,Component.literal("Ice Course Survey Wand").withStyle(ChatFormatting.AQUA));
            stack.set(DataComponents.ITEM_MODEL,io.github.jimbozoomer.jugcraft.Jugcraft.id("ice_course_wand"));
            stack.set(DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(List.of(
                Component.literal("Face forward. Mark left, then right."),
                Component.literal("Use in air to edit gates and publish."),
                Component.literal("Sneak-use a block to cancel an edit."))));
            if (!p.getInventory().add(stack)) return fail(p,"Draft saved. Free an inventory slot, then use /icerace wand "+id+".");
        }
        show(p,id,true);
        if (index>=0) return ok(p,"Editing "+id+". Sneak-use a block to cancel. "+(replace?"":"Mark left then right to insert gate "+(index+1)+"."));
        return ok(p,"Surveying "+id+". Use the wand in the air for the editor. Face forward and mark left then right for each new gate. Sneak-use a block to cancel a point.");
    }

    private static void mark(ServerPlayer p,BlockHitResult hit) {
        Tool tool=tools.get(p.getUUID());
        if (tool==null) { say(p,"Choose an unfinished course with /icerace wand <id>.");return; }
        var book=RaceBook.get(p.level().getServer());
        var c=book.drafts.get(tool.id);
        if (c==null || !dimension(p).equals(c.dimension())) { say(p,"Select a draft in this dimension.");return; }
        if (p.isShiftKeyDown()) {
            tools.put(p.getUUID(),new Tool(tool.id));show(p,tool.id,true);say(p,"Pending edit cleared. Mark the left edge of a new gate.");return;
        }
        Vec3 point=hit.getLocation();
        if (!tool.edge.isEmpty() && tool.original!=c) { tools.put(p.getUUID(),new Tool(tool.id));say(p,"Draft changed. Select the edit again.");return; }
        if (tool.edge.isEmpty() && tool.left==null) {
            if (tool.index>=0 && tool.original!=c) { tools.put(p.getUUID(),new Tool(tool.id));say(p,"Draft changed. Select the edit again.");return; }
            tool.left=point;tool.original=c;show(p,tool.id,true);
            say(p,"Left edge "+point(point)+". Now mark the right edge.");
            return;
        }
        if (tool.original!=c) { tools.put(p.getUUID(),new Tool(tool.id));say(p,"Draft changed. Mark the gate again.");return; }
        var gates=new ArrayList<>(c.gates());
        int i=tool.index<0?gates.size():tool.index;
        Vec3 left=tool.left,right=point;
        if (tool.edge.equals("left")) { left=point;right=gates.get(i).right(); }
        if (tool.edge.equals("right")) left=gates.get(i).left();
        var gate=new RaceCourse.Gate(left,right,tool.replace?gates.get(i).height():2.5);
        if (gate.width()<1 || gate.width()>128) { say(p,"The edges must be 1 to 128 blocks apart.");return; }
        if (tool.replace) gates.set(i,gate);
        else if (gates.size()<RaceCourse.MAX_GATES) gates.add(i,gate);
        else { say(p,"This course already has 256 gates.");return; }
        book.draft(tool.id,new RaceCourse(c.dimension(),gates,c.loop(),c.laps(),c.bounded()));
        tools.put(p.getUUID(),new Tool(tool.id));show(p,tool.id,true);
        say(p,String.format(Locale.ROOT,"Gate %d   /   %.1f wide   /   %s. Mark another pair or use /icerace info %s.",i+1,gate.width(),heading(gate.forward()),tool.id));
    }

    private static String heading(Vec3 v) {
        return List.of("east","southeast","south","southwest","west","northwest","north","northeast")
            .get(Math.floorMod((int)Math.round(Math.atan2(v.z,v.x)*4/Math.PI),8));
    }
    private static String point(Vec3 p) { return String.format(Locale.ROOT,"%.1f, %.1f, %.1f",p.x,p.y,p.z); }
    static void show(ServerPlayer p,String id,boolean draft) {
        Preview last=previews.get(p.getUUID());
        long until=last!=null && last.id.equals(id) && last.until==Long.MAX_VALUE?Long.MAX_VALUE:p.level().getGameTime()+1200;
        previews.put(p.getUUID(),new Preview(id,draft,until,null));
        preview(p);
    }

    private static void hide(ServerPlayer p) {
        if (previews.remove(p.getUUID())!=null) ServerPlayNetworking.send(p,RacePreview.HIDE);
    }

    static void preview(ServerPlayer p) {
        var preview=previews.get(p.getUUID());
        if (preview==null) return;
        var book=RaceBook.get(p.level().getServer());
        var c=preview.draft?book.drafts.get(preview.id):book.editions.get(book.current(preview.id));
        if (c==null || p.level().getGameTime()>preview.until || !dimension(p).equals(c.dimension())
                || (preview.draft && !ServerUtilities.op(p.createCommandSourceStack()))) {
            hide(p);return;
        }
        Tool tool=tools.get(p.getUUID());
        var left=preview.draft && tool!=null && tool.id.equals(preview.id)?Optional.ofNullable(tool.left):Optional.<Vec3>empty();
        var next=new RacePreview(preview.id,c,left);
        if (next.equals(preview.sent)) return;
        ServerPlayNetworking.send(p,next);
        previews.put(p.getUUID(),new Preview(preview.id,preview.draft,preview.until,next));
    }
}
