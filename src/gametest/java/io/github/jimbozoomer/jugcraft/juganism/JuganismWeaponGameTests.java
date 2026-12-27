package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

public final class JuganismWeaponGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final InteractionHand MAIN = InteractionHand.MAIN_HAND;

    private static ItemStack make(GameTestHelper h, String name, ItemStack... parts) {
        var result = craft(h, parts);
        boolean module = name.startsWith("module_");
        boolean needsFuel = module || name.startsWith("meka_");
        if (needsFuel && !JugcraftConfig.isFeatureEnabled("uranium")
                || module && !JugcraftConfig.isFeatureEnabled("tin")
                || name.equals("module_attackamplification_unit") && !JugcraftConfig.isFeatureEnabled("lead")) {
            h.assertTrue(result.isEmpty(), "Recipe visible with its materials disabled: " + name);
            return result;
        }
        h.assertTrue(result.is(item(name).getItem()) && result.getCount() == 1, name + " yielded " + result);
        return result;
    }

    @GameTest(structure = ROOM)
    public void devicesUseDrainedParts(GameTestHelper h) {
        var e = ItemStack.EMPTY;
        var steel = item("steel_ingot");
        var plate = item("hdpe_sheet");
        var glass = new ItemStack(Items.GLASS_PANE);
        var alloy = item("atomic_alloy");
        var obs = item("refined_obsidian_ingot");
        var circuit = item("ultimate_circuit");
        var power = item("basic_induction_cell");
        var pellet = item("plutonium_pellet");
        var laser = item("laser");
        var amp = item("laser_amplifier");
        var iron = new ItemStack(Items.IRON_INGOT);
        var core = item("teleportation_core");
        var tablet = item("energy_tablet");
        var limb = make(h, "bow_limb", new ItemStack(Items.STRING), e, e, e, glass, e, e, e, e);
        var riser = make(h, "bow_riser", e, e, e, circuit, steel, circuit, obs, alloy, obs);
        var blade = make(h, "katana_blade", e, e, obs, e, alloy, obs, steel, alloy, e);
        var fiber = make(h, "fiber_optic_glass", plate, item("refined_glowstone_ingot"), plate,
                plate, glass, plate, plate, glass, plate);
        make(h, "meka_bow", pellet, riser, pellet, plate, power, plate, limb, limb, limb);
        make(h, "meka_gun", fiber, laser, fiber, amp, circuit, amp, pellet, power, pellet);
        make(h, "meka_tana", pellet, blade, pellet, plate, circuit, plate, e, power, e);
        make(h, "magnetizer", obs, circuit, obs, iron, core, iron, obs, tablet, obs);
        Chargeable.setEnergy(power, 5);
        Chargeable.setEnergy(tablet, 1);
        h.assertTrue(craft(h, pellet, riser, pellet, plate, power, plate, limb, limb, limb).isEmpty()
                && craft(h, obs, circuit, obs, iron, core, iron, obs, tablet, obs).isEmpty(), "Reject charged parts");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void eightModulesAndFitting(GameTestHelper h) {
        var m = item("module_base");
        var p = item("polonium_pellet");
        var a = item("atomic_alloy");
        var r = item("reinforced_alloy");
        var i = item("infused_alloy");
        var e = item("elite_circuit");
        var u = item("ultimate_circuit");
        var t = item("energy_tablet");
        var c = new ItemStack(Items.ARROW);
        var speed = item("juganism_speed_upgrade");
        var sword = new ItemStack(Items.NETHERITE_SWORD);
        var bow = new ItemStack(Items.BOW);
        var sheet = item("hdpe_sheet");
        var lead = item("lead_ingot");
        var pu = item("plutonium_pellet");
        make(h, "module_arrowenergy_unit", e,c,e, t,m,t, p,p,p);
        make(h, "module_autofire_unit", r,new ItemStack(Items.CLOCK),r, e,m,e, p,p,p);
        make(h, "module_drawspeed_unit", speed,bow,speed, r,m,r, p,p,p);
        make(h, "module_gravitydampener_unit", a,c,a, u,m,u, p,item("antimatter_pellet"),p);
        make(h, "module_looting_unit", r,new ItemStack(Items.EMERALD),r, r,m,r, sheet,p,sheet);
        make(h, "module_sweeping_unit", i,sword,i, i,m,i, sheet,sheet,sheet);
        make(h, "module_attackamplification_unit", pu,sword,pu, a,item("module_attack_amplification_unit"),a,
                lead,item("refined_glowstone_ingot"),lead);
        var velocity = make(h, "module_arrowvelocity_unit", speed,c,speed, r,m,r, p,p,p);
        bow.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        h.assertTrue(craft(h, speed,bow,speed, r,m,r, p,p,p).isEmpty(), "Never consume customized equipment");

        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(5, 2, 5));
        world.setBlockAndUpdate(pos, Juganism.modificationStation.defaultBlockState());
        var bench = (ModificationStation.Bench)world.getBlockEntity(pos);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(pos.above()));
        var menu = (ModificationMenu)bench.createMenu(1, player.getInventory());
        player.getInventory().setItem(0, item("meka_bow"));
        // A saved unit from a world with ores enabled must still install and refund on a restricted server.
        player.getInventory().setItem(1, velocity.isEmpty() ? item("module_arrowvelocity_unit") : velocity);
        menu.quickMoveStack(player, 29);
        menu.quickMoveStack(player, 30);
        bench.energy().setAmount(8_000);
        for (boolean add : List.of(true, false)) {
            h.assertTrue(menu.clickMenuButton(player, ModificationMenu.action(ARROW_VELOCITY, add)), "Velocity fitting");
            for (int tick = 0; tick < 10; tick++) bench.advance(world);
            h.assertTrue(ARROW_VELOCITY.count(menu.equipment()) == (add ? 1 : 0), "Velocity bit");
        }
        h.assertTrue(menu.unit().is(ARROW_VELOCITY.item()) && menu.energy() == 0, "Exact refund and debit");
        h.succeed();
    }

    private static ServerPlayer hold(GameTestHelper h, ItemStack stack) {
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 3, 3))));
        player.setYRot(0);
        player.setXRot(0);
        player.setItemInHand(MAIN, stack);
        return player;
    }

    @GameTest(structure = ROOM)
    public void bowDrawAndEnergyAmmunition(GameTestHelper h) {
        var world = h.getLevel();
        var stack = item("meka_bow");
        var bow = (MekaBow)stack.getItem();
        var player = hold(h, stack);
        int duration = bow.getUseDuration(stack, player);
        Chargeable.setEnergy(stack, 16_000_000);
        h.assertTrue(!bow.releaseUsing(stack, world, player, 0), "Empty quiver");
        var ammo = new ItemStack(Items.SPECTRAL_ARROW, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, ammo);
        h.assertTrue(!bow.releaseUsing(stack, world, player, duration - 1)
                && Chargeable.energy(stack) == 16_000_000, "No charge on a cancelled draw");
        h.assertTrue(bow.releaseUsing(stack, world, player, duration - 20) && ammo.getCount() == 1
                && Chargeable.energy(stack) == 15_375_000, "Normal shot");
        var box = player.getBoundingBox().inflate(2);
        var arrows = world.getEntitiesOfClass(AbstractArrow.class, box);
        h.assertTrue(arrows.size() == 1 && arrows.getFirst().getType() == EntityTypes.SPECTRAL_ARROW, "Arrow type retained");
        double normalSpeed = arrows.getFirst().getDeltaMovement().length();
        arrows.getFirst().discard();
        for (var unit : List.of(DRAW_SPEED, DRAW_SPEED, DRAW_SPEED, AUTO_FIRE, ENERGY_ARROWS, ARROW_VELOCITY, GRAVITY_DAMPENER))
            h.assertTrue(unit.change(world, stack, true), "Fit " + unit);
        h.assertTrue(MekaWeapons.drawTicks(stack) == 5 && MekaWeapons.cost(stack) == 1_875_000, "Five tick draw");
        Chargeable.setEnergy(stack, 1_875_000);
        for (int n = 0; n <= 10; n++) bow.onUseTick(world, player, stack, duration - n);
        var fired = world.getEntitiesOfClass(MekaArrow.class, box);
        h.assertTrue(fired.size() == 1 && ammo.getCount() == 1 && Chargeable.energy(stack) == 0, "One paid energy arrow");
        var arrow = fired.getFirst();
        h.assertTrue(arrow.pickup == AbstractArrow.Pickup.DISALLOWED && arrow.isNoGravity()
                && Math.abs(arrow.getDeltaMovement().length() / normalSpeed - 1.25) < .06,
                "Straight energy projectile with a 25% speed bonus, no pickup");
        h.assertTrue(!bow.releaseUsing(stack, world, player, 0), "No duplicate release");
        player.setItemInHand(MAIN, ItemStack.EMPTY);
        var bystander = TestPlayers.survivor(h);
        var shot = player.damageSources().arrow(arrow, player);
        h.assertTrue(!MekaWeapons.allowed(player, bystander) && !bystander.hurtServer(world, shot, 96),
                "Players stay safe after a hand change");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void bladeModulesAndSuitProtection(GameTestHelper h) {
        var world = h.getLevel();
        var blade = item("meka_tana");
        var player = hold(h, blade);
        var target = h.spawn(EntityTypes.COW, new BlockPos(4, 3, 5));
        var hostile = h.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 3, 5));
        var friend = h.spawn(EntityTypes.SHEEP, new BlockPos(3, 3, 5));
        float before = friend.getHealth();
        var source = player.damageSources().playerAttack(player);
        var tana = (MekaTana)blade.getItem();
        for (var unit : List.of(ENERGY, SWEEPING, TELEPORT, LOOTING, ADVANCED_ATTACK, ADVANCED_ATTACK,
                ADVANCED_ATTACK, ADVANCED_ATTACK)) h.assertTrue(unit.change(world, blade, true), "Blade fits " + unit);
        h.assertTrue(Chargeable.capacity(blade) == 32_000_000 && blade.isEnchanted()
                && !DRAW_SPEED.fits(blade) && !SWEEPING.fits(item("meka_tool"))
                && !ADVANCED_ATTACK.change(world, blade, true), "Compatible types and limits");
        h.assertTrue(tana.getAttackDamageBonus(target, 8, source) == 0, "No free bonus");
        Chargeable.setEnergy(blade, 3_500_000);
        h.assertTrue(tana.getAttackDamageBonus(target, 8, source) == 88
                && tana.getAttackDamageBonus(TestPlayers.survivor(h), 8, source) == 0,
                "Full amplification only against creatures");
        player.setOnGround(true);
        tana.postHurtEnemy(blade, target, player);
        h.assertTrue(Chargeable.energy(blade) == 0 && hostile.getHealth() < hostile.getMaxHealth()
                && friend.getHealth() == before, "Sweep only nearby enemies");
        h.assertTrue(LOOTING.change(world, blade, false) && !blade.isEnchanted(), "Looting uninstalled");
        var plate = item("mekasuit_helmet");
        h.assertTrue(DISSIPATION.change(world, plate, true), "Shield unit");
        player.setItemSlot(EquipmentSlot.HEAD, plate);
        h.assertTrue(MekaEquipment.deflect(player, 8) == 6, "Beam protection uses the suit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void beamStopsAtAnotherPlayer(GameTestHelper h) {
        var stack = item("meka_gun");
        var shooter = hold(h, stack);
        var target = TestPlayers.survivor(h);
        target.snapTo(shooter.position().add(0, 0, 2));
        var beyond = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(4, 3, 7));
        Chargeable.setEnergy(stack, 625_000);
        ((MekaGun)stack.getItem()).onUseTick(h.getLevel(), shooter, stack, 72_000);
        h.assertTrue(Chargeable.energy(stack) == 0 && target.getHealth() == target.getMaxHealth()
                && beyond.getHealth() == beyond.getMaxHealth(), "Spend a pulse but never harm or pierce the player");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void beamStopsAtWallsAndCoolsInStorage(GameTestHelper h) {
        var world = h.getLevel();
        var stack = item("meka_gun");
        var player = hold(h, stack);
        var gun = (MekaGun)stack.getItem();
        Chargeable.setEnergy(stack, 16_000_000);
        var target = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(4, 3, 7));
        var wall = BlockPos.containing(player.getEyePosition()).south(2);
        world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        long now = world.getGameTime();
        for (int i = 0; i < 5; i++) gun.onUseTick(world, player, stack, 72_000);
        h.assertTrue(target.getHealth() == target.getMaxHealth() && Chargeable.energy(stack) == 15_375_000,
                "Wall blocks the ray. Repeated clicks cannot bypass the interval");
        h.assertTrue(MekaGun.heat(stack, now) == 5 && MekaGun.heat(stack, now + 19) == 5
                && MekaGun.heat(stack.copy(), now + 20) == 0, "Cool without inventory ticks");
        world.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        var fresh = item("meka_gun");
        player.setItemInHand(MAIN, fresh);
        Chargeable.setEnergy(fresh, 625_000);
        gun.onUseTick(world, player, fresh, 72_000);
        h.assertTrue(target.getHealth() < target.getMaxHealth() && Chargeable.energy(fresh) == 0, "Unblocked hit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void wirelessChargerUsesTheCarrierAndOnlyPaysForAcceptedEnergy(GameTestHelper h) {
        var world = h.getLevel();
        var device = item("magnetizer");
        var player = hold(h, device);
        var store = QuantumStore.get(world);
        var key = new QuantumStore.Key(player.getUUID(), 15);
        var menu = new MagnetizerMenu(7, player.getInventory(), 1);
        h.assertTrue(!menu.enabled() && menu.frequency() == 0 && !menu.clickMenuButton(player, -1)
                && !menu.clickMenuButton(player, 17), "New and invalid settings");
        h.assertTrue(menu.clickMenuButton(player, 15) && menu.clickMenuButton(player, MagnetizerMenu.SWITCH)
                && menu.enabled() && menu.frequency() == 15 && store.peek(key) == null, "Tuning does not create a link");
        var link = store.link(key);
        link.power.setAmount(8_000_000);
        var carried = item("meka_bow");
        player.getInventory().setItem(2, carried);
        var charger = (Magnetizer)device.getItem();
        charger.inventoryTick(device, world, player, EquipmentSlot.MAINHAND);
        charger.inventoryTick(device.copy(), world, player, null);
        h.assertTrue(Chargeable.energy(carried) == 350_000 && link.power.getAmount() == 7_650_000,
                "One charge limit across duplicate receivers");
        var other = hold(h, device.copy());
        var second = item("meka_gun");
        other.getInventory().setItem(2, second);
        charger.inventoryTick(other.getMainHandItem(), world, other, EquipmentSlot.MAINHAND);
        h.assertTrue(Chargeable.energy(second) == 0 && link.power.getAmount() == 7_650_000, "No borrowed authority");
        var own = store.link(new QuantumStore.Key(other.getUUID(), 15));
        own.power.setAmount(4_000_000);
        for (int i = 3; i < 14; i++) other.getInventory().setItem(i, item("meka_gun"));
        charger.inventoryTick(other.getMainHandItem(), world, other, EquipmentSlot.MAINHAND);
        h.assertTrue(own.power.getAmount() == 1_500_000 && Chargeable.energy(second) == 350_000, "Shared JE budget");
        player.setItemInHand(MAIN, device.copy());
        h.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, 0), "Stale menu rejected");
        h.succeed();
    }
}
