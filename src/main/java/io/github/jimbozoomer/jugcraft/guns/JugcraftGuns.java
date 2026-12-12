package io.github.jimbozoomer.jugcraft.guns;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.weapons.GrenadeItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jspecify.annotations.Nullable;

/**
 * Guns (docs/features/guns.md): the owner's guns, built from the owner's models and played with the owner's animations
 * through GeckoLib, the rounds they fire and the attachments fitted to them.
 * <ul>
 * <li>Left click fires (held, for an automatic), right click (held) aims down the sights, G reloads, H inspects
 * (client/GunsClient). The client asks; the server fires, loads and checks everything ({@link GunShots}).</li>
 * <li>A gun holds its loaded rounds in {@link #LOADED}; reloading takes rounds from the inventory.</li>
 * <li>Shots are hitscan: each bullet (or pellet) follows the shooter's look, strayed by the gun's spread, to the first
 * block or creature within range.</li>
 * <li>Slice 8C, the heavy weapons: the Trench Lobber lobs a Grenade a shot, the Stoker's shots are bursts of flame
 * ({@link #SHOTS}); the Thresher's barrels spin up before it fires ({@link #SPIN_UP}).</li>
 * <li>Slice 8D, the energy weapons: the Beam Pistol's beam passes through every creature in its line, the Stormlock's and
 * Linesman's arcs leap between creatures ({@link #SHOTS}). They run on charge from the energy system: a reload draws each
 * round's {@link #CHARGE} from the Energy Cells in the inventory, which the Charging Station fills.</li>
 * <li>Slice 9A, the marksman rifles: semi-automatic rifles in steel, the steadiest aimed and the farthest reaching (the
 * Picket, Ranger and Kestrel Rifles); bullets like the rest.</li>
 * <li>Slice 9B, the automatic weapons: the Rattler Pistol and Bronco SMG, held in one hand, and the Squall air rifle, each
 * firing for as long as the trigger is held.</li>
 * <li>Slice 9C, the second energy weapons, on the same cells and shots as slice 8D's: the Spikedriver's heavy beam and the
 * Seam Cutter's short one, held on, and the Caisson Pistol's arc.</li>
 * <li>Slice 9D, the pump shotguns, loaded a shell at a time: the heavy Sledge, the long Highwayman (worked by its bolt,
 * not a pump) and the quick Throttle; pellets like the other shotguns.</li>
 * <li>Slice 10A, the launchers: the Earthmover and the Skylark Rifle fire the rocketry branch's High-Explosive Rockets as
 * rockets ({@link #SHOTS}, {@link #ROCKET_SPEED}), each bursting where it hits or at the end of the gun's range; the
 * Bullfrog lobs grenades as the Trench Lobber does, one a reload.</li>
 * <li>Slice 10B, coil and plasma, on the same cells and shots as slice 8D's: the Solenoid Rifle's heavy beam, the
 * farthest-reaching, the Votive Rifle's short bolts, held on, and the Glowmouth's arc, loaded a charge at a time.</li>
 * <li>Slice 10C, the double-barrels, each firing a spread of pellets: the Mule breaks open to load both its buckshot
 * shells at once; the Fowler, a double flintlock, and the Culverin, a hand cannon, are loaded down their muzzles with
 * paper cartridges, as the slice 4 muzzle-loaders are.</li>
 * <li>Slice 10D, the sculk guns, on the rounds the other guns fire: the Undertone Rifle, one hard shot a pull; the
 * Murmur SMG, ten shots a second; and the Reverb, a double-barrel loaded a shell at a time.</li>
 * <li>Slice 10G, two guns at once: with a one-handed gun in each hand ({@link #ONE_HANDED}), left click fires the main
 * hand's and right click the other's; neither is aimed, and each strays further from the hip ({@link #DUAL_SPREAD}).</li>
 * <li>Slice 11A, the Nether guns, on the rounds the other guns fire: the Tusker, a pump shotgun loaded a shell at a
 * time; the Cinder Repeater, an automatic; and the Bastion Rifle, loaded a round at a time through its trapdoor. Their
 * shots set what they hit alight ({@link #INCENDIARY}).</li>
 * <li>Slice 11B, the rest of the Nether guns, whose shots set what they hit alight too: the Ashfall Pistol, held in one
 * hand ({@link #ONE_HANDED}), the tank under its barrel changed to reload; the Goldbristle Carbine, fed from a magazine
 * at its side; and the Crackling, a long pump shotgun of six heavy pellets, loaded a shell at a time.</li>
 * <li>Slice 12A, the End guns, each fed from a shulker box: the Chitin SMG and the Hermit Rifle, automatics on light and
 * rifle rounds, and the Borer, a machine gun carried at the hip. Their shots may make what they hit float
 * ({@link #LEVITATING}; at the owner's chances since the levitation follow-up).</li>
 * <li>Slice 12B, the copper guns, of copper and iron as the Rust Midge: the Penny Pistol, held in one hand
 * ({@link #ONE_HANDED}); the Conductor Carbine, a slide-action carbine worked after every shot; and the Magpie SMG, an
 * automatic. The pistol and the submachine gun are fed from magazines at their left side.</li>
 * <li>Slice 13D: the Fencepost Thumper, a revolving grenade launcher loaded a grenade at a time, whose cylinder turns a
 * chamber at each shot; the Parley Revolver, held in one hand ({@link #ONE_HANDED}) but in both, as a carbine, with a
 * stock fitted ({@link #CARBINES}); and the Lantern Musket, an energy weapon whose beam passes through every creature in
 * its line.</li>
 * <li>Slice 14A, the first of the owner's treated-brass guns: the Holler Pistol, a heavy pistol fed from a magazine
 * ahead of its trigger, its bolt worked after each shot; the Minuet Pistol, a light target pistol held in one hand
 * ({@link #ONE_HANDED}); and the Half-Crown Revolver, a break-top revolver loaded a round at a time, held in one hand
 * but in both, as a carbine, with a stock fitted ({@link #CARBINES}).</li>
 * <li>Slice 14B, the next three treated-brass guns, carbines held in both hands: the Holler Carbine, the Holler
 * Pistol made over with a long shrouded barrel and a bolt its shot works; the Minuet Carbine, the Minuet Pistol made
 * over with a long barrel and a magazine ahead of its trigger; and the Grange Carbine, fed from a box magazine.</li>
 * <li>Slice 14C, three more treated-brass guns sharing one family of animations: the Sprocket Gun, an automatic rifle
 * fed from a pan magazine on its top; the Navvy Shotgun, an automatic shotgun fed from a box magazine; and the
 * Freeholder Rifle, a quick-firing rifle.</li>
 * <li>Slice 14D, three more treated-brass guns: the Quarrel Carbine, a repeating crossbow-gun whose bow throws each
 * round; the Hinterland Rifle, a two-pronged rifle of molten stone whose shots set what they hit alight
 * ({@link #INCENDIARY}); and the Cloudburst Gun, a drum-fed twin-barrelled automatic.</li>
 * <li>Slice 14E, two more treated-brass guns: the Firedrake, a short flamethrower with two fuel tanks slung under
 * it ({@link #FLAME}); and the Harrow, four barrels before a drum, whose four pellets and burst of flame set what they
 * hit alight ({@link #INCENDIARY}).</li>
 * <li>Slice 14F, the last treated-brass gun: the Old Grange Carbine, the Grange Carbine's older make, with a longer
 * barrel, loaded from the top with a stripper clip of seven.</li>
 * <li>Slice 15A, the first diamond-steel guns: the Vesper Rifle, a heavy marksman's rifle; the Onrush SMG, a
 * submachine gun; and the Gallant Rifle, an automatic rifle silenced the length of its barrel.</li>
 * <li>Slice 15B, the next diamond-steel guns, each held in one hand and in both with a stock fitted ({@link #CARBINES}):
 * the Kreuzer Pistol, its magazine ahead of its trigger; the Psalm SMG, a machine pistol; and the Jawbreaker, a
 * four-shot magnum.</li>
 * <li>Attachments ({@link #ATTACHMENTS}), one a slot, are fitted in a crafting grid ({@link GunAttachmentRecipe}) and
 * held in {@link #FITTED}; they change the gun's numbers ({@link GunItem#spec(ItemStack)}) and show on its model.
 * Slice 9E adds the Tactical Grip and the Laser Sight, whose red dot the client draws where the gun points.</li>
 * </ul>
 * The numbers are tools/guns.py's GUNS; tools/check_mod_data.py keeps the two the same.
 */
public final class JugcraftGuns {
	/** Each gun's numbers, in the order the creative tab shows them. */
	public static final Map<String, GunSpec> SPECS = new LinkedHashMap<>();

