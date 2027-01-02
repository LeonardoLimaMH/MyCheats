#!/usr/bin/env python3
"""Legenda em português os 12 vídeos do jogo, neste celular. Uso: videos.py split_asset_pack.apk pasta_de_saida"""
import os, struct, subprocess, sys, zipfile
from concurrent.futures import ThreadPoolExecutor
apk, saida = (os.path.abspath(a) for a in sys.argv[1:3]); os.chdir(os.path.dirname(os.path.abspath(__file__)))
orig = saida + '/original'; os.makedirs(orig, exist_ok=True)
with open(apk, 'rb') as f:
    for i in zipfile.ZipFile(f).infolist():
        n = os.path.basename(i.filename)
        if '/movie/' in i.filename and n.endswith('.mp4'):
            f.seek(i.header_offset + 26); a, b = struct.unpack('<HH', f.read(4)); f.seek(i.header_offset + 30 + a + b)
            with open(f'{orig}/{n}', 'wb') as o: o.write(f.read(i.file_size))
def faz(v):
    if os.path.exists(f'{saida}/{v}.mp4'): return 0
    t = f'{saida}/parcial{v}'; os.makedirs(t, exist_ok=True)
    r = subprocess.run([sys.executable, 'cena.py' if v in ('08', '09', '10') else 'faixa.py', v, orig, t]).returncode
    if r == 0: os.replace(f'{t}/{v}.mp4', f'{saida}/{v}.mp4'); os.rmdir(t)
    return r
with ThreadPoolExecutor(2) as p: R = list(p.map(faz, ('07', '06', '08', '04', '05', '00', '10', '01', '02', '03', '09', '11')))
if any(R): print('ERRO: algum vídeo não ficou pronto'); sys.exit(1)
for n in os.listdir(orig): os.remove(f'{orig}/{n}')
os.rmdir(orig); print('OK: vídeos prontos')
