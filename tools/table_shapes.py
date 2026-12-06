"""Unrotated food shapes. Coordinates run west, north, east, south, bottom, top."""

from menu_kitchen import box


def b(mat, x, z, X, Z, lo, hi, *, solid=False):
    # Narrow details and exposed lower surfaces use their own pigment on top.
    assert x < X and z < Z and lo < hi, (mat, x, z, X, Z, lo, hi)
    return box(mat, x, z, X, Z, lo, hi, **({"top": "band"} if solid or min(X - x, Z - z) < 0.95 else {}))


def oval(mat, x, z, X, Z, lo, hi, cut=1, *, solid=False):
    return [
        b(mat, x + cut, z, X - cut, Z, lo, hi, solid=solid),
        b(mat, x, z + cut, x + cut, Z - cut, lo, hi, solid=solid),
        b(mat, X - cut, z + cut, X, Z - cut, lo, hi, solid=solid),
    ]


def disc(mat, x, z, r, lo, hi, cut=None, *, solid=False):
    return oval(mat, x - r, z - r, x + r, z + r, lo, hi, cut if cut is not None else r * 0.4, solid=solid)


def bead(mat, x, z, y, w=1, h=0.68):
    return b(mat, x - w / 2, z - w / 2, x + w / 2, z + w / 2, y, y + h, solid=True)