	static {
		SPECS.put("rust_midge", new GunSpec(2.0F, 1, 3, true, 20, 47, 0, 0, 0, 4.0F, 1.5F, 48, "light_round"));
		SPECS.put("patchwork_carbine", new GunSpec(6.0F, 1, 6, false, 10, 48, 0, 0, 0, 2.0F, 0.25F, 96, "rifle_round"));
		SPECS.put("thunderpipe", new GunSpec(2.5F, 8, 8, false, 2, 0, 5, 12, 13, 9.0F, 6.0F, 24, "buckshot_shell"));
		SPECS.put("warden_pistol", new GunSpec(4.0F, 1, 5, false, 12, 47, 0, 0, 0, 2.5F, 0.75F, 56, "light_round"));
		SPECS.put("riveter_smg", new GunSpec(2.5F, 1, 3, true, 30, 45, 0, 0, 0, 3.0F, 1.0F, 48, "light_round"));
		SPECS.put("haymaker", new GunSpec(3.0F, 8, 14, false, 5, 0, 7, 11, 23, 7.0F, 5.0F, 28, "buckshot_shell"));
		SPECS.put("longhorn_rifle", new GunSpec(8.0F, 1, 13, false, 6, 0, 8, 11, 14, 1.5F, 0.15F, 120, "rifle_round"));
		SPECS.put("drover_rifle", new GunSpec(6.5F, 1, 13, false, 10, 0, 8, 12, 17, 2.0F, 0.3F, 100, "rifle_round"));
		SPECS.put("coach_gun", new GunSpec(3.0F, 8, 8, false, 2, 0, 12, 13, 13, 6.0F, 4.0F, 32, "buckshot_shell"));
		SPECS.put("duelling_pistol", new GunSpec(9.0F, 1, 20, false, 1, 74, 0, 0, 0, 4.0F, 2.0F, 32, "paper_cartridge"));
		SPECS.put("line_musket", new GunSpec(14.0F, 1, 8, false, 1, 78, 0, 0, 0, 2.5F, 0.75F, 64, "paper_cartridge"));
		SPECS.put("bellmouth", new GunSpec(2.5F, 10, 10, false, 1, 78, 0, 0, 0, 12.0F, 9.0F, 20, "paper_cartridge"));
		SPECS.put("bulldog_pistol", new GunSpec(11.0F, 1, 10, false, 1, 45, 0, 0, 0, 3.0F, 1.0F, 56, "rifle_round"));
		SPECS.put("marshal_revolver", new GunSpec(5.0F, 1, 8, false, 6, 0, 11, 25, 11, 2.0F, 0.5F, 72, "light_round"));
		SPECS.put("sapper_revolver", new GunSpec(4.5F, 1, 6, false, 6, 0, 9, 12, 13, 2.5F, 0.8F, 48, "light_round"));
		SPECS.put("sentry_pistol", new GunSpec(5.0F, 1, 5, false, 8, 47, 0, 0, 0, 2.0F, 0.6F, 64, "light_round"));
		SPECS.put("garrison_rifle", new GunSpec(4.0F, 1, 3, true, 30, 53, 0, 0, 0, 3.0F, 0.6F, 80, "rifle_round"));
		SPECS.put("breacher", new GunSpec(3.0F, 8, 16, false, 6, 52, 0, 0, 0, 7.0F, 5.0F, 28, "buckshot_shell"));
		SPECS.put("trench_lobber", new GunSpec(16.0F, 1, 14, false, 6, 53, 0, 0, 0, 3.0F, 1.0F, 24, "grenade"));
		SPECS.put("thresher", new GunSpec(3.0F, 1, 2, true, 60, 78, 0, 0, 0, 4.0F, 2.0F, 64, "rifle_round"));
		SPECS.put("stoker", new GunSpec(2.0F, 1, 4, true, 32, 61, 0, 0, 0, 10.0F, 6.0F, 8, "minecraft:blaze_powder"));
		SPECS.put("beam_pistol", new GunSpec(6.0F, 1, 8, false, 8, 48, 0, 0, 0, 1.5F, 0.5F, 48, "energy_cell"));
		SPECS.put("stormlock_rifle", new GunSpec(9.0F, 1, 14, false, 5, 0, 18, 17, 20, 2.0F, 0.5F, 64, "energy_cell"));
		SPECS.put("linesman", new GunSpec(4.0F, 1, 6, true, 6, 0, 8, 13, 12, 15.0F, 10.0F, 12, "energy_cell"));
		SPECS.put("picket_rifle", new GunSpec(8.0F, 1, 8, false, 10, 43, 0, 0, 0, 2.0F, 0.1F, 128, "rifle_round"));
		SPECS.put("ranger_rifle", new GunSpec(10.0F, 1, 10, false, 10, 45, 0, 0, 0, 2.5F, 0.15F, 120, "rifle_round"));
		SPECS.put("kestrel_rifle", new GunSpec(9.0F, 1, 9, false, 8, 55, 0, 0, 0, 2.0F, 0.15F, 128, "rifle_round"));
		SPECS.put("rattler_pistol", new GunSpec(3.0F, 1, 3, true, 20, 48, 0, 0, 0, 4.0F, 2.0F, 48, "light_round"));
		SPECS.put("bronco_smg", new GunSpec(3.5F, 1, 3, true, 25, 53, 0, 0, 0, 5.0F, 2.5F, 40, "light_round"));
		SPECS.put("squall_rifle", new GunSpec(2.5F, 1, 2, true, 40, 57, 0, 0, 0, 3.0F, 0.8F, 64, "light_round"));
		SPECS.put("spikedriver", new GunSpec(12.0F, 1, 16, false, 6, 67, 0, 0, 0, 1.5F, 0.3F, 64, "energy_cell"));
		SPECS.put("seam_cutter", new GunSpec(1.5F, 1, 2, true, 60, 60, 0, 0, 0, 2.0F, 1.0F, 16, "energy_cell"));
		SPECS.put("caisson_pistol", new GunSpec(5.0F, 1, 8, false, 10, 57, 0, 0, 0, 6.0F, 3.0F, 24, "energy_cell"));
		SPECS.put("sledge", new GunSpec(4.0F, 8, 20, false, 4, 0, 8, 14, 14, 8.0F, 6.0F, 24, "buckshot_shell"));
		SPECS.put("highwayman", new GunSpec(3.0F, 8, 20, false, 7, 0, 18, 13, 16, 6.0F, 2.5F, 40, "buckshot_shell"));
		SPECS.put("throttle", new GunSpec(3.0F, 8, 16, false, 6, 0, 10, 13, 22, 6.5F, 4.5F, 28, "buckshot_shell"));
		SPECS.put("earthmover", new GunSpec(24.0F, 1, 20, false, 4, 61, 0, 0, 0, 2.5F, 1.0F, 72, "he_rocket"));
		SPECS.put("skylark_rifle", new GunSpec(24.0F, 1, 20, false, 1, 48, 0, 0, 0, 1.5F, 0.25F, 135, "he_rocket"));
		SPECS.put("bullfrog", new GunSpec(16.0F, 1, 20, false, 1, 45, 0, 0, 0, 3.0F, 1.5F, 20, "grenade"));
		SPECS.put("solenoid_rifle", new GunSpec(14.0F, 1, 16, false, 5, 52, 0, 0, 0, 1.5F, 0.15F, 128, "energy_cell"));
		SPECS.put("votive_rifle", new GunSpec(3.0F, 1, 3, true, 30, 50, 0, 0, 0, 3.0F, 1.0F, 48, "energy_cell"));
		SPECS.put("glowmouth", new GunSpec(10.0F, 1, 20, false, 4, 0, 8, 13, 18, 12.0F, 9.0F, 14, "energy_cell"));
		SPECS.put("mule", new GunSpec(2.5F, 10, 8, false, 2, 35, 0, 0, 0, 9.0F, 7.0F, 24, "buckshot_shell"));
		SPECS.put("fowler", new GunSpec(3.0F, 8, 10, false, 2, 97, 0, 0, 0, 8.0F, 5.0F, 28, "paper_cartridge"));
		SPECS.put("culverin", new GunSpec(5.0F, 5, 20, false, 1, 74, 0, 0, 0, 9.0F, 7.0F, 18, "paper_cartridge"));
		SPECS.put("undertone_rifle", new GunSpec(9.0F, 1, 7, false, 12, 48, 0, 0, 0, 2.5F, 0.3F, 96, "rifle_round"));
		SPECS.put("murmur_smg", new GunSpec(3.0F, 1, 2, true, 24, 48, 0, 0, 0, 3.5F, 1.5F, 48, "light_round"));
		SPECS.put("reverb", new GunSpec(3.5F, 10, 8, false, 2, 0, 16, 17, 19, 7.0F, 5.0F, 32, "buckshot_shell"));
		SPECS.put("tusker", new GunSpec(3.0F, 8, 14, false, 6, 0, 12, 12, 13, 6.5F, 4.5F, 28, "buckshot_shell"));
		SPECS.put("cinder_repeater", new GunSpec(3.5F, 1, 3, true, 20, 48, 0, 0, 0, 3.0F, 1.2F, 48, "light_round"));
		SPECS.put("bastion_rifle", new GunSpec(14.0F, 1, 18, false, 5, 0, 15, 13, 16, 2.0F, 0.15F, 112, "rifle_round"));
		SPECS.put("ashfall_pistol", new GunSpec(6.0F, 1, 8, false, 8, 47, 0, 0, 0, 2.5F, 0.8F, 56, "light_round"));
		SPECS.put("goldbristle_carbine", new GunSpec(7.0F, 1, 7, false, 12, 41, 0, 0, 0, 2.5F, 0.4F, 88, "rifle_round"));
		SPECS.put("crackling", new GunSpec(4.0F, 6, 20, false, 5, 0, 6, 10, 11, 5.0F, 3.0F, 36, "buckshot_shell"));
		SPECS.put("chitin_smg", new GunSpec(3.0F, 1, 3, true, 24, 56, 0, 0, 0, 3.5F, 1.2F, 48, "light_round"));
		SPECS.put("hermit_rifle", new GunSpec(5.0F, 1, 4, true, 20, 51, 0, 0, 0, 3.0F, 0.5F, 80, "rifle_round"));
		SPECS.put("borer", new GunSpec(5.5F, 1, 5, true, 40, 78, 0, 0, 0, 4.0F, 1.5F, 72, "rifle_round"));
		SPECS.put("penny_pistol", new GunSpec(4.0F, 1, 6, false, 10, 56, 0, 0, 0, 3.0F, 1.0F, 48, "light_round"));
		SPECS.put("conductor_carbine", new GunSpec(8.0F, 1, 15, false, 8, 49, 0, 0, 0, 2.0F, 0.3F, 96, "rifle_round"));
		SPECS.put("magpie_smg", new GunSpec(2.5F, 1, 4, true, 32, 53, 0, 0, 0, 3.5F, 1.5F, 40, "light_round"));
		SPECS.put("tuppence_pistol", new GunSpec(5.0F, 1, 6, false, 8, 0, 8, 12, 5, 2.5F, 1.0F, 56, "light_round"));
		SPECS.put("goshawk_revolver", new GunSpec(9.0F, 1, 10, false, 6, 0, 10, 20, 14, 2.0F, 0.6F, 64, "rifle_round"));
		SPECS.put("lament_rifle", new GunSpec(16.0F, 1, 19, false, 5, 53, 0, 0, 0, 2.0F, 0.05F, 160, "rifle_round"));
		SPECS.put("tabby_revolver", new GunSpec(6.0F, 1, 8, false, 6, 0, 9, 12, 13, 2.5F, 0.8F, 56, "light_round"));
		SPECS.put("lookout_rifle", new GunSpec(7.0F, 1, 13, false, 8, 0, 13, 9, 17, 2.0F, 0.2F, 112, "rifle_round"));
		SPECS.put("ammonite_carbine", new GunSpec(5.0F, 1, 8, false, 16, 60, 0, 0, 0, 2.5F, 0.4F, 88, "rifle_round"));
		SPECS.put("fencepost_carbine", new GunSpec(10.0F, 1, 18, false, 7, 0, 15, 20, 27, 2.0F, 0.3F, 104, "rifle_round"));
		SPECS.put("waystation_shotgun", new GunSpec(3.0F, 8, 17, false, 8, 0, 9, 13, 18, 6.5F, 4.5F, 28, "buckshot_shell"));
		SPECS.put("highball_rifle", new GunSpec(15.0F, 1, 13, false, 1, 33, 0, 0, 0, 2.0F, 0.1F, 128, "rifle_round"));
		SPECS.put("flatboat_gun", new GunSpec(3.0F, 16, 13, false, 1, 72, 0, 0, 0, 8.0F, 6.0F, 36, "buckshot_shell"));
		SPECS.put("windlass_musket", new GunSpec(6.0F, 1, 8, false, 7, 69, 0, 0, 0, 3.0F, 1.0F, 56, "paper_cartridge"));
		SPECS.put("millstone_rifle", new GunSpec(8.5F, 1, 15, false, 8, 0, 8, 13, 17, 2.0F, 0.25F, 108, "rifle_round"));
		SPECS.put("fencepost_thumper", new GunSpec(16.0F, 1, 18, false, 4, 0, 12, 22, 19, 3.0F, 1.25F, 20, "grenade"));
		SPECS.put("parley_revolver", new GunSpec(10.0F, 1, 16, false, 6, 0, 10, 13, 14, 2.5F, 0.6F, 72, "rifle_round"));
		SPECS.put("lantern_musket", new GunSpec(12.0F, 1, 9, false, 3, 44, 0, 0, 0, 2.0F, 0.3F, 96, "energy_cell"));
		SPECS.put("holler_pistol", new GunSpec(12.0F, 1, 22, false, 10, 58, 0, 0, 0, 3.0F, 0.6F, 80, "rifle_round"));
		SPECS.put("minuet_pistol", new GunSpec(3.5F, 1, 5, false, 10, 48, 0, 0, 0, 2.0F, 0.25F, 64, "light_round"));
		SPECS.put("half_crown_revolver", new GunSpec(9.0F, 1, 9, false, 6, 0, 9, 13, 14, 2.5F, 0.6F, 64, "rifle_round"));
		SPECS.put("holler_carbine", new GunSpec(9.0F, 1, 10, false, 10, 58, 0, 0, 0, 2.5F, 0.4F, 96, "rifle_round"));
		SPECS.put("minuet_carbine", new GunSpec(5.0F, 1, 5, false, 10, 46, 0, 0, 0, 2.0F, 0.2F, 80, "light_round"));
		SPECS.put("grange_carbine", new GunSpec(7.0F, 1, 7, false, 12, 45, 0, 0, 0, 2.5F, 0.35F, 96, "rifle_round"));
		SPECS.put("sprocket_gun", new GunSpec(4.5F, 1, 4, true, 40, 63, 0, 0, 0, 4.0F, 1.5F, 80, "rifle_round"));
		SPECS.put("navvy_shotgun", new GunSpec(2.5F, 6, 8, true, 8, 52, 0, 0, 0, 6.0F, 4.0F, 24, "buckshot_shell"));
		SPECS.put("freeholder_rifle", new GunSpec(6.0F, 1, 5, false, 20, 53, 0, 0, 0, 2.5F, 0.3F, 104, "rifle_round"));
		SPECS.put("quarrel_carbine", new GunSpec(9.0F, 1, 10, false, 8, 51, 0, 0, 0, 2.0F, 0.2F, 112, "rifle_round"));
		SPECS.put("hinterland_rifle", new GunSpec(7.0F, 1, 8, false, 10, 51, 0, 0, 0, 2.5F, 0.35F, 96, "rifle_round"));
		SPECS.put("cloudburst_gun", new GunSpec(5.0F, 1, 4, true, 30, 78, 0, 0, 0, 4.5F, 2.0F, 72, "rifle_round"));
		SPECS.put("firedrake", new GunSpec(1.5F, 1, 2, true, 64, 78, 0, 0, 0, 12.0F, 8.0F, 6, "minecraft:blaze_powder"));
		SPECS.put("harrow", new GunSpec(4.5F, 4, 11, false, 8, 60, 0, 0, 0, 3.5F, 2.0F, 32, "buckshot_shell"));
		SPECS.put("old_grange_carbine", new GunSpec(8.0F, 1, 9, false, 7, 39, 0, 0, 0, 2.0F, 0.25F, 112, "rifle_round"));
		SPECS.put("vesper_rifle", new GunSpec(13.0F, 1, 14, false, 8, 51, 0, 0, 0, 2.0F, 0.15F, 144, "rifle_round"));
		SPECS.put("onrush_smg", new GunSpec(3.5F, 1, 2, true, 23, 51, 0, 0, 0, 5.0F, 2.5F, 48, "light_round"));
		SPECS.put("gallant_rifle", new GunSpec(6.0F, 1, 5, true, 17, 43, 0, 0, 0, 3.0F, 1.0F, 80, "rifle_round"));
		SPECS.put("kreuzer_pistol", new GunSpec(5.0F, 1, 4, false, 13, 50, 0, 0, 0, 2.0F, 0.5F, 64, "light_round"));
		SPECS.put("psalm_smg", new GunSpec(3.0F, 1, 2, true, 25, 55, 0, 0, 0, 5.5F, 3.0F, 40, "light_round"));
		SPECS.put("jawbreaker", new GunSpec(12.0F, 1, 8, false, 4, 47, 0, 0, 0, 2.5F, 0.5F, 72, "rifle_round"));
		SPECS.put("hawker_rifle", new GunSpec(9.0F, 1, 8, false, 12, 50, 0, 0, 0, 2.5F, 0.25F, 112, "rifle_round"));
		SPECS.put("impetus_shotgun", new GunSpec(3.5F, 8, 13, false, 6, 48, 0, 0, 0, 6.0F, 4.5F, 28, "buckshot_shell"));
		SPECS.put("quill_rifle", new GunSpec(5.0F, 1, 4, true, 13, 43, 0, 0, 0, 3.0F, 0.75F, 64, "dart"));
		// Slice 15D: three more of the owner's diamond-steel guns: a two-barrelled rifle and its shotgun make-over, each
		// loaded a round at a time, and a rifle that fires a burst of three to a pull (BURSTS).
		SPECS.put("auger_rifle", new GunSpec(14.0F, 1, 6, false, 2, 0, 12, 17, 16, 2.0F, 0.4F, 96, "paper_cartridge"));
		SPECS.put("auger_shotgun", new GunSpec(3.5F, 8, 6, false, 2, 0, 12, 17, 16, 7.5F, 7.5F, 24, "buckshot_shell"));
		SPECS.put("tumbler_rifle", new GunSpec(5.5F, 1, 3, false, 21, 43, 0, 0, 0, 2.5F, 0.5F, 96, "rifle_round"));
		// Slice 15E: the owner's last three diamond-steel guns: an automatic gun of little rockets loaded three at a time
		// (LOAD_STEPS), and two energy weapons, a rifle's beam and a cutter's beam through armour (PIERCING).
		SPECS.put("maelstrom_gun", new GunSpec(7.5F, 1, 6, true, 24, 0, 10, 17, 20, 3.0F, 1.5F, 64, "microjet"));
		SPECS.put("ermine_rifle", new GunSpec(10.0F, 1, 12, false, 15, 53, 0, 0, 0, 1.5F, 0.2F, 80, "energy_cell"));
		SPECS.put("geode_cutter", new GunSpec(3.0F, 1, 3, true, 50, 59, 0, 0, 0, 3.0F, 1.5F, 24, "energy_cell"));
		// Slice 16A: three iron guns from the owner's 23 October upload: a pistol silenced the length of its barrel, held
		// in one hand (SILENCED); a rifle that fires a burst of three to a pull (BURSTS); and the Highball Rifle made over
		// into a repeater loaded a round at a time, piercing armour (PIERCING).
		SPECS.put("hush_pistol", new GunSpec(4.0F, 1, 5, false, 8, 47, 0, 0, 0, 2.5F, 0.75F, 48, "light_round"));
		SPECS.put("salvo_rifle", new GunSpec(3.5F, 1, 3, false, 18, 49, 0, 0, 0, 3.0F, 0.75F, 80, "rifle_round"));
		SPECS.put("highball_repeater", new GunSpec(12.0F, 1, 33, false, 6, 0, 11, 12, 16, 1.6F, 1.6F, 120, "rifle_round"));
		// Slice 16B: two guns that fire flying Microjets (JET), a pistol held in one hand and a lance carried at the hip
		// that takes one at a time, and a grapeshot gun loaded a shell at a time that throws back what it hits and its
		// shooter (KNOCKBACK, KICK).
		SPECS.put("comet_pistol", new GunSpec(4.0F, 1, 5, false, 6, 48, 0, 0, 0, 3.0F, 1.0F, 48, "microjet"));
		SPECS.put("narwhal_lance", new GunSpec(14.0F, 1, 13, false, 1, 46, 0, 0, 0, 1.0F, 0.5F, 80, "microjet"));
		SPECS.put("halibut_gun", new GunSpec(2.5F, 8, 12, false, 4, 0, 13, 14, 9, 10.0F, 10.0F, 24, "buckshot_shell"));
	}

