#!/usr/bin/env python3
"""Prépare la Tour de la Ligue à partir du jar « Radical Gyms & Structures » (JayOnline, licence MIT).

Usage : python3 tools/assets/convert_league_tower.py radical-gyms.jar

Ce que fait le script : retire l'air, les entités et les boutons, remplace les blocs du mod CobbleFurnies par
des blocs de Minecraft (pour ne pas exiger ce mod) et traduit les panneaux.
"""
import collections
import gzip
import io
import json
import pathlib
import struct
import sys
import zipfile

SOURCE = "data/rgs/structure/kanto_league.nbt"
TARGET = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/data/cobblemonluckyskyblock/structure/league_tower.nbt"
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:structure_void"}
# Ancien bloc -> (nouveau bloc, propriétés gardées).
REPLACED = {
    "cobblefurnies:vanilla_mosaic": ("minecraft:quartz_bricks", ()),
    "cobblefurnies:purple_dark_chair": ("minecraft:purpur_stairs", ("facing",)),
    "cobblefurnies:purple_sofa": ("minecraft:purpur_stairs", ("facing",)),
    "cobblefurnies:purple_dark_table": ("minecraft:dark_oak_slab", ()),
    "cobblefurnies:red_cabinetry": ("minecraft:red_nether_bricks", ()),
    "cobblefurnies:mini_topiary": ("minecraft:flowering_azalea_leaves", ()),
    "cobblefurnies:statue_ancient": ("minecraft:polished_blackstone_brick_wall", ()),
    "cobblefurnies:tv": ("minecraft:black_concrete", ()),
}
TEXTS = {
    ("Step on the", 11): ["Monte sur", "la plaque", "pour défier", "le RIVAL"],
    ("Hall", 138): ["Salle", "des", "Champions", ""],
}

Tag = collections.namedtuple("Tag", "type value")  # une liste garde (type des éléments, valeurs)


def read(data):
    stream = io.BytesIO(data)

    def num(fmt):
        return struct.unpack(">" + fmt, stream.read(struct.calcsize(fmt)))[0]

    def text():
        return stream.read(num("H")).decode("utf-8")

    def payload(kind):
        if kind in range(1, 7):
            return num("_bhiqfd"[kind])
        if kind == 8:
            return text()
        if kind == 9:
            inner, size = num("b"), num("i")
            return inner, [payload(inner) for _ in range(size)]
        if kind == 10:
            out = {}
            while (inner := num("b")) != 0:
                name = text()
                out[name] = Tag(inner, payload(inner))
            return out
        return [num({7: "b", 11: "i", 12: "q"}[kind]) for _ in range(num("i"))]

    num("b")
    text()
    return payload(10)


def write(root):
    out = io.BytesIO()

    def text(value):
        raw = value.encode("utf-8")
        out.write(struct.pack(">H", len(raw)) + raw)

    def payload(kind, value):
        if kind in range(1, 7):
            out.write(struct.pack(">" + "_bhiqfd"[kind], value))
        elif kind == 8:
            text(value)
        elif kind == 9:
            out.write(struct.pack(">bi", value[0], len(value[1])))
            for item in value[1]:
                payload(value[0], item)
        elif kind == 10:
            for name, tag in value.items():
                out.write(struct.pack(">b", tag.type))
                text(name)
                payload(tag.type, tag.value)
            out.write(b"\0")
        else:
            out.write(struct.pack(">i", len(value)))
            for item in value:
                out.write(struct.pack(">" + {7: "b", 11: "i", 12: "q"}[kind], item))

    out.write(b"\x0a\0\0")
    payload(10, root)
    return out.getvalue()


def convert_state(state):
    name = state["Name"].value
    if name in REPLACED:
        new, kept = REPLACED[name]
        props = {k: v for k, v in state.get("Properties", Tag(10, {})).value.items() if k in kept}
        if new.endswith("_leaves"):
            props["persistent"] = Tag(8, "true")
        state = {"Name": Tag(8, new)}
        if props:
            state["Properties"] = Tag(10, props)
    elif name.startswith("cobblefurnies:"):
        state = {"Name": Tag(8, name.replace("cobblefurnies:", "minecraft:").replace("poke_wool_carpet", "carpet").replace("poke_wool", "wool"))}
    return state


def main():
    root = read(gzip.decompress(zipfile.ZipFile(sys.argv[1]).read(SOURCE)))
    palette = root["palette"].value[1]
    blocks = []
    for block in root["blocks"].value[1]:
        name = palette[block["state"].value]["Name"].value
        y = block["pos"].value[1][1]
        if name in AIR or name.endswith("_button"):
            continue
        if name.endswith("_sign"):
            messages = block["nbt"].value["front_text"].value["messages"].value[1]
            first = json.loads(messages[0])
            first = first if isinstance(first, str) else first.get("text", "")
            if (first, y) in TEXTS:
                messages[:] = [json.dumps(line, ensure_ascii=False) for line in TEXTS[first, y]]
            elif first != "Built by":
                continue  # panneaux des combats du mod d'origine
        blocks.append(block)
    root["blocks"] = Tag(9, (10, blocks))
    root["palette"] = Tag(9, (10, [convert_state(state) for state in palette]))
    root["entities"] = Tag(9, (10, []))
    TARGET.write_bytes(gzip.compress(write(root), 9, mtime=0))
    left = {s["Name"].value.split(":")[0] for s in root["palette"].value[1]}
    print(f"{len(blocks)} blocs, espaces de noms : {sorted(left)}, {TARGET.stat().st_size} octets")


if __name__ == "__main__":
    main()
