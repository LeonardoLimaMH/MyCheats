# MyCheats

Meus cheats, organizados por plataforma e jogo: `PS4/código do jogo` e `Android/nome_versão_código do app`. Os de PS4 são em JSON, no formato do menu do [GoldHEN](https://github.com/GoldHEN/GoldHEN), feitos com o
[PS4-CHEAT-MCP](https://github.com/LeonardoLimaMH/PS4-CHEAT-MCP).

**Use só em jogos seus e offline.**

## Jogos de PS4

### STAR WARS Jedi: Survivor
Arquivo: [`PS4/CUSA33778/CUSA33778_01.03.json`](PS4/CUSA33778/CUSA33778_01.03.json) (CUSA33778, **somente** versão 01.03)

| Cheat | O que faz |
|---|---|
| 10 Skill Points | Completa os pontos de habilidade para 10 sempre que você tiver menos |
| Infinite Jumps | Continue apertando pulo no ar depois do pulo duplo. Exige o pulo duplo já liberado |
| Infinite Stims | Mantém os estimulantes de cura no máximo |
| 20 Shop Currency | Mantém o saldo das lojas (fragmentos de Priorita e outros saldos calculados do mesmo jeito) em 20 ou mais |
| Perks Cost 0 Slots | Todos os perks custam 0 slots, então dá para equipar todos |

Nenhum precisa de "Master Code". O "10 Skill Points", o "Infinite Jumps", o "Infinite Stims" e o "Perks Cost 0 Slots" foram
testados pelo menu do GoldHEN. O "20 Shop Currency" foi testado aplicado direto na memória; falta o teste pelo menu.

- Não ligue o "10 Skill Points" junto com o "99 Skill Points" de outros arquivos: os dois alteram o mesmo trecho.
- Compras feitas com o "20 Shop Currency" são reais. Ao desligar, o saldo pode ficar negativo, porque o jogo calcula
  o que você coletou menos o que gastou. Mantenha um save de antes.
- Antes de desligar o "Perks Cost 0 Slots" ou fechar o jogo, **remova os perks extras**. O jogo guarda um contador de
  slots usados: remover um perk equipado de graça, já sem o cheat, desconta o custo cheio e deixa o contador errado.
  Mantenha um save de antes.
- Desligue o "Infinite Jumps" em cenas, chefes e trechos roteirizados. Dá para sair do mapa.

## Mod menu
[`PS4/CUSA33778/modmenu`](PS4/CUSA33778/modmenu): os cheats de Jedi: Survivor em um menu dentro do jogo (L2 + R2 + L3 + R3), com teleporte e viagem rápida.

## Jogos de Android

### War
Pasta: [`Android/War_8.0.37_br.com.grow.war`](Android/War_8.0.37_br.com.grow.war) (`br.com.grow.war`, **somente** versão 8.0.37)

Menu flutuante para a partida offline: define tropas e dá cartas. Exige root. O APK está em
[Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/war-8.0.37-menu-2.0).

### No Man's Sky
Pasta: [`Android/NoMansSky_7.16.7_com.nms.port`](Android/NoMansSky_7.16.7_com.nms.port) (`com.nms.port`, port não oficial, **somente** versão 7.16.7)

Menu flutuante para jogar offline: valores, itens, línguas das raças e redução de perigos. Exige root. O APK está em
[Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/nms-7.16.7-menu-2.1).

### Final Fantasy Tactics: The War of the Lions
Pasta: [`Android/FinalFantasyTactics_2.7.0_com.square_enix.android_googleplay.FFT_en2`](Android/FinalFantasyTactics_2.7.0_com.square_enix.android_googleplay.FFT_en2) (**somente** versão 2.7.0)

Menu flutuante (gil, itens, nível, PP, Bravura e Fé) e tradução 2.0 para português do Brasil, com vídeos legendados. Exige root. O APK e a tradução estão em
[Releases](https://github.com/LeonardoLimaMH/MyCheats/releases/tag/fft-2.7.0-ptbr-2.0).

## Como usar no PS4
1. Ative o FTP do GoldHEN (porta 2121).
2. Veja se já existe `/data/GoldHEN/cheats/json/CUSAxxxxx_VV.VV.json` no console.
   - **Não existe:** envie o arquivo deste repositório para essa pasta.
   - **Já existe:** guarde uma cópia e acrescente os itens de `mods` ao arquivo atual. Substituir apagaria os outros cheats.
3. Feche e reabra o jogo, ligue o cheat no menu e desative o FTP.

O nome do arquivo é o código do jogo e a versão. Em outra versão, os endereços mudam e o jogo pode travar.
Salve antes, de preferência em outro slot.

## Créditos
Os cheats públicos de Pharaoh2k para Jedi: Survivor mostraram o trecho de código usado no "10 Skill Points" e no
"Infinite Stims".
