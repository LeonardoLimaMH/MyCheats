#!/usr/bin/env python3
"""Gera cheats.h a partir do JSON de cheats deste repositorio."""
import json, struct
from pathlib import Path

here = Path(__file__).resolve().parent
mods = {m['name']: m for m in json.loads((here.parent / 'CUSA33778_01.03.json').read_text(encoding='utf-8'))['mods']}
BASE = 0x400000


def patches(name):
    result = []
    for x in mods[name]['memory']:
        on, off = bytes.fromhex(x['on']), bytes.fromhex(x['off'])
        assert len(on) == len(off)
        result.append([BASE + int(x['offset'], 16), on, off, int(not any(off) and len(on) > 4)])  # ultimo: e code cave
    return result


def skill(value):  # o cheat de 10 pontos com outro valor no cmp e no mov
    p = patches('10 Skill Points')
    code = bytearray(p[0][1])
    assert code[25:28] == bytes.fromhex('833b0a') and code[30:36] == bytes.fromhex('c7030a000000')
    code[27] = value
    code[32:36] = struct.pack('<I', value)
    p[0][1] = bytes(code)
    return p


def shards(value):  # shard999.s usa valores de 32 bits, para caber 999
    code = (here / 'build' / 'shard999.bin').read_bytes()
    imm = struct.pack('<I', 999)
    assert code.count(imm) == 2
    code = code.replace(imm, struct.pack('<I', value))
    cave, hook = 0x471BA80, 0x2fc2b98
    old = patches('20 Shop Currency')[1]
    perks = patches('Perks Cost 0 Slots')[0]
    assert old[0] == hook and cave >= perks[0] + len(perks[1]) and cave + len(code) <= 0x471C000
    return [[cave, code, bytes(len(code)), 1], [hook, b'\xe8' + struct.pack('<i', cave - hook - 5), old[2], 0]]


def toggle(name):
    return [('ON', patches(name))]


# (pagina, nome no menu, variantes, precisa de master code, lembrar ao reabrir)
ITEMS = [
    (0, 'Skill Points', [(str(v), skill(v)) for v in (10, 50, 99)], 0, 1),
    (0, 'Moedas das lojas', [(str(v), shards(v)) for v in (20, 99, 999)], 0, 1),
    (0, 'Pulo infinito', toggle('Infinite Jumps'), 0, 1),
    (0, 'Perks custam 0', toggle('Perks Cost 0 Slots'), 0, 0),
    (1, 'Stims infinitos', toggle('Infinite Stims'), 0, 1),
]

out = ['// gerado por gen.py; nao editar']


def emit(items, tag):
    rows = []
    for j, (address, on, off, cave) in enumerate(items):
        for kind, data in (('on', on), ('off', off)):
            out.append(f'static const uint8_t {tag}_{j}_{kind}[] = {{{",".join(map(str, data))}}};')
        rows.append(f'{{0x{address:x}, {tag}_{j}_on, {tag}_{j}_off, {len(on)}, {cave}}}')
    out.append(f'static const struct patch {tag}[] = {{{", ".join(rows)}}};')
    return f'{{{tag}, {len(rows)}}}'


out.append('static const struct set MASTER = {0, 0};  // nenhum cheat daqui precisa de Master Code')
rows = []
for i, (page, name, variants, master, keep) in enumerate(ITEMS):
    sets = ','.join(emit(p, f'i{i}v{v}') for v, (_, p) in enumerate(variants))
    labels = ','.join(f'"{label}"' for label, _ in variants)
    rows.append(f'{{{page}, "{name}", {len(variants)}, {{{labels}}}, {{{sets}}}, {master}, {keep}}}')
out.append('static const struct item ITEMS[] = {' + ',\n'.join(rows) + '};')
out.append(f'#define NITEMS {len(ITEMS)}')
(here / 'cheats.h').write_text('\n'.join(out) + '\n', encoding='utf-8')
