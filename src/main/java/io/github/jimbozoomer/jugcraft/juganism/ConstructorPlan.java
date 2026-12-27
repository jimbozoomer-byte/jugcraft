package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One deterministic blueprint for material accounting, the hologram and the server's three passes. */
public final class ConstructorPlan {
    public enum Kind {
        TANK("Dynamic Tank", 3, 3), MATRIX("Induction Matrix", 3, 3),
        EVAPORATION("Evaporation Plant", 4, 3), BOILER("Steam Boiler", 3, 6),
        TURBINE("Industrial Turbine", 5, 5), FISSION("Fission Reactor", 3, 4),
        SPS("SPS", 7, 7), FUSION("Fusion Reactor", 5, 5), REFINERY("Ore Refinery", 10, 4);

        public final String label;
        final int minWidth, minHeight;
        Kind(String label, int width, int height) {
            this.label = label;
            minWidth = width;
            minHeight = height;
        }

        public boolean fixed() { return this == SPS || this == FUSION || this == REFINERY; }
        public boolean square() { return fixed() || this == EVAPORATION || this == TURBINE; }
        public int modeCount() {
            return switch (this) {
                case BOILER, FISSION -> 4;
                case MATRIX, SPS, FUSION -> 2;
                default -> 1;
            };
        }
        public String modeName(int mode) {
            return switch (this) {
                case BOILER -> switch (mode) {
                    case 1 -> "Steam out";
                    case 2 -> "Hot in";
                    case 3 -> "Cold out";
                    default -> "Water in";
                };
                case FISSION -> FissionBlock.Mode.values()[mode].title;
                case MATRIX, SPS, FUSION -> mode == 1 ? "Output" : "Input";
                case TURBINE -> "Steam in";
                default -> "Valve";
            };
        }
    }

    public static final int GLASS = 1, FILL = 2, LOGIC = 4, CONDENSE = 8;
    public record Config(Kind kind, int width, int height, int depth, int gap, int ports, int flags, int tier, int modes) {
        public Config {
            flags &= GLASS | FILL | LOGIC | CONDENSE;
            tier = Math.clamp(tier, 0, kind == Kind.REFINERY ? 4 : 3);
            gap = Math.clamp(gap, 0, 16);
            width = Math.clamp(width, kind.minWidth, 18);
            if (kind == Kind.TURBINE) width = Math.min(17, width | 1);
            else if (kind.square()) width = kind.minWidth;
            depth = kind == Kind.REFINERY ? 3 : kind.square() ? width : Math.clamp(depth, 3, 18);
            int minHeight = kind == Kind.MATRIX && (flags & FILL) != 0 ? 4 : kind.minHeight;
            height = kind.fixed() ? minHeight : Math.clamp(height, minHeight, 18);
            int available = switch (kind) {
                case SPS, FUSION -> 16;
                case EVAPORATION -> (height - 1) * 8 - 1;
                default -> 2 * (width + depth - 4) * (height - 2)
                        - (kind == Kind.FISSION && (flags & LOGIC) != 0 ? 1 : 0);
            };
            // Fixed refinery port layout. Its two numeric options are accelerators and starting level.
            if (kind == Kind.REFINERY) {
                ports = Math.clamp(ports, 0, 8);
                flags &= LOGIC;
                modes = 0;
            } else ports = Math.clamp(ports, kind == Kind.FUSION ? 2 : 1, Math.min(16, available));
        }
        public static Config initial(Kind kind) {
            if (kind == Kind.REFINERY) return new Config(kind, 10, 4, 3, 1, 8, 0, 4, 0);
            int flags = kind == Kind.FISSION ? GLASS : kind == Kind.MATRIX ? FILL : 0;
            int ports = kind == Kind.FISSION ? 4 : kind == Kind.SPS ? 3 : 2;
            int modes = kind == Kind.FISSION ? 0xe4 : kind == Kind.SPS ? 16 : 4;
            return new Config(kind, kind.minWidth, kind.minHeight, kind.minWidth, 1, ports, flags, 3, modes);
        }
        public boolean has(int bit) { return (flags & bit) != 0; }
        public int mode(int i) { return (modes >>> (i * 2) & 3) % kind.modeCount(); }
        public boolean enabled() {
            if (!JugcraftConfig.isFeatureEnabled("machines")) return false;
            return switch (kind) {
                case REFINERY -> JugcraftConfig.isFeatureEnabled("fluorite") && JugcraftConfig.isFeatureEnabled("lithium")
                        && (!has(LOGIC) || JugcraftConfig.isFeatureEnabled("lead"));
                case MATRIX -> !has(FILL) || JugcraftConfig.isFeatureEnabled("lithium");
                case EVAPORATION -> JugcraftConfig.isFeatureEnabled("salt");
                case FISSION -> JugcraftConfig.isFeatureEnabled("lead") && JugcraftConfig.isFeatureEnabled("uranium");
                case SPS -> JugcraftConfig.isFeatureEnabled("uranium");
                case FUSION -> JugcraftConfig.isFeatureEnabled("uranium") && JugcraftConfig.isFeatureEnabled("lithium");
                case TURBINE -> !has(CONDENSE) || JugcraftConfig.isFeatureEnabled("tin");
                default -> true;
            };
        }
        public List<Integer> pack() {
            return List.of(kind.ordinal(), width, height, depth, gap, ports, flags, tier, modes);
        }
        public static Config read(List<Integer> a) {
            if (a.size() != 9 || a.getFirst() < 0 || a.getFirst() >= Kind.values().length) return initial(Kind.TANK);
            return new Config(Kind.values()[a.getFirst()], a.get(1), a.get(2), a.get(3), a.get(4),
                    a.get(5), a.get(6), a.get(7), a.get(8));
        }
    }

