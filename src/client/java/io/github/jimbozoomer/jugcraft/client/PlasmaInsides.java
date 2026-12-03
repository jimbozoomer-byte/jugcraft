package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.io.Reader;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.boss.wither.WitherBoss;

/**
 * What a creature is made of inside, where a plasma wound has taken a chunk out of it (Justin, 3 December 2026: "it shows
 * a tube in there, and I don't want that. It should look like there's an actual chunk out of it, no matter what angle it
 * comes from ... I want to be able to apply to any mob"; he chose the inside coloured like what the mob is made of, "meat
 * red for animals, straw for the scarecrow, bone-white for skeletons").
 *
 * <p>Every wound's inner walls are coloured here, for any mob however it's drawn (PlasmaWoundsClient's model parts,
 * PlasmaWoundsMesh's other models, and the pieces that come off: PlasmaWoundsDebris): its material's own colour with its
 * grain (meat's marbling, straw's fibres, bone's pores ...), charred to black at the mouths and glowing orange there while
 * fresh, lit by the world like the rest of the mob (no longer a flat dark tube drawn full bright).
 *
 * <p>What each mob is made of: by its kind (skeletons bone, zombies rotten flesh, golems iron or snow, blazes embers,
 * slimes jelly, creepers plant), else meat; and any mob can be given a material in
 * {@code assets/<namespace>/plasma_insides.json} (another mod's mobs too: every namespace's file is read), as
 * {@code "entities": {"mod:mob": "straw"}} or {@code {"kind": "meat", "colour": "#7a1e1a"}}.
 */
public final class PlasmaInsides {
	/** The kinds of inside, each with its own grain. */
	public enum Kind {
		MEAT(0.60F, 0.15F, 0.13F), ROT(0.40F, 0.27F, 0.19F), BONE(0.86F, 0.82F, 0.72F), STRAW(0.82F, 0.66F, 0.29F),
		WOOD(0.56F, 0.38F, 0.20F), METAL(0.56F, 0.56F, 0.58F), STONE(0.47F, 0.46F, 0.45F), SNOW(0.92F, 0.95F, 0.98F),
		EMBER(0.95F, 0.45F, 0.10F), JELLY(0.46F, 0.76F, 0.36F), PLANT(0.31F, 0.55F, 0.22F);

		final float r, g, b;

		Kind(float r, float g, float b) {
			this.r = r;
			this.g = g;
			this.b = b;
		}
	}

	/** A creature's inside: its kind (its grain) and its colour. */
	public record Material(Kind kind, float r, float g, float b) {
		static Material of(Kind k) {
			return new Material(k, k.r, k.g, k.b);
		}
	}

	public static final Material MEAT = Material.of(Kind.MEAT);
	private static final Identifier FILE = Jugcraft.id("plasma_insides.json");
	private static Map<String, Material> byEntity;

	private PlasmaInsides() {
	}

	/** What {@code e} is made of inside. */
	public static Material of(Entity e) {
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		Material m = table().get(id);
		if (m != null) {
			return m;
		}
		if (e instanceof AbstractSkeleton || e instanceof WitherBoss) {
			return Material.of(Kind.BONE);
		}
		if (e instanceof Zombie) {
			return Material.of(Kind.ROT);
		}
		if (e instanceof IronGolem) {
			return Material.of(Kind.METAL);
		}
		if (e instanceof SnowGolem) {
			return Material.of(Kind.SNOW);
		}
		if (e instanceof Blaze || e instanceof MagmaCube) {
			return Material.of(Kind.EMBER);
		}
		if (e instanceof Slime) {
			return Material.of(Kind.JELLY);
		}
		if (e instanceof Creeper) {
			return Material.of(Kind.PLANT);
		}
		return MEAT;
	}

