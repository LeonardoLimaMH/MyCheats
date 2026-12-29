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
static float P[3]; static uint64_t W = 1; static int tps, saves;
static int player_pos(float pos[3], float *yaw, uint64_t *world) { memcpy(pos, P, 12); *yaw = 90; *world = W; return 0; }
static int do_teleport(const float pos[3], float yaw) { memcpy(P, pos, 12); tps++; return 0; }
static int do_save(const float pos[3], float yaw) { saves++; return 0; }
static int travels;
static int do_travel(void) { travels++; return 0; }
static int fixes;
static int do_fix_map(void) { fixes++; return 1; }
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
    assert(menu_input(BTN_L3) == 0); assert(menu_input(BTN_L3 | BTN_R3) == 0); assert(menu_input(BTN_L2 | BTN_R2 | BTN_L3) == 0);
    assert(menu_input(BTN_COMBO) == 1 && menu_open); assert(menu_input(BTN_L2 | BTN_R2) == 1); assert(menu_input(0) == 0 || menu_open); menu_input(0); puts(last);
    press(BTN_RIGHT); press(BTN_RIGHT); assert(state(&ITEMS[0]) == 2); puts(last); press(BTN_LEFT); press(BTN_LEFT); assert(state(&ITEMS[0]) == 0);
    press(BTN_R1); assert(page == 1 && cursor == 0); press(BTN_CROSS); puts(last); press(BTN_R1); press(BTN_CROSS); puts(last);
    press(BTN_DOWN); press(BTN_CROSS); assert(!remember); press(BTN_L1); press(BTN_CIRCLE); assert(!menu_open);
    // painel: desenha as tres paginas dentro da tela e nao manda notificacoes
    panel_frames = 1; strcpy(last, "nada");
    assert(menu_input(BTN_COMBO) == 1); menu_input(0);
    for (int i = 0; i < NPAGES; i++) { rects = texts = 0; seen[0] = 0; draw_panel(); assert(rects > 5 && texts > 6); puts(seen); press(BTN_R1); }
    assert(strcmp(last, "nada") == 0);
    // pagina Local
    page = 0; cursor = 0; press(BTN_L1); assert(page == 3 && cursor == 0);
    press(BTN_RIGHT); assert(slot == 1); press(BTN_LEFT); press(BTN_LEFT); assert(slot == 4); press(BTN_RIGHT); assert(slot == 0);
    press(BTN_DOWN); P[0] = 100; press(BTN_CROSS); assert(local_frame() == 1 && spots[0].used); puts(last);
    P[0] = 900; press(BTN_DOWN); press(BTN_CROSS); local_frame(); assert(tps == 1 && P[0] == 100); puts(last);
    W = 2; press(BTN_CROSS); local_frame(); assert(tps == 1); puts(last);
    press(BTN_DOWN); press(BTN_CROSS); assert(armed && request == REQ_NONE);
    press(BTN_UP); assert(!armed); press(BTN_DOWN);
    press(BTN_CROSS); press(BTN_CROSS); P[0] = 500; local_frame(); assert(saves == 0); puts(last);  // em movimento
    for (int i = 0; i < 30; i++) local_frame();
    press(BTN_CROSS); press(BTN_CROSS); local_frame(); assert(saves == 1); puts(last);
    rects = texts = 0; seen[0] = 0; draw_panel(); puts(seen);
    // viagem rapida: fecha o menu e segura o X ate soltar
    while (cursor != TRAVEL_ROW) press(BTN_DOWN);
    assert(menu_input(BTN_CROSS) == 1 && !menu_open && request == REQ_TRAVEL);
    local_frame(); assert(travels == 1);
    assert(menu_input(BTN_CROSS) == 1); assert(menu_input(0) == 0); assert(menu_input(BTN_CROSS) == 0);
    assert(menu_input(0) == 0); assert(menu_input(BTN_COMBO) == 1 && menu_open); menu_input(0);
    page = 3; cursor = FIXMAP_ROW; press(BTN_CROSS); assert(menu_open && local_frame() == 1 && fixes == 1); puts(last);
    puts("todos os testes passaram"); return 0;
}