	/**
	 * What the slice 8C and 8D guns fire, where it is not bullets (tools/guns.py GUNS "shot"): {@link #GRENADE}, a Grenade
	 * lobbed from the muzzle; {@link #FLAME}, a short jet of flame; {@link #BEAM}, a beam through every creature in its
	 * line; {@link #ARC}, a bolt that leaps from creature to creature; {@link #ROCKET} (slice 10A), a High-Explosive Rocket;
	 * {@link #JET} (the flying-microjets follow-up), a Microjet that flies to its mark ({@link GunShots}, {@link Microjet}).
	 */
	public static final Map<String, String> SHOTS = Map.ofEntries(Map.entry("trench_lobber", "grenade"), Map.entry("stoker", "flame"), Map.entry("beam_pistol", "beam"), Map.entry("stormlock_rifle", "arc"), Map.entry("linesman", "arc"), Map.entry("spikedriver", "beam"), Map.entry("seam_cutter", "beam"), Map.entry("caisson_pistol", "arc"), Map.entry("earthmover", "rocket"), Map.entry("skylark_rifle", "rocket"), Map.entry("bullfrog", "grenade"), Map.entry("solenoid_rifle", "beam"), Map.entry("votive_rifle", "beam"), Map.entry("glowmouth", "arc"), Map.entry("fencepost_thumper", "grenade"), Map.entry("lantern_musket", "beam"), Map.entry("firedrake", "flame"), Map.entry("maelstrom_gun", "jet"), Map.entry("ermine_rifle", "beam"), Map.entry("geode_cutter", "beam"), Map.entry("comet_pistol", "jet"), Map.entry("narwhal_lance", "jet"));
	public static final String GRENADE = "grenade";
	public static final String FLAME = "flame";
	public static final String BEAM = "beam";
	public static final String ARC = "arc";
	public static final String ROCKET = "rocket";
	public static final String JET = "jet";
	/**
	 * Slice 10A: how fast a rocket gun's rockets fly, in blocks a tick (tools/guns.py GUNS "rocket_speed"); each bursts
	 * at the end of the gun's range if it has hit nothing by then.
	 */
	public static final Map<String, Float> ROCKET_SPEED = Map.of("earthmover", 3.0F, "skylark_rifle", 4.5F);
	/**
	 * The flying-microjets follow-up: how fast a jet gun's Microjets fly, in blocks a tick (tools/guns.py GUNS
	 * "jet_speed", the owner's Cyclone's 1.5); each drives itself, so it does not slow, and stops at the end of the gun's
	 * range if it has hit nothing by then ({@link Microjet}). Slice 16B adds the Comet Pistol's, the owner's Gyrojet
	 * Pistol's 2.5, and the Narwhal Lance's, the owner's Bomb Lance's 3.
	 */
	public static final Map<String, Float> JET_SPEED = Map.of("maelstrom_gun", 1.5F, "comet_pistol", 2.5F, "narwhal_lance", 3.0F);
	/**
	 * Slice 8D: the JE each round of an energy weapon draws from the Energy Cells in the inventory as it loads
	 * (tools/guns.py GUNS "charge"); a gun not listed loads rounds of its ammunition.
	 */
	public static final Map<String, Integer> CHARGE = Map.ofEntries(Map.entry("beam_pistol", 400), Map.entry("stormlock_rifle", 750), Map.entry("linesman", 250), Map.entry("spikedriver", 800), Map.entry("seam_cutter", 100), Map.entry("caisson_pistol", 300), Map.entry("solenoid_rifle", 1100), Map.entry("votive_rifle", 200), Map.entry("glowmouth", 750), Map.entry("lantern_musket", 900), Map.entry("ermine_rifle", 400), Map.entry("geode_cutter", 120));
	/**
	 * An arc leaps on from its first creature to at most {@link #ARC_HOPS} more, each the nearest within {@link #ARC_REACH}
	 * blocks of the last, each taking {@link #ARC_SHARE} of the damage before it (tools/guns.py).
	 */
	public static final int ARC_HOPS = 2;
	public static final double ARC_REACH = 4.0;
	public static final float ARC_SHARE = 0.6F;
	/** Ticks the trigger is held, the barrels spinning up, before the gun fires (tools/guns.py GUNS "spin_up"). */
	public static final Map<String, Integer> SPIN_UP = Map.of("thresher", 15);
	/**
	 * Rounds one item of ammunition loads, where it is not one (tools/guns.py OTHER_AMMO): a blaze powder fuels four of
	 * the Stoker's bursts.
	 */
	public static final Map<String, Integer> PER_ITEM = Map.of("minecraft:blaze_powder", 4);
	/**
	 * Slice 10G, two guns at once: the guns held in one hand (tools/guns.py one_handed()), of which a player may hold one
	 * in each hand and fire both ({@link GunItem#dual}).
	 */
	public static final Set<String> ONE_HANDED = Set.of("warden_pistol", "haymaker", "duelling_pistol", "bulldog_pistol", "marshal_revolver", "sapper_revolver", "sentry_pistol", "beam_pistol", "rattler_pistol", "bronco_smg", "spikedriver", "caisson_pistol", "culverin", "ashfall_pistol", "penny_pistol", "tuppence_pistol", "goshawk_revolver", "tabby_revolver", "parley_revolver", "minuet_pistol", "half_crown_revolver", "kreuzer_pistol", "psalm_smg", "jawbreaker", "hush_pistol", "comet_pistol");
	/**
	 * Slice 13D: one-handed guns that, with a stock fitted, are held in both hands as carbines (tools/guns.py CARBINES):
	 * they play the owner's carbine_ animations in place of their own, and are no longer one of two guns held at once
	 * ({@link GunItem#carbine}). Slice 14A adds the Half-Crown Revolver, slice 15B the Kreuzer Pistol, the Psalm SMG and the
	 * Jawbreaker.
	 */
	public static final Set<String> CARBINES = Set.of("parley_revolver", "half_crown_revolver", "kreuzer_pistol", "psalm_smg", "jawbreaker");
	/** Slice 10G: how much further each of two guns strays from the hip than one held alone (tools/guns.py DUAL_SPREAD). */
	public static final float DUAL_SPREAD = 1.5F;
	/**
	 * Slices 11A and 11B, the Nether guns: the guns whose bullets set each creature they hurt alight, for
	 * {@link GunShots#BURN_SECONDS} as the Stoker's flame does (tools/guns.py INCENDIARY). Slice 14D adds the
	 * Hinterland Rifle, slice 14E the Harrow.
	 */
	public static final Set<String> INCENDIARY = Set.of("tusker", "cinder_repeater", "bastion_rifle", "ashfall_pistol", "goldbristle_carbine", "crackling", "hinterland_rifle", "harrow");
	/**
	 * Slice 12A, the End guns: the guns whose bullets may make each creature they hurt float, as a shulker's bullet does
	 * (tools/guns.py LEVITATING). Slice 12A lifted every hit for a second; since the levitation follow-up they lift at the
	 * owner's chances and for the owner's time, their {@link #HIT_EFFECTS} levitation.
	 */
	public static final Set<String> LEVITATING = Set.of("chitin_smg", "hermit_rifle", "borer");
	/**
	 * Guns silenced along their own barrels, as a fitted silencer silences others: a shot shows no muzzle flash, and no
	 * barrel attachment fits them (tools/guns.py SILENCED). Slice 15A's Gallant Rifle is the first, slice 15C's Quill Rifle
	 * the second, slice 16A's Hush Pistol the third.
	 */
	public static final Set<String> SILENCED = Set.of("gallant_rifle", "quill_rifle", "hush_pistol");
	/**
	 * The guns whose bullets knock back each creature they hurt a second time, by this strength, after the 0.4 every hit
	 * gives (tools/guns.py KNOCKBACK). Slice 15B's Jawbreaker is the first, from the owner's Uppercut; slice 15C's Impetus
	 * Shotgun, from the owner's Inertial, the second; slice 15D's Auger Shotgun, from the owner's Drill Conversion, the
	 * third. The older guns follow-up gives 24 of the guns before slice 15 theirs, the Flatboat Gun the strongest (8).
	 * Slice 16B's Halibut Gun, from the owner's Floundergat, follows.
	 */
	public static final Map<String, Float> KNOCKBACK = Map.ofEntries(Map.entry("jawbreaker", 0.6F), Map.entry("impetus_shotgun", 0.65F), Map.entry("auger_shotgun", 0.65F), Map.entry("thunderpipe", 0.75F), Map.entry("haymaker", 0.6F), Map.entry("coach_gun", 0.75F), Map.entry("bellmouth", 0.8F), Map.entry("bulldog_pistol", 0.85F), Map.entry("breacher", 0.65F), Map.entry("rattler_pistol", 0.8F), Map.entry("bronco_smg", 0.85F), Map.entry("sledge", 0.65F), Map.entry("mule", 0.65F), Map.entry("fowler", 0.8F), Map.entry("culverin", 0.8F), Map.entry("reverb", 0.65F), Map.entry("tusker", 0.65F), Map.entry("crackling", 0.65F), Map.entry("goshawk_revolver", 3.0F), Map.entry("waystation_shotgun", 0.7F), Map.entry("flatboat_gun", 8.0F), Map.entry("holler_pistol", 0.65F), Map.entry("minuet_pistol", 0.55F), Map.entry("half_crown_revolver", 0.55F), Map.entry("holler_carbine", 0.65F), Map.entry("navvy_shotgun", 0.85F), Map.entry("freeholder_rifle", 0.4F), Map.entry("halibut_gun", 0.65F));
	/**
	 * The guns whose bullets pierce armour: a hit deals what it would if the target wore this many points less armour
	 * ({@link GunShots#pierced}; tools/guns.py PIERCING). Slice 15B's Jawbreaker is the first, from the owner's Uppercut;
	 * slice 15C's Hawker Rifle and Quill Rifle, from the owner's MAS Peddler and Zilk 45, follow; then slices 15A's and
	 * 15B's other guns, from the owner's MAS 55, Prush Gun, Krauser and Soul Drummer; slice 15D's Tumbler Rifle, from the
	 * owner's Lockewood; and slice 15E's Geode Cutter, from the owner's Shard Culler, the first whose beam pierces armour.
	 * The older guns follow-up gives 27 of the guns before slice 15 theirs, the Caisson Pistol's on its arc.
	 */
	public static final Map<String, Float> PIERCING = Map.ofEntries(Map.entry("vesper_rifle", 4.5F), Map.entry("onrush_smg", 3.0F), Map.entry("kreuzer_pistol", 1.0F), Map.entry("psalm_smg", 1.0F), Map.entry("jawbreaker", 4.5F), Map.entry("hawker_rifle", 1.0F), Map.entry("quill_rifle", 1.5F), Map.entry("tumbler_rifle", 3.0F), Map.entry("geode_cutter", 4.0F), Map.entry("highball_repeater", 2.0F), Map.entry("patchwork_carbine", 2.0F), Map.entry("warden_pistol", 1.0F), Map.entry("riveter_smg", 1.0F), Map.entry("longhorn_rifle", 3.5F), Map.entry("sapper_revolver", 2.5F), Map.entry("garrison_rifle", 2.0F), Map.entry("thresher", 1.0F), Map.entry("kestrel_rifle", 3.0F), Map.entry("caisson_pistol", 1.0F), Map.entry("highwayman", 2.5F), Map.entry("undertone_rifle", 6.5F), Map.entry("murmur_smg", 7.0F), Map.entry("reverb", 7.0F), Map.entry("cinder_repeater", 2.0F), Map.entry("ashfall_pistol", 2.0F), Map.entry("conductor_carbine", 2.5F), Map.entry("lament_rifle", 7.0F), Map.entry("ammonite_carbine", 2.0F), Map.entry("highball_rifle", 2.5F), Map.entry("flatboat_gun", 2.0F), Map.entry("millstone_rifle", 1.5F), Map.entry("holler_pistol", 5.0F), Map.entry("half_crown_revolver", 4.0F), Map.entry("holler_carbine", 5.0F), Map.entry("grange_carbine", 2.0F), Map.entry("sprocket_gun", 3.0F), Map.entry("old_grange_carbine", 2.5F));
	/**
	 * The guns whose shot pushes their shooter back, by this strength in blocks a tick (the recoil-push follow-up, the
	 * owner's playerKnockBack; tools/guns.py KICK; {@link GunShots#kick}). The Flatboat Gun's and the Goshawk Revolver's
	 * are the strongest, the owner's Big Bore's 2.5 and Ultra Knight Hawk's 2.25. Slice 16B adds the Halibut Gun's, the
	 * owner's Floundergat's 0.45.
	 */
	public static final Map<String, Float> KICK = Map.ofEntries(Map.entry("thunderpipe", 0.45F), Map.entry("coach_gun", 0.25F), Map.entry("bellmouth", 0.3F), Map.entry("bulldog_pistol", 0.8F), Map.entry("breacher", 0.15F), Map.entry("trench_lobber", 0.2F), Map.entry("stoker", 0.7F), Map.entry("bronco_smg", 0.2F), Map.entry("sledge", 0.35F), Map.entry("skylark_rifle", 0.2F), Map.entry("bullfrog", 0.2F), Map.entry("mule", 0.35F), Map.entry("fowler", 0.34F), Map.entry("culverin", 0.35F), Map.entry("reverb", 0.15F), Map.entry("tusker", 0.15F), Map.entry("crackling", 0.5F), Map.entry("borer", 0.25F), Map.entry("goshawk_revolver", 2.25F), Map.entry("waystation_shotgun", 0.35F), Map.entry("flatboat_gun", 2.5F), Map.entry("fencepost_thumper", 0.3F), Map.entry("holler_pistol", 0.25F), Map.entry("holler_carbine", 0.15F), Map.entry("navvy_shotgun", 0.1F), Map.entry("impetus_shotgun", 0.25F), Map.entry("auger_shotgun", 0.1F), Map.entry("halibut_gun", 0.45F));
	/**
	 * The heavy guns that slow whoever holds them in their main hand, to this share of their speed (the flying-microjets
	 * follow-up, the owner's speedModifier; tools/guns.py CARRY_SPEED): an attribute modifier on the gun ({@link #WEIGHT},
	 * movement speed, multiplied in last) that the game puts on its holder and shows in the tooltip, as a shield's weight.
	 */
	public static final Map<String, Float> CARRY_SPEED = Map.ofEntries(Map.entry("thresher", 0.85F), Map.entry("stoker", 0.8F), Map.entry("earthmover", 0.95F), Map.entry("borer", 0.8F), Map.entry("cloudburst_gun", 0.8F), Map.entry("harrow", 0.95F), Map.entry("maelstrom_gun", 0.9F), Map.entry("geode_cutter", 0.9F));
	/** The id of a heavy gun's slowing modifier ({@link #CARRY_SPEED}). */
	public static final Identifier WEIGHT = Jugcraft.id("gun_weight");
	/**
	 * Slice 15D: a gun that fires a burst to a pull, {@code rounds} shots its {@link GunSpec#interval} apart, then waits
	 * {@code rest} ticks more before the next pull fires ({@link #BURSTS}).
	 */
	public record Burst(int rounds, int rest) {
		/** Ticks from one burst's first shot to the next's at the quickest: the server's trigger allows a burst so often. */
		public int cycle(GunSpec spec) {
			return rounds * spec.interval() + rest;
		}
	}

