// Motor do menu do War: le e altera a partida OFFLINE (br.com.grow.war 8.0.37) pela memoria. Roda como root.
// Trava: so age quando GameManager.SERVER e um LocalServer, a partida que roda no proprio aparelho.
#define _GNU_SOURCE
#include <dirent.h>
#include <fcntl.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#define PKG "br.com.grow.war"
#define TEXTO 0x19a4000ull      // inicio do codigo da libil2cpp.so em relacao a base
#define GLOBAL 0x435d698ull     // ponteiro para a classe GameManager
typedef uint64_t P;
static int fd = -1, parado; static pid_t pid;
static void solta(void) { if (parado) { kill(pid, SIGCONT); parado = 0; } }
static void falha(const char *m) { solta(); printf("ERRO|%s\n", m); exit(1); }
static int ler(P a, void *b, size_t n) { return a && pread64(fd, b, n, (off64_t)a) == (ssize_t)n; }
static P p8(P a) { P x = 0; ler(a, &x, 8); return x & 0x00ffffffffffffffull; }
static int32_t i4(P a) { int32_t x = 0; ler(a, &x, 4); return x; }
static uint8_t u1(P a) { uint8_t x = 0; ler(a, &x, 1); return x; }
static void grava(P a, const void *b, size_t n) { if (!a || pwrite64(fd, b, n, (off64_t)a) != (ssize_t)n) falha("Não consegui gravar na memória do jogo."); }
static void g4(P a, int32_t v) { grava(a, &v, 4); }
static void g8(P a, P v) { grava(a, &v, 8); }
static void nome(P k, char *o) { o[0] = 0; P s = p8(k + 0x10); for (int i = 0; i < 63; i++) { if (!ler(s + i, o + i, 1) || !o[i]) { o[i] = 0; return; } } o[63] = 0; }
static int eh(P o, const char *n) { char b[64]; P k = p8(o); if (!k) return 0; nome(k, b); return !strcmp(b, n); }
// campo tem de existir com esse nome nesse lugar: se o jogo for atualizado, o motor para em vez de gravar no lugar errado
static void campo(P o, const char *n, int off) {
    P f = p8(p8(o) + 0x80); char b[80];
    for (int i = 0; f && i < 90; i++) { P s = p8(f + 32 * i); if (!s) break; if (i4(f + 32 * i + 24) != off) continue;
        memset(b, 0, sizeof b); for (int j = 0; j < 79 && ler(s + j, b + j, 1) && b[j]; j++); if (strstr(b, n)) return; }
    falha("O jogo mudou de versão e o menu precisa ser atualizado. Nada foi alterado.");
}
static void texto(P s, char *o, int max) {
    int n = i4(s + 16), k = 0; if (n < 0 || n > 400) n = 0;
    for (int i = 0; i < n && k < max - 4; i++) { uint16_t c = 0; ler(s + 20 + 2 * i, &c, 2); if (c == '|' || c < 32) c = ' ';
        if (c < 128) o[k++] = c; else if (c < 2048) { o[k++] = 0xC0 | c >> 6; o[k++] = 0x80 | (c & 63); } else { o[k++] = 0xE0 | c >> 12; o[k++] = 0x80 | (c >> 6 & 63); o[k++] = 0x80 | (c & 63); } }
    o[k] = 0;
}
typedef struct { P l, it; int n, cap; } L;
static L lista(P l) { L r = {l, p8(l + 0x10), i4(l + 0x18), 0}; r.cap = i4(r.it + 0x18); if (!l || !eh(l, "List`1") || r.n < 0 || r.n > r.cap || r.cap > 4096) falha("Lista inesperada na memória. Nada foi alterado."); return r; }
static P el(L l, int i) { return p8(l.it + 0x20 + 8 * i); }
static void tam(L *l, int n) { g4(l->l + 0x18, n); g4(l->l + 0x1c, i4(l->l + 0x1c) + 1); l->n = n; }
static P gm, srv, gs, eu, euS; static int vez, fase;
static void acha(void) {
    DIR *d = opendir("/proc"); struct dirent *e; char b[600];
    while (d && (e = readdir(d))) { int q = atoi(e->d_name); if (!q) continue; snprintf(b, sizeof b, "/proc/%d/cmdline", q); int f = open(b, O_RDONLY); if (f < 0) continue; char c[64] = ""; read(f, c, 63); close(f); if (!strcmp(c, PKG)) { pid = q; break; } }
    if (d) closedir(d); if (!pid) falha("O War não está aberto.");
    snprintf(b, sizeof b, "/proc/%d/maps", pid); FILE *f = fopen(b, "r"); P base = 0; if (!f) falha("Sem acesso root. Libere este app no KernelSU.");
    while (fgets(b, sizeof b, f)) if (strstr(b, "libil2cpp.so") && strstr(b, "r-xp")) { base = strtoull(b, 0, 16) - TEXTO; break; }
    fclose(f); if (!base) falha("O War ainda está carregando.");
    snprintf(b, sizeof b, "/proc/%d/mem", pid); fd = open(b, O_RDWR); if (fd < 0) falha("Sem acesso root. Libere este app no KernelSU.");
    P k = p8(base + GLOBAL); if (!k) falha("Abra uma partida offline primeiro.");
    char n[64]; nome(k, n); if (strcmp(n, "GameManager")) falha("O jogo mudou de versão e o menu precisa ser atualizado. Nada foi alterado.");
    gm = p8(p8(k + 0xb8)); if (!eh(gm, "GameManager")) falha("Abra uma partida offline primeiro.");
    campo(gm, "SERVER", 0x68); campo(gm, "gameLogic", 0x28); srv = p8(gm + 0x68); if (!srv) falha("Abra uma partida offline primeiro.");
    if (!eh(srv, "LocalServer")) falha("Esta partida não é offline. O menu só funciona no modo offline.");
    P gl = p8(gm + 0x28); gs = p8(gl + 0x20); if (!eh(gs, "GameState")) falha("A partida ainda está carregando.");
    campo(srv, "players", 0x20); campo(srv, "territoryStates", 0x28); campo(srv, "deck", 0x30); campo(srv, "turnPhase", 0x38); campo(srv, "hasConquerATerritory", 0x45); campo(srv, "turnArmy", 0x58);
    campo(gs, "thisPlayer", 0x10); campo(gs, "currentPlayer", 0x18); campo(gs, "territoryStates", 0x28); campo(gs, "phase", 0x38); campo(gs, "turnArmy", 0x40);
    eu = p8(gs + 0x10); if (!eh(eu, "Player")) falha("A partida ainda está carregando."); campo(eu, "cards", 0x70); campo(eu, "cardCount", 0x78);
    if (!u1(eu + 0x88)) falha("Não encontrei o seu jogador nesta partida.");
    L ps = lista(p8(srv + 0x20)); for (int i = 0; i < ps.n; i++) if (i4(el(ps, i) + 0x10) == i4(eu + 0x10)) euS = el(ps, i);
    if (!euS || !u1(euS + 0x88)) falha("Não encontrei o seu jogador nesta partida.");
    vez = p8(gs + 0x18) == eu && p8(srv + 0x18) == euS; fase = i4(gs + 0x38);
}
static int turno(P l) { L t = lista(l); if (t.n < 1) return 0; return i4(t.it + 0x20 + 4 * (t.n - 1)); }
static void estado(void) {
    char s[400]; texto(p8(eu + 0x18), s, 400); L c = lista(p8(euS + 0x70)); P ts = p8(srv + 0x58);
    printf("OK|%s|%d|%d|%d|%d|%d\n", s, vez, fase, ts ? turno(ts) : 0, c.n, c.cap);
    if (p8(eu + 0x68)) { texto(p8(p8(eu + 0x68) + 0x18), s, 400); printf("OBJ|%s\n", s); }
    for (int i = 0; i < c.n; i++) { P t = el(c, i); texto(p8(t + 0x18), s, 400); printf("CARTA|%d|%s\n", i4(t + 0x30), s); }
    L t = lista(p8(srv + 0x28)); for (int i = 0; i < t.n; i++) { P x = el(t, i), r = p8(x + 0x28); texto(p8(r + 0x18), s, 400); if (p8(x + 0x20) == euS) printf("TERR|%d|%d|%s\n", i4(r + 0x10), i4(x + 0x30), s); }
}
static void minhaVez(void) { if (!vez) falha("Espere a sua vez de jogar."); }
static P terr(P l, int id, P dono) { L t = lista(l); for (int i = 0; i < t.n; i++) { P x = el(t, i); if (i4(p8(x + 0x28) + 0x10) == id) return p8(x + 0x20) == dono ? x : 0; } return 0; }
static int limite(int v, int m) { return v < 1 ? 1 : v > m ? m : v; }
static void somaTerr(int id, int n, int exato) {
    P a = terr(p8(srv + 0x28), id, euS), b = terr(p8(gs + 0x28), id, eu); if (!a || !b) falha("Esse território não é seu.");
    campo(a, "_amountArmy", 0x30); int v = limite(exato ? n : i4(a + 0x30) + n, 999); g4(a + 0x30, v); g4(b + 0x30, v);
}
static void tira(L *d, int i) { P u = el(*d, d->n - 1); g8(d->it + 0x20 + 8 * i, u); g8(d->it + 0x20 + 8 * (d->n - 1), 0); tam(d, d->n - 1); }
static void contaCartas(int n) { g4(eu + 0x78, n); g4(euS + 0x78, n); }
int main(int c, char **v) {
    setvbuf(stdout, 0, _IOFBF, 1 << 16); const char *q = c > 1 ? v[1] : "estado"; int a = c > 2 ? atoi(v[2]) : 0, b = c > 3 ? atoi(v[3]) : 0;
    acha(); if (!strcmp(q, "estado")) { estado(); return 0; }
    atexit(solta); parado = 1; kill(pid, SIGSTOP); usleep(30000);   // pausa curta: as duas copias mudam juntas
    if (!eh(p8(gm + 0x68), "LocalServer")) falha("Esta partida não é offline.");
    if (!strcmp(q, "turno") || !strcmp(q, "turnopor")) {
        minhaVez(); if (fase != 0) falha("Só dá para somar tropas na fase de distribuir, no começo da sua vez.");
        L s = lista(p8(srv + 0x58)), g = lista(p8(gs + 0x40)); if (s.n < 1 || s.n != g.n) falha("O jogo não está esperando tropas agora.");
        int t = i4(s.it + 0x20 + 4 * (s.n - 1)); if (t < 1 || t != i4(g.it + 0x20 + 4 * (g.n - 1))) falha("Deixe pelo menos 1 tropa por distribuir e tente de novo.");
        t = limite(q[5] ? a : t + a, 500); g4(s.it + 0x20 + 4 * (s.n - 1), t); g4(g.it + 0x20 + 4 * (g.n - 1), t);
    } else if (!strcmp(q, "terr")) { minhaVez(); somaTerr(a, b, 0); }
    else if (!strcmp(q, "terrpor")) { minhaVez(); somaTerr(a, b, 1); }
    else if (!strcmp(q, "todos")) { minhaVez(); L t = lista(p8(srv + 0x28)); for (int i = 0; i < t.n; i++) { P x = el(t, i); if (p8(x + 0x20) == euS) somaTerr(i4(p8(x + 0x28) + 0x10), a, 0); } }
    else if (!strcmp(q, "conquista")) { minhaVez(); uint8_t um = 1; grava(srv + 0x45, &um, 1); }
    else if (!strcmp(q, "carta") || !strcmp(q, "combina")) {
        minhaVez(); L s = lista(p8(euS + 0x70)), g = lista(p8(eu + 0x70)), d = lista(p8(srv + 0x30)); if (s.n != g.n) falha("As cartas estão sendo atualizadas. Tente de novo.");
        if (*q == 'c' && q[1] == 'a') {
            if (s.n >= 5) falha("Você já tem 5 cartas. Faça uma troca antes."); if (d.n < 1) falha("O baralho acabou.");
            if (s.n >= s.cap || g.n >= g.cap) falha("Ainda não há espaço para cartas. Use primeiro \"Carta no fim do turno\".");
            P t = el(d, 0); if (!eh(t, "Territory")) falha("Baralho inesperado. Nada foi alterado."); tira(&d, 0);
            g8(s.it + 0x20 + 8 * s.n, t); tam(&s, s.n + 1); g8(g.it + 0x20 + 8 * g.n, t); tam(&g, g.n + 1); contaCartas(s.n);
        } else {
            if (s.n < 3) falha("Você precisa de pelo menos 3 cartas.");
            int alvo = i4(el(s, 0) + 0x30); if (!alvo) alvo = 1;
            for (int i = 0; i < 3; i++) { P x = el(s, i); int y = i4(x + 0x30); if (y == alvo || !y) continue; int k = -1; for (int j = 0; j < d.n; j++) if (i4(el(d, j) + 0x30) == alvo) { k = j; break; }
                if (k < 0) falha("Não há cartas desse símbolo no baralho."); int w = -1; for (int j = 0; j < g.n; j++) if (el(g, j) == x) w = j; if (w < 0) falha("As cartas estão sendo atualizadas. Tente de novo.");
                P t = el(d, k); g8(d.it + 0x20 + 8 * k, x); g8(s.it + 0x20 + 8 * i, t); g8(g.it + 0x20 + 8 * w, t); }
        }
    } else falha("Comando desconhecido.");
    solta(); acha(); estado(); return 0;
}
