# Final Fantasy Tactics: The War of the Lions (Android)

Menu flutuante e tradução para português do Brasil.

| | |
|---|---|
| Jogo | Final Fantasy Tactics: WotL, da Square Enix |
| Código do app | `com.square_enix.android_googleplay.FFT_en2` |
| Versão | **somente** 2.7.0 (arm64), instalada da loja |
| Exige | root (testado com KernelSU). O menu também pede sobreposição de tela |

O APK do menu e o pacote da tradução estão em [Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/fft-2.7.0-menu-1.0).
O jogo não está incluído, e nada aqui mexe na licença ou na compra dele.

## Menu FFT
| Seção | Efeito |
|---|---|
| Início | Gil; PP, Bravura e Fé do grupo todo |
| Grupo | Nível, experiência, Bravura, Fé e PP de cada personagem |
| Itens | Busca em português ou inglês, adiciona, muda a quantidade ou tira do estoque |
| Tela inicial do app | Liga e desliga a tradução, se ela estiver instalada |

1. Instale o `MenuFFT.apk`, abra o **Menu FFT** e permita que ele apareça sobre o jogo.
2. No gerenciador de root, libere o **Menu FFT** e toque em **Testar**.
3. Toque em **Ligar e abrir o jogo**, carregue a partida e toque na espada.

Use no mapa, fora de batalha, e guarde um save separado antes. Gil, itens, nível, Bravura e PP foram testados na memória de
uma partida nova. Falta conferir se ficam depois de salvar e reabrir.

## Tradução
1. Instale o [Termux](https://github.com/termux/termux-app) e rode `pkg install python`.
2. Extraia o `FFT_PT-BR.zip` em uma pasta do Termux. Deixe cerca de 1 GB livre.
3. Feche o jogo e, nessa pasta, rode `bash instalar.sh`.

O instalador confere se os arquivos do jogo são os originais, cria cópias traduzidas em `/data/adb/fftpt` e as monta por cima. O app
instalado não é alterado.

- **Ao reiniciar o celular, a tradução desliga.** Religue no Menu FFT ou, com root, rode `sh /data/adb/fftpt/fft-pt.sh liga`.
- **Para remover:** com o jogo fechado, rode `sh /data/adb/fftpt/fft-pt.sh desliga` e apague `/data/adb/fftpt`.
- **Batalha suspensa:** pode mostrar textos em inglês até terminar.
- **Ainda em inglês:** abertura, tela de título, botões, menus pequenos, avisos do Android, criação do personagem e tutorial de batalha.

### Créditos e condições
Os textos são da tradução de fãs para PSP, versão 1.2 (PO.B.R.E, TransXeno e RHBR), de **Rafael Quinalha, Kuroi e Raee**, com a colaboração de
Izidour, solidsnic e Ondinha. Aqui eles foram adaptados para a versão de Android.

**É de graça e não pode ser vendida.** Os textos da tradução, inclusive `app/assets/nomes.txt`, não entram no domínio público do resto do
repositório: os direitos são dos autores deles e da Square Enix.

## Como funciona
- `src/motor.c`: programa que roda como root e lê e altera a partida pela memória do jogo. Confere a versão antes de gravar.
- `app/`: app com o botão flutuante, que chama o motor com `su`. Não pede acesso à internet.
- `traducao/`: instalador da tradução. O patch traz só as diferenças, sem arquivos do jogo.
- `montar.sh` e `assina.py`: montam e assinam o APK no Termux, como no [Menu War](../War_8.0.37_br.com.grow.war).
