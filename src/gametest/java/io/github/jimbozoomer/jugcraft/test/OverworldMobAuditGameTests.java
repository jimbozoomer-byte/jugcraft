package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.biome.JugcraftRegions;
import io.github.jimbozoomer.jugcraft.menagerie.Beasts;
import io.github.jimbozoomer.jugcraft.wilds.WildGrottol;
import io.github.jimbozoomer.jugcraft.world.SurfaceHostiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Natural spawn inventory and a single controlled contact hit. Special attacks need their own encounter tests. */
public final class OverworldMobAuditGameTests {
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("c:bosses"));

    @GameTest(structure = "jugcraft-test:arms_arena", environment = "jugcraft-test:diamond_hard")
    public void enumerateNaturalSpawns(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var attribute = EnvironmentAttributes.NATURAL_MOB_SPAWNS;
        Map<String, TreeSet<String>> roster = new TreeMap<>();
        int biomes = 0;
        var possible = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        // The flat test world cannot sample Jugcraft's regional generator. Its six cavern biomes
        // carry their own spawn overlays and are absent from the vanilla Overworld tag.
        var regional = JugcraftRegions.biomes();
        for (var biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
            if (!biome.is(BiomeTags.IS_OVERWORLD) && !possible.contains(biome) && !regional.contains(biome.key())) continue;
            biomes++;
            var settings = biome.value().getAttributes().applyModifier(attribute, attribute.defaultValue());
            for (var category : MobCategory.values()) {
                for (var entry : settings.getMobsToSpawn(category).unwrap()) {
                    var id = BuiltInRegistries.ENTITY_TYPE.getKey(entry.value().type()).toString();
                    roster.computeIfAbsent(id, ignored -> new TreeSet<>()).add(biome.getRegisteredName());
                }
            }
        }
        h.assertTrue(roster.containsKey("minecraft:zombie") && roster.containsKey("minecraft:cow"),
                "Overworld spawn entries include both hostile and passive categories");
        for (String cavern : java.util.List.of("deep_one", "gumbeeper", "underzealot", "ferrouslime", "vallumraptor", "nucleeper")) {
            h.assertTrue(roster.containsKey("jugcraft:cavern_" + cavern), "Missing regional cavern spawn " + cavern);
        }
        Jugcraft.LOGGER.info("Overworld audit covers {} types in {} biomes", roster.size(), biomes);
        boolean audit = Boolean.getBoolean("jugcraft.mobAudit");
        boolean checkWalkers = io.github.jimbozoomer.jugcraft.nouveau.JugNouveau.enabled();
        if (audit || checkWalkers) {
            var origin = h.absolutePos(new BlockPos(6, 2, 6));
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
            var player = TestPlayers.survivor(h);
            player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            h.assertTrue(player.connection.hasClientLoaded(), "Survivor is damageable");
            var report = new StringBuilder("ID,Category,Biomes,Test,Attack attribute,Hard HP lost,Effects,Biome list\n");
            int walkers = 0;
            for (var row : roster.entrySet()) {
                boolean walker = checkWalkers && row.getKey().startsWith("jugcraft:nouveau_")
                        && row.getKey().endsWith("_weald_walker");
                if (!audit && !walker) continue;
                if (walker) walkers++;
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(row.getKey()));
                String sample = measure(h, type, player, Vec3.atBottomCenterOf(origin));
                report.append(row.getKey()).append(',').append(type.getCategory()).append(',')
                        .append(row.getValue().size()).append(',').append(sample).append(',')
                        .append(String.join(" ", row.getValue())).append('\n');
            }
            if (checkWalkers) h.assertTrue(walkers >= 4, "All four natural Weald Walker variants");
            if (audit) Files.writeString(Path.of("overworld-mob-audit.csv"), report);
        }
        h.succeed();
    }

    private String measure(GameTestHelper h, EntityType<?> type, ServerPlayer target, Vec3 center) {
        if (type.builtInRegistryHolder().is(BOSSES)) return "boss excluded,,,";
        var level = h.getLevel();
        var entity = type.create(level, EntitySpawnReason.NATURAL);
        if (entity == null) return "unavailable,,,";
        try {
            if (!(entity instanceof Mob mob)) return "non-mob,,,";
            // Beasts.Creature also supplies a boss bar independently of c:bosses (e.g. Hullbreaker).
            if (mob instanceof Beasts.Creature creature && creature.species().health() >= 120
                    && creature.species().mood().equals("hostile")) return "boss excluded,,,";
            var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
            String base = attack == null ? "" : String.valueOf(attack.getValue());
            boolean hostile = SurfaceHostiles.hostile(mob);
            // Grottol occupies the monster spawn cap, but reacts to nearby players by fleeing
            // and burrowing. Its AI has no attack goal, damage attribute or offensive spell.
            if (attack == null && mob instanceof WildGrottol) return "flees on approach,,,";
            if (attack == null) return hostile ? "check special attacks,,," : "no attack attribute,,,";
            // No AI, spawn gear rolls, projectile flight or retaliation. Only the direct method is measured.
            mob.snapTo(center);
            target.stopRiding();
            target.removeAllEffects();
            target.clearFire();
            target.setDeltaMovement(Vec3.ZERO);
            target.snapTo(center.add(1, 0, 0));
            target.setItemSlot(EquipmentSlot.HEAD, Items.DIAMOND_HELMET.getDefaultInstance());
            target.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
            target.setItemSlot(EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS.getDefaultInstance());
            target.setItemSlot(EquipmentSlot.FEET, Items.DIAMOND_BOOTS.getDefaultInstance());
            target.doTick();
            target.setHealth(20);
            target.setAbsorptionAmount(0);
            target.damageCooldownTime = 0;
            h.assertTrue(target.getArmorValue() == 20, "Diamond armor before " + type);
            mob.doHurtTarget(level, target);
            float lost = 20 - target.getHealth();
            var effects = new TreeSet<String>();
            for (var effect : target.getActiveEffects()) effects.add(effect.getEffect().getRegisteredName());
            if (target.isOnFire()) effects.add("burning");
            if (mob instanceof io.github.jimbozoomer.jugcraft.nouveau.NouveauBeast beast
                    && beast.weald() && !beast.waddler()
                    && io.github.jimbozoomer.jugcraft.nouveau.JugNouveau.enabled()) {
                h.assertTrue(lost > 0 && lost <= 5, "Hard wild Weald hit in diamond armor for " + type + " cost " + lost);
            }
            if (lost > 5) Jugcraft.LOGGER.warn("Check Hard contact {} for {} HP", type, lost);
            String test = hostile ? "hostile contact" : "forced contact (may be peaceful)";
            return test + "," + base + "," + Math.round(lost * 1000) / 1000.0 + "," + String.join(" ", effects);
        } finally {
            entity.discard();
        }
    }
}
