// Motor do Menu NMS: le e altera a partida pela memoria (com.nms.port 7.16.7). Roda como root.
// Trava: confere o UUID do executavel do jogo; se a versao mudar, para sem alterar nada.
#define _GNU_SOURCE
#include <ctype.h>
#include <dirent.h>
#include <fcntl.h>
#include <poll.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#define PKG "com.nms.port"
// /proc/1/root: o Android esconde do app a pasta de dados dos outros apps, mesmo com root
#define OPC "/proc/1/root/data/data/com.nms.port/files/Library/Application Support/HelloGames/NMS/SETTINGS/GcUserSettingsData.mxml"
#define MUDOU "O jogo mudou de versão e o menu precisa ser atualizado. Nada foi alterado."
typedef uint64_t P;
static const uint8_t UUID[16] = {0xbb,0,0xd0,0xc7,0xa5,0xfa,0x35,0x7a,0x85,0x0e,0x2a,0x8a,0xe0,0x0e,0x70,0xad};
static int fd = -1, parado; static pid_t pid; static P base, dados, ps, inv;
static void solta(void) { if (parado) { kill(pid, SIGCONT); parado = 0; } }
static void sinal(int s) { solta(); _exit(1); }
static void falha(const char *m) { solta(); printf("ERRO|%s\n", m); exit(1); }
static int ler(P a, void *b, size_t n) { return a > 4096 && pread64(fd, b, n, (off64_t)a) == (ssize_t)n; }
static P p8(P a) { P x = 0; ler(a, &x, 8); return x & 0x00ffffffffffffffull; }
static int32_t i4(P a) { int32_t x = 0; ler(a, &x, 4); return x; }
static int i2(P a) { int16_t x = 0; ler(a, &x, 2); return x; }
static float f4(P a) { float x = 0; ler(a, &x, 4); return x; }
static void grava(P a, const void *b, size_t n) { if (a <= 4096 || pwrite64(fd, b, n, (off64_t)a) != (ssize_t)n) falha("Não consegui gravar na memória do jogo."); }
static void g4(P a, int32_t v) { grava(a, &v, 4); }
static void acha_pid(void) {
    DIR *d = opendir("/proc"); struct dirent *e; char b[64]; pid = 0;
    while (d && (e = readdir(d))) { int q = atoi(e->d_name); if (!q) continue; snprintf(b, 64, "/proc/%d/cmdline", q); int f = open(b, O_RDONLY); if (f < 0) continue; char c[64] = ""; read(f, c, 63); close(f); if (!strcmp(c, PKG)) { pid = q; break; } }
    if (d) closedir(d);
}
static void acha(void) {
    char b[600]; if (geteuid()) falha("Sem acesso root. Libere este app no KernelSU."); acha_pid(); if (!pid) falha("O No Man's Sky não está aberto.");
    snprintf(b, sizeof b, "/proc/%d/mem", pid); fd = open(b, O_RDWR); if (fd < 0) falha("Sem acesso root. Libere este app no KernelSU.");
    snprintf(b, sizeof b, "/proc/%d/maps", pid); FILE *f = fopen(b, "r"); if (!f) falha("Sem acesso root. Libere este app no KernelSU.");
    while (!base && fgets(b, sizeof b, f)) { P x, y; char m[5]; if (sscanf(b, "%lx-%lx %4s", &x, &y, m) != 3 || strcmp(m, "r-xp") || y - x < 30u << 20) continue;
        for (P h = x; h < x + (8 << 20); h += 4096) { uint32_t c[5]; if (ler(h, c, 20) && c[0] == 0xfeedfacf && c[1] == 0x0100000c && c[3] == 2) { base = h; break; } } }
    fclose(f); if (!base) falha("O jogo ainda está carregando.");
    uint8_t u[16]; if (!ler(base + 0x10e8, u, 16) || memcmp(u, UUID, 16)) falha(MUDOU);
    dados = p8(base + 0x4618a78); if (!dados) falha("Entre na sua partida primeiro.");
    ps = dados + 0xd80 + 0xaad0; inv = ps + 0x8f8;
    if (i2(inv + 0x50 + 0x80) != 10 || i4(ps + 0x88c) < 1 || i4(inv + 0x290 + 0x8c) < 1) falha("Entre na sua partida primeiro.");
}
// inventarios: 0 traje, 1 nave, 2 porao da nave
static const char *NOME[] = {"Traje", "Nave", "Porão da nave"};
static P loja(int n) {
    int k = i4(p8(inv) + 0x18020); if (k < 0 || k > 11) falha("Nave inesperada na memória. Nada foi alterado.");
    if (n == 0) return inv + 0x50; if (n == 1) return inv + 0x6a20 + 0x240 * k; if (n == 2) return inv + 0x8530 + 0x240 * k;
    falha("Inventário desconhecido."); return 0;
}
typedef struct { P s, e, e2; int w, h, cap, cap2, n, n2; } I;
static int abre(P s, I *r) {
    r->s = s; r->w = i2(s + 0x80); r->h = i2(s + 0x82); r->cap = i4(s + 0x88); r->n = i4(s + 0x8c); r->e = p8(s + 0x90); r->cap2 = i4(s + 0x98); r->n2 = i4(s + 0x9c); r->e2 = p8(s + 0xa0);
    return r->w > 0 && r->w <= 16 && r->h > 0 && r->h <= 16 && r->n >= 0 && r->n <= r->cap && r->cap <= 512 && (!r->n || r->e);
}
typedef struct { char id[16]; int x, y, q; float dano; int max, tipo; uint8_t r[8]; } E48;
static int item(I *a, int i, E48 *e) {
    if (i < 0 || i >= a->n || !ler(a->e + 48 * i, e, 48) || !e->id[0] || !memchr(e->id, 0, 16)) return 0;
    for (char *c = e->id; *c; c++) if (!isupper(*c) && !isdigit(*c) && *c != '_' && *c != '^' && *c != '#') return 0;
    return e->max > 0 && e->tipo >= 0 && e->tipo <= 2;
}
static int valido(I *a, int x, int y) { P b = 0; ler(a->s + 8 * y, &b, 8); return b >> x & 1; }
static int livres(I *a) { int t = 0; for (int y = 0; y < a->h; y++) for (int x = 0; x < a->w; x++) t += valido(a, x, y); return t; }
static void mexeu(void) { P v = 0; if (ler(ps + 0x820, &v, 8)) { v++; grava(ps + 0x820, &v, 8); } }
static void estado(void) {
    printf("OK|%d|%d|%u|%u|%u\n", i4(ps + 0x88c), i4(ps + 0x890), (uint32_t)i4(ps + 0x894), (uint32_t)i4(ps + 0x898), (uint32_t)i4(ps + 0x89c));
    for (int k = 0; k < 3; k++) { I a; E48 e; if (!abre(loja(k), &a)) continue; printf("INV|%d|%s|%d|%d\n", k, NOME[k], a.n, livres(&a));
        for (int i = 0; i < a.n; i++) if (item(&a, i, &e)) printf("ITEM|%d|%d|%s|%d|%d|%d|%d|%d\n", k, i, e.id, e.q, e.max, e.tipo, e.x, e.y); }
}
// recarrega tecnologias (tipo 1). -1 e 1 sao tecnologias sem carga; danificadas ficam como estao
static void recarrega(P s) {
    I a, b; E48 e, f; if (!abre(s, &a)) return;
    for (int i = 0; i < a.n; i++) if (item(&a, i, &e) && e.tipo == 1 && e.q >= 0 && e.q != 1 && e.q < e.max && e.dano == 0)
        if (abre(s, &b) && b.e == a.e && item(&b, i, &f) && !strcmp(e.id, f.id)) g4(b.e + 48 * i + 24, f.max);
}
static void recarrega_tudo(void) {
    // a protecao do traje e a fracao ja gasta de cada perigo (0 cheia, 1 vazia); o item so mostra esse valor
    P z = dados + 0x4c3df0 + 0x24f540 + 0x3558 + 0x24; for (int i = 1; i <= 5; i++) { float x = f4(z + 4 * i); if (x > 0 && x <= 1.5f) g4(z + 4 * i, 0); }
    int k = i4(p8(inv) + 0x18020); recarrega(inv + 0x290); recarrega(inv + 0x710);
    if (k >= 0 && k < 12) recarrega(inv + 0xa030 + 0x240 * k); for (int i = 0; i < 7; i++) recarrega(inv + 0x5a60 + 0x240 * i);
}
static void segura(P a, int *m) { int v = i4(a); if (v > *m) *m = v; else if (v > 0 && v < *m) g4(a, *m); }   // nunca mexe em quem ja morreu (0)
static void manter(int o) {   // 1 vida, 2 escudo, 4 cargas, 8 jetpack. Termina quando o app fecha a entrada ou o jogo sai
    int v = 0, n = 0, e = 0; float jm = 0; struct pollfd p = {0, POLLIN, 0}; printf("OK|ligado\n"); fflush(stdout);
    for (;;) {
        if (poll(&p, 1, 250) != 0) { char c; if (read(0, &c, 1) <= 0) return; }
        if (kill(pid, 0) || p8(base + 0x4618a78) != dados) return;
        if (i2(inv + 0xd0) != 10) continue;   // sem partida carregada
        if (o & 1) { segura(ps + 0x88c, &v); segura(ps + 0x890, &n); } if (o & 2) { int x = i4(ps + 0x888); if (x > e && x < 100000) e = x; else if (x >= 0 && x < e) g4(ps + 0x888, e); }
        if (o & 4) recarrega_tudo();
        if (o & 8) { P a = dados + 0x4c3df0 + 0x24f540 + 0x34e4; float j = f4(a); if (j > jm && j < 1000) jm = j; else if (j >= 0 && j < jm) grava(a, &jm, 4); }
    }
}
// --- palavras alienigenas: o proprio jogo aprende, chamando LearnWordGroup na thread dele ---
// Desvia por instantes a 1a instrucao de cGcPlayer::UpdateShieldsAndFuel (roda a cada quadro) para um codigo
// posto sobre cGcWordGroupKnowledge::ReadModFromFile (o jogo nao usa) e depois devolve tudo como estava.
#define F_QUADRO 0xe063dcull
#define F_APRENDE 0x35489cull
#define F_COVA 0x1dfe934ull
#define T_COVA 368
__asm__(".text\n.balign 8\ncova_i:\n stp x29,x30,[sp,#-0x50]!\n stp x19,x20,[sp,#0x10]\n stp x21,x22,[sp,#0x20]\n str x23,[sp,#0x30]\n str x0,[sp,#0x38]\n str d0,[sp,#0x40]\n str x24,[sp,#0x48]\n mov x29,sp\n"
 " ldr x19,cova_d\n ldr x20,cova_d+8\n ldr x21,cova_d+16\n ldr x22,cova_d+24\n ldr w23,cova_d+32\n ldr x24,cova_d+48\n"
 "1: cbz w21,2f\n ldrh w8,[x24]\n ldr w9,cova_d+56\n cmp w8,w9\n b.hs 2f\n ldr w2,[x20,#0x5c]\n cmp w2,w23\n b.ne 3f\n mov x0,x19\n mov x1,x20\n blr x22\n3: add x20,x20,#0x68\n sub w21,w21,#1\n b 1b\n"
 "2: ldr x24,[sp,#0x48]\n ldr d0,[sp,#0x40]\n ldr x0,[sp,#0x38]\n ldr x23,[sp,#0x30]\n ldp x21,x22,[sp,#0x20]\n ldp x19,x20,[sp,#0x10]\n ldp x29,x30,[sp],#0x50\n sub sp,sp,#0xa0\n ldr x16,cova_d+40\n br x16\n .balign 8\ncova_d: .space 64\ncova_f:\n");
