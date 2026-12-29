// Painel desenhado pelo proprio jogo. Quem inclui define draw_rect, draw_text e canvas_size.
struct color { float r, g, b, a; };
struct fstring { uint16_t *data; int32_t num, max; };  // FString da Unreal: UTF-16 com o zero final
static void text(const char *utf8, float x, float y, float scale, struct color c) {
    uint16_t w[96];
    int n = 0;
    for (const unsigned char *p = (const unsigned char *)utf8; *p && n < 95; p++) {
        if (*p < 0x80) w[n++] = *p;
        else if ((*p & 0xE0) == 0xC0 && p[1]) { w[n++] = (uint16_t)((*p & 0x1F) << 6 | (p[1] & 0x3F)); p++; }
    }
    w[n] = 0;
    struct fstring s = {w, n + 1, n + 1};
    draw_text(&s, c, x, y, scale);
}
static int has_values(int pg, int k) { if (pg == 3) return k == 0; const struct item *it = pg == 2 ? 0 : item_at(pg, k); return it && it->nv > 1; }
static void draw_panel(void) {
    float W = 1920, H = 1080;
    canvas_size(&W, &H);
    float k = H / 1080.0f, x = 60 * k, y = 180 * k, w = 560 * k, row = 44 * k;
    float h = 118 * k + view.n * row + 62 * k;
    const struct color back = {0.01f, 0.012f, 0.02f, 0.86f}, head = {0.02f, 0.09f, 0.22f, 0.96f},
        accent = {0.05f, 0.55f, 1.0f, 1}, sel = {0.05f, 0.25f, 0.6f, 0.85f}, white = {0.9f, 0.9f, 0.9f, 1},
        grey = {0.3f, 0.32f, 0.36f, 1}, green = {0.1f, 0.85f, 0.25f, 1};
    draw_rect(back, x, y, w, h);
    draw_rect(head, x, y, w, 62 * k);
    draw_rect(accent, x, y, w, 4 * k);
    text("JEDI MENU", x + 20 * k, y + 16 * k, 1.9f * k, white);
    for (int i = 0; i < NPAGES; i++) {
        float tx = x + i * w / NPAGES;
        if (i == view.page) draw_rect(accent, tx + 8 * k, y + 102 * k, w / NPAGES - 16 * k, 3 * k);
        text(PAGES[i], tx + 24 * k, y + 72 * k, 1.4f * k, i == view.page ? white : grey);
    }
    for (int i = 0; i < view.n && i < MAXROWS; i++) {
        float ry = y + 114 * k + i * row;
        if (i == view.cursor) {
            draw_rect(sel, x + 8 * k, ry, w - 16 * k, row - 4 * k);
            draw_rect(accent, x + 8 * k, ry, 5 * k, row - 4 * k);
        }
        text(view.name[i], x + 26 * k, ry + 7 * k, 1.35f * k, white);
        if (view.value[i][0]) {
            if (has_values(view.page, i) && i == view.cursor) text("<", x + w - 128 * k, ry + 7 * k, 1.35f * k, grey),
                text(">", x + w - 26 * k, ry + 7 * k, 1.35f * k, grey);
            text(view.value[i], x + w - 100 * k, ry + 7 * k, 1.35f * k, view.on[i] ? green : grey);
        }
    }
    float fy = y + h - 52 * k;
    draw_rect(head, x, fy - 6 * k, w, 58 * k);
    text("L1/R1 página   X liga/desliga   < > valor   O fecha", x + 20 * k, fy + 10 * k, 1.05f * k, white);
}
