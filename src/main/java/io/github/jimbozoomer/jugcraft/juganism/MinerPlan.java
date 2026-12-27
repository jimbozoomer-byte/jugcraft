package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.machine.OreDrilling;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable settings shared by a controller, a packed machine and a Companion draft.
 * Links are private to the current owner. No drive IDs or live storage references travel. */
record MinerPlan(int radius, int low, int high, List<Rule> rules, int flags, Item replacement,
                 int power, int input, int output) {
    static final int SILK = 1, INVERSE = 2, IMPORT = 4, EXPORT = 8, HIGH = 16, IGNORE = 32;
    static final int LIMIT = 6, RADIUS = 128;
    static final Rule REFINERY_ORES = new Rule(Items.IRON_ORE, "jugcraft:refinery_ores");
    static final Rule ORES = new Rule(Items.AIR, "");
    static final MinerPlan DEFAULT = new MinerPlan(10, 0, 60, List.of(), 0, Items.AIR, -1, -1, -1);
    static final Codec<MinerPlan> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, RADIUS).fieldOf("radius").forGetter(MinerPlan::radius),
            Codec.INT.fieldOf("low").forGetter(MinerPlan::low),
            Codec.INT.fieldOf("high").forGetter(MinerPlan::high),
            Rule.CODEC.listOf(0, LIMIT).fieldOf("rules").forGetter(MinerPlan::rules),
            Codec.intRange(0, 63).fieldOf("flags").forGetter(MinerPlan::flags),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("fill").forGetter(MinerPlan::replacement),
            Codec.intRange(-1, 15).fieldOf("power").forGetter(MinerPlan::power),
            Codec.intRange(-1, 31).fieldOf("in").forGetter(MinerPlan::input),
            Codec.intRange(-1, 31).fieldOf("out").forGetter(MinerPlan::output)
    ).apply(i, MinerPlan::new));

    // No field in an older plan means inherit. Explicit air overrides a non-air fallback.
    record Rule(Item item, String group, Optional<Item> fill) {
        Rule(Item item, String group) { this(item, group, Optional.empty()); }
        Rule replacing(Item block) { return new Rule(item, group, Optional.of(block)); }
        boolean sameSelector(Rule other) {
            if (!group.equals(other.group)) return false;
            if (group.isEmpty()) return item == other.item;
            if (!group.equals("*")) return true;
            return BuiltInRegistries.ITEM.getKey(item).getNamespace()
                    .equals(BuiltInRegistries.ITEM.getKey(other.item).getNamespace());
        }
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Rule::item),
                Codec.string(0, 256).fieldOf("group").forGetter(Rule::group),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("replace").forGetter(Rule::fill)
        ).apply(i, Rule::new));

        boolean matches(BlockState state) {
            if (item == Items.AIR) return OreDrilling.isOre(state);
            Item actual = state.getBlock().asItem();
            if (group.isEmpty()) return actual == item;
            if (group.equals("*")) return BuiltInRegistries.ITEM.getKey(item).getNamespace()
                    .equals(BuiltInRegistries.ITEM.getKey(actual).getNamespace());
            var tag = Identifier.tryParse(group);
            return tag != null && actual.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tag));
        }
    }

    MinerPlan { rules = List.copyOf(rules); }

    static boolean selectable(BlockItem item) {
        Block block = item.getBlock();
        var state = block.defaultBlockState();
        return block.asItem() == item && !state.isAir() && !state.hasBlockEntity()
                && !(block instanceof net.minecraft.world.level.block.EntityBlock)
                && !(block instanceof net.minecraft.world.WorldlyContainerHolder)
                && state.getFluidState().isEmpty() && block.defaultDestroyTime() >= 0;
    }
    boolean on(int flag) { return (flags & flag) != 0; }
    MinerPlan zone(int r, int l, int h) { return new MinerPlan(r, l, h, rules, flags, replacement, power, input, output); }
    MinerPlan settings(int bits, Item filler) { return new MinerPlan(radius, low, high, rules, bits, filler, power, input, output); }
    MinerPlan links(int p, int in, int out) { return new MinerPlan(radius, low, high, rules, flags, replacement, p, in, out); }
    MinerPlan filter(List<Rule> list) { return new MinerPlan(radius, low, high, list, flags, replacement, power, input, output); }
    MinerPlan append(Rule rule) {
        if (rules.size() >= LIMIT || rules.stream().anyMatch(rule::sameSelector)) return this;
        var copy = new ArrayList<>(rules);
        copy.add(rule);
        return filter(copy);
    }

    MinerPlan clamp(ServerLevel world, boolean quantum) {
        int bottom = Math.clamp(low, world.getMinY(), world.getMaxY());
        return zone(Math.clamp(radius, quantum ? 0 : 1, quantum ? RADIUS : MinerSurvey.MAX_RADIUS),
                bottom, Math.clamp(high, bottom, world.getMaxY()));
    }

    boolean safeReplacements() {
        return filler(replacement) && rules.stream().allMatch(rule -> filler(rule.fill.orElse(Items.AIR)));
    }

    // Index zero is the original shared replacement. The first matching rule wins.
    int supplyIndex(BlockState state) {
        if (!on(INVERSE) && state != null) {
            for (int i = 0; i < rules.size(); i++) {
                var rule = rules.get(i);
                if (rule.matches(state)) return rule.fill.isPresent() ? i + 1 : 0;
            }
        }
        return 0;
    }

    Item supply(int index) {
        if (index == 0) return replacement;
        if (index < 0 || on(INVERSE) || index > rules.size()) return Items.AIR;
        return rules.get(index - 1).fill.orElse(Items.AIR);
    }

    boolean accepts(BlockState state) {
        if (rules.isEmpty() || state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || !(state.getBlock().asItem() instanceof BlockItem block) || block.getBlock() != state.getBlock()
                || state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock
                || state.getBlock() instanceof net.minecraft.world.WorldlyContainerHolder
                || state.getBlock().asItem() == replacement) return false;
        if (!on(INVERSE)) {
            // A later sweep must not dig up a block the miner used as backfill.
            for (int i = 0; i < rules.size(); i++)
                if (rules.get(i).fill.orElse(Items.AIR) == block) return false;
        }
        for (int i = 0; i < rules.size(); i++) if (rules.get(i).matches(state)) return !on(INVERSE);
        return on(INVERSE);
    }

    static boolean filler(Item item) {
        if (item == Items.AIR) return true;
        if (!(item instanceof BlockItem block)) return false;
        var state = block.getBlock().defaultBlockState();
        // Only plain, inert single blocks. Never materialize a machine, an inventory or a second half.
        return block.getBlock().getClass() == Block.class && state.getProperties().isEmpty()
                && state.getFluidState().isEmpty() && !state.hasBlockEntity() && !OreDrilling.isOre(state);
    }

    int rate(WorkshopUpgrades.Rates rates) {
        double scale = Math.max(1, radius / 10.0) * Math.max(1, (high - low + 1) / 61.0);
        return rates.usage((int)Math.ceil(DigitalMinerEntity.RATE * 4 * scale * (on(SILK) ? DigitalMinerEntity.SILK : 1)));
    }

    static MinerPlan from(DigitalMinerEntity miner) {
        var s = miner.survey;
        if (s.plan != null) return s.plan;
        return DEFAULT.zone(s.radius, s.low, s.high).settings(miner.silk ? SILK : 0, Items.AIR)
                .append(s.sample == Items.AIR ? ORES : new Rule(s.sample, ""));
    }
}