extern const uint8_t cova_i[], cova_d[], cova_f[];
static uint8_t antes[T_COVA]; static int desviado, ocupada; static const uint32_t ORIG = 0xd10283ff;   // sub sp, sp, #0xa0
static P onde = F_QUADRO; static uint32_t orig = 0xd10283ff;
static void devolve(void) {
    if (desviado) { pwrite64(fd, &orig, 4, (off64_t)(base + onde)); desviado = 0; if (parado) solta(); sleep(1); }   // espera o jogo sair do codigo antes de apaga-lo
    if (ocupada) { pwrite64(fd, antes, T_COVA, (off64_t)(base + F_COVA)); ocupada = 0; }
}
static void sinal2(int s) { devolve(); solta(); _exit(1); }
static int sabe(int raca) { uint16_t x = 0; ler(ps + 0x18518 + 2 * raca, &x, 2); return x; }
static void palavras(void) {
    static const int R[] = {0, 1, 2, 8, 4}; P t = p8(dados + 0xbd0), e = p8(t); int n = i4(t + 8); if (n < 1000 || n > 20000) return; uint8_t *d = malloc(n * 0x68); if (!ler(e, d, n * 0x68)) return;
    for (int k = 0; k < 5; k++) { int c = 0; for (int i = 0; i < n; i++) if (*(int32_t *)(d + i * 0x68 + 0x5c) == R[k]) { int j = i - 1; for (; j >= 0; j--) if (*(int32_t *)(d + j * 0x68 + 0x5c) == R[k] && !memcmp(d + j * 0x68, d + i * 0x68, 32)) break; c += j < 0; } printf("LINGUA|%d|%d|%d\n", R[k], sabe(R[k]), c); }
    free(d);
}
static void aprende(int raca, int qtd) {   // qtd 0 = todas. Para no total pedido, entao rodar em varios quadros nao passa da conta
    if (raca != 0 && raca != 1 && raca != 2 && raca != 4 && raca != 8) falha("Língua desconhecida.");
    P t = p8(dados + 0xbd0), e = p8(t); int n = i4(t + 8); if (n < 1000 || n > 20000 || !e) falha("Dicionário inesperado. Nada foi alterado.");
    uint8_t *d = malloc(n * 0x68); if (!ler(e, d, n * 0x68)) falha("Dicionário inesperado. Nada foi alterado.");
    for (int i = 0; i < n; i++) { uint8_t *x = d + i * 0x68; uint32_t q = *(uint32_t *)(x + 0x5c); if (!*x || !memchr(x, 0, 32) || q > 8) falha("Dicionário inesperado. Nada foi alterado."); } free(d);
    uint32_t a = 0, b = 0, f = 0; ler(base + F_QUADRO, &a, 4); ler(base + F_APRENDE, &b, 4); ler(base + F_COVA, &f, 4);
    if (a != ORIG || b != 0xd10243ff || !f || !ler(base + F_COVA, antes, T_COVA)) falha("O código do jogo está diferente do esperado. Nada foi alterado.");
    uint8_t c[T_COVA]; size_t z = cova_f - cova_i; if (z > T_COVA) falha("Erro interno."); memcpy(c, cova_i, z); P *v = (P *)(c + (cova_d - cova_i));
    v[0] = ps; v[1] = e; v[2] = n; v[3] = base + F_APRENDE; v[4] = raca; v[5] = base + F_QUADRO + 4; v[6] = ps + 0x18518 + 2 * raca; int alvo = qtd > 0 ? sabe(raca) + qtd : 60000; if (alvo > 60000) alvo = 60000; v[7] = alvo;
    signal(SIGTERM, sinal2); signal(SIGINT, sinal2); signal(SIGHUP, sinal2); atexit(devolve);
    uint32_t salto = 0x14000000 | (((F_COVA - F_QUADRO) >> 2) & 0x3ffffff); int ini = sabe(raca), ant = -1, igual = 0;
    ocupada = 1; grava(base + F_COVA, c, z); desviado = 1; g4(base + F_QUADRO, salto); solta();
    for (int i = 0; i < 60 && igual < 6 && sabe(raca) < alvo; i++) { usleep(200000); int k = sabe(raca); igual = k > ini && k == ant ? igual + 1 : 0; ant = k; if (kill(pid, 0)) falha("O jogo fechou."); if (i > 25 && k == ini) break; }
    devolve(); ler(base + F_QUADRO, &a, 4); if (a != ORIG) falha("Não consegui desfazer o desvio. Salve e reabra o jogo.");
    if (sabe(raca) == ini) falha("Nada mudou. Ou você já sabe todas, ou o jogo está pausado: volte a jogar, a pé, e tente de novo.");
}
// --- chamada generica: o proprio jogo executa uma funcao dele, uma vez, dentro de cGcGameState::Update ---
#define F_GS 0x275e80ull
#define F_SALVA 0x2765c4ull
#define F_DASUB 0x340470ull
#define F_DAPRO 0x340704ull
#define F_TROCA 0x30c72cull
#define F_TIRA 0x30d4fcull
#define F_MAXIMO 0x2a6a5cull
#define BLOCO 0x4efb800ull   // sobra no fim da area de dados do jogo, sempre zerada
static const uint32_t ORIG2 = 0x6dba23e9;   // stp d9, d8, [sp, #-0x60]!
__asm__(".text\n.balign 8\nch_i:\n stp x29,x30,[sp,#-0x40]!\n str x19,[sp,#0x10]\n str x0,[sp,#0x18]\n str d0,[sp,#0x20]\n mov x29,sp\n ldr x19,ch_d\n ldr w8,[x19]\n cmp w8,#1\n b.ne 1f\n mov w8,#2\n str w8,[x19]\n"
 " sub sp,sp,#0x10\n ldr x8,[x19,#80]\n str x8,[sp]\n ldp x0,x1,[x19,#16]\n ldp x2,x3,[x19,#32]\n ldp x4,x5,[x19,#48]\n ldp x6,x7,[x19,#64]\n ldr x8,[x19,#8]\n blr x8\n add sp,sp,#0x10\n str x0,[x19,#88]\n mov w8,#3\n dmb ish\n str w8,[x19]\n"
 "1: ldr d0,[sp,#0x20]\n ldr x0,[sp,#0x18]\n ldr x19,[sp,#0x10]\n ldp x29,x30,[sp],#0x40\n stp d9,d8,[sp,#-0x60]!\n ldr x16,ch_d+8\n br x16\n .balign 8\nch_d: .space 16\nch_f:\n");
