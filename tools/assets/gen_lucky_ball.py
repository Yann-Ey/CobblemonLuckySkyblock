#!/usr/bin/env python3
"""Génère le modèle et les textures de la Poké Ball vivante (4 paliers).

La Ball est une boule de cubes d'un pixel (16 x 16 x 16). Seules les faces visibles sont gardées, puis regroupées
en grands rectangles. Les couleurs vont dans une texture de 256 x 256 : une case de 16 x 16 par direction et par
tranche, ce qui permet de colorer chaque petit cube séparément.

Usage : python3 tools/assets/gen_lucky_ball.py   (demande numpy et Pillow)
"""
import json
import pathlib

import numpy as np
from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/assets/cobblemonluckyskyblock"
N = 16
C = 7.5  # centre de la boule
RADIUS = 8.35
BLACK, WHITE = "24242a", "f7f7f7"
TIERS = {"poke": "d8322b", "great": "2f6fd0", "ultra": "33343c", "master": "7b35b8"}


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)])


def color(tier, x, y, z):
    dx, dy = x - C, y - C
    if z > C:  # bouton, devant (sud)
        r = max(abs(dx), abs(dy))
        if r <= 1.5:
            return WHITE if r <= 0.5 else "c9ccd6"
        if r <= 2.5 and not (abs(dx) == 2.5 and abs(dy) == 2.5):
            return BLACK
    if y in (7, 8):
        return BLACK
    if y < 7:
        return "e9e9ec" if y > 3 else "cfd0d8"
    if tier == "great" and 3.5 <= abs(dx) <= 5.5:
        return "d8322b"
    if tier == "ultra" and (3 <= abs(dx) <= 4.6 or (y == 12 and abs(dx) < 3)):
        return "f2c230"
    if tier == "master":
        # le « M », sur quatre pixels de haut au-dessus du bouton
        if z > C and (abs(dx) == 2.5 and 11 <= y <= 14 or abs(dx) == 1.5 and y == 13 or abs(dx) == 0.5 and y == 12):
            return "ffffff"
        if (abs(dx) - 5.5) ** 2 + (y - 11.5) ** 2 < 4.6:
            return "ec5fa8"
    return TIERS[tier]


solid = np.array([[[(x - C) ** 2 + (y - C) ** 2 + (z - C) ** 2 <= RADIUS ** 2 for z in range(N)]
                   for y in range(N)] for x in range(N)])

# direction : normale, puis (x, y, z) d'un cube -> (u, v) dans sa case, orienté comme le fait Minecraft
FACES = {
    "down": ((0, -1, 0), lambda x, y, z: (x, 15 - z), 1),
    "up": ((0, 1, 0), lambda x, y, z: (x, z), 1),
    "north": ((0, 0, -1), lambda x, y, z: (15 - x, 15 - y), 2),
    "south": ((0, 0, 1), lambda x, y, z: (x, 15 - y), 2),
    "west": ((-1, 0, 0), lambda x, y, z: (z, 15 - y), 0),
    "east": ((1, 0, 0), lambda x, y, z: (15 - z, 15 - y), 0),
}


def exposed(x, y, z, n):
    a, b, c = x + n[0], y + n[1], z + n[2]
    return solid[x, y, z] and not (0 <= a < N and 0 <= b < N and 0 <= c < N and solid[a, b, c])


def main():
    elements, cells = [], []
    for d, (name, (normal, uv, axis)) in enumerate(FACES.items()):
        for layer in range(N):
            tile = d * N + layer
            tu, tv = tile % N, tile // N
            grid = {}
            for x, y, z in np.argwhere(solid):
                x, y, z = int(x), int(y), int(z)
                if (x, y, z)[axis] == layer and exposed(x, y, z, normal):
                    grid[uv(x, y, z)] = (x, y, z)
                    cells.append((tu * N + uv(x, y, z)[0], tv * N + uv(x, y, z)[1], x, y, z))
            todo = set(grid)
            while todo:  # plus grand rectangle depuis le premier coin libre
                u0, v0 = min(todo, key=lambda p: (p[1], p[0]))
                u1 = u0
                while (u1 + 1, v0) in todo:
                    u1 += 1
                v1 = v0
                while all((u, v1 + 1) in todo for u in range(u0, u1 + 1)):
                    v1 += 1
                box = [grid[(u, v)] for u in range(u0, u1 + 1) for v in range(v0, v1 + 1)]
                todo -= {(u, v) for u in range(u0, u1 + 1) for v in range(v0, v1 + 1)}
                lo = [min(p[i] for p in box) for i in range(3)]
                hi = [max(p[i] for p in box) + 1 for i in range(3)]
                plane = layer + (1 if sum(normal) > 0 else 0)
                lo[axis] = hi[axis] = plane
                elements.append({"from": lo, "to": hi, "faces": {name: {
                    "uv": [tu + u0 / N, tv + v0 / N, tu + (u1 + 1) / N, tv + (v1 + 1) / N], "texture": "#ball"}}})
    models, textures, states = ASSETS / "models/block", ASSETS / "textures/block", ASSETS / "blockstates"
    for folder in (models, textures, states):
        folder.mkdir(parents=True, exist_ok=True)
    base = {"ambientocclusion": False, "elements": elements}
    (models / "lucky_ball.json").write_text(json.dumps(base, separators=(",", ":")) + "\n")
    for tier in TIERS:
        noise = np.random.RandomState(3).choice([0.95, 1, 1, 1.04], (N, N, N))
        image = np.zeros((256, 256, 4), np.uint8)
        for u, v, x, y, z in cells:
            image[v, u] = [*np.clip(rgb(color(tier, x, y, z)) * noise[x, y, z], 0, 255).astype(int), 255]
        Image.fromarray(image).save(textures / f"lucky_ball_{tier}.png")
        # petite texture des éclats quand on casse la Ball
        chip = np.zeros((N, N, 4), np.uint8)
        for u in range(N):
            for v in range(N):
                h = TIERS[tier] if v < 7 else BLACK if v < 9 else "e9e9ec"
                chip[v, u] = [*np.clip(rgb(h) * noise[u, v, 0], 0, 255).astype(int), 255]
        Image.fromarray(chip).save(textures / f"lucky_ball_{tier}_particle.png")
        path = "cobblemonluckyskyblock:block/lucky_ball"
        (models / f"lucky_ball_{tier}.json").write_text(json.dumps({
            "parent": path, "textures": {"ball": f"{path}_{tier}", "particle": f"{path}_{tier}_particle"}}, indent=2) + "\n")
    (states / "lucky_ball.json").write_text(json.dumps({"variants": {
        f"tier={i}": {"model": f"cobblemonluckyskyblock:block/lucky_ball_{t}"} for i, t in enumerate(TIERS, 1)}}, indent=2) + "\n")
    print(len(elements), "faces")


if __name__ == "__main__":
    main()
