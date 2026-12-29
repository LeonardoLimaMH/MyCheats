// Logica do menu, sem nada do PS4: quem inclui define mem_read, mem_write, notify, cfg_load e cfg_save.
#include <stdint.h>
#include <string.h>
#include <stdio.h>
struct patch { uint64_t addr; const uint8_t *on, *off; uint32_t len; int cave; };
struct set { const struct patch *p; int n; };
struct item { int page; const char *name; int nv; const char *label[3]; struct set v[3]; int mc, keep; };
#include "cheats.h"
#define NPAGES 4
static const char *PAGES[NPAGES] = {"Jogo", "Combate", "Sistema", "Local"};

#define BTN_L3 0x0002u
#define BTN_R3 0x0004u
#define BTN_L2 0x0100u
#define BTN_R2 0x0200u
#define BTN_COMBO (BTN_L2 | BTN_R2 | BTN_L3 | BTN_R3)  // abre e fecha o menu
#define BTN_UP 0x0010u
#define BTN_RIGHT 0x0020u
#define BTN_DOWN 0x0040u
#define BTN_LEFT 0x0080u
#define BTN_L1 0x0400u
#define BTN_R1 0x0800u
#define BTN_CIRCLE 0x2000u
#define BTN_CROSS 0x4000u

#include "local.h"

static int matches(uint64_t addr, const uint8_t *want, uint32_t len) {
    uint8_t cur[256];
    return len <= sizeof(cur) && mem_read(addr, cur, len) == 0 && memcmp(cur, want, len) == 0;
}
static int all_match(const struct set *s, int cave) {  // todos os trechos desse tipo estao com os bytes novos
    for (int i = 0; i < s->n; i++)
        if (s->p[i].cave == cave && !matches(s->p[i].addr, s->p[i].on, s->p[i].len)) return 0;
    return 1;
}
// 0 = desligado, v+1 = ligado na variante v. Os desvios decidem; as code caves desempatam os valores.
static int state(const struct item *it) {
    int first = 0;
    for (int v = 0; v < it->nv; v++)
        if (all_match(&it->v[v], 0)) { if (all_match(&it->v[v], 1)) return v + 1; if (!first) first = v + 1; }
    return first;
}
static int write_set(const struct set *s, int turn_on) {  // caves antes dos desvios; ao desligar, so os desvios
    for (int pass = turn_on ? 0 : 1; pass < 2; pass++)
        for (int i = 0; i < s->n; i++) {
            const struct patch *p = &s->p[i];
            if (p->cave != (pass == 0)) continue;
            if (mem_write(p->addr, turn_on ? p->on : p->off, p->len) != 0) return -1;
        }
    return 0;
}
static int master_on(void) {
    if (all_match(&MASTER, 0)) return 0;
    for (int i = 0; i < MASTER.n; i++) {
        const struct patch *p = &MASTER.p[i];
        if (!matches(p->addr, p->off, p->len) && !matches(p->addr, p->on, p->len)) return -1;
    }
    return write_set(&MASTER, 1);
}
// muda o item para o estado t; -1 se os bytes do jogo nao forem os esperados (nada do item e escrito)
static int set_state(const struct item *it, int t) {
    int cur = state(it);
    if (t == cur) return 0;
    if (t == 0) return write_set(&it->v[cur - 1], 0);
    if (it->mc && master_on() != 0) return -1;
    const struct set *s = &it->v[t - 1];
    for (int i = 0; i < s->n; i++) {
        const struct patch *p = &s->p[i];
        int ok = matches(p->addr, p->off, p->len);
        for (int v = 0; v < it->nv && !ok; v++) ok = matches(p->addr, it->v[v].p[i].on, p->len);
        if (!ok) return -1;
    }
    return write_set(s, 1);
}