    public record Site(BlockPos offset, BlockState state) {
        public int blades() { return state.is(turbineRotor) ? state.getValue(SteamBlock.Rotor.BLADES) : 0; }
        public boolean matches(BlockState found) {
            if (state.isAir()) return found.isAir();
            if (found == state) return true;
            if (!found.is(state.getBlock())) return false;
            // An installed Logic Adapter keeps the operator's chosen signal mode.
            if (state.getBlock() instanceof ReactorLogic) return true;
            if (state.getBlock() instanceof RefineryBlock part) return part.matches(state, found);
            // Active lamps do not change a plan. Port directions, modes and installed blades do.
            if (found.hasProperty(LIT) && (state.is(evaporationController) || state.is(fusionController)
                    || state.is(turbineRotor) || state.is(superheatingElement)))
                return found.setValue(LIT, state.getValue(LIT)) == state;
            return false;
        }
        void count(Map<Item,Integer> counts, int sign) {
            if (state.isAir()) return;
            counts.merge(state.getBlock().asItem(), sign, Integer::sum);
            if (blades() > 0) counts.merge(turbineBlade, sign * blades(), Integer::sum);
        }
    }

    public final Config config;
    public final Direction facing;
    public final List<Site> sites;
    public final Map<Item,Integer> bill = new LinkedHashMap<>();
    public final int blocks;
    private final int w, h, d;

    public ConstructorPlan(Config config, Direction facing) {
        this.config = config;
        this.facing = facing;
        w = config.width;
        h = config.height;
        d = config.depth;
        if (config.kind == Kind.REFINERY) {
            var origin = offset(new BlockPos(1, 0, 0));
            sites = RefineryLayout.plan(facing, config.ports, config.has(LOGIC)).stream()
                    .map(site -> new Site(origin.offset(site.offset), site.state)).toList();
            for (var site : sites) site.count(bill, 1);
            blocks = bill.values().stream().mapToInt(Integer::intValue).sum();
            return;
        }
        Map<BlockPos,BlockState> cells = new LinkedHashMap<>();
        List<BlockPos> candidates = new ArrayList<>();
        for (int y = 0; y < h; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            var p = new BlockPos(x,y,z);
            BlockState state = part(p, candidates);
            if (state != null) cells.put(p, state);
        }
        int midY = config.kind == Kind.EVAPORATION ? 1 : (h - 1) / 2;
        BlockPos master = new BlockPos(w / 2, midY, 0);
        candidates.sort(Comparator.comparingDouble(master::distSqr));
        if (config.kind == Kind.EVAPORATION) {
            candidates.remove(master);
            cells.put(master, evaporationController.defaultBlockState().setValue(HORIZONTAL_FACING, facing));
        } else if (config.kind == Kind.FUSION) {
            master = new BlockPos(2, 4, 2);
            cells.put(master, fusionController.defaultBlockState());
        }
        for (int i = 0; i < config.ports; i++) {
            var p = candidates.get(i);
            cells.put(p, port(config.mode(i)));
            if (config.kind == Kind.SPS) {
                var away = p.getZ() == 0 ? Direction.SOUTH : p.getZ() == d - 1 ? Direction.NORTH
                        : p.getX() == 0 ? Direction.EAST : Direction.WEST;
                var inward = switch (away) {
                    case SOUTH -> facing.getOpposite();
                    case NORTH -> facing;
                    case EAST -> facing.getCounterClockWise();
                    default -> facing.getClockWise();
                };
                cells.put(p.relative(away), superchargedCoil.defaultBlockState().setValue(FACING, inward));
            }
        }
        int next = config.ports;
        if (config.kind == Kind.FUSION) cells.put(candidates.get(next++), focusMatrix.defaultBlockState());
        if ((config.kind == Kind.FUSION || config.kind == Kind.FISSION) && config.has(LOGIC))
            cells.put(candidates.get(next), (config.kind == Kind.FUSION ? fusionLogic : fissionLogic).defaultBlockState());
        var last = cells.remove(master);
        if (last == null || last.isAir()) throw new IllegalStateException("Plan lacks master");
        cells.put(master, last);
        var parts = new ArrayList<Site>(cells.size());
        int total = 0;
        for (var e : cells.entrySet()) {
            var part = new Site(offset(e.getKey()), e.getValue());
            parts.add(part);
            part.count(bill, 1);
            if (!part.state().isAir()) total++;
        }
        sites = List.copyOf(parts);
        blocks = total;
    }

