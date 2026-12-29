#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <orbis/libkernel.h>
#include <Common.h>
#include <Patcher.h>
#include "pad.h"

#define attr_public __attribute__((visibility("default")))
// o GoldHEN e os hooks podem nos chamar com a pilha desalinhada (quebrava com SIGBUS)
#define ALIGN __attribute__((force_align_arg_pointer))

attr_public const char *g_pluginName = "jedi_menu";
attr_public const char *g_pluginDesc = "Mod menu for STAR WARS Jedi: Survivor";
attr_public const char *g_pluginAuth = "LeonardoLimaMH";
attr_public uint32_t g_pluginVersion = 0x00000400;

static void notify(const char *text) {
    OrbisNotificationRequest n;
    memset(&n, 0, sizeof(n));
    n.type = NotificationRequest;
    n.targetId = -1;
    n.useIconImageUri = 1;
    snprintf(n.iconUri, sizeof(n.iconUri), "cxml://psnotification/tex_icon_system");
    snprintf(n.message, sizeof(n.message), "%s", text);
    sceKernelSendNotificationRequest(0, &n, sizeof(n), 0);
}
static int proc_io(uint64_t addr, void *data, uint32_t len, int write) {
    struct proc_rw rw = {0};
    rw.address = addr; rw.data = data; rw.length = len; rw.write_flags = write;
    return sys_sdk_proc_rw(&rw);
}
static int mem_read(uint64_t addr, void *out, uint32_t len) { return proc_io(addr, out, len, 0); }
static int mem_write(uint64_t addr, const void *in, uint32_t len) { return proc_io(addr, (void *)in, len, 1); }

#define CFG "/data/GoldHEN/jedi_menu.cfg"
static int cfg_load(int *remember, int *pending, int *st, int n) {
    FILE *f = fopen(CFG, "r");
    if (!f) return -1;
    int ok = fscanf(f, "%d %d", remember, pending) == 2;
    for (int i = 0; ok && i < n; i++) ok = fscanf(f, "%d", &st[i]) == 1;
    fclose(f);
    return ok ? 0 : -1;
}
static void cfg_save(int remember, int pending, const int *st, int n) {
    FILE *f = fopen(CFG, "w");
    if (!f) return;
    fprintf(f, "%d %d\n", remember, pending);
    for (int i = 0; i < n; i++) fprintf(f, "%d ", st[i]);
    fclose(f);
}

#include "menu.h"

// Funcoes do proprio jogo (CUSA33778 01.03). HUD_SLOT e a entrada de PostRender na tabela da classe HUD.
#define HUD_SLOT 0x4e87cd8ULL
#define POST_RENDER 0x2bad3f8ULL
#define DRAW_RECT 0x2bb0a10ULL
#define DRAW_TEXT 0x2bafbf0ULL
static void *hud;  // a HUD do quadro atual
struct color;
struct fstring;
static void draw_rect(struct color c, float x, float y, float w, float h);
static void draw_text(const struct fstring *s, struct color c, float x, float y, float scale);
static void canvas_size(float *w, float *h) {
    const char *canvas = *(const char *const *)((const char *)hud + 0x298);
    int cw = *(const int *)(canvas + 0x40), ch = *(const int *)(canvas + 0x44);
    if (cw > 0 && ch > 0) { *w = cw; *h = ch; }
}
#include "panel.h"
static void draw_rect(struct color c, float x, float y, float w, float h) {
    ((void (*)(void *, struct color, float, float, float, float))DRAW_RECT)(hud, c, x, y, w, h);
}
static void draw_text(const struct fstring *s, struct color c, float x, float y, float scale) {
    ((void (*)(void *, const struct fstring *, struct color, float, float, void *, float, int))DRAW_TEXT)(hud, s, c, x, y, 0, scale, 0);
}
ALIGN static void post_render_hook(void *self) {
    ((void (*)(void *))POST_RENDER)(self);
    if (!*(void **)((char *)self + 0x298)) return;  // sem Canvas nao ha onde desenhar
    hud = self;
    panel_frames++;
    if (menu_open) draw_panel();
}
// troca a entrada da tabela so se o jogo for exatamente o esperado
static int install_panel(void) {
    static const uint8_t prologue[4] = {0x55, 0x48, 0x89, 0xe5};
    uint64_t cur = 0;
    if (mem_read(HUD_SLOT, &cur, 8) || cur != POST_RENDER) return -1;
    if (!matches(POST_RENDER, prologue, 4) || !matches(DRAW_RECT, prologue, 4) || !matches(DRAW_TEXT, prologue, 4)) return -1;
    uint64_t mine = (uint64_t)&post_render_hook;
    return mem_write(HUD_SLOT, &mine, 8);
}