static int menu_open, page, cursor, remember = 1, pending;
static uint32_t previous;
static int swallow;  // esconde do jogo os botoes ate serem soltos
static int page_size(int pg) {
    if (pg == 2) return 2;
    if (pg == 3) return LOCAL_ROWS;
    int n = 0;
    for (int i = 0; i < NITEMS; i++) n += ITEMS[i].page == pg;
    return n;
}
static const struct item *item_at(int pg, int k) {
    for (int i = 0; i < NITEMS; i++) if (ITEMS[i].page == pg && k-- == 0) return &ITEMS[i];
    return 0;
}
static void line(char *out, int size, int k) {
    if (page == 2) { if (k == 0) snprintf(out, size, "Desligar tudo"); else snprintf(out, size, "Lembrar opções [%s]", remember ? "ON" : "OFF"); return; }
    if (page == 3) { char v[16]; local_value(v, sizeof(v), k); snprintf(out, size, "%s [%s]", local_name(k), v); return; }
    const struct item *it = item_at(page, k);
    int s = state(it);
    snprintf(out, size, "%s [%s]", it->name, s ? it->label[s - 1] : "OFF");
}
// copia do que o painel mostra: atualizada so quando algo muda, para nao ler a memoria a cada quadro
#define MAXROWS 12
static struct { int n, cursor, page; char name[MAXROWS][48], value[MAXROWS][16]; int on[MAXROWS]; } view;
static unsigned panel_frames;  // quantos quadros o painel ja desenhou; 0 = painel indisponivel
static void refresh_view(void) {
    view.n = page_size(page); view.page = page; view.cursor = cursor;
    for (int k = 0; k < view.n && k < MAXROWS; k++) {
        if (page == 2) {
            snprintf(view.name[k], sizeof(view.name[k]), "%s", k ? "Lembrar opções" : "Desligar tudo");
            snprintf(view.value[k], sizeof(view.value[k]), "%s", k ? (remember ? "ON" : "OFF") : "");
            view.on[k] = k && remember;
            continue;
        }
        if (page == 3) {
            snprintf(view.name[k], sizeof(view.name[k]), "%s", local_name(k));
            local_value(view.value[k], sizeof(view.value[k]), k);
            view.on[k] = k == 0 || (k < 3 && spots[slot].used) || (k == 3 && armed);
            continue;
        }
        const struct item *it = item_at(page, k);
        int s = state(it);
        snprintf(view.name[k], sizeof(view.name[k]), "%s", it->name);
        snprintf(view.value[k], sizeof(view.value[k]), "%s", s ? it->label[s - 1] : "OFF");
        view.on[k] = s != 0;
    }
}
static void show(void) {
    refresh_view();
    if (panel_frames) return;  // o painel mostra; sem ele, cai nas notificacoes
    char m[256], a[64], b[64];
    int n = page_size(page);
    line(a, sizeof(a), cursor);
    line(b, sizeof(b), (cursor + 1) % n);
    snprintf(m, sizeof(m), "%s  %d/%d\n> %s\n   %s", PAGES[page], cursor + 1, n, a, b);
    notify(m);
}
static void save(void) {
    int st[NITEMS];
    for (int i = 0; i < NITEMS; i++) st[i] = ITEMS[i].keep ? state(&ITEMS[i]) : 0;
    cfg_save(remember, pending, st, NITEMS);
}
static void all_off(void) { for (int i = 0; i < NITEMS; i++) set_state(&ITEMS[i], 0); }
// reaplica o que estava ligado. Se a vez anterior nao durou, pula, para nao travar o jogo em toda abertura.
static void restore(void) {
    int st[NITEMS] = {0}, was_pending = 0;
    if (cfg_load(&remember, &was_pending, st, NITEMS) != 0 || !remember) return;
    if (was_pending) { notify("Jedi Menu: opções NÃO restauradas (o jogo fechou cedo na última vez)"); return; }
    int any = 0, failed = 0;
    for (int i = 0; i < NITEMS; i++) if (ITEMS[i].keep && st[i] > 0 && st[i] <= ITEMS[i].nv) any = 1;
    if (!any) return;
    pending = 1;
    cfg_save(remember, pending, st, NITEMS);
    for (int i = 0; i < NITEMS; i++)
        if (ITEMS[i].keep && st[i] > 0 && st[i] <= ITEMS[i].nv) failed += set_state(&ITEMS[i], st[i]) != 0;
    notify(failed ? "Jedi Menu: algumas opções não puderam ser restauradas" : "Jedi Menu: opções restauradas");
}
static void settled(void) { if (pending) { pending = 0; save(); } }  // o jogo sobreviveu a restauracao

static void change(int dir) {  // dir: 0 = X (liga/desliga), 1 = direita, -1 = esquerda
    if (page == 2) {
        if (dir) return;
        if (cursor == 0) { all_off(); save(); refresh_view(); notify("Todos os cheats desligados"); }
        else { remember = !remember; save(); show(); }
        return;
    }
    if (page == 3) {
        local_change(cursor, dir);
        if (cursor == TRAVEL_ROW && !dir) { menu_open = 0; swallow = 1; return; }  // o mapa precisa dos botoes
        show(); return;
    }
    const struct item *it = item_at(page, cursor);
    int s = state(it);
    int t = dir == 0 ? (s ? 0 : 1) : (s + dir + it->nv + 1) % (it->nv + 1);
    if (set_state(it, t) != 0) { notify("Não alterado: outro cheat mexe no mesmo trecho?"); return; }
    save();
    show();
}
// recebe os botoes lidos e diz se o jogo deve ignora-los
static int menu_input(uint32_t buttons) {
    uint32_t pressed = buttons & ~previous;
    int combo = (buttons & BTN_COMBO) == BTN_COMBO && (pressed & BTN_COMBO);
    previous = buttons;
    if (swallow) { if (buttons) return 1; swallow = 0; }
    if (combo) {
        menu_open = !menu_open;
        swallow = 1;  // o jogo nao recebe os quatro botoes ainda apertados
        if (menu_open) show(); else if (!panel_frames) notify("Jedi Menu fechado");
        return 1;
    }
    if (!menu_open) return 0;
    if (pressed & ~BTN_CROSS) armed = 0;  // qualquer outro botao cancela a confirmacao
    int n = page_size(page);
    if (pressed & BTN_UP) { cursor = (cursor + n - 1) % n; show(); }
    else if (pressed & BTN_DOWN) { cursor = (cursor + 1) % n; show(); }
    else if (pressed & (BTN_L1 | BTN_R1)) { page = (page + (pressed & BTN_R1 ? 1 : NPAGES - 1)) % NPAGES; cursor = 0; show(); }
    else if (pressed & BTN_CROSS) change(0);
    else if (pressed & BTN_RIGHT) change(1);
    else if (pressed & BTN_LEFT) change(-1);
    else if (pressed & BTN_CIRCLE) { menu_open = 0; if (!panel_frames) notify("Jedi Menu fechado"); }
    return 1;
}
