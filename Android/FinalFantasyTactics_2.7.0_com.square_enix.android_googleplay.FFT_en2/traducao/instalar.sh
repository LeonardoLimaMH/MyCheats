#!/data/data/com.termux/files/usr/bin/bash
# Instala a tradução do FFT. Rode no Termux, com o jogo fechado:
#   bash instalar.sh          textos e imagens em português, vídeos no original
#   bash instalar.sh videos   também legenda os vídeos em português (demora alguns minutos)
cd "$(dirname "$0")" && A=$(pwd) && U=/data/data/com.termux/files/usr; V=
[ -x $U/bin/python ] || { echo "Instale o Python primeiro: pkg install python"; exit 1; }
[ -f fft-pt.patch.xz ] || { echo "Falta o arquivo fft-pt.patch.xz nesta pasta"; exit 1; }
if [ "$1" = videos ]; then
  { command -v ffmpeg && python -c 'import numpy, PIL'; } >/dev/null 2>&1 || { echo "Instale antes: pkg install ffmpeg python-numpy python-pillow"; exit 1; }
  V=$A/videos
fi
J='P=com.square_enix.android_googleplay.FFT_en2; B=/data/adb/fftpt
D=$(pm path $P | head -n1 | cut -d: -f2); D=${D%/*}; [ -d "$D" ] || { echo "O jogo não está instalado"; exit 1; }
[ -z "$(pidof $P)" ] || { echo "Feche o jogo primeiro"; exit 1; }'
su -c "$J
sh '$A/fft-pt.sh' desliga | grep ERRO && exit 1; exit 0" || exit 1
if [ -n "$V" ]; then
  mkdir -p "$V" && su -c "$J
cat \"\$D/split_asset_pack.apk\"" > "$V/jogo.tmp" || exit 1
  python legendas/videos.py "$V/jogo.tmp" "$V"; R=$?; rm -f "$V/jogo.tmp"; [ $R = 0 ] || exit 1
fi
su -c "$J
export LD_LIBRARY_PATH=$U/lib; $U/bin/python -I '$A/instalar.py' '$A/fft-pt.patch.xz' \"\$D\" \$B ${V:+'$V'} || exit 1
cp '$A/fft-pt.sh' \$B/; chown system:system \$B/*; chmod 644 \$B/*.apk; chmod 755 \$B/fft-pt.sh; chcon u:object_r:apk_data_file:s0 \$B/*.apk
sh \$B/fft-pt.sh liga" && { [ -z "$V" ] || rm -r "$V"; }