	/**
	 * The guns that fire a burst to a pull (tools/guns.py BURSTS): slice 15D's Tumbler Rifle, three rounds and a rest of 5
	 * ticks, as the owner's Lockewood, and slice 16A's Salvo Rifle, the same, as the owner's Kalaskah.
	 */
	public static final Map<String, Burst> BURSTS = Map.of("tumbler_rifle", new Burst(3, 5), "salvo_rifle", new Burst(3, 5));
	/**
	 * Slice 15E: the guns loaded a shell at a time that load several rounds at each shell's time (tools/guns.py LOAD_STEPS):
	 * the Maelstrom Gun, from the owner's Cyclone, three microjets a step.
	 */
	public static final Map<String, Integer> LOAD_STEPS = Map.of("maelstrom_gun", 3);

	/**
	 * The beam-mining follow-up: a beam gun whose beam cuts the block at its end as a tool of this mining speed would,
	 * and cuts only what a pickaxe of this tier ({@code iron} or {@code diamond}) may harvest, or what needs no tool
	 * ({@link #MINING}; GunShots.cut).
	 */
	public record Mining(float speed, String tier) {
		/** The pickaxe whose harvest the beam's is. */
		public ItemStack pickaxe() {
			return new ItemStack(tier.equals("diamond") ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE);
		}

