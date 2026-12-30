# Menu NMS (Android)

Menu flutuante para jogar No Man's Sky **offline** no port não oficial para Android.

| | |
|---|---|
| Jogo | No Man's Sky, da Hello Games |
| Código do app | `com.nms.port` |
| Versão | **somente** 7.16.7 (arm64) |
| Exige | root (testado com KernelSU) e permissão de sobreposição de tela |

O APK do menu está em [Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/nms-7.16.7-menu-1.2). O jogo não está incluído, e o menu
não mexe na compra do jogo completo.

## O que faz
| Aba | Efeito | Testado no jogo |
|---|---|---|
| Valores | Soma unidades, nanites e mercúrio | Unidades |
| Valores | Recarrega proteção, suporte de vida, armas e combustível | Sim |
| Itens | Completa quantidades e adiciona 33 recursos no traje, na nave e no porão | Só somar a um item que já existe |
| Itens | Libera os 120 espaços do traje | Não |
| Travar | Segura vida, escudo, cargas e jetpack enquanto estiver ligado | Em parte |
| Línguas | Aprende a quantidade de palavras que você digitar: Gek, Vy'keen, Korvax, Autófagos ou Atlas | Sim |
| Línguas | Troca o idioma dos textos, com o jogo fechado | Só em cópia das opções |
| Perigos | Reduz em 50%, 75%, 90% ou 100%: falta de oxigênio, calor, frio, toxicidade e radiação | Só o frio |

## Como usar
1. **Guarde uma cópia do save** com Export saves, nas opções do port.
2. Instale o `MenuNMS.apk`, abra o **Menu NMS** e toque em **Liberar sobreposição**.
3. No gerenciador de root, libere o **Menu NMS**.
4. Toque em **Testar root** e em **Ligar o menu**.
5. Entre na partida e toque no botão **N**.

## Bom saber
- **Línguas:** use com o jogo rodando, a pé e sem menu do jogo aberto. O menu não desfaz o que foi aprendido.
- **Perigos:** ficam só na memória e voltam ao normal quando o jogo fecha.
- **Itens:** o inventário precisa já ter um item, e o jogo precisa ter memória reservada para mais um. Se não tiver, o menu recusa e avisa.
- **Multiplayer:** se a opção estiver ligada no jogo, o menu não altera nada.
- **Só nesta versão:** antes de gravar, ele confere a identidade (UUID) do executável do jogo. Se for outra, para e avisa.

## Como funciona
- `src/motor.c`: programa que roda como root e lê e altera a partida pela memória do jogo.
- **Línguas:** por um instante, ele faz o próprio jogo chamar a rotina de aprender palavras, e depois devolve o código original.
- `app/`: app com o botão flutuante, que chama o motor com `su`. Não pede acesso à internet.
- `montar.sh` e `assina.py`: montam e assinam o APK no Termux.

## Como montar
No Termux, com `clang`, `python` e `python-cryptography`, extraia os pacotes `aapt2`, `ecj` e `dx`, com as dependências, em uma pasta e rode:

```sh
./montar.sh /caminho/da/pasta/data/data/com.termux/files/usr
```

A chave de assinatura é criada em `~/.war-mod-menu`, a mesma do Menu War, fora do repositório. Um APK montado por você tem outra
assinatura, então desinstale o anterior antes de instalar.
