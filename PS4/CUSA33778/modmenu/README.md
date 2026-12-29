# Jedi Menu

Mod menu para **STAR WARS Jedi: Survivor** (CUSA33778, **somente** versão 01.03), como plugin do
[GoldHEN](https://github.com/GoldHEN/GoldHEN). O painel é desenhado pelo próprio jogo.

**Use só em jogo seu e offline.** Guarde um save antes.

| Botão | Ação |
|---|---|
| L2 + R2 + L3 + R3 | Abre e fecha |
| L1 / R1 | Troca de página |
| ↑ ↓ | Escolhe |
| ← → | Muda o valor ou o ponto de teleporte |
| X | Liga, desliga ou executa |
| ○ | Fecha |

**Cheats:** skill points (10, 50, 99), moedas das lojas (20, 99, 999), pulo infinito, perks com custo 0, stims
infinitos, desligar tudo e lembrar opções. Com o menu aberto, o jogo não recebe os botões.

**Página Local**
- **Teleporte:** marque até 5 pontos e volte a eles. Os pontos se perdem ao fechar o jogo e não valem em outro mapa.
- **Salvar o progresso:** pede confirmação e só funciona com o personagem parado. Ao carregar, o jogo coloca você no
  **último ponto de meditação**, não onde salvou.
- **Abrir viagem rápida:** abre a viagem rápida do próprio jogo sem estar em um ponto de meditação.
- **Destravar o mapa:** se o touchpad parar de abrir o mapa, limpa o sinal de "mapa abrindo" que pode ter ficado
  preso. Fechar e reabrir o jogo também resolve.

## O que já foi testado
No console: o painel, a combinação de botões, o teleporte, o salvamento e a viagem rápida funcionaram. Os cheats de
origem foram testados antes, um a um. Os valores 50 e 99 de skill points, as moedas em 99 e 999 e o "lembrar opções"
ainda não foram confirmados em jogo. O mapa já travou uma vez; a opção **Destravar o mapa** ainda não foi testada.

## Cuidados
- **Salvar grava por cima do save atual.** Guarde uma cópia antes.
- Teleporte e viagem rápida podem prender o personagem. Não use em combate, cena ou chefe.
- Não ligue estes mesmos cheats pelo menu do GoldHEN ao mesmo tempo.
- Remova os perks extras **antes** de desligar "Perks custam 0" ou fechar o jogo.
- Compras com as moedas do cheat são reais; ao desligar, o saldo pode ficar negativo.
- "Lembrar opções" grava em `/data/GoldHEN/jedi_menu.cfg`. Se o jogo passar a quebrar ao abrir, apague esse arquivo.

## Compilar no Android (Termux)
```
pkg install git clang lld llvm golang python

mkdir -p ~/ps4-toolchain && cd ~/ps4-toolchain
curl -LO https://github.com/OpenOrbis/OpenOrbis-PS4-Toolchain/releases/download/v0.5.4/toolchain-llvm-18.tar.gz
mkdir oo && tar -xzf toolchain-llvm-18.tar.gz -C oo
git clone https://github.com/OpenOrbis/create-fself
git clone https://github.com/GoldHEN/GoldHEN_Plugins_SDK sdk
git clone https://github.com/GoldHEN/GoldHEN_Plugins_Repository plugins

export OO_PS4_TOOLCHAIN=$PWD/oo/OpenOrbis/PS4Toolchain GOLDHEN_SDK=$PWD/sdk GOLDHEN_PLUGINS=$PWD/plugins
# o create-fself que vem no pacote é x86; compile um para o celular
(cd create-fself/cmd/create-fself && CGO_ENABLED=0 go build -modfile=go-linux.mod -o $OO_PS4_TOOLCHAIN/bin/linux/create-fself .)
(cd sdk && make all)
```
Depois, nesta pasta: `./build.sh`. O plugin sai em `build/jedi_menu.prx`.

## Instalar no PS4
1. Com o jogo fechado, envie o `.prx` por FTP para `/data/GoldHEN/plugins/`.
2. Guarde uma cópia do `/data/GoldHEN/plugins.ini` e acrescente, sem apagar o que já existe:
   ```
   [CUSA33778]
   /data/GoldHEN/plugins/jedi_menu.prx
   ```
3. Ative o Plugins Loader no GoldHEN e abra o jogo.

Para remover, tire essas duas linhas do `plugins.ini`.

## Como funciona
- `main.c`: intercepta o controle, grava na memória do jogo e troca a entrada `PostRender` da tabela da classe `HUD`.
- `menu.h`: lógica do menu. Só escreve se os bytes do jogo forem os esperados.
- `panel.h`: desenha com `AHUD::DrawRect` e `AHUD::DrawText`.
- `local.h`: a página Local. O teleporte usa `TeleportTo` do personagem, o salvamento usa `SaveCheckpoint` e a viagem
  chama `OpenFastTravelMenu`, a mesma função do ponto de meditação. As ações rodam na thread do jogo.
- `gen.py`: gera a lista de cheats a partir de [`../CUSA33778_01.03.json`](../CUSA33778_01.03.json).

## Créditos
[GoldHEN Plugins SDK](https://github.com/GoldHEN/GoldHEN_Plugins_SDK); a interceptação do controle segue o plugin
oficial `gamepad_helper`. [OpenOrbis](https://github.com/OpenOrbis/OpenOrbis-PS4-Toolchain). Os cheats públicos de
Pharaoh2k mostraram o trecho de código usado nos skill points e nos stims; os demais cheats dele não estão aqui.