static unsigned reads;
static void filter(ScePadData *d) {
    if (reads < 3600 && ++reads == 3600) settled();  // cerca de um minuto de jogo
    if (menu_input(d->buttons)) {  // menu aberto: o jogo nao recebe botoes nem analogicos
        d->buttons = 0;
        d->leftStick.x = d->leftStick.y = d->rightStick.x = d->rightStick.y = 0x80;
    }
}

HOOK_INIT(scePadRead);
HOOK_INIT(scePadReadState);
ALIGN int32_t scePadRead_hook(int32_t handle, ScePadData *data, int32_t num) {
    int ret = scePadReadExt(handle, data, num);
    for (int i = 0; i < ret; i++) filter(&data[i]);
    return ret;
}
ALIGN int32_t scePadReadState_hook(int32_t handle, ScePadData *data) {
    int ret = scePadReadStateExt(handle, data);
    if (ret == 0) filter(data);
    return ret;
}

static Patcher patch_read, patch_state;

ALIGN int32_t attr_public plugin_load(int32_t argc, const char *argv[]) {
    struct proc_info info;
    if (sys_sdk_proc_info(&info) != 0 || strcmp(info.titleid, "CUSA33778") || strcmp(info.version, "01.03")) {
        notify("Jedi Menu: so funciona no CUSA33778 versao 01.03");
        return 0;
    }
    char module[256];
    snprintf(module, sizeof(module), "/%s/common/lib/libScePad.sprx", sceKernelGetFsSandboxRandomWord());
    int h = 0;
    sys_dynlib_load_prx(module, &h);
    // mesmo preparo do plugin oficial gamepad_helper, para chamar as funcoes Ext de dentro do hook
    static const uint8_t xor_ecx[5] = {0x31, 0xC9, 0x90, 0x90, 0x90}, xor_edx[5] = {0x31, 0xD2, 0x90, 0x90, 0x90};
    Patcher_Construct(&patch_read);
    Patcher_Construct(&patch_state);
    Patcher_Install_Patch(&patch_read, (uint64_t)scePadReadExt, xor_ecx, sizeof(xor_ecx));
    Patcher_Install_Patch(&patch_state, (uint64_t)scePadReadStateExt, xor_edx, sizeof(xor_edx));
    restore();
    if (install_panel() != 0) notify("Jedi Menu: painel indisponivel, usando notificações");
    HOOK32(scePadRead);
    HOOK32(scePadReadState);
    notify("Jedi Menu 4 pronto: aperte L3 + R3");
    return 0;
}

ALIGN int32_t attr_public plugin_unload(int32_t argc, const char *argv[]) {
    uint64_t original = POST_RENDER;
    mem_write(HUD_SLOT, &original, 8);
    UNHOOK(scePadRead);
    UNHOOK(scePadReadState);
    Patcher_Destroy(&patch_read);
    Patcher_Destroy(&patch_state);
    return 0;
}
int32_t module_start(int64_t argc, const void *args) { return 0; }
int32_t module_stop(int64_t argc, const void *args) { return 0; }