		/**
		 * How far through a block of this hardness one shot cuts (1 is through), from a gun firing every {@code interval}
		 * ticks: as vanilla's correct tool, hardness × 30 ticks over the speed, and a block of no hardness at once.
		 */
		public float cut(float hardness, int interval) {
			return hardness <= 0.0F ? 1.0F : speed * interval / (hardness * 30.0F);
		}
	}

	/**
	 * The beams that mine (tools/guns.py MINING), at the owner's mining speeds: the Seam Cutter, from the owner's CR4K
	 * Mining Laser, 14, an iron pickaxe's harvest; the Geode Cutter, from the owner's Shard Culler, 1, a diamond
	 * pickaxe's. The server option {@code guns.beam_mining} turns it off.
	 */
	public static final Map<String, Mining> MINING = Map.of("seam_cutter", new Mining(14.0F, "iron"), "geode_cutter", new Mining(1.0F, "diamond"));
	/** A pause of more than this many ticks between a mining beam's shots on a block starts its cut over. */
	public static final int MINE_GAP = 10;
	/** The round that falls over its flight (the darts-and-bleeding follow-up; tools/guns.py AMMO "dart"). */
	public static final String DART = "dart";
	/** How far a dart flies a tick, in blocks (the owner's frog dart's speed; {@link GunShots#flight}). */
	public static final double DART_SPEED = 5.0;
	/** How much faster a dart falls each tick it flies, in blocks a tick, as an arrow falls. */
	public static final double DART_DROP = 0.05;
	/** Every how many ticks a creature bleeding loses {@link #BLEED_DAMAGE} (twice as often at each level above the first). */
	public static final int BLEED_TICKS = 40;
	/** What a creature bleeding loses each time, through its armour. */
	public static final float BLEED_DAMAGE = 1.0F;