extern const uint8_t ch_i[], ch_d[], ch_f[];
static uint32_t cod(P a) { uint32_t x = 0; ler(base + a, &x, 4); return x; }
static P chama(P f, const P *a, int n) {
    if (cod(F_GS) != ORIG2 || cod(F_SALVA) != 0xd10403ff || cod(F_DASUB) != 0xd101c3ff || cod(F_DAPRO) != 0xd101c3ff || cod(F_TROCA) != 0xd101c3ff || cod(F_TIRA) != 0xa9bd57f6 || cod(F_MAXIMO) != 0xa9be4ff4 || !cod(F_COVA) || !ler(base + F_COVA, antes, T_COVA)) falha("O código do jogo está diferente do esperado. Nada foi alterado.");
    P b[12] = {1, base + f}; for (int i = 0; i < n; i++) b[2 + i] = a[i]; P d[2] = {base + BLOCO, base + F_GS + 4}, z[12] = {0}, v[12];
    if (!ler(base + BLOCO, v, 96) || memcmp(v, z, 96)) falha("Área inesperada na memória. Reabra o jogo e tente de novo.");
    uint8_t c[T_COVA]; size_t t = ch_f - ch_i; if (t > T_COVA) falha("Erro interno."); memcpy(c, ch_i, t); memcpy(c + (ch_d - ch_i), d, 16);
    signal(SIGTERM, sinal2); signal(SIGINT, sinal2); signal(SIGHUP, sinal2); atexit(devolve); onde = F_GS; orig = ORIG2;
    grava(base + BLOCO, b, 96); ocupada = 1; grava(base + F_COVA, c, t); desviado = 1; g4(base + F_GS, 0x14000000 | (((F_COVA - F_GS) >> 2) & 0x3ffffff));
    int e = 1; for (int i = 0; i < 100 && e != 3; i++) { usleep(40000); e = i4(base + BLOCO); if (kill(pid, 0)) { desviado = ocupada = 0; falha("O jogo fechou."); } if (i > 60 && e == 1) break; }
    devolve(); e = i4(base + BLOCO); ler(base + BLOCO, v, 96); if (e != 2) grava(base + BLOCO, z, 96);
    if (cod(F_GS) != ORIG2) falha("Não consegui desfazer o desvio. Reabra o jogo.");
    if (e == 1) falha("O jogo está parado. Volte a jogar, sem menu do jogo aberto, e tente de novo."); if (e != 3) falha("O jogo não respondeu a tempo. Confira na partida.");
    return v[11];
}
// tabelas robin_hood do jogo: chave de k bytes + ponteiro; um byte de controle por casa (0 = vazia)
static uint8_t *tabela(P t, int k, int *cap) {
    P v = p8(t + 8), f = p8(t + 16); *cap = 0; if (!v || f <= v || f - v > 16u << 20 || (f - v) % (k + 8)) falha("Tabela inesperada na memória. Nada foi alterado.");
    int n = (f - v) / (k + 8); uint8_t *d = malloc(f - v), *c = malloc(n); if (!ler(v, d, f - v) || !ler(f, c, n)) falha("Tabela inesperada na memória. Nada foi alterado.");
    for (int i = 0; i < n; i++) if (!c[i]) d[i * (k + 8)] = 0; free(c); *cap = n; return d;
}
static P ponteiro(const uint8_t *e, int k) { P x; memcpy(&x, e + k, 8); return x & 0x00ffffffffffffffull; }
static P real(void) { return dados + 0x60; }
static const struct { int tab, id, nome; } TI[] = {{0x330, 0xc8, 0x154}, {0, 0, 0}, {0x3d8, 0x150, 0x270}};   // 0 substancia, 2 produto
static uint32_t mistura(const uint8_t *s) { uint32_t h = 2166136261u; for (int i = 0; i < 32 && s[i]; i++) h = (h ^ s[i]) * 16777619u; return h & 0x3ffff; }
// contadores internos do jogo (reputacao, povoado, moedas) que ficam na tabela de materiais mas nao sao itens
static int contador(const char *e) { static const char *N[] = {"SET_", "TEAM_", "UNITS", "QUICKSILVER", "TECHFRAG", "NEW_PERK", 0}; for (int i = 0; N[i]; i++) if (!strncmp(e, N[i], strlen(N[i]))) return 1; return strstr(e, "_STAND") != 0; }
static void itens(void) {   // ITEMDB|tipo|ID|nome no idioma do jogo
    int n, m; uint8_t *t = tabela(p8(base + 0x3cbf688) + 0x2218, 32, &n); int *h = calloc(0x40000, sizeof(int)); if (n > 0x30000) falha("Tabela inesperada na memória. Nada foi alterado.");
    for (int i = 0; i < n; i++) if (t[i * 40]) { uint32_t j = mistura(t + i * 40); while (h[j]) j = (j + 1) & 0x3ffff; h[j] = i + 1; }
    printf("OK|itens\n");
    for (int k = 0; k <= 2; k += 2) { uint8_t *d = tabela(real() + TI[k].tab, 16, &m);
        for (int i = 0; i < m; i++) { uint8_t *e = d + i * 24; if (!*e || memchr(e, '#', 16) || !memchr(e, 0, 16) || (!k && contador((char *)e))) continue; uint8_t c[33] = ""; char s[240] = "", o[240]; ler(ponteiro(e, 16) + TI[k].nome, c, 32); int z = 0;
            if (*c) for (uint32_t j = mistura(c); h[j]; j = (j + 1) & 0x3ffff) if (!strncmp((char *)t + (h[j] - 1) * 40, (char *)c, 32)) { P x = ponteiro(t + (h[j] - 1) * 40, 32); for (int g = sizeof s - 1; g > 0 && !ler(x, s, g); g /= 2); break; }
            s[239] = 0; for (int j = 0, tag = 0; s[j]; j++) { if (s[j] == '<') tag = 1; else if (s[j] == '>') tag = 0; else if (!tag) o[z++] = s[j] == '|' || (uint8_t)s[j] < 32 ? ' ' : s[j]; } o[z] = 0; printf("ITEMDB|%d|%s|%s\n", k, e, o); }
        free(d); }
}
static int dado[2];
static P acha_item(int tipo, const char *id) {
    int m; if ((tipo != 0 && tipo != 2) || strlen(id) > 15 || (!tipo && contador(id))) falha("Item desconhecido.");
    uint8_t *d = tabela(real() + TI[tipo].tab, 16, &m); P q = 0; for (int i = 0; i < m; i++) if (d[i * 24] && !strncmp((char *)d + i * 24, id, 16)) q = ponteiro(d + i * 24, 16); free(d);
    char c[17] = ""; if (!q || !ler(q + TI[tipo].id, c, 16) || strcmp(c, id)) falha("Item desconhecido."); return q;
}
static const int ESC[] = {0, 4, 6};   // eInventoryChoice: traje, nave, porao
// op 0 muda a quantidade, 1 joga fora, 2 troca por outro item. O espaco e achado pela posicao e conferido pelo ID
static void mexe(int op, int inv_, int x, int y, const char *id, int tipo, const char *novo, int qt) {
    I s; E48 e; int i; if (inv_ < 0 || inv_ > 2) falha("Inventário desconhecido."); if (!abre(loja(inv_), &s)) falha("Esse inventário não está disponível.");
    for (i = 0; i < s.n; i++) if (item(&s, i, &e) && e.x == x && e.y == y) break;
    if (i == s.n || strcmp(e.id, id)) falha("Esse item mudou de lugar ou acabou. A lista foi atualizada; escolha de novo.");
    if (op != 1 && e.tipo == 1) falha("Tecnologia não tem quantidade nem troca. Jogue fora e adicione outro item."); if (op != 1 && (qt < 1 || qt > 99999)) falha("Escolha uma quantidade de 1 a 99.999.");
    P el = base + BLOCO + 0x100, ha = base + BLOCO + 0x140; struct { P loja; int esc, qual; } h = {0, ESC[inv_], inv_ ? i4(p8(inv) + 0x18020) : -1}; E48 n = e;
    if (op == 2) {
        acha_item(tipo, novo); memset(n.id, 0, 16); strcpy(n.id, novo); n.tipo = tipo; n.dano = 0; grava(el, &n, 48); P a[2] = {s.s, el}; int m = (int)chama(F_MAXIMO, a, 2); if (m < 1 || m > 1000000) falha("O jogo não informou o limite desse item. Nada foi alterado."); n.max = m;
        I t; E48 f; if (!abre(s.s, &t) || !item(&t, i, &f) || memcmp(&f, &e, 48)) falha("O item mudou enquanto eu trocava. Nada foi alterado; tente de novo.");
    }
    if (op != 1) { n.q = qt > n.max ? n.max : qt; dado[0] = n.q; dado[1] = qt; }
    grava(el, &n, 48); grava(ha, &h, 16); P a[3] = {inv, ha, el}; chama(op == 1 ? F_TIRA : F_TROCA, a, 3); uint8_t z[80] = {0}; grava(el, z, 80); mexeu();
    if (!abre(s.s, &s)) return; for (i = 0; i < s.n; i++) if (item(&s, i, &e) && e.x == x && e.y == y) break;
    if (op == 1 ? i < s.n : i == s.n || strcmp(e.id, n.id)) falha("O jogo não aceitou a mudança. Confira o inventário.");
}
static void dar(int inv_, int tipo, const char *id, int qt) {
    if (inv_ < 0 || inv_ > 2) falha("Inventário desconhecido."); if (qt < 1 || qt > 99999) falha("Escolha uma quantidade de 1 a 99.999.");
    I s; if (!abre(loja(inv_), &s)) falha("Esse inventário não está disponível."); P q = acha_item(tipo, id);
    P a[5] = {ps, ESC[inv_], q, qt, 0}; int r = (int)chama(tipo ? F_DAPRO : F_DASUB, a, 5); if (r < 0) r = 0; if (r > qt) r = qt; dado[0] = qt - r; dado[1] = qt;
}
#define PSAVE "/proc/1/root/data/data/com.nms.port/files/Library/Application Support/HelloGames/NMS"
static int64_t mais_novo(void) { int64_t m = 0; DIR *d = opendir(PSAVE); struct dirent *e; char b[600]; struct stat s; while (d && (e = readdir(d))) { size_t n = strlen(e->d_name); if (strncmp(e->d_name, "save", 4) || n < 4 || strcmp(e->d_name + n - 3, ".hg")) continue; snprintf(b, 600, "%s/%s", PSAVE, e->d_name); if (!stat(b, &s)) { int64_t t = s.st_mtim.tv_sec * 1000000000ll + s.st_mtim.tv_nsec; if (t > m) m = t; } } if (d) closedir(d); return m; }
static void salvar(void) {   // os mesmos argumentos que o farol e a nave usam
    P sim = dados + 0x4c3df0, g = dados + 0xd80, w = g + 0x4b5074; int x = i4(sim + 0x24c000 + 0x1f9c);
    if (i4(sim + 0x24c000 + 0x1f8c) || x == 2 || x == 3) falha("Não dá para salvar durante uma viagem ou carregamento. Espere chegar e tente de novo.");
    if (i4(ps + 0x88c) < 1) falha("Não dá para salvar com o personagem morto.");
    if (p8(w + 4)) falha("O jogo já está salvando. Espere um instante e tente de novo.");
    int64_t antes_ = mais_novo(); P a[9] = {g, 0x50, 1, 0, 0, 0, 0, 0, 0xffffffffu}; P r = chama(F_SALVA, a, 9); if (!(r & 0xff)) falha("O jogo recusou salvar agora. Tente de novo em outro momento.");
    for (int i = 0; i < 80; i++) { usleep(100000); if (mais_novo() > antes_ && !p8(w + 4)) { printf("OK|salvo\n"); return; } } falha("O jogo aceitou o pedido, mas não vi o arquivo do save mudar. Confira antes de fechar o jogo.");
}
// --- perigos do ambiente: tempos (s) ate gastar a protecao e entre danos. Multiplicar o tempo reduz o efeito.
// So na memoria: volta ao normal quando o jogo fecha
static const char *PN[] = {"NOOXYDAMAGE", "EXTREMEHEATDMG", "EXTREMECOLDDMG", "TOXICGASDMG", "RADIATIONDMG"};
static const float PO[2][6] = {{10, 10, 180, 180, 10, 10}, {50, 20, 540, 40, 50, 20}};
static P perigo(int i, float *k) {   // i 1..5; devolve a entrada e quanto os tempos estao multiplicados
    P e = p8(dados + 0x4c3df0 + 0x24f540 + 0x3558 + 8) + 0x50 * i; char n[17] = ""; float v[6]; const float *o = PO[i > 1];
    if (!ler(e, n, 16) || strcmp(n, PN[i - 1]) || !ler(e + 0x10, v, 24)) return 0;
    *k = v[2] / o[2]; if (!(*k > .99f)) return 0; for (int j = 0; j < 6; j++) { float q = v[j] / o[j] / *k; if (!(q > .99f && q < 1.01f)) return 0; } return e;
}
static void perigos(void) { float k; for (int i = 1; i <= 5; i++) if (perigo(i, &k)) printf("PERIGO|%d|%d\n", i, k > 1000 ? 100 : (int)(100 - 100 / k + .5f)); }
static void reduz(int i, int pct) {
    if (i < 0 || i > 5 || pct < 0 || pct > 100) falha("Valor inválido."); float k, f = pct == 100 ? 1e6f : 100.f / (100 - pct); int a = i ? i : 1, b = i ? i : 5;
    for (int j = a; j <= b; j++) if (!perigo(j, &k)) falha("Tabela de perigos inesperada. Nada foi alterado.");
    for (int j = a; j <= b; j++) { P e = perigo(j, &k); float v[6]; for (int x = 0; x < 6; x++) v[x] = PO[j > 1][x] * f; grava(e + 0x10, v, 24); }
}
static void idioma(const char *q) {
    static const char *L[] = {"Default", "BrazilianPortuguese", "Portuguese", "USEnglish", "English", "LatinAmericanSpanish", "French", 0}; int ok = 0; for (int i = 0; L[i]; i++) ok |= !strcmp(L[i], q); if (!ok) falha("Idioma desconhecido.");
    acha_pid(); if (pid) falha("Feche o jogo por completo antes de trocar o idioma, porque ele regrava as opções.");
    int f = open(OPC, O_RDWR); struct stat s; if (f < 0 || fstat(f, &s) || s.st_size > 1 << 20) falha("Não achei as opções do jogo.");
    char *t = calloc(1, s.st_size + 1); if (read(f, t, s.st_size) != s.st_size) falha("Não consegui ler as opções do jogo.");
    char *a = strstr(t, "name=\"Language\" value=\"TkLanguages\""), *b = a ? strstr(a + 20, "name=\"Language\" value=\"") : 0, *c; if (!b || b - a > 200) falha(MUDOU);
    b += 23; c = strchr(b, '"'); if (!c || c - b > 30) falha(MUDOU);
    char *n = malloc(s.st_size + 64); size_t k = b - t; memcpy(n, t, k); strcpy(n + k, q); strcat(n + k, c); size_t z = strlen(n);
    // "wx" so cria se nao existir: a primeira copia, original, nunca e sobrescrita
    char copia[400]; snprintf(copia, 400, "%s.menu-original", OPC); FILE *g = fopen(copia, "wx"); if (g) { fwrite(t, 1, s.st_size, g); fclose(g); chown(copia, s.st_uid, s.st_gid); chmod(copia, 0600); }
    if (pwrite(f, n, z, 0) != (ssize_t)z || ftruncate(f, z)) falha("Não consegui gravar as opções do jogo."); close(f); printf("OK|idioma\n");
}
#ifdef TESTE
static void tira(int inv_, int tipo, const char *id, int qt) {   // so para desfazer os testes
    E48 e; memset(&e, 0, 48); strcpy(e.id, id); e.x = e.y = -1; e.q = qt; e.max = 9999; e.tipo = tipo; e.r[1] = 1; P x = base + BLOCO + 0x100; grava(x, &e, 48);
    P a[5] = {ps, ESC[inv_], x, 0xffffffffffffffffull, 0}; int r = (int)chama(0x33f05c, a, 5); memset(&e, 0, 48); grava(x, &e, 48); printf("TIRA|%d\n", r);
}
#endif
int main(int c, char **v) {
    const char *q = c > 1 ? v[1] : "estado"; long a = c > 2 ? atol(v[2]) : 0;
    signal(SIGTERM, sinal); signal(SIGINT, sinal); signal(SIGHUP, sinal); signal(SIGPIPE, sinal);
    if (!strcmp(q, "idioma")) { idioma(c > 2 ? v[2] : ""); return 0; }
    acha(); if (!strcmp(q, "estado")) { estado(); palavras(); perigos(); return 0; }
    if (!strcmp(q, "manter")) { manter(a); return 0; }
    if (!strcmp(q, "itens")) { itens(); return 0; }
    if (!strcmp(q, "salvar")) { salvar(); return 0; }
    if (!strcmp(q, "dar") && c > 5) { dar(a, atoi(v[3]), v[4], atoi(v[5])); goto fim; }
    if (!strcmp(q, "mudar") && c > 6) { mexe(0, a, atoi(v[3]), atoi(v[4]), v[5], 0, 0, atoi(v[6])); goto fim; }
    if (!strcmp(q, "fora") && c > 5) { mexe(1, a, atoi(v[3]), atoi(v[4]), v[5], 0, 0, 0); goto fim; }
    if (!strcmp(q, "trocar") && c > 8) { mexe(2, a, atoi(v[3]), atoi(v[4]), v[5], atoi(v[6]), v[7], atoi(v[8])); goto fim; }
#ifdef TESTE
    if (!strcmp(q, "tira")) { tira(a, atoi(v[3]), v[4], atoi(v[5])); goto fim; }
#endif
    atexit(solta); parado = 1; kill(pid, SIGSTOP); usleep(20000);
    if (!strcmp(q, "unidades") || !strcmp(q, "nanites") || !strcmp(q, "mercurio")) {
        P x = ps + (*q == 'u' ? 0x894 : *q == 'n' ? 0x898 : 0x89c); int64_t t = (int64_t)(uint32_t)i4(x) + a; g4(x, (int32_t)(uint32_t)(t < 0 ? 0 : t > 4000000000ll ? 4000000000ll : t)); mexeu();
    } else if (!strcmp(q, "carregar")) { recarrega_tudo(); mexeu(); }
    else if (!strcmp(q, "completar")) { I s; E48 e; if (!abre(loja(a), &s)) falha("Inventário inesperado. Nada foi alterado."); if (!s.n) falha("Esse inventário está vazio."); for (int i = 0; i < s.n; i++) if (item(&s, i, &e) && e.tipo != 1 && e.q < e.max) g4(s.e + 48 * i + 24, e.max); mexeu(); }
    else if (!strcmp(q, "espacos")) {
        I s; if (!abre(loja(0), &s) || s.w != 10 || s.h != 12) falha("Inventário inesperado. Nada foi alterado."); if (livres(&s) != i2(s.s + 0x84)) falha("Contagem de espaços inesperada. Nada foi alterado.");
        for (int y = 0; y < s.h; y++) { P b = 0; ler(s.s + 8 * y, &b, 8); b |= (1ull << s.w) - 1; grava(s.s + 8 * y, &b, 8); } int16_t t = s.w * s.h; grava(s.s + 0x84, &t, 2); mexeu();
    } else if (!strcmp(q, "aprender")) aprende(a, c > 3 ? atoi(v[3]) : 0);
    else if (!strcmp(q, "perigo") && c > 3) reduz(a, atoi(v[3]));
    else falha("Comando desconhecido.");
    solta();
fim: estado(); if (dado[1]) printf("DADO|%d|%d\n", dado[0], dado[1]); palavras(); perigos(); return 0;
}
