#!/usr/bin/env python3
"""Aplica a tradução do FFT. Não altera o jogo instalado: cria cópias na pasta de saída.
Uso (root): instalar.py fft-pt.patch.xz pasta_do_jogo pasta_de_saida [pasta_dos_videos]"""
import hashlib, lzma, os, shutil, struct, sys, zipfile, zlib

def sai(s): print('ERRO: ' + s); sys.exit(1)
def sha(b): return hashlib.sha256(b).digest()

def le(apk, nome):
    """Lê um arquivo guardado sem compressão dentro do APK."""
    i = next((i for i in zipfile.ZipFile(apk).infolist() if i.filename.endswith('/' + nome)), None)
    if not i or i.compress_type: sai('o APK do jogo não tem o formato esperado: ' + nome)
    with open(apk, 'rb') as f:
        f.seek(i.header_offset + 26); n, e = struct.unpack('<HH', f.read(4)); f.seek(i.header_offset + 30 + n + e)
        return i.filename, f.read(i.file_size)

def aplica(a, d):
    tam = struct.unpack_from('<I', d)[0]; n = struct.unpack_from('<I', d, 36)[0]; x = 40
    o = bytearray(a[:tam]); o += b'\0' * (tam - len(o))
    for _ in range(n):
        t, p, l = struct.unpack_from('<BII', d, x); x += 9; c = d[x:x + l]; x += l
        if t: m, r = struct.unpack('<II', c); c = a[r:r + m]   # trecho que já existe no jogo
        o[p:p + len(c)] = c
    if sha(o) != d[4:36]: sai('o resultado não conferiu; nada foi instalado')
    return bytes(o)

def yox(d, trocas):
    """Regrava um pacote YOX (imagens e textos) com as partes trocadas."""
    off, n = struct.unpack_from('<2I', d, 8); ent = [struct.unpack_from('<4I', d, off + 16 * i) for i in range(n)]
    out = bytearray(d[:min(e[0] for e in ent)]); tab = b''
    for i, e in enumerate(ent):
        b = d[e[0]:e[0] + e[1]]
        if i in trocas:
            c = b[:4] == b'YOX\0'; x = aplica(zlib.decompress(b[16:]) if c else b, trocas[i])
            b = b'YOX\0' + struct.pack('<3I', 2, len(x), 0) + zlib.compress(x, 9) if c else x
        out += b'\0' * (-len(out) % 2048); tab += struct.pack('<4I', len(out), len(b), e[2], e[3]); out += b
    out += b'\0' * (-len(out) % 2048); struct.pack_into('<I', out, 8, len(out)); return bytes(out + tab)

def refaz(apk, trocas, saida):
    """Regrava o APK trocando arquivos, com os alinhamentos que o Android exige."""
    trocas = dict(trocas); cd = bytearray(); n = 0
    with open(apk, 'rb') as f, open(saida, 'wb') as o:
        for i in zipfile.ZipFile(apk).infolist():
            d = trocas.pop(i.filename, None); crc = i.CRC; us = i.file_size
            if d is None:
                f.seek(i.header_offset + 26); a, b = struct.unpack('<HH', f.read(4)); f.seek(i.header_offset + 30 + a + b); d = f.read(i.compress_size)
            else:
                if i.compress_type: sai('formato inesperado: ' + i.filename)
                crc = zlib.crc32(d); us = len(d)
            nm = i.filename.encode(); al = 16384 if i.filename.endswith('.so') else 4; off = o.tell(); pad = -(off + 30 + len(nm)) % al if i.compress_type == 0 else 0
            if 0 < pad < 4: pad += al
            ex = struct.pack('<HH', 0xd935, pad - 4) + b'\0' * (pad - 4) if pad else b''
            o.write(struct.pack('<IHHHHHIIIHH', 0x04034b50, 20, 0, i.compress_type, 0, 0x21, crc, len(d), us, len(nm), len(ex)) + nm + ex + d)
            cd += struct.pack('<IHHHHHHIIIHHHHHII', 0x02014b50, 20, 20, 0, i.compress_type, 0, 0x21, crc, len(d), us, len(nm), 0, 0, 0, 0, 0, off) + nm; n += 1
        p = o.tell(); o.write(cd + struct.pack('<IHHHHIIH', 0x06054b50, 0, 0, n, n, len(cd), p, 0))
    if trocas: sai('faltou no APK: ' + ', '.join(trocas))

def main():
    patch, jogo, saida = sys.argv[1:4]; videos = sys.argv[4] if len(sys.argv) > 4 else None
    with lzma.open(patch) as f: P = f.read()
    if P[:8] != b'FFTPT002': sai('arquivo de patch inválido')
    c, d = jogo + '/split_config.arm64_v8a.apk', jogo + '/split_asset_pack.apk'
    for a in (c, d):
        if not os.path.exists(a): sai('não achei ' + a)
    os.makedirs(saida, exist_ok=True)
    if shutil.disk_usage(saida).free < os.path.getsize(c) + os.path.getsize(d) + (300 << 20): sai('falta espaço: são precisos cerca de 1,2 GB livres')
    x = 8; tc = {}; td = {}
    while x < len(P):
        k = P[x]; tipo, nome = P[x + 1:x + 1 + k].decode().split(':'); x += 1 + k
        tam, h, l = struct.unpack_from('<Q32sI', P, x); x += 44; b = P[x:x + l]; x += l
        arq, a = le(c if nome.endswith('.so') else d, nome)
        if len(a) != tam or sha(a) != h: sai('os arquivos do jogo não são os originais da versão 2.7.0. Se a tradução estiver ligada, desligue antes.')
        if tipo == 'D': r = aplica(a, b)
        elif tipo == 'F': r = b
        else:
            q = {}; y = 4
            for _ in range(struct.unpack_from('<I', b)[0]): i, m = struct.unpack_from('<II', b, y); q[i] = b[y + 8:y + 8 + m]; y += 8 + m
            r = yox(a, q)
        (tc if nome.endswith('.so') else td)[arq] = r; del a
    if videos:
        for i in range(12):
            with open(f'{videos}/{i:02}.mp4', 'rb') as f: td[f'assets/base/movie/{i:02}.mp4'] = f.read()
    t1, t2 = saida + '/config.tmp', saida + '/dados.tmp'
    try:
        refaz(c, tc, t1); refaz(d, td, t2); os.replace(t1, saida + '/config.apk'); os.replace(t2, saida + '/dados.apk')
    finally:
        for a in (t1, t2):
            if os.path.exists(a): os.remove(a)
    print('OK: arquivos criados em ' + saida + ('' if videos else ' (vídeos no original)'))
main()
