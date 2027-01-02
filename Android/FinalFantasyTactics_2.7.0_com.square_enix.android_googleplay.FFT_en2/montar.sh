#!/data/data/com.termux/files/usr/bin/bash
# montar.sh <pasta com aapt2, ecj e dx extraidos (…/usr)>: gera MenuFFT.apk
set -e; cd "$(dirname "$0")"; R=$1; O=$(mktemp -d); J=$R/share/java/android.jar
chmod 400 $R/share/dex/*.jar  # (o Android recusa codigo que pode ser alterado)
clang -O2 -w -o src/libmotor.so src/motor.c
mkdir -p $O/r
LD_LIBRARY_PATH=$R/lib $R/bin/aapt2 compile --dir app/res -o $O/res.zip
LD_LIBRARY_PATH=$R/lib $R/bin/aapt2 link -o $O/a.zip -A app/assets --manifest app/AndroidManifest.xml -I /system/framework/framework-res.apk --java $O/r $O/res.zip
dalvikvm -Xmx256m -cp $R/share/dex/ecj.jar org.eclipse.jdt.internal.compiler.batch.Main -proc:none -7 -nowarn -encoding UTF-8 -cp $J -d $O/c app/java $O/r
dalvikvm -Xmx256m -cp $R/share/dex/dx.jar dx.dx.command.Main --dex --min-sdk-version=26 --output=$O/classes.dex $O/c
python - $O <<'P'
import sys, zipfile
o = sys.argv[1]; a = zipfile.ZipFile(o + '/a.zip')
with zipfile.ZipFile(o + '/b.zip', 'w', zipfile.ZIP_DEFLATED) as z:
    # o Android exige esta tabela sem compressao e alinhada em 4 bytes
    t = zipfile.ZipInfo('resources.arsc', (2026, 1, 1, 0, 0, 0)); t.extra = bytes(-(30 + len(t.filename)) % 4); z.writestr(t, a.read(t.filename))
    for n in a.namelist():
        if n != 'resources.arsc': z.writestr(n, a.read(n))
    z.write(o + '/classes.dex', 'classes.dex'); z.write('src/libmotor.so', 'lib/arm64-v8a/libmotor.so')
P
python assina.py $O/b.zip MenuFFT.apk; rm -r $O; ls -l MenuFFT.apk
