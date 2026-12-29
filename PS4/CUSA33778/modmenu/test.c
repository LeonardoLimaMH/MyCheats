#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static uint8_t *space; static char last[512]; static int cfg[64], cfg_n, cfg_r, cfg_p, have;
#define AT(a) (space + ((a) - 0x400000))
static int mem_read(uint64_t a, void *o, uint32_t n) { memcpy(o, AT(a), n); return 0; }
static int mem_write(uint64_t a, const void *i, uint32_t n) { memcpy(AT(a), i, n); return 0; }
static void notify(const char *t) { snprintf(last, sizeof(last), "%s", t); }
static void cfg_save(int r, int p, const int *s, int n) { cfg_r = r; cfg_p = p; cfg_n = n; memcpy(cfg, s, n * 4); have = 1; }
static int cfg_load(int *r, int *p, int *s, int n) { if (!have) return -1; *r = cfg_r; *p = cfg_p; memcpy(s, cfg, n * 4); return 0; }
#include "menu.h"
static void clean(void) {
    memset(space, 0, 0x4400000);
    for (int i = 0; i < MASTER.n; i++) if (!MASTER.p[i].cave) mem_write(MASTER.p[i].addr, MASTER.p[i].off, MASTER.p[i].len);
    for (int c = 0; c < NITEMS; c++) for (int i = 0; i < ITEMS[c].v[0].n; i++) { const struct patch *p = &ITEMS[c].v[0].p[i]; if (!p->cave && !ITEMS[c].mc) mem_write(p->addr, p->off, p->len); }
    for (int c = 0; c < NITEMS; c++) for (int i = 0; i < ITEMS[c].v[0].n; i++) { const struct patch *p = &ITEMS[c].v[0].p[i]; if (!p->cave && p->addr > 0x5000000u) continue; if (!p->cave && !(p->addr >= 0x471b000 && p->addr < 0x471c000)) mem_write(p->addr, p->off, p->len); }
}
static int rects, texts; static char seen[2000];
struct color; struct fstring;
static void draw_rect(struct color c, float x, float y, float w, float h);
static void draw_text(const struct fstring *s, struct color c, float x, float y, float scale);
static void canvas_size(float *w, float *h) { *w = 1920; *h = 1080; }
#include "panel.h"
static void draw_rect(struct color c, float x, float y, float w, float h) { assert(x >= 0 && y >= 0 && x + w <= 1920 && y + h <= 1080); rects++; }
static void draw_text(const struct fstring *s, struct color c, float x, float y, float scale) {
    assert(s->data[s->num - 1] == 0 && x < 1920 && y < 1080); texts++;
    size_t n = strlen(seen); for (int i = 0; i < s->num - 1 && n < 1990; i++) seen[n++] = s->data[i] < 128 ? (char)s->data[i] : '?'; seen[n++] = '|'; seen[n] = 0;
}
static void press(uint32_t b) { menu_input(b); menu_input(0); }
int main(void) {
    space = calloc(1, 0x4400000);
    clean();
    for (int c = 0; c < NITEMS; c++) assert(state(&ITEMS[c]) == 0);
    for (int c = 0; c < NITEMS; c++) {  // cada item: liga, troca de valor, desliga, liga de novo, sem afetar os outros
        const struct item *it = &ITEMS[c];
        for (int v = 1; v <= it->nv; v++) { assert(set_state(it, v) == 0); assert(state(it) == v); }
        assert(set_state(it, 0) == 0); assert(state(it) == 0); assert(set_state(it, 1) == 0); assert(state(it) == 1);
        for (int d = c + 1; d < NITEMS; d++) assert(state(&ITEMS[d]) == 0);
        for (int d = 0; d < c; d++) assert(state(&ITEMS[d]) == 1);
    }
    all_off(); for (int c = 0; c < NITEMS; c++) assert(state(&ITEMS[c]) == 0);
    // restaurar em um jogo recem-aberto: perks fica de fora
    for (int c = 0; c < NITEMS; c++) set_state(&ITEMS[c], ITEMS[c].nv);
    save(); clean(); restore(); puts(last); assert(pending == 1);
    for (int c = 0; c < NITEMS; c++) assert(state(&ITEMS[c]) == (ITEMS[c].keep ? ITEMS[c].nv : 0));
    clean(); pending = 0; restore(); puts(last); for (int c = 0; c < NITEMS; c++) assert(state(&ITEMS[c]) == 0);  // nao durou: pula
    cfg_p = 1; settled(); clean();
    // bytes estranhos: nao escreve
    uint8_t junk = 0xCC; const struct patch *h = &ITEMS[2].v[0].p[1]; mem_write(h->addr, &junk, 1);
    assert(set_state(&ITEMS[2], 1) == -1); assert(*AT(h->addr) == 0xCC); mem_write(h->addr, h->off, h->len);
    // botoes
    assert(menu_input(BTN_L3) == 0); assert(menu_input(BTN_L3 | BTN_R3) == 1); menu_input(0); puts(last);
    press(BTN_RIGHT); press(BTN_RIGHT); assert(state(&ITEMS[0]) == 2); puts(last); press(BTN_LEFT); press(BTN_LEFT); assert(state(&ITEMS[0]) == 0);
    press(BTN_R1); assert(page == 1 && cursor == 0); press(BTN_CROSS); puts(last); press(BTN_R1); press(BTN_CROSS); puts(last);
    press(BTN_DOWN); press(BTN_CROSS); assert(!remember); press(BTN_L1); press(BTN_CIRCLE); assert(!menu_open);
    // painel: desenha as tres paginas dentro da tela e nao manda notificacoes
    panel_frames = 1; strcpy(last, "nada");
    assert(menu_input(BTN_L3 | BTN_R3) == 1); menu_input(0);
    for (int i = 0; i < NPAGES; i++) { rects = texts = 0; seen[0] = 0; draw_panel(); assert(rects > 5 && texts > 6); puts(seen); press(BTN_R1); }
    assert(strcmp(last, "nada") == 0);
    puts("todos os testes passaram"); return 0;
}
