"""Dress uniform on living town joints, with separate tailoring for folded villager arms."""
from festival_mesh import Mesh, rgb
from nutcracker_golem import PAINT


def tunic(face, u, v, w, h):
    if face == "top":
        return rgb("dc3941")
    if face == "bottom":
        return rgb("66172d")
    edge = min(u, w - 1 - u)
    if v == 0:
        return rgb("edbc53" if edge < 2 else "16213b")
    if face == "front":
        if edge == 0:
            return rgb("92132c")
        if edge == 3:
            return rgb("a6192c")
        if v in (2, 4, 6):
            return rgb("ffdc79")
        if edge == 1 and v in (3, 5, 7):
            return rgb("951832")
    if face == "back":
        if v == 1 or (edge == 1 and v > 1):
            return rgb("971932")
        if edge == 2 and v > 8:
            return rgb("edaa36")
    return rgb(("b61b34" if v > 8 else "d82735") if edge else "95152a")


def shako(m, name, top):
    m.part(name, (0, top, 0))
    b = m.add
    b("black", -4.5, -6, -4.5, 9, 6, 9)
    b("brass", -5, -6.2, -5, 10, 1, 10)
    b("navy", -4.5, -6.4, -4.5, 9, 1, 9)
    b("braid", -5, -1, -5, 10, 1, 10)
    b("boot", -4.5, -.1, -6, 9, 1, 3)
    # Cockade and a two-tone feather curling toward the wearer's left.
    b("brass", -1.5, -4.65, -4.65, 3, 3, 1)
    b("holly", -.5, -3.65, -4.85, 1, 1, 1)
    b("brass", -.5, -7.6, -4.5, 1, 2, 1)
    b("wine", -1, -10, -4.45, 2, 3, 2)
    b("scarlet", -.35, -11.2, -4.58, 2, 3, 2)
    b("white", .65, -11.9, -4.5, 1, 1, 1)
    for side in (-1, 1):
        for j in range(3):
            b("braid", side*(2+j)-.5, -2.1-j*.48, -4.62, 1, 1, 1)


def chest(m, village):
    m.part("coat")
    b = m.add
    z = 4 if village else 2
    width = 10 if village else 8
    b(tunic, -width/2, 0, -z, width, 12, 2*z)
    b("boot", -width/2-.5, 8, -z-.5, width+1, 2, 2*z+1)
    b("brass", -1.5, 8, -z-.68, 3, 2, 1)
    b("boot", -.5, 8.5, -z-.79, 1, 1, 1)
    for side in (-1, 1):
        for y in (1.95, 3.95, 5.95):
            b("brass", side*2.5-.5, y, -z-.15, 1, 1, 1)
        b("brass", side*2-.5, 10.5, z-.83, 1, 1, 1)
    if village:
        b("wine", -5, 12, -4, 10, 7, 8)
        b("braid", -5, 18, -4.06, 10, 1, 8)
        # Folded arms over the robe, with the hands meeting at the front.
        for side in (-1, 1):
            b("scarlet", side*6-2.5, 2, -5, 5, 6, 8)
            b("brass", side*6-2.5, 1, -3, 5, 1, 6)
            b("wine", side*6-2.5, 5, -8, 5, 4, 4)
            b("navy", side*3-1, 5, -8.1, 2, 4, 4)
        b("white", -2, 5, -8.2, 4, 4, 4)


def limb(m, side):
    name = "left" if side > 0 else "right"
    m.part(name + "_arm")
    b = m.add
    x = side - 2
    b("scarlet", x, -2, -2, 4, 8, 4)
    b("navy", x, 5.1, -2.03, 4, 3, 4)
    b("brass", x, 6.95, -2.08, 4, 1, 4)
    b("white", x, 8, -2, 4, 2, 4)
    b("brass", x-.5, -2.5, -2.5, 5, 1, 5)
    for z in (-2, 0, 2):
        b("braid", side*3-.5, -1.55, z-.5, 1, 2, 1)
    m.part(name + "_leg")
    b("navy", -2, 0, -2, 4, 12, 4)
    b("braid", side*1.55-.5, 0, -.5, 1, 6, 1)
    b("boot", -2, 6, -2.03, 4, 6, 4)
    b("brass", -2, 6, -2.08, 4, 1, 4)
    b("boot", -2, 10, -3, 4, 2, 2)


def build():
    for village in (False, True):
        m = Mesh(PAINT, size=256)
        shako(m, "hat", -9 if village else -7.75)
        chest(m, village)
        if not village:
            for side in (-1, 1):
                limb(m, side)
        m.save("parade_villager" if village else "parade_resident")


if __name__ == "__main__":
    build()
