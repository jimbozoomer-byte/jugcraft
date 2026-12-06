package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import io.github.jimbozoomer.jugcraft.lineage.StableCare;
import io.github.jimbozoomer.jugcraft.lineage.Trait;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.*;

public final class WinterFair {
    private record Piece(String id, String kind, double[] box) {}
    private static BlockEntityType<Standings> desks;
    private static final AttachmentType<Integer> PRIZES = AttachmentRegistry.<Integer>builder()
            .persistent(Saved.versioned("fair_prizes", Codec.intRange(0, 31))).copyOnDeath()
            .buildAndRegister(Jugcraft.id("fair_prizes"));
    private static final UUID NONE = new UUID(0, 0);

    static void register() {
        try (var reader = new InputStreamReader(Objects.requireNonNull(WinterFair.class
                .getResourceAsStream("/data/jugcraft/winter_fair.json")), StandardCharsets.UTF_8)) {
            for (Piece piece : new Gson().fromJson(reader, Piece[].class)) {
                var material = switch (piece.kind) {
                    case "cloth", "rug" -> Blocks.WOOL.white();
                    default -> Blocks.SPRUCE_PLANKS;
                };
                ChristmasFurnishings.register(piece.id, material, p -> switch (piece.kind) {
                    case "desk" -> new Desk(p.pushReaction(PushReaction.IMMOVEABLE), piece.box);
                    case "chair" -> new HomeInteriors.Chair(p, piece.box[4], piece.box);
                    case "cloth" -> new Block(p);
                    case "rug" -> new WoodlandRushMatBlock(p);
                    case "canopy" -> new Canopy(p, piece.box);
                    case "counter" -> new ScoreCard(p, piece.box);
                    case "bell" -> new Bell(p, piece.box);
                    case "light" -> new FacingDecorationBlock(p.lightLevel(s -> 12), piece.box);
                    case "garland", "rope" -> new FacingDecorationBlock(p.noCollision(), piece.box);
                    default -> new FacingDecorationBlock(p, piece.box);
                });
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read county fair catalog", e);
        }
        var desk = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_desk"));
        desks = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("fair_standings"),
                FabricBlockEntityTypeBuilder.create(Standings::new, desk).build());
        PayloadTypeRegistry.clientboundPlay().register(Card.TYPE, ByteBufCodecs.fromCodecWithRegistries(Card.CODEC));
        PayloadTypeRegistry.serverboundPlay().register(Enter.TYPE, ByteBufCodecs.fromCodecWithRegistries(Enter.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(Enter.TYPE, (request, context) -> {
            ServerPlayer p = context.player();
            var level = p.level();
            BlockPos pos = request.desk;
            if (!RateGate.allow(p, "fair_enter", 5) || !request.world.equals(level.dimension().identifier().toString())
                    || !p.isWithinBlockInteractionRange(pos, 0) || !level.hasChunkAt(pos)
                    || !(level.getBlockEntity(pos) instanceof Standings board)
                    || !(p.pick(p.blockInteractionRange(), 1, false) instanceof BlockHitResult hit)
                    || hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) return;
            board.show(p, board.enter(p, request.animal));
        });
    }

    public record Score(int category, UUID keeper, String exhibitor, String animal, int value) {
        static final Codec<Score> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 3).fieldOf("class").forGetter(Score::category),
                UUIDUtil.CODEC.fieldOf("keeper").forGetter(Score::keeper),
                Codec.string(0, 64).fieldOf("exhibitor").forGetter(Score::exhibitor),
                Codec.string(0, 96).fieldOf("animal").forGetter(Score::animal),
                Codec.intRange(0, 10).fieldOf("points").forGetter(Score::value)
        ).apply(i, Score::new));
    }
    private static final Codec<List<Score>> TOP = Score.CODEC.listOf(0, 12);

    public record Card(String world, BlockPos desk, UUID animal, String name, List<Integer> grades,
                       int earned, List<Score> scores, String note) implements CustomPacketPayload {
        public static final Type<Card> TYPE = new Type<>(Jugcraft.id("fair_card"));
        static final Codec<Card> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("world").forGetter(Card::world), BlockPos.CODEC.fieldOf("desk").forGetter(Card::desk),
                UUIDUtil.CODEC.fieldOf("animal").forGetter(Card::animal), Codec.STRING.fieldOf("name").forGetter(Card::name),
                Codec.intRange(0, 10).listOf(0, 4).fieldOf("grades").forGetter(Card::grades),
                Codec.INT.fieldOf("earned").forGetter(Card::earned), TOP.fieldOf("scores").forGetter(Card::scores),
                Codec.STRING.fieldOf("note").forGetter(Card::note)
        ).apply(i, Card::new));
        @Override public Type<Card> type() { return TYPE; }
    }
    public record Enter(String world, BlockPos desk, UUID animal) implements CustomPacketPayload {
        public static final Type<Enter> TYPE = new Type<>(Jugcraft.id("fair_enter"));
        static final Codec<Enter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.string(1, 256).fieldOf("world").forGetter(Enter::world),
                BlockPos.CODEC.fieldOf("desk").forGetter(Enter::desk), UUIDUtil.CODEC.fieldOf("animal").forGetter(Enter::animal)
        ).apply(i, Enter::new));
        @Override public Type<Enter> type() { return TYPE; }
    }

    public static String prize(int category) {
        return "fair_" + (category == 4 ? "champion" : Trait.values()[category].id + "_rosette");
    }

    private static String shortName(Component label) {
        String text = label.getString().replaceAll("[\\p{Cntrl}§]", "").strip();
        return text.substring(0, text.offsetByCodePoints(0, Math.min(40, text.codePointCount(0, text.length()))));
    }

    public static final class Standings extends BlockEntity {
        private List<Score> scores = List.of();

        private Standings(BlockPos pos, BlockState state) { super(desks, pos, state); }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.store("places", TOP, scores);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            scores = List.copyOf(in.read("places", TOP).orElse(List.of()));
        }

        private boolean allowed(ServerPlayer p) {
            return level == p.level() && !isRemoved() && p.isAlive() && !p.isSpectator()
                    && p.isWithinBlockInteractionRange(worldPosition, 0) && Authority.mayChange(p.level(), p, worldPosition);
        }

        /** The pen can contain spectators' animals. Lead just one entrant to select it in a crowd. */
        private List<Animal> pen(ServerPlayer player) {
            Vec3 center = Vec3.atCenterOf(worldPosition);
            var herd = level.getEntitiesOfClass(Animal.class, new AABB(worldPosition).inflate(5),
                    a -> a.isAlive() && !a.isBaby() && Lineage.bred(a) && a.position().distanceToSqr(center) <= 25
                            && StableCare.mayHandle(player, a) && Authority.mayChange(player.level(), player, a.blockPosition())
                            && visible(player, center.add(0, .55, 0), a.getEyePosition()));
            var led = herd.stream().filter(a -> a.getLeashHolder() == player).toList();
            return led.isEmpty() ? herd : led;
        }

        // A short animal can be below the desktop. Ignore only this desk along the sight line.
        private boolean visible(ServerPlayer player, Vec3 from, Vec3 to) {
            return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player) {
                @Override public VoxelShape getBlockShape(BlockState state, BlockGetter world, BlockPos pos) {
                    return pos.equals(worldPosition) ? Shapes.empty() : super.getBlockShape(state, world, pos);
                }
            }).getType() == HitResult.Type.MISS;
        }

        public Card card(ServerPlayer p, String note) {
            var herd = Lineage.enabled() && allowed(p) ? pen(p) : List.<Animal>of();
            var a = herd.size() == 1 ? herd.getFirst() : null;
            String name = a == null ? !Lineage.enabled() ? "Star husbandry is disabled."
                    : !allowed(p) ? "Stand by a desk you can use."
                    : herd.isEmpty() ? "Bring an adult within five blocks." : "Lead one animal or separate the pen."
                    : shortName(a.getName());
            List<Integer> grades = a == null ? List.of() : Arrays.stream(Trait.values()).map(Lineage.line(a)::value).toList();
            return new Card(p.level().dimension().identifier().toString(), worldPosition, a == null ? NONE : a.getUUID(),
                    name, grades, p.getAttachedOrElse(PRIZES, 0), scores, note);
        }

        private void show(ServerPlayer p, String note) {
            if (ServerPlayNetworking.canSend(p, Card.TYPE)) ServerPlayNetworking.send(p, card(p, note));
        }

        public String enter(ServerPlayer p, UUID expected) {
            if (!Lineage.enabled() || !allowed(p)) return "You cannot enter here.";
            var herd = pen(p);
            if (herd.size() != 1) return "Bring one eligible adult, or lead your choice.";
            var a = herd.getFirst();
            if (expected != null && !a.getUUID().equals(expected)) return "The entrant changed. Check the new card.";
            var line = Lineage.line(a);
            var next = new ArrayList<Score>();
            int qualified = 0;
            boolean champion = true;
            for (Trait trait : Trait.values()) {
                int c = trait.ordinal(), value = line.value(trait);
                if (value >= 6) qualified |= 1 << c;
                if (value < 8) champion = false;
                var rows = new ArrayList<>(scores.stream().filter(s -> s.category == c).toList());
                if (rows.stream().noneMatch(s -> s.keeper.equals(p.getUUID()) && s.value >= value)) {
                    rows.removeIf(s -> s.keeper.equals(p.getUUID()));
                    rows.add(new Score(c, p.getUUID(), shortName(p.getName()), shortName(a.getName()), value));
                }
                // A stable sort keeps the earlier exhibitor ahead in a tie.
                rows.sort(Comparator.comparingInt(Score::value).reversed());
                next.addAll(rows.subList(0, Math.min(3, rows.size())));
            }
            if (!scores.equals(next)) { scores = List.copyOf(next); setChanged(); }
            if (champion) qualified |= 16;
            int old = p.getAttachedOrElse(PRIZES, 0);
            int fresh = qualified & ~old;
            if (fresh == 0) return "Entry judged. No new awards this time.";
            p.setAttached(PRIZES, old | fresh);
            give(p, fresh);
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, .55f, 1.16f);
            return champion && (fresh & 16) != 0 ? "Grand champion! Your cup is ready to display."
                    : "New rosettes awarded   /   " + Integer.bitCount(fresh);
        }

        private void give(ServerPlayer player, int mask) {
            for (int i = 0; i <= 4; i++) if ((mask & (1 << i)) != 0) {
                var item = BuiltInRegistries.ITEM.getValue(Jugcraft.id(prize(i)));
                player.getInventory().placeItemBackInInventory(new ItemStack(item), net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }

        public boolean replace(ServerPlayer p, ItemStack payment) {
            int earned = p.getAttachedOrElse(PRIZES, 0);
            if (!allowed(p) || earned == 0 || payment.isEmpty() || !payment.is(Items.GOLD_INGOT)) return false;
            payment.consume(1, p);
            give(p, earned);
            return true;
        }
    }

    private static final class Desk extends FacingDecorationBlock implements EntityBlock {
        Desk(Properties p, double[] box) { super(p, box); }
        @Override public Standings newBlockEntity(BlockPos pos, BlockState state) { return new Standings(pos, state); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Standings board) {
                board.show(p, player.isShiftKeyDown() ? board.enter(p, null) : "");
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.GOLD_INGOT)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (player instanceof ServerPlayer p && l.getBlockEntity(pos) instanceof Standings board)
                board.show(p, board.replace(p, stack) ? "Your replacement set is ready." : "Earn a ribbon before ordering copies.");
            return InteractionResult.SUCCESS;
        }
    }

    /** Extend the pole up to the striped cloth only at actual supports. Leave the aisle open. */
    private static final class Canopy extends FacingDecorationBlock {
        private static final BooleanProperty POST = BooleanProperty.create("post");
        private static final VoxelShape SUPPORT = Block.box(6.6, 0, 6.6, 9.4, 12, 9.4);
        Canopy(Properties p, double[] box) { super(p,box); registerDefaultState(defaultBlockState().setValue(POST,false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(POST);
        }
        private static boolean pole(BlockState below) {
            return below.is(BuiltInRegistries.BLOCK.getValue(Jugcraft.id("fair_pole")));
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite())
                    .setValue(POST,pole(c.getLevel().getBlockState(c.getClickedPos().below())));
        }
        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
            return side == Direction.DOWN ? state.setValue(POST,pole(neighbor)) : state;
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            var roof=super.getShape(state,level,pos,context);
            return state.getValue(POST) ? Shapes.or(roof,SUPPORT) : roof;
        }
    }

    private static final class ScoreCard extends FacingDecorationBlock {
        private static final IntegerProperty SCORE = IntegerProperty.create("score", 0, 9);
        ScoreCard(Properties p, double[] box) {
            super(p, box);
            registerDefaultState(defaultBlockState().setValue(SCORE, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(SCORE);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && Authority.mayChange(p.level(), p, pos)) {
                l.setBlockAndUpdate(pos, s.setValue(SCORE, (s.getValue(SCORE) + (p.isShiftKeyDown() ? 9 : 1)) % 10));
                l.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .4f, 1.25f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Bell extends FacingDecorationBlock {
        Bell(Properties p, double[] box) { super(p, box); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p && Authority.mayChange(p.level(), p, pos) && RateGate.allow(p, "fair_bell", 15))
                l.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1f, 1.16f);
            return InteractionResult.SUCCESS;
        }
    }
}
