package io.github.jimbozoomer.jugcraft.concordance.sky;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceProgress;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Pattern;
import io.github.jimbozoomer.jugcraft.concordance.resource.AstralLedger;
import io.github.jimbozoomer.jugcraft.concordance.rules.Evidence;
import io.github.jimbozoomer.jugcraft.concordance.rules.ResearchState;
import io.github.jimbozoomer.jugcraft.lineage.Line;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import io.github.jimbozoomer.jugcraft.lineage.Trait;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import io.github.jimbozoomer.jugcraft.concordance.sign.Sign;
import io.github.jimbozoomer.jugcraft.concordance.sign.Signs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One ordinary offering in the block state. No ticking inventory or animal search until use. */
public final class StarManger extends Block {
    public static final String ACTIVITY = "jugcraft:star_birth";
    public static final String RESEARCH = "jugcraft:star_husbandry";
    public static final IntegerProperty MEAL = IntegerProperty.create("offering",0,6);
    private static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    // Saved ordinals. Append only. Keep the models, loot and field guide in tools/star_manger.py in step.
    private static final List<Item> FEED = List.of(Items.AIR, Items.GOLDEN_CARROT, Items.BEETROOT,
            Items.GLOW_BERRIES, Items.AMETHYST_SHARD, Items.SWEET_BERRIES, Items.WHEAT);
    private static final List<String> SIGNS = List.of("", "full_moon", "new_moon", "lantern_star",
            "echo_comet", "winter_crown", "harvest_moon");
    private static final VoxelShape NS = box(0,0,2,16,12,14), EW = box(2,0,0,14,12,16);
    private static AttachmentType<AstralLedger> rites;

    static void registerClaims() {
        rites = AttachmentRegistry.<AstralLedger>builder().persistent(Saved.versioned("star_rites",AstralClaims.LEDGER))
                .copyOnDeath().buildAndRegister(Jugcraft.id("star_rites"));
    }