	/** A gun's chance a hit to make a creature bleed, and for how many ticks ({@link #BLEEDS}). */
	public record Bleed(float chance, int ticks) {
	}

	/**
	 * The guns whose hits may make a creature bleed (the darts-and-bleeding follow-up; tools/guns.py BLEEDS), from the
	 * owner's data (their "lacerated", its chance and duration): the M3 Marksman's for the Picket Rifle, the Railworker's
	 * for the Spikedriver, the Scratches' for the Harrow and the Zilk 45's for the Quill Rifle; and (the hit-effects
	 * follow-up) the Thunderhead's for the Cloudburst Gun and the Hyperbaria's for the Caisson Pistol, whose arc now
	 * carries it.
	 */
	public static final Map<String, Bleed> BLEEDS = Map.of("picket_rifle", new Bleed(0.3F, 300), "spikedriver", new Bleed(0.6F, 300), "harrow", new Bleed(0.3F, 300), "quill_rifle", new Bleed(0.4F, 300), "cloudburst_gun", new Bleed(0.3F, 300), "caisson_pistol", new Bleed(0.5F, 200));

	/**
	 * A vanilla effect a gun's hit may give (the hit-effects follow-up, {@link #HIT_EFFECTS}): its name, the chance a hit
	 * gives it, for how many ticks and at what amplifier.
	 */
	public record HitEffect(String effect, float chance, int ticks, int amplifier) {
		/** The vanilla effect this names. */
		public Holder<MobEffect> holder() {
			return switch (effect) {
				case "slowness" -> MobEffects.SLOWNESS;
				case "darkness" -> MobEffects.DARKNESS;
				case "levitation" -> MobEffects.LEVITATION;
				default -> throw new IllegalStateException("No hit effect " + effect);
			};
		}
	}

	/**
	 * The guns whose hits may give a vanilla effect (the hit-effects follow-up; tools/guns.py HIT_EFFECTS), from the owner's
	 * data (its effect, chance, duration and amplifier): slowness from the Linesman, Stormlock Rifle and Geode Cutter,
	 * darkness from the Lament Rifle, and (the levitation follow-up) levitation from the End guns ({@link #LEVITATING}).
	 */
	public static final Map<String, HitEffect> HIT_EFFECTS = Map.of("linesman", new HitEffect("slowness", 0.4F, 200, 0), "stormlock_rifle", new HitEffect("slowness", 0.4F, 200, 0), "geode_cutter", new HitEffect("slowness", 0.75F, 100, 0), "lament_rifle", new HitEffect("darkness", 0.25F, 100, 1), "chitin_smg", new HitEffect("levitation", 0.3F, 100, 0), "hermit_rifle", new HitEffect("levitation", 0.3F, 100, 0), "borer", new HitEffect("levitation", 0.23F, 100, 0));

	/** The attachments, in the order the creative tab shows them (tools/guns.py ATTACHMENTS). */
	public static final Map<String, GunAttachment> ATTACHMENTS = new LinkedHashMap<>();

