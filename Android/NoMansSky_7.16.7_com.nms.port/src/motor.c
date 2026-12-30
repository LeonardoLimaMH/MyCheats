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
#define OPC "/data/data/com.nms.port/files/Library/Application Support/HelloGames/NMS/SETTINGS/GcUserSettingsData.mxml"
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
static void sem_multi(void) {   // opcao de rede do jogo: com ela ligada o menu nao age
    char l[300]; FILE *f = fopen(OPC, "r"); if (!f) falha("Não consegui conferir a opção de multiplayer do jogo.");
    int ok = 0; while (fgets(l, 300, f)) if (strstr(l, "name=\"Multiplayer\"")) ok = strstr(l, "\"false\"") != 0;
    fclose(f); if (!ok) falha("O multiplayer está ligado. Desligue nas opções de rede do jogo para usar o menu.");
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
        for (int i = 0; i < a.n; i++) if (item(&a, i, &e)) printf("ITEM|%d|%d|%s|%d|%d|%d\n", k, i, e.id, e.q, e.max, e.tipo); }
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
    int v = 0, n = 0, e = 0, volta = 0; float jm = 0; struct pollfd p = {0, POLLIN, 0}; printf("OK|ligado\n"); fflush(stdout);
    for (;;) {
        if (poll(&p, 1, 250) != 0) { char c; if (read(0, &c, 1) <= 0) return; }
        if (kill(pid, 0) || p8(base + 0x4618a78) != dados) return;
        if (++volta % 40 == 0) sem_multi();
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
static void devolve(void) {
    if (desviado) { pwrite64(fd, &ORIG, 4, (off64_t)(base + F_QUADRO)); desviado = 0; if (parado) solta(); sleep(1); }   // espera o jogo sair do codigo antes de apaga-lo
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
int main(int c, char **v) {
    const char *q = c > 1 ? v[1] : "estado"; long a = c > 2 ? atol(v[2]) : 0;
    signal(SIGTERM, sinal); signal(SIGINT, sinal); signal(SIGHUP, sinal); signal(SIGPIPE, sinal);
    if (!strcmp(q, "idioma")) { idioma(c > 2 ? v[2] : ""); return 0; }
    acha(); if (!strcmp(q, "estado")) { estado(); palavras(); perigos(); return 0; }
    sem_multi(); if (!strcmp(q, "manter")) { manter(a); return 0; }
    atexit(solta); parado = 1; kill(pid, SIGSTOP); usleep(20000);
    if (!strcmp(q, "unidades") || !strcmp(q, "nanites") || !strcmp(q, "mercurio")) {
        P x = ps + (*q == 'u' ? 0x894 : *q == 'n' ? 0x898 : 0x89c); int64_t t = (int64_t)(uint32_t)i4(x) + a; g4(x, (int32_t)(uint32_t)(t < 0 ? 0 : t > 4000000000ll ? 4000000000ll : t)); mexeu();
    } else if (!strcmp(q, "carregar")) { recarrega_tudo(); mexeu(); }
    else if (!strcmp(q, "completar")) { I s; E48 e; if (!abre(loja(a), &s)) falha("Inventário inesperado. Nada foi alterado."); if (!s.n) falha("Esse inventário está vazio."); for (int i = 0; i < s.n; i++) if (item(&s, i, &e) && e.tipo != 1 && e.q < e.max) g4(s.e + 48 * i + 24, e.max); mexeu(); }
    else if (!strcmp(q, "espacos")) {
        I s; if (!abre(loja(0), &s) || s.w != 10 || s.h != 12) falha("Inventário inesperado. Nada foi alterado."); if (livres(&s) != i2(s.s + 0x84)) falha("Contagem de espaços inesperada. Nada foi alterado.");
        for (int y = 0; y < s.h; y++) { P b = 0; ler(s.s + 8 * y, &b, 8); b |= (1ull << s.w) - 1; grava(s.s + 8 * y, &b, 8); } int16_t t = s.w * s.h; grava(s.s + 0x84, &t, 2); mexeu();
    } else if (!strcmp(q, "novo") && c > 4) {
        I s; E48 e, d; const char *id = v[3]; int qt = atoi(v[4]), i, x, y; if (!abre(loja(a), &s)) falha("Inventário inesperado. Nada foi alterado.");
        if (strlen(id) > 15) falha("Item desconhecido."); for (const char *k = id; *k; k++) if (!isupper(*k) && !isdigit(*k) && *k != '_') falha("Item desconhecido.");
        for (i = 0; i < s.n; i++) if (item(&s, i, &e) && !strcmp(e.id, id) && e.q < e.max) { long t = (long)e.q + qt; g4(s.e + 48 * i + 24, t > e.max ? e.max : t); mexeu(); goto fim; }
        if (!s.n) falha("Esse inventário está vazio. Pegue qualquer item no jogo primeiro e tente de novo.");
        if (s.n >= s.cap) falha("O jogo ainda não reservou memória para mais um item. Pegue mais um item diferente no jogo e tente de novo.");
        for (y = 0; y < s.h; y++) for (x = 0; x < s.w; x++) { if (!valido(&s, x, y)) continue; for (i = 0; i < s.n; i++) if (i4(s.e + 48 * i + 16) == x && i4(s.e + 48 * i + 20) == y) break; if (i == s.n) goto vaga; }
        falha("Não há espaço livre nesse inventário.");
    vaga: memset(&e, 0, 48); strcpy(e.id, id); e.x = x; e.y = y; e.max = 9999; for (i = 0; i < s.n; i++) if (item(&s, i, &d) && d.tipo == 0) { e.max = d.max; break; }
        e.q = qt < 1 ? 1 : qt > e.max ? e.max : qt; e.r[1] = 1; memset(&d, 0, 48); d.x = x; d.y = y; d.max = 100; d.r[1] = 1;   // "antes: vazio", como o jogo registra
        grava(s.e + 48 * s.n, &e, 48); if (s.e2 && s.n2 >= 0 && s.n2 < s.cap2 && s.cap2 <= 512) { grava(s.e2 + 48 * s.n2, &d, 48); g4(s.s + 0x9c, s.n2 + 1); } g4(s.s + 0x8c, s.n + 1); mexeu();
    } else if (!strcmp(q, "aprender")) aprende(a, c > 3 ? atoi(v[3]) : 0);
    else if (!strcmp(q, "perigo") && c > 3) reduz(a, atoi(v[3]));
    else falha("Comando desconhecido.");
fim: solta(); estado(); palavras(); perigos(); return 0;
}
