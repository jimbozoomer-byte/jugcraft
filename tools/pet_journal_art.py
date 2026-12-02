"""Paint the Companion Journal's pine clearing and cast-brass wolf seal at GUI scale."""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

DEST = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft/textures/gui/pet_journal"
DEST.mkdir(parents=True, exist_ok=True)
rng = random.Random(1809)


def mix(a, b, amount):
    return tuple(round(x + (y - x) * amount) for x, y in zip(a, b))


def clearing():
    width, height = 320, 144
    image = Image.new("RGB", (width, height))
    pixels = image.load()
    for y in range(height):
        for x in range(width):
            light = math.exp(-((x - 100) / 100) ** 2 - ((y - 86) / 67) ** 2)
            shade = mix((30, 33, 36), (127, 132, 109), light)
            grain = rng.choice((-2, -1, 0, 0, 1, 2))
            pixels[x, y] = tuple(v + grain for v in shade)
    pen = ImageDraw.Draw(image)
    for layer, (base, ink) in enumerate(((85, (83, 91, 81)), (95, (65, 78, 72)), (110, (47, 61, 58)))):
        ridge = []
        for x in range(-4, width + 5, 4):
            y = base + 5 * math.sin(x / 35 + layer * 1.6) + 5 * math.sin(x / 17 - layer)
            ridge.append((x, round(y)))
        pen.polygon([(-4, height), *ridge, (width + 4, height)], fill=ink)
        for x, y in ridge[::2]:
            ht = rng.randrange(6, 11) + 4 * layer + int(abs(x - 100) / 35)
            for k in range(3):
                tip = y - ht + k * ht / 4
                radius = ht * (.10 + .04 * k)
                pen.polygon([(x, tip), (x - radius, tip + ht * .48), (x + radius, tip + ht * .48)], fill=ink)
    for y in range(112, height):
        t = (y - 112) / 31
        pen.line((0, y, width, y), fill=mix((61, 68, 59), (32, 37, 36), t))
    for i in range(210):
        x, y = rng.randrange(width), rng.randrange(114, height)
        pen.line((x, y, x + rng.randrange(1, 5), y), fill=rng.choice(('#40463c', '#373f39', '#4a4e42')))
    for bounds, color in [((37, 115, 185, 135), '#292d2c'), ((40, 112, 182, 131), '#4a4941'),
                          ((40, 110, 182, 127), '#8a8775'), ((43, 110, 179, 125), '#747968')]:
        pen.ellipse(bounds, fill=color)
    image.save(DEST / "clearing.png", optimize=True)


def seal():
    im = Image.new("RGBA", (36, 36))
    p = ImageDraw.Draw(im)
    for border, color in enumerate(('#1b1715', '#b09b70', '#e2c58d', '#584738', '#958366', '#2c3534')):
        p.ellipse((border,border,35-border,35-border), fill=color)
    p.ellipse((6,6,29,29),fill='#4d5549')
    # Two pointed ears, cheek ruffs and a tapered muzzle engraved into the brass.
    p.polygon([(7,7),(15,12),(21,12),(29,7),(27,18),(29,22),(24,24),(20,29),(17,31),
               (12,26),(8,24),(10,21)],fill='#312c29')
    p.polygon([(8,8),(16,14),(21,13),(28,8),(25,18),(28,21),(22,24),(18,29),
               (13,24),(9,22),(12,18)],fill='#c6ad7c')
    p.polygon([(10,10),(15,14),(11,16)],fill='#755e48')
    p.polygon([(26,10),(22,14),(25,15)],fill='#755e48')
    p.polygon([(13,15),(17,17),(19,16),(23,15),(22,19),(19,22),(18,26),(16,22),(12,19)],fill='#e7d7b4')
    p.line((11,17,15,18),fill='#3a3833',width=2)
    p.line((21,18,25,16),fill='#3a3833',width=2)
    p.polygon([(15,22),(20,22),(18,25)],fill='#34312e')
    im.save(DEST / "seal.png", optimize=True)


if __name__ == "__main__":
    clearing()
    seal()