    public StarManger(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(MEAL,0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(FACING,MEAL);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState s,Rotation r) {
        return s.setValue(FACING,r.rotate(s.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState s,Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override protected VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter level,
            BlockPos pos,CollisionContext context) {
        return s.getValue(FACING).getAxis()==Direction.Axis.Z ? NS : EW;
    }

    private static Component msg(String key,Object... args) {
        return Component.translatable("message.jugcraft.manger."+key,args);
    }

    private static boolean allowed(Player p,BlockPos pos) {
        return !p.isSpectator() && p.mayBuild() && p.level().mayInteract(p,pos);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,
            Player player,InteractionHand hand,BlockHitResult hit) {
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!allowed(p,pos)) return InteractionResult.FAIL;
        if (stack.is(Sky.ASTROLABE)) {
            work(p,pos,stack,p.isShiftKeyDown(),Sky.time(level));
        } else {
            int meal = FEED.indexOf(stack.getItem());
            if (state.getValue(MEAL)!=0) p.sendOverlayMessage(msg("full"));
            else if (meal<=0 || !ItemStack.isSameItemSameComponents(stack,new ItemStack(stack.getItem())))
                p.sendSystemMessage(msg("menu"));
            else if (level.setBlockAndUpdate(pos,state.setValue(MEAL,meal))) {
                // The displayed offering is recoverable even in creative.
                stack.shrink(1);
                p.sendOverlayMessage(msg("loaded",Sky.patternName("jugcraft:"+SIGNS.get(meal))));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer p && allowed(p,pos)) {
            int meal = state.getValue(MEAL);
            if (meal==0) p.sendSystemMessage(msg("menu"));
            else if (level.setBlockAndUpdate(pos,state.setValue(MEAL,0))) p.getInventory().placeItemBackInInventory(new ItemStack(FEED.get(meal)),net.minecraft.util.Prediction.SERVER_ONLY);
        }
        return InteractionResult.SUCCESS;
    }

    public static void witness(ServerLevel level,Animal baby,Pattern sign) {
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.distanceToSqr(baby)<=256)
                ConcordanceProgress.record(p,new Evidence.Practiced(ACTIVITY,sign.id()));
        }
    }

    public static void read(ServerPlayer p,Line line) {
        if (!Sky.enabled() || !ConcordanceProgress.knowledge(p).state(RESEARCH).atLeast(ResearchState.UNDERSTOOD)) return;
        for (Trait t : Trait.values())
            p.sendSystemMessage(msg("pair",Component.translatable(t.key()),line.grade(t,0),line.grade(t,1)));
    }

    /** Server interaction, also called by the sneaking item path. Only the clock is supplied by the fixture. */
    public static void work(ServerPlayer p,BlockPos pos,ItemStack instrument,boolean fix,long time) {
        ServerLevel level = p.level();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Sky.STAR_MANGER) || !instrument.is(Sky.ASTROLABE) || !allowed(p,pos)) return;
        if (!Sky.enabled() || !Lineage.enabled()) { p.sendOverlayMessage(msg("disabled")); return; }
        ResearchState knowledge = ConcordanceProgress.knowledge(p).state(RESEARCH);
        if (!knowledge.atLeast(ResearchState.UNDERSTOOD)) { p.sendOverlayMessage(msg("study")); return; }
        int meal = state.getValue(MEAL);
        if (meal==0) { p.sendSystemMessage(msg("menu")); return; }
        String id = "jugcraft:"+SIGNS.get(meal);
        Pattern pattern = Sky.catalog().pattern(id);
        if (pattern==null) { p.sendOverlayMessage(msg("unknown")); return; }
        String obstruction = Sky.obscured(level,pos,pattern);
        if (obstruction!=null && !"clouded".equals(obstruction)) {
            p.sendOverlayMessage(msg("roof")); return;
        }
        boolean recall = !Sky.up(time).contains(pattern);
        if (!recall && obstruction!=null) { p.sendOverlayMessage(msg("cloud")); return; }
        if (recall && (!knowledge.atLeast(ResearchState.MASTERED)
                || !AstralClaims.of(level.getServer()).observed(p.getUUID()).containsKey(id))) {
            p.sendOverlayMessage(msg("wait",Sky.patternName(id))); return;
        }
        var herd = level.getEntitiesOfClass(Animal.class,new AABB(pos).inflate(2),
                a -> a.isAlive() && Lineage.bred(a) && level.clip(new net.minecraft.world.level.ClipContext(
                        net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0,.5,0),a.getEyePosition(),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,a))
                        .getType()==net.minecraft.world.phys.HitResult.Type.MISS);
        if (herd.size()!=1) { p.sendOverlayMessage(msg(herd.isEmpty()?"near":"crowded")); return; }
        Animal animal = herd.getFirst();
        if (animal instanceof OwnableEntity owned && owned.getOwnerReference()!=null
                && !owned.getOwnerReference().getUUID().equals(p.getUUID())) {
            p.sendOverlayMessage(msg("owner")); return;
        }
        var claims = animal.getAttachedOrElse(rites,AstralLedger.EMPTY);
        long now = level.getGameTime();
        var claim = claims.claim(id,Calendar.occurrence(pattern,time),now,Calendar.minGap(pattern));
        if (claim.outcome()!=AstralLedger.Outcome.GRANTED) { p.sendOverlayMessage(msg("rest")); return; }
        Line old = Lineage.line(animal);
        Trait trait = Lineage.SIGNS.get(id);
        Line changed = fix ? old.fixed(trait) : old.raised(trait);
        if (id.equals(Lineage.WAKING)) changed=changed.reveal(animal.getType());
        if (old.equals(changed)) { p.sendOverlayMessage(msg("same")); return; }
        int cost = recall ? pattern.recallCost() : pattern.attuneCost();
        if (AstrolabeItem.charge(instrument)<cost) { p.sendOverlayMessage(msg("charge",cost)); return; }
        // No charge or ledger changes until every reversible check has passed.
        if (recall) {
            var result = AstrolabeItem.recall(p,level,instrument,pattern,time,now);
            if (result!=AstrolabeItem.Recall.RECALLED) { p.sendOverlayMessage(AstrolabeItem.told(result,pattern)); return; }
        } else AstrolabeItem.setCharge(instrument,AstrolabeItem.charge(instrument)-cost);
        level.setBlockAndUpdate(pos,state.setValue(MEAL,0));
        animal.setAttached(rites,claim.ledger());
        animal.setAttached(Lineage.LINE,changed);
        Lineage.applyVigour(animal,changed);
        Signs.show(level,animal.blockPosition(),Sign.GATHER);
        level.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,1.2F);
        p.sendSystemMessage(msg(recall?"recalled":"success",animal.getDisplayName(),Component.translatable(trait.key()),
                changed.grade(trait,0),changed.grade(trait,1),cost));
        if (!old.gifts().equals(changed.gifts())) p.sendSystemMessage(msg("gift"));
    }
}