	/** Every namespace's {@code plasma_insides.json}, read once (the mobs given a material by name). */
	private static synchronized Map<String, Material> table() {
		if (byEntity != null) {
			return byEntity;
		}
		Map<String, Material> map = new HashMap<>();
		try {
			var manager = Minecraft.getInstance().getResourceManager();
			for (String ns : manager.getNamespaces()) {
				Identifier at = Identifier.fromNamespaceAndPath(ns, FILE.getPath());
				for (var resource : manager.getResourceStack(at)) {
					try (Reader reader = resource.openAsReader()) {
						JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
						if (!root.has("entities")) {
							continue;
						}
						for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("entities").entrySet()) {
							Material m = parse(e.getValue());
							if (m != null) {
								map.put(e.getKey(), m);
							}
						}
					} catch (RuntimeException | java.io.IOException ex) {
						Jugcraft.LOGGER.warn("Plasma insides: couldn't read {} from {}: {}", at, resource.sourcePackId(), ex.toString());
					}
				}
			}
		} catch (RuntimeException ex) {
			Jugcraft.LOGGER.warn("Plasma insides: couldn't read the tables: {}", ex.toString());
		}
		byEntity = map;
		return map;
	}

	private static Material parse(JsonElement e) {
		if (e.isJsonPrimitive()) {
			return Material.of(Kind.valueOf(e.getAsString().toUpperCase(Locale.ROOT)));
		}
		JsonObject o = e.getAsJsonObject();
		Kind k = o.has("kind") ? Kind.valueOf(o.get("kind").getAsString().toUpperCase(Locale.ROOT)) : Kind.MEAT;
		if (!o.has("colour")) {
			return Material.of(k);
		}
		int rgb = Integer.parseInt(o.get("colour").getAsString().replace("#", ""), 16);
		return new Material(k, (rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
	}

	/**
	 * The colour of a wound's inner wall at a point (x, y, z in pixels, the part's or the mob's own frame, so the grain
	 * stays put on it as it moves): its material and grain; charred towards the mouth ({@code hot} 1 at the surface, 0
	 * deep in), orange-hot there while fresh ({@code heat}), and the whole of it a little cooked while it still smoulders
	 * ({@code ember}).
	 */
	public static int wall(Material m, float hot, float heat, float ember, float x, float y, float z, int seed) {
		float grain = grain(m.kind(), x, y, z, seed);
		float r = m.r() * grain, g = m.g() * grain, b = m.b() * grain;
		if (m.kind() == Kind.MEAT && grain > 1.06F) {
			// the fat in the marbling: paler, pinker
			float fat = Mth.clamp((grain - 1.06F) * 6, 0, 1);
			r += (0.86F - r) * fat * 0.6F;
			g += (0.62F - g) * fat * 0.6F;
			b += (0.55F - b) * fat * 0.6F;
		}
		// ({@code hot} is how near the skin: 1 at it, about 0.56 half a pixel in, 0 past a pixel and a half. In a graze or a
		// thin limb all of the wound lies near the skin, so the char is only a thin lip, and what it's made of shows below it.)
		// cooked through a little, more in the pixel under the skin, while it smoulders: browner, darker
		float cook = 0.12F * ember + 0.30F * smooth(0.2F, 0.7F, hot);
		r *= 1 - cook * 0.45F;
		g *= 1 - cook * 0.7F;
		b *= 1 - cook * 0.75F;
		// charred black in a thin lip at the skin, ragged with the grain
		float sear = 0.9F * smooth(0.70F, 0.92F, hot + (grain - 1) * 0.5F);
		r += (0.07F - r) * sear;
		g += (0.05F - g) * sear;
		b += (0.04F - b) * sear;
		// orange-hot at the very lip while it's fresh
		float glow = smooth(0.55F, 1F, hot);
		glow = glow * glow * heat;
		r += 0.75F * glow;
		g += 0.30F * glow;
		b += 0.05F * glow;
		return PlasmaWoundsClient.argbOf(Mth.clamp(r, 0, 1), Mth.clamp(g, 0, 1), Mth.clamp(b, 0, 1));
	}

	private static float smooth(float from, float to, float x) {
		float t = Mth.clamp((x - from) / (to - from), 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** The wall's glow (drawn bright over it): only at the lip, only while hot or smouldering; none deeper in. */
	public static int glow(float hot, float heat, float ember) {
		float g = 0.65F * smooth(0.7F, 1F, hot);
		return PlasmaWoundsClient.argbOf(0.9F * g * heat + 0.4F * (1 - heat) * ember * g, 0.38F * g * heat + 0.06F * (1 - heat) * ember * g, 0.07F * g * heat);
	}

	/**
	 * A glow's colour as it's drawn over a wound with the "eyes" render type, which in 26.3 blends by alpha (TRANSLUCENT),
	 * not by adding light: so its strength goes into its alpha (its colour at full brightness), and a faint or cold glow is
	 * as good as clear instead of painting the wound black (3 December 2026: every wound's glow had alpha 255, so where it
	 * was dark, deep in or cooled, it covered the walls in black: the "tube" Justin saw).
	 */
	public static int glowing(int argb) {
		int r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
		int m = Math.max(r, Math.max(g, b));
		if (m <= 2) {
			return 0;
		}
		int a = Math.min(255, Math.round(m * 1.4F));
		return a << 24 | Math.min(255, r * 255 / m) << 16 | Math.min(255, g * 255 / m) << 8 | Math.min(255, b * 255 / m);
	}

	/** One tile of a wall: its corners, and how much each of the wall piece's corners counts at its middle. */
	public interface Tiles {
		void tile(float[][] pts, float[] weights);
	}

	/** The most tiles one wall piece is cut into either way (a long strip is cut coarser rather than into hundreds). */
	static final int MOST = 24;

	/**
	 * A convex wall piece cut into tiles about {@code cell} across (in its own units), each to be drawn in one colour, the
	 * colour at its middle: so a wound's inside is drawn in little flat squares like the mob's own texture, its grain and
	 * char in pixels (Justin: "an actual chunk out of it"), not a smooth shaded tube. A four-cornered piece in a grid; any
	 * other in triangles from its middle.
	 */
	public static void tiles(float[][] poly, float cell, Tiles out) {
		int k = poly.length;
		if (k == 4) {
			int ns = Mth.clamp((int) Math.ceil(Math.max(dist(poly[0], poly[1]), dist(poly[3], poly[2])) / cell), 1, MOST);
			int nt = Mth.clamp((int) Math.ceil(Math.max(dist(poly[0], poly[3]), dist(poly[1], poly[2])) / cell), 1, MOST);
			for (int i = 0; i < ns; i++) {
				for (int j = 0; j < nt; j++) {
					float s0 = (float) i / ns, s1 = (float) (i + 1) / ns, t0 = (float) j / nt, t1 = (float) (j + 1) / nt;
					float sm = (s0 + s1) / 2, tm = (t0 + t1) / 2;
					out.tile(new float[][] {bilinear(poly, s0, t0), bilinear(poly, s1, t0), bilinear(poly, s1, t1), bilinear(poly, s0, t1)},
							new float[] {(1 - sm) * (1 - tm), sm * (1 - tm), sm * tm, (1 - sm) * tm});
				}
			}
			return;
		}
		if (k < 3) {
			return;
		}
		float[] c = new float[3];
		for (float[] p : poly) {
			c[0] += p[0] / k;
			c[1] += p[1] / k;
			c[2] += p[2] / k;
		}
		for (int e = 0; e < k; e++) {
			float[] a = poly[e], b = poly[(e + 1) % k];
			int n = Mth.clamp((int) Math.ceil(Math.max(Math.max(dist(c, a), dist(c, b)), dist(a, b)) / cell), 1, MOST / 2);
			// the triangle (c, a, b) in n rows of little triangles
			for (int i = 0; i < n; i++) {
				for (int j = 0; j < n - i; j++) {
					emitTri(out, c, a, b, k, e, n, i, j, i + 1, j, i, j + 1);
					if (j < n - i - 1) {
						emitTri(out, c, a, b, k, e, n, i + 1, j, i + 1, j + 1, i, j + 1);
					}
				}
			}
		}
	}

	/** A little triangle of (c, a, b) at grid points (i, j) for a's and b's shares out of n: corner e is a, e + 1 is b. */
	private static void emitTri(Tiles out, float[] c, float[] a, float[] b, int k, int e, int n, int i0, int j0, int i1, int j1, int i2, int j2) {
		float[][] pts = {bary(c, a, b, (float) i0 / n, (float) j0 / n), bary(c, a, b, (float) i1 / n, (float) j1 / n),
				bary(c, a, b, (float) i2 / n, (float) j2 / n)};
		float wa = (i0 + i1 + i2) / (3F * n), wb = (j0 + j1 + j2) / (3F * n), wc = 1 - wa - wb;
		float[] w = new float[k];
		for (int q = 0; q < k; q++) {
			w[q] = wc / k;
		}
		w[e] += wa;
		w[(e + 1) % k] += wb;
		out.tile(pts, w);
	}

	private static float[] bary(float[] c, float[] a, float[] b, float wa, float wb) {
		float wc = 1 - wa - wb;
		return new float[] {c[0] * wc + a[0] * wa + b[0] * wb, c[1] * wc + a[1] * wa + b[1] * wb, c[2] * wc + a[2] * wa + b[2] * wb};
	}

	private static float[] bilinear(float[][] q, float s, float t) {
		float w0 = (1 - s) * (1 - t), w1 = s * (1 - t), w2 = s * t, w3 = (1 - s) * t;
		return new float[] {q[0][0] * w0 + q[1][0] * w1 + q[2][0] * w2 + q[3][0] * w3, q[0][1] * w0 + q[1][1] * w1 + q[2][1] * w2 + q[3][1] * w3,
				q[0][2] * w0 + q[1][2] * w1 + q[2][2] * w2 + q[3][2] * w3};
	}

	private static float dist(float[] a, float[] b) {
		float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
		return Mth.sqrt(x * x + y * y + z * z);
	}

	/** How light or dark the material is at a point (around 1): its grain. */
	static float grain(Kind k, float x, float y, float z, int seed) {
		switch (k) {
			case MEAT, ROT -> {
				// marbling: wavy streaks of fat through the muscle, and its fibre
				float s = Mth.sin(x * 1.3F + Mth.sin(y * 0.9F + z * 0.4F) * 2.2F + z * 0.7F + seed * 0.01F);
				float fibre = hash(Math.round(x * 2), Math.round(y * 0.5F), Math.round(z * 2), seed);
				return 0.78F + 0.26F * fibre + (s > 0.72F ? (s - 0.72F) * 1.4F : 0);
			}
			case STRAW, WOOD, PLANT -> {
				// fibres running up the body: thin light and dark strands
				float strand = hash(Math.round(x * 3), 0, Math.round(z * 3), seed);
				float knot = hash(Math.round(x), Math.round(y * 0.4F), Math.round(z), seed + 7);
				return 0.62F + 0.56F * strand - (knot > 0.9F ? 0.3F : 0);
			}
			case BONE -> {
				// spongy: pale with dark pores
				float pore = hash(Math.round(x * 2), Math.round(y * 2), Math.round(z * 2), seed);
				return pore > 0.82F ? 0.62F : 0.92F + 0.1F * pore;
			}
			case METAL -> {
				return 0.9F + 0.15F * hash(Math.round(x), Math.round(y * 4), Math.round(z), seed);
			}
			default -> {
				return 0.88F + 0.16F * hash(Math.round(x * 1.5F), Math.round(y * 1.5F), Math.round(z * 1.5F), seed);
			}
		}
	}

	private static float hash(int i, int j, int k, int seed) {
		int h = i * 73856093 ^ j * 19349663 ^ k * 83492791 ^ seed * 668265263;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0xFFFF) / 65535F;
	}
}
