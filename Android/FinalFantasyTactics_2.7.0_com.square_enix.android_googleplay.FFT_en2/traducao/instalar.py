#!/usr/bin/env python3
"""Aplica a traducao do FFT nos arquivos do jogo instalado. Nao altera o jogo: cria copias em /data/adb/fftpt.
Uso (root): instalar.py fft-pt.patch.xz pasta_do_jogo pasta_de_saida"""
import hashlib, lzma, os, shutil, struct, sys, zipfile, zlib
def sai(s): print('ERRO: ' + s); sys.exit(1)
def dados(apk, nome):
    z = zipfile.ZipFile(apk); i = next((i for i in z.infolist() if i.filename.endswith(nome)), None)
    if not i or i.compress_type: sai('o APK do jogo nao tem o formato esperado: ' + nome)
    with open(apk, 'rb') as f: f.seek(i.header_offset + 26); n, e = struct.unpack('<HH', f.read(4))
    return z, i, i.header_offset + 30 + n + e
def sha(apk, p, n):
    h = hashlib.sha256()
    with open(apk, 'rb') as f:
        f.seek(p)
        while n: b = f.read(min(n, 1 << 20)); h.update(b); n -= len(b)
    return h.digest()
def refaz(apk, alvo, novo, saida):
    """Regrava o APK trocando um arquivo, com os alinhamentos que o Android exige."""
    f = open(apk, 'rb').read(); out = bytearray(); cd = bytearray(); n = 0
    for i in zipfile.ZipFile(apk).infolist():
        a, b = struct.unpack_from('<HH', f, i.header_offset + 26); d = i.header_offset + 30 + a + b; dat = f[d:d + i.compress_size]; crc = i.CRC; us = i.file_size
        if i.filename == alvo: dat = novo; crc = zlib.crc32(novo); us = len(novo)
        nm = i.filename.encode(); al = 16384 if i.filename.endswith('.so') else 4; off = len(out); pad = (-(off + 30 + len(nm))) % al if i.compress_type == 0 else 0
        if 0 < pad < 4: pad += al
        ex = struct.pack('<HH', 0xd935, pad - 4) + b'\0' * (pad - 4) if pad else b''
        out += struct.pack('<IHHHHHIIIHH', 0x04034b50, 20, 0, i.compress_type, 0, 0x21, crc, len(dat), us, len(nm), len(ex)) + nm + ex + dat
        cd += struct.pack('<IHHHHHHIIIHHHHHII', 0x02014b50, 20, 20, 0, i.compress_type, 0, 0x21, crc, len(dat), us, len(nm), 0, 0, 0, 0, 0, off) + nm; n += 1
    p = len(out); open(saida, 'wb').write(out + cd + struct.pack('<IHHHHIIH', 0x06054b50, 0, 0, n, n, len(cd), p, 0))
def main():
    patch, jogo, saida = sys.argv[1:4]; P = lzma.open(patch).read()
    if P[:8] != b'FFTPT001': sai('arquivo de patch invalido')
    c, d = jogo + '/split_config.arm64_v8a.apk', jogo + '/split_asset_pack.apk'
    for a in (c, d):
        if not os.path.exists(a): sai('nao achei ' + a)
    _, i, p = dados(c, 'libgl2jni.so'); _, k, q = dados(d, 'fftpack.bin')
    if sha(c, p, i.file_size) != P[8:40] or sha(d, q, k.file_size) != P[72:104]: sai('os arquivos do jogo nao sao os originais da versao 2.7.0. Se a traducao estiver ligada, desligue antes.')
    os.makedirs(saida, exist_ok=True)
    if shutil.disk_usage(saida).free < os.path.getsize(c) + os.path.getsize(d) + (200 << 20): sai('falta espaco: sao precisos cerca de 1 GB livres')
    with open(c, 'rb') as f: f.seek(p); so0 = f.read(i.file_size); so = bytearray(so0)
    so += b'\0' * (struct.unpack_from('<I', P, 136)[0] - len(so)); tc, td = saida + '/config.tmp', saida + '/dados.tmp'
    try:
        shutil.copyfile(d, td); x = 140
        with open(td, 'r+b') as f:
            while x < len(P):
                t, o, n = struct.unpack_from('<BII', P, x); x += 9
                if t == 2: r = struct.unpack_from('<I', P, x)[0]; x += 4; so[o:o + n] = so0[r:r + n]; continue   # trecho que ja existe no jogo
                b = P[x:x + n]; x += n
                if t: f.seek(q + o); f.write(b)
                else: so[o:o + n] = b
        if hashlib.sha256(so).digest() != P[40:72] or sha(td, q, k.file_size) != P[104:136]: sai('o resultado nao conferiu; nada foi instalado')
        refaz(c, i.filename, bytes(so), tc); os.replace(tc, saida + '/config.apk'); os.replace(td, saida + '/dados.apk')
    finally:
        for a in (tc, td):
            if os.path.exists(a): os.remove(a)
    print('OK: arquivos criados em ' + saida)
main()
