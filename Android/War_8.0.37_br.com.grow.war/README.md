# Menu War (Android)

Menu flutuante para a partida **offline** do jogo War.

| | |
|---|---|
| Jogo | War, da Grow |
| Código do app | `br.com.grow.war` |
| Versão | **somente** 8.0.37 (arm64) |
| Exige | root (testado com KernelSU) e permissão de sobreposição de tela |

O APK está em [Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/war-8.0.37-menu-2.0).

## O que faz
| Seção | Efeito | Testado em partida |
|---|---|---|
| Jogada | Soma 5, 20 ou 100 tropas para distribuir, no começo da sua vez | Sim |
| Jogada | Deixa um número exato de tropas para distribuir | Não |
| Territórios | Deixa um território seu com o número exato de tropas que você escolher | Não |
| Territórios | Soma 1 ou 10 tropas em todos os seus territórios | Sim, na versão 1.0 |
| Cartas | Marca que você conquistou um território, para receber uma carta no fim do turno | Sim, na versão 1.0 |
| Cartas | Pega uma carta do baralho, até 5 na mão. Exige já ter recebido uma carta na partida | Sim, na versão 1.0 |
| Cartas | Troca cartas suas por outras do baralho, para formar um conjunto válido | Sim, na versão 1.0 |

## Como usar
1. Instale o `MenuWar.apk`, abra o **Menu War** e permita que ele apareça sobre o jogo.
2. No gerenciador de root, libere o **Menu War** e toque em **Testar**.
3. Toque em **Ligar e abrir o jogo**.
4. Abra uma partida offline e toque no tanque, na sua vez.

O número de tropas na tela pode se atualizar só na jogada seguinte.

## Limites
- **Só offline.** O menu só age quando o servidor da partida é o `LocalServer`, que roda no próprio aparelho. No online, ele para sem alterar nada.
- **Só nesta versão.** Antes de gravar, ele confere os nomes das classes e dos campos principais. Se não baterem, para e avisa.

## Como funciona
- `src/motor.c`: programa que roda como root, acha a partida na memória e altera a cópia do servidor local e a da tela juntas.
- `app/`: app com o botão flutuante, que chama o motor com `su`. Não pede acesso à internet.
- `montar.sh` e `assina.py`: montam e assinam o APK no Termux.

## Como montar
No Termux, com `clang`, `python` e `python-cryptography`, extraia os pacotes `aapt2`, `ecj` e `dx`, com as dependências, em uma pasta e rode:

```sh
./montar.sh /caminho/da/pasta/data/data/com.termux/files/usr
```

A chave de assinatura é criada em `~/.war-mod-menu`, fora do repositório. Um APK montado por você tem outra assinatura,
então desinstale o anterior antes de instalar.
