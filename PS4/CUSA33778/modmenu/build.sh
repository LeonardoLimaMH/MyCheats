#!/usr/bin/env bash
# Compila e testa o menu. Precisa de OO_PS4_TOOLCHAIN, GOLDHEN_SDK e GOLDHEN_PLUGINS (veja o README).
set -e
cd "$(dirname "$0")"
: "${OO_PS4_TOOLCHAIN:?defina OO_PS4_TOOLCHAIN}" "${GOLDHEN_SDK:?defina GOLDHEN_SDK}" "${GOLDHEN_PLUGINS:?defina GOLDHEN_PLUGINS}"
mkdir -p build
clang --target=x86_64-unknown-freebsd -c shard999.s -o build/shard999.o
llvm-objcopy -O binary --only-section=.text build/shard999.o build/shard999.bin
python3 gen.py

# testes da logica e do layout, no proprio aparelho
clang -Wall -Wno-unused-function -Wno-incompatible-pointer-types test.c -o build/test
./build/test > build/test.log || { cat build/test.log; exit 1; }
tail -1 build/test.log

# -mstackrealign e force_align_arg_pointer: sem isso o jogo quebra com SIGBUS ao carregar o plugin
clang --target=x86_64-pc-freebsd12-elf -fPIC -funwind-tables -mstackrealign -c -O2 -Wall -Wno-unused-function \
  -isysroot "$OO_PS4_TOOLCHAIN" -isystem "$OO_PS4_TOOLCHAIN/include" -I"$GOLDHEN_SDK/include" \
  -I"$GOLDHEN_PLUGINS/plugin_src/gamepad_helper/include" main.c -o build/main.o
ld.lld -m elf_x86_64 -pie --script "$OO_PS4_TOOLCHAIN/link.x" -e _init --eh-frame-hdr -o build/jedi_menu.elf \
  "$GOLDHEN_SDK/build/crtprx.o" build/main.o -L"$OO_PS4_TOOLCHAIN/lib" -L"$GOLDHEN_SDK" \
  -lSceLibcInternal -lGoldHEN_Hook -lkernel -lSceSysmodule -lScePad
"$OO_PS4_TOOLCHAIN/bin/linux/create-fself" -in=build/jedi_menu.elf -out=build/jedi_menu.oelf \
  --lib=build/jedi_menu.prx --paid 0x3800000000000011
ls -l build/jedi_menu.prx