	static {
		ATTACHMENTS.put("silencer", new GunAttachment("barrel", false, 0.95F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.35F, 0.0F));
		ATTACHMENTS.put("baffled_silencer", new GunAttachment("barrel", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.2F, 0.0F));
		ATTACHMENTS.put("muzzle_brake", new GunAttachment("barrel", false, 1.0F, 1.0F, 1.0F, 0.85F, 1.0F, 1.0F, 0.5F, 1.0F, 0.0F));
		ATTACHMENTS.put("extended_barrel", new GunAttachment("barrel", true, 1.0F, 1.3F, 0.85F, 0.85F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("extended_magazine", new GunAttachment("magazine", true, 1.0F, 1.0F, 1.0F, 1.0F, 1.5F, 1.15F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("speed_magazine", new GunAttachment("magazine", true, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.65F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("light_stock", new GunAttachment("stock", true, 1.0F, 1.0F, 0.85F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("weighted_stock", new GunAttachment("stock", true, 1.0F, 1.0F, 1.0F, 0.7F, 1.0F, 1.0F, 0.6F, 1.0F, 0.0F));
		ATTACHMENTS.put("wooden_stock", new GunAttachment("stock", true, 1.0F, 1.0F, 0.9F, 0.85F, 1.0F, 1.0F, 0.75F, 1.0F, 0.0F));
		ATTACHMENTS.put("light_grip", new GunAttachment("grip", false, 1.0F, 1.0F, 0.8F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("vertical_grip", new GunAttachment("grip", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.65F, 1.0F, 0.0F));
		ATTACHMENTS.put("iron_bayonet", new GunAttachment("grip", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 4.0F));
		ATTACHMENTS.put("steel_bayonet", new GunAttachment("grip", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 5.0F));
		ATTACHMENTS.put("diamond_bayonet", new GunAttachment("grip", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 5.5F));
		ATTACHMENTS.put("netherite_bayonet", new GunAttachment("grip", false, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 6.0F));
		ATTACHMENTS.put("long_scope", new GunAttachment("optic", true, 1.0F, 1.0F, 1.25F, 0.5F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("medium_scope", new GunAttachment("optic", true, 1.0F, 1.0F, 1.1F, 0.7F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("reflex_sight", new GunAttachment("optic", true, 1.0F, 1.0F, 1.0F, 0.85F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
		ATTACHMENTS.put("tactical_grip", new GunAttachment("grip", false, 1.0F, 1.0F, 0.9F, 1.0F, 1.0F, 1.0F, 0.8F, 1.0F, 0.0F));
		ATTACHMENTS.put("laser_sight", new GunAttachment("optic", true, 1.0F, 1.0F, 0.7F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F));
	}

	/** The attachment slots: a gun takes one attachment in each (tools/guns.py SLOTS); "optic" holds a scope. */
	public static final List<String> SLOTS = List.of("barrel", "magazine", "stock", "grip", "optic");
	/** The attachments each gun takes: those the owner made a part of that gun for (tools/guns.py fits()). */
	public static final Map<String, List<String>> ACCEPTS = new LinkedHashMap<>();

	static {
		ACCEPTS.put("rust_midge", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("patchwork_carbine", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"vertical_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet"));
		ACCEPTS.put("thunderpipe", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip", "iron_bayonet",
				"steel_bayonet", "diamond_bayonet", "netherite_bayonet"));
		ACCEPTS.put("warden_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine"));
		ACCEPTS.put("riveter_smg", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "long_scope",
				"medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("haymaker", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel"));
		ACCEPTS.put("longhorn_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip", "iron_bayonet",
				"steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight",
				"laser_sight"));
		ACCEPTS.put("drover_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope",
				"medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("coach_gun", List.of("light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("duelling_pistol", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("line_musket", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"vertical_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet"));
		ACCEPTS.put("bellmouth", List.of("light_grip", "vertical_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet"));
		ACCEPTS.put("bulldog_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("marshal_revolver", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("sapper_revolver", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel"));
		ACCEPTS.put("sentry_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("garrison_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("breacher", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip"));
		ACCEPTS.put("trench_lobber", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "long_scope", "medium_scope", "reflex_sight"));
		ACCEPTS.put("stoker", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("beam_pistol", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("stormlock_rifle", List.of("light_grip", "vertical_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("linesman", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("picket_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("ranger_rifle", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet",
				"tactical_grip"));
		ACCEPTS.put("kestrel_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("rattler_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("bronco_smg", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine"));
		ACCEPTS.put("squall_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("spikedriver", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("sledge", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("highwayman", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("throttle", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("earthmover", List.of("light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip"));
		ACCEPTS.put("skylark_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("bullfrog", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet",
				"steel_bayonet", "diamond_bayonet", "netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("solenoid_rifle", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet",
				"long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("votive_rifle", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet",
				"long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("fowler", List.of("light_grip", "vertical_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet"));
		ACCEPTS.put("undertone_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("murmur_smg", List.of("extended_magazine", "speed_magazine", "long_scope", "medium_scope", "reflex_sight",
				"laser_sight"));
		ACCEPTS.put("reverb", List.of("light_grip", "long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("tusker", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("cinder_repeater", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("bastion_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("ashfall_pistol", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("goldbristle_carbine", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		// The Ribs Glory's barrel attachments are the Killer 23's, too short for its own barrel (tools/guns.py MISFITS).
		ACCEPTS.put("crackling", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet",
				"steel_bayonet", "diamond_bayonet", "netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("chitin_smg", List.of("long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("hermit_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("penny_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock"));
		ACCEPTS.put("conductor_carbine", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("magpie_smg", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("tuppence_pistol", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("lament_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("tabby_revolver", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel"));
		ACCEPTS.put("lookout_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet",
				"steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight",
				"tactical_grip", "laser_sight"));
		ACCEPTS.put("ammonite_carbine", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("fencepost_carbine", List.of("light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("waystation_shotgun", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("highball_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("flatboat_gun", List.of("long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("windlass_musket", List.of("light_grip", "vertical_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet"));
		ACCEPTS.put("millstone_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("fencepost_thumper", List.of("light_grip", "vertical_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet"));
		ACCEPTS.put("parley_revolver", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock"));
		ACCEPTS.put("holler_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "medium_scope", "reflex_sight",
				"tactical_grip", "laser_sight"));
		ACCEPTS.put("minuet_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("half_crown_revolver", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("minuet_carbine", List.of("light_stock", "weighted_stock", "wooden_stock", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("grange_carbine", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("sprocket_gun", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("navvy_shotgun", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "tactical_grip"));
		ACCEPTS.put("freeholder_rifle", List.of("extended_magazine", "speed_magazine", "medium_scope", "reflex_sight",
				"laser_sight"));
		ACCEPTS.put("quarrel_carbine", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("hinterland_rifle", List.of("medium_scope", "reflex_sight"));
		ACCEPTS.put("harrow", List.of("light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("old_grange_carbine", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet",
				"netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("vesper_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "netherite_bayonet", "long_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("onrush_smg", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("gallant_rifle", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet",
				"long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("kreuzer_pistol", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("psalm_smg", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock"));
		ACCEPTS.put("jawbreaker", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel", "light_stock",
				"weighted_stock", "wooden_stock", "long_scope", "medium_scope", "reflex_sight", "laser_sight"));
		ACCEPTS.put("hawker_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "netherite_bayonet", "long_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("impetus_shotgun", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("quill_rifle", List.of("extended_magazine", "speed_magazine", "light_stock", "weighted_stock",
				"wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet",
				"long_scope", "medium_scope", "reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("auger_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("auger_shotgun", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("tumbler_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("ermine_rifle", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "laser_sight"));
		ACCEPTS.put("hush_pistol", List.of("extended_magazine", "speed_magazine"));
		ACCEPTS.put("salvo_rifle", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"extended_magazine", "speed_magazine", "light_stock", "weighted_stock", "wooden_stock", "light_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope",
				"reflex_sight", "tactical_grip", "laser_sight"));
		ACCEPTS.put("highball_repeater", List.of("silencer", "baffled_silencer", "muzzle_brake", "extended_barrel",
				"light_stock", "weighted_stock", "wooden_stock", "light_grip", "iron_bayonet", "steel_bayonet",
				"diamond_bayonet", "netherite_bayonet", "long_scope", "medium_scope", "reflex_sight", "tactical_grip",
				"laser_sight"));
		ACCEPTS.put("comet_pistol", List.of("extended_magazine", "speed_magazine"));
		ACCEPTS.put("halibut_gun", List.of("light_stock", "weighted_stock", "wooden_stock", "light_grip", "vertical_grip",
				"iron_bayonet", "steel_bayonet", "diamond_bayonet", "netherite_bayonet"));
	}

	/** The rounds. */
	public static final List<String> AMMO = List.of("light_round", "rifle_round", "buckshot_shell", "paper_cartridge", "dart", "microjet");
	/** The sound events the animations and the guns play (assets/jugcraft/sounds.json, written by tools/guns.py). */
	public static final List<String> SOUND_EVENTS = List.of("bolt", "bolt_pull", "bolt_release", "clank", "dry_fire",
			"gun_rustle", "insert", "jam", "lever", "metal", "pump", "pump_half", "rack", "reload_end", "reload_mag_in",
			"reload_mag_out", "shell_in", "slap");
	/** The rounds that leave a spent case, each with its particle jugcraft:&lt;round&gt;_casing (tools/guns.py CASINGS). */
	public static final List<String> CASING_AMMO = List.of("light_round", "rifle_round", "buckshot_shell", "dart", "microjet");
	/** Walking speed while aiming down the sights (vanilla's using an item is 0.2). */
	public static final float AIM_SPEED = 0.6F;

	public static final Map<String, GunItem> GUNS = new LinkedHashMap<>();
	public static final Map<String, Item> ROUNDS = new LinkedHashMap<>();
	public static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
	public static final Map<String, Item> ATTACHMENT_ITEMS = new LinkedHashMap<>();
	/** Each round's spent case, a particle the client throws from the gun (client/guns/GunEffects). */
	public static final Map<String, SimpleParticleType> CASINGS = new LinkedHashMap<>();
	/** The Laser Sight's fitted name (slice 9E). */
	public static final String LASER_SIGHT = "laser_sight";
	/**
	 * The Laser Sight's dot (slice 9E): a particle the client draws where a gun with a Laser Sight points
	 * (client/guns/GunLaser), shown whatever the particle setting.
	 */
	public static SimpleParticleType LASER_DOT;
	public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, Jugcraft.id("bullet"));
	/** The Stoker's flame: fire, so what fire spares it spares (slice 8C). */
	public static final ResourceKey<DamageType> FLAME_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Jugcraft.id("flame"));
	/** The energy weapons' beams and arcs (slice 8D): neither projectile nor fire, and they push nothing back. */
	public static final ResourceKey<DamageType> ZAP_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Jugcraft.id("zap"));
	/** Bleeding's damage (the darts-and-bleeding follow-up): through armour, and every tick of it counts. */
	public static final ResourceKey<DamageType> BLEED_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, Jugcraft.id("bleeding"));
	/** Bleeding, the mob effect some guns' hits give ({@link #BLEEDS}, {@link BleedingEffect}). */
	public static Holder<MobEffect> BLEEDING;
	/** A Microjet in flight, fired by a jet gun (the flying-microjets follow-up, {@link #JET}). */
	public static EntityType<Microjet> MICROJET;
	/** The energy weapons' ammunition (slice 8D): charge, filled at the Charging Station. */
	public static Item ENERGY_CELL;
	/** Rounds loaded in a gun. */
	public static DataComponentType<Integer> LOADED;
	/** The attachments fitted to a gun, oldest first; one a slot, so five at most. */
	public static DataComponentType<List<String>> FITTED;
	/**
	 * The grenade a grenade gun's magazine holds, by item id (slice 9G); absent for the frag Grenade, so a gun that has
	 * only ever held those carries nothing new.
	 */
	public static DataComponentType<String> LOADED_GRENADE;
	public static RecipeSerializer<GunAttachmentRecipe> ATTACHMENT_SERIALIZER;
	/** The Cell Rack (slice 10E): six cradles that charge the Energy Cells standing in them at once, from cables. */
	public static Block CELL_RACK;
	public static BlockEntityType<CellRackBlockEntity> CELL_RACK_ENTITY;
	public static RecipeSerializer<GunAttachmentRemovalRecipe> ATTACHMENT_REMOVAL_SERIALIZER;

	private JugcraftGuns() {
	}

	public static void register() {
		LOADED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("loaded_rounds"),
				DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 64)).networkSynchronized(ByteBufCodecs.VAR_INT)
						.build());
		FITTED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("attachments"),
				DataComponentType.<List<String>>builder().persistent(Codec.STRING.listOf(0, 5))
						.networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(5))).build());
		LOADED_GRENADE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Jugcraft.id("loaded_grenade"),
				DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
		ATTACHMENT_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Jugcraft.id("gun_attachment"),
				GunAttachmentRecipe.SERIALIZER);
		ATTACHMENT_REMOVAL_SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Jugcraft.id("gun_attachment_removal"),
				GunAttachmentRemovalRecipe.SERIALIZER);
		for (String event : SOUND_EVENTS) {
			sound("guns." + event);
		}
		for (String gun : SPECS.keySet()) {
			sound("guns." + gun + ".fire");
		}
		for (String round : AMMO) {
			ROUNDS.put(round, JugcraftRegistry.item(round, AmmoItem::new));
		}
		ENERGY_CELL = JugcraftRegistry.item("energy_cell", properties -> new EnergyCellItem(properties.stacksTo(1)
				.rarity(Rarity.UNCOMMON).component(JugcraftTools.ENERGY, 0L)));
		ResourceKey<Block> rackKey = ResourceKey.create(Registries.BLOCK, Jugcraft.id("cell_rack"));
		CELL_RACK = Registry.register(BuiltInRegistries.BLOCK, rackKey, new CellRackBlock(BlockBehaviour.Properties
				.ofFullCopy(Blocks.IRON_BLOCK).strength(3.0F).sound(SoundType.METAL).noOcclusion()
				.lightLevel(state -> state.getValue(CellRackBlock.LIT) ? 5 : 0).setId(rackKey)));
		ResourceKey<Item> rackItem = ResourceKey.create(Registries.ITEM, Jugcraft.id("cell_rack"));
		Registry.register(BuiltInRegistries.ITEM, rackItem,
				new BlockItem(CELL_RACK, new Item.Properties().setId(rackItem).useBlockDescriptionPrefix()));
		CELL_RACK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Jugcraft.id("cell_rack"),
				FabricBlockEntityTypeBuilder.create(CellRackBlockEntity::new, CELL_RACK).build());
		// Cables reach the rack from any side.
		EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
				entity instanceof CellRackBlockEntity rack ? rack.energy : null, CELL_RACK);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(CELL_RACK));
		for (String round : CASING_AMMO) {
			CASINGS.put(round, Registry.register(BuiltInRegistries.PARTICLE_TYPE, Jugcraft.id(round + "_casing"),
					FabricParticleTypes.simple()));
		}
		LASER_DOT = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Jugcraft.id("laser_dot"), FabricParticleTypes.simple(true));
		BLEEDING = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Jugcraft.id("bleeding"), new BleedingEffect());
		ResourceKey<EntityType<?>> jetKey = ResourceKey.create(Registries.ENTITY_TYPE, Jugcraft.id("microjet"));
		MICROJET = Registry.register(BuiltInRegistries.ENTITY_TYPE, jetKey, EntityType.Builder.<Microjet>of(Microjet::new,
				MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(2).build(jetKey));
		SPECS.forEach((name, spec) -> registerGun(name, name, name, spec));
		for (String finish : List.of("midnight", "smoke_ash", "striped_walnut", "silver_charcoal")) {
			String model = finish.equals("midnight") ? "slung_field_rifle" : "field_rifle";
			registerGun(finish + "_field_rifle", "drover_rifle", model, SPECS.get("drover_rifle"));
		}
		edition("burgundy_brigadier", "warden_pistol");
		edition("silvercrest_revolver", "goshawk_revolver");
		edition("graphite_survey_rifle", "longhorn_rifle");
		edition("duneshade_shotgun", "impetus_shotgun");
		edition("mirrorback_revolver", "sapper_revolver");
		edition("satinwood_revolver", "marshal_revolver");
		ATTACHMENTS.keySet().forEach(name -> ATTACHMENT_ITEMS.put(name, JugcraftRegistry.item(name,
				properties -> new AttachmentItem(name, properties.stacksTo(16)))));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			GUNS.values().forEach(output::accept);
			ROUNDS.values().forEach(output::accept);
			// A cell full, as the creative tab gives the powered tools.
			ItemStack cell = new ItemStack(ENERGY_CELL);
			Chargeable.setEnergy(cell, Chargeable.capacity(cell));
			output.accept(cell);
			ATTACHMENT_ITEMS.values().forEach(output::accept);
		});
		GunShots.register();
	}

	private static void edition(String id, String donor) {
		registerGun(id, donor, id, SPECS.get(donor));
	}

	private static void registerGun(String id, String profile, String model, GunSpec spec) {
		GunItem item = (GunItem) JugcraftRegistry.item(id, properties -> new GunItem(profile, spec, model,
				carried(profile, properties.stacksTo(1).rarity(Rarity.UNCOMMON).component(LOADED, 0)
						.component(DataComponents.USE_EFFECTS, new UseEffects(false, true, AIM_SPEED)))));
		GUNS.put(id, item);
	}

	/** The sound event guns.&lt;name&gt; or guns.&lt;gun&gt;.fire. */
	public static SoundEvent sound(String path) {
		SoundEvent known = SOUNDS.get(path);
		if (known != null) {
			return known;
		}
		Identifier id = Jugcraft.id(path);
		SoundEvent event = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
		SOUNDS.put(path, event);
		return event;
	}

	/**
	 * The round a gun fires: one of the rounds here, or another item (slice 8C: the field chemistry branch's Grenade,
	 * jugcraft:grenade, and blaze powder), named by its path in this mod or by its full id.
	 */
	public static Item ammo(GunSpec spec) {
		Item round = ROUNDS.get(spec.ammo());
		if (round != null) {
			return round;
		}
		return BuiltInRegistries.ITEM.getValue(spec.ammo().contains(":") ? Identifier.parse(spec.ammo()) : Jugcraft.id(spec.ammo()));
	}

	/** Whether this gun's rounds are grenades, of any kind (slice 9G: the Trench Lobber). */
	public static boolean takesGrenades(GunSpec spec) {
		return ammo(spec) instanceof GrenadeItem;
	}

	/**
	 * The round in this gun's magazine. A grenade gun's is the grenade it was last loaded with (slice 9G): the frag
	 * Grenade if it has never held another, or if the one it held is no longer known. Any other gun's is its ammunition.
	 */
	public static Item loadedAmmo(ItemStack stack, GunSpec spec) {
		Item ammo = ammo(spec);
		String kind = stack.get(LOADED_GRENADE);
		if (kind == null || !(ammo instanceof GrenadeItem)) {
			return ammo;
		}
		Identifier id = Identifier.tryParse(kind);
		Item grenade = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
		return grenade instanceof GrenadeItem ? grenade : ammo;
	}

	/** Records the grenade a grenade gun's magazine now holds (slice 9G); the frag Grenade is recorded as none. */
	public static void setLoadedAmmo(ItemStack stack, GunSpec spec, Item round) {
		if (round == ammo(spec)) {
			stack.remove(LOADED_GRENADE);
		} else {
			stack.set(LOADED_GRENADE, BuiltInRegistries.ITEM.getKey(round).toString());
		}
	}

	/** Rounds one item of the gun's ammunition loads ({@link #PER_ITEM}). */
	public static int perItem(GunSpec spec) {
		return PER_ITEM.getOrDefault(spec.ammo(), 1);
	}

	/** What the gun fires: "bullet", or another of {@link #SHOTS}' kinds. */
	public static String shot(GunItem gun) {
		return SHOTS.getOrDefault(gun.name(), "bullet");
	}

	/** Blocks a tick this rocket gun's rockets fly (slice 10A, {@link #ROCKET_SPEED}); 0 for any other gun. */
	public static float rocketSpeed(GunItem gun) {
		return ROCKET_SPEED.getOrDefault(gun.name(), 0.0F);
	}

	/** Blocks a tick this jet gun's Microjets fly (the flying-microjets follow-up, {@link #JET_SPEED}); 0 for any other gun. */
	public static float jetSpeed(GunItem gun) {
		return JET_SPEED.getOrDefault(gun.name(), 0.0F);
	}

	/** The share of its holder's speed this gun leaves them, held in the main hand ({@link #CARRY_SPEED}); 1 for most. */
	public static float carrySpeed(GunItem gun) {
		return CARRY_SPEED.getOrDefault(gun.name(), 1.0F);
	}

	/**
	 * A heavy gun's properties with its slowing modifier ({@link #CARRY_SPEED}, {@link #WEIGHT}): movement speed, multiplied
	 * in last by the share it keeps, while it is in the main hand. Any other gun's are as they were.
	 */
	private static Item.Properties carried(String name, Item.Properties properties) {
		Float share = CARRY_SPEED.get(name);
		if (share == null) {
			return properties;
		}
		return properties.attributes(ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED,
				new AttributeModifier(WEIGHT, share - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.MAINHAND)
				.build());
	}

	/** Ticks this gun's barrels spin up before it fires; 0 for a gun without ({@link #SPIN_UP}). */
	public static int spinUp(GunItem gun) {
		return SPIN_UP.getOrDefault(gun.name(), 0);
	}

	/** Whether this gun's bullets set what they hurt alight (slice 11A, {@link #INCENDIARY}). */
	public static boolean ignites(GunItem gun) {
		return INCENDIARY.contains(gun.name());
	}

	/** Whether this gun's bullets may make what they hurt float (slice 12A, {@link #LEVITATING}). */
	public static boolean levitates(GunItem gun) {
		return LEVITATING.contains(gun.name());
	}

	/** How much further this gun's bullets knock back what they hurt ({@link #KNOCKBACK}); 0 for most. */
	public static float knockback(GunItem gun) {
		return KNOCKBACK.getOrDefault(gun.name(), 0.0F);
	}

	/**
	 * How many points of armour this gun's bullets (or, slice 15E, its beam; the older guns follow-up, its arc) pass through
	 * ({@link #PIERCING}); 0 for many.
	 */
	public static float piercing(GunItem gun) {
		return PIERCING.getOrDefault(gun.name(), 0.0F);
	}

	/** How hard this gun's shot pushes its shooter back, in blocks a tick (the recoil-push follow-up, {@link #KICK}); 0 for most. */
	public static float kick(GunItem gun) {
		return KICK.getOrDefault(gun.name(), 0.0F);
	}

	/** This gun's chance a hit to make a creature bleed, and for how long ({@link #BLEEDS}); null for most. */
	public static @Nullable Bleed bleed(GunItem gun) {
		return BLEEDS.get(gun.name());
	}

	/** The vanilla effect this gun's hits may give ({@link #HIT_EFFECTS}); null for most. */
	public static @Nullable HitEffect hitEffect(GunItem gun) {
		return HIT_EFFECTS.get(gun.name());
	}

	/** The burst this gun fires to a pull (slice 15D, {@link #BURSTS}); null for a gun that fires one shot a pull. */
	public static @Nullable Burst burst(GunItem gun) {
		return BURSTS.get(gun.name());
	}

	/** How this gun's beam mines (the beam-mining follow-up, {@link #MINING}); null for a gun whose shot cuts no block. */
	public static @Nullable Mining mining(GunItem gun) {
		return MINING.get(gun.name());
	}

	/** Rounds this gun loads at each shell's time (slice 15E, {@link #LOAD_STEPS}); 1 for most. */
	public static int loadStep(GunItem gun) {
		return LOAD_STEPS.getOrDefault(gun.name(), 1);
	}

	/** JE a round of this energy weapon draws from Energy Cells (slice 8D, {@link #CHARGE}); 0 for a gun that loads rounds. */
	public static int charge(GunItem gun) {
		return CHARGE.getOrDefault(gun.name(), 0);
	}
}