    private BlockPos offset(BlockPos p) {
        return BlockPos.ZERO.relative(facing.getOpposite(), config.gap + 1 + p.getZ())
                .relative(facing.getCounterClockWise(), p.getX() - w / 2).above(p.getY());
    }

    private BlockState port(int mode) {
        return switch (config.kind) {
            case TANK -> dynamicValve.defaultBlockState();
            case MATRIX -> inductionPort.defaultBlockState().setValue(LIT, mode == 1);
            case EVAPORATION -> evaporationValve.defaultBlockState();
            case BOILER -> boilerValve.defaultBlockState().setValue(LIT, (mode & 1) != 0)
                    .setValue(SteamBlock.COOLANT, mode >= 2);
            case TURBINE -> turbineValve.defaultBlockState();
            case FISSION -> fissionPort.defaultBlockState().setValue(FissionBlock.MODE, FissionBlock.Mode.values()[mode]);
            case SPS -> spsPort.defaultBlockState().setValue(LIT, mode == 1);
            case REFINERY -> throw new IllegalStateException("Refinery uses fixed ports");
            case FUSION -> fusionPort.defaultBlockState().setValue(LIT, mode == 1);
        };
    }

    private BlockState part(BlockPos p, List<BlockPos> candidates) {
        int x = p.getX(), y = p.getY(), z = p.getZ();
        int dx = x - w / 2, dz = z - d / 2;
        boolean ends = z == 0 || z == d - 1, sides = x == 0 || x == w - 1;
        boolean face = ends != sides;
        boolean bottom = y == 0, roof = y == h - 1;
        boolean glass = config.has(GLASS) && (x + z + y) % 2 == 0;
        if (config.kind == Kind.SPS) {
            return switch (SpsLayout.part(dx, y - 3, dz)) {
                case OUTSIDE -> null;
                case INSIDE -> Blocks.AIR.defaultBlockState();
                case RIM -> spsCasing.defaultBlockState();
                case PANEL -> {
                    // Keep inward-facing coils on separate axes even with all sixteen ports fitted.
                    if (face && Math.abs(y - 3) <= 1 && (ends ? Math.abs(dx) : Math.abs(dz)) <= 1) candidates.add(p);
                    yield (glass ? structuralGlass : spsCasing).defaultBlockState();
                }
            };
        }
        if (config.kind == Kind.FUSION) {
            return switch (FusionLayout.part(dx, y - 2, dz)) {
                case OUTSIDE -> null;
                case INSIDE -> Blocks.AIR.defaultBlockState();
                case FRAME -> fusionFrame.defaultBlockState();
                case CONTROL -> fusionController.defaultBlockState();
                case PANEL -> {
                    if (face) candidates.add(p);
                    yield (glass ? reactorGlass : fusionFrame).defaultBlockState();
                }
            };
        }
        if (config.kind == Kind.EVAPORATION) {
            if (!bottom && !ends && !sides) return Blocks.AIR.defaultBlockState();
            if (!bottom && face) candidates.add(p);
            return (!bottom && face && glass ? structuralGlass : evaporationBlock).defaultBlockState();
        }
        if (ends || sides || bottom || roof) {
            if (face && !bottom && !roof) candidates.add(p);
            if (roof && !ends && !sides && config.kind == Kind.TURBINE) return turbineVent.defaultBlockState();
            if (face && !bottom && !roof && glass) return structuralGlass.defaultBlockState();
            Block casing = switch (config.kind) {
                case MATRIX -> inductionCasing;
                case BOILER -> boilerCasing;
                case TURBINE -> turbineCasing;
                case FISSION -> fissionCasing;
                default -> dynamicTank;
            };
            return casing.defaultBlockState();
        }
        Block inner = switch (config.kind) {
            case MATRIX -> !config.has(FILL) ? Blocks.AIR
                    : y == h - 2 ? PROVIDERS.get(config.tier) : CELLS.get(config.tier);
            case FISSION -> (x + z) % 2 != 0 ? Blocks.AIR : y == h - 2 ? fissionControl : fissionAssembly;
            case BOILER -> y == 2 ? pressureDisperser : y == 1 ? superheatingElement : Blocks.AIR;
            default -> Blocks.AIR;
        };
        if (config.kind == Kind.TURBINE) {
            int shaft = Math.min(Math.min(14, h - 4), 2 * (w - 3) + 1);
            boolean axis = dx == 0 && dz == 0;
            if (axis && y <= shaft) return turbineRotor.defaultBlockState().setValue(SteamBlock.Rotor.BLADES, 2);
            if (y == shaft + 1) inner = axis ? rotationalComplex : pressureDisperser;
            if (y == shaft + 2) {
                boolean coil = axis || Math.abs(dx) + Math.abs(dz) <= (shaft - 1) / 2;
                inner = coil ? electromagneticCoil : config.has(CONDENSE) ? saturatingCondenser : Blocks.AIR;
            }
        }
        return inner.defaultBlockState();
    }
}
