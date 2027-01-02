#!/system/bin/sh
# Liga, desliga ou mostra a tradução do FFT. Uso (root): fft-pt.sh liga|desliga|estado
P=com.square_enix.android_googleplay.FFT_en2; B=/data/adb/fftpt; V=2.7.0
D=$(pm path $P | head -n1 | cut -d: -f2); D=${D%/*}
[ -d "$D" ] || { echo "ERRO|O jogo não está instalado"; exit 1; }
N="nsenter -t 1 -m --"
ligado(){ grep -q " $D/split_config.arm64_v8a.apk " /proc/1/mountinfo; }
case "$1" in
 estado) ligado && echo "OK|ligada" || echo "OK|desligada";;
 liga)
  ligado && { echo "OK|ligada"; exit 0; }
  [ -n "$(pidof $P)" ] && { echo "ERRO|Feche o jogo primeiro"; exit 1; }
  [ "$(dumpsys package $P | grep -m1 versionName | tr -d ' ' | cut -d= -f2)" = $V ] || { echo "ERRO|A versão do jogo mudou"; exit 1; }
  [ -f $B/config.apk ] && [ -f $B/dados.apk ] || { echo "ERRO|Arquivos da tradução não encontrados"; exit 1; }
  $N mount -o bind $B/config.apk $D/split_config.arm64_v8a.apk && $N mount -o bind $B/dados.apk $D/split_asset_pack.apk || { $N umount -l $D/split_config.arm64_v8a.apk; echo "ERRO|Não consegui ligar"; exit 1; }
  echo "OK|ligada";;
 desliga)
  ligado || { echo "OK|desligada"; exit 0; }
  [ -n "$(pidof $P)" ] && { echo "ERRO|Feche o jogo primeiro"; exit 1; }
  $N umount -l $D/split_asset_pack.apk; $N umount -l $D/split_config.arm64_v8a.apk; ligado && echo "ERRO|Reinicie o celular para desligar" || echo "OK|desligada";;
 *) echo "ERRO|Use liga, desliga ou estado";;
esac
