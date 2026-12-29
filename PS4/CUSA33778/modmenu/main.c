#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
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
attr_public uint32_t g_pluginVersion = 0x00000900;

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

// Personagem e salvamento (CUSA33778 01.03). hud e a HUD do quadro atual.
#define TELEPORT_TO 0x45329cULL      // funcao virtual TeleportTo do personagem (entrada 0x588 da tabela)
#define SAVE_CHECKPOINT 0xb7453cULL  // RsSaveGameBlueprintLibrary::SaveCheckpoint(contexto, transform)
struct ftransform { float rot[4], pos[4], scale[4]; } __attribute__((aligned(16)));
static void *hud;
static int move_ok, travel_ok;  // os enderecos conferiram ao carregar
#define PTR(base, off) (*(char **)((char *)(base) + (off)))
static char *controller(void) { return hud ? PTR(hud, 0x248) : 0; }
static char *hero(void) {
    char *pc = controller();
    char *pawn = pc ? PTR(pc, 0x2c8) : 0;
    if (!move_ok || !pawn || *(uint64_t *)(PTR(pawn, 0) + 0x588) != TELEPORT_TO) return 0;  // montaria ou veiculo
    return pawn;
}
static int player_pos(float pos[3], float *yaw, uint64_t *world) {
    char *pawn = hero();
    char *root = pawn ? PTR(pawn, 0x160) : 0;
    char *level = pawn ? PTR(pawn, 0x20) : 0;
    if (!root || !level) return -1;
    memcpy(pos, root + 0x260, 12);
    *yaw = *(float *)(controller() + 0x2b4);
    *world = (uint64_t)PTR(level, 0x20);
    return 0;
}
static int do_teleport(const float pos[3], float yaw) {
    char *pawn = hero();
    if (!pawn) return -1;
    float p[3] = {pos[0], pos[1], pos[2]}, rot[3] = {0, yaw, 0};
    return ((uint8_t (*)(void *, const float *, const float *, int, int))TELEPORT_TO)(pawn, p, rot, 0, 0) ? 0 : -1;
}
static int do_save(const float pos[3], float yaw) {
    if (!hero()) return -1;
    float half = yaw * 0.00872664626f;  // metade do angulo, em radianos
    struct ftransform t = {{0, 0, sinf(half), cosf(half)}, {pos[0], pos[1], pos[2], 0}, {1, 1, 1, 0}};
    ((void (*)(void *, struct ftransform))SAVE_CHECKPOINT)(controller(), t);
    return 0;
}

// Viagem rapida: chama OpenFastTravelMenu do gerenciador do jogo, a mesma funcao do ponto de meditacao.
// Tudo e procurado pelo nome a cada pedido, porque os enderecos mudam a cada abertura e a cada mapa.
#define OBJECTS 0x56b4788ULL       // GUObjectArray: blocos de 65536 itens de 24 bytes; total em +20
#define NAME_BLOCKS 0x569a250ULL   // FNamePool
#define ACTOR_VTABLE 0x4efec08ULL  // tabela de um AActor comum (o gerenciador e um Blueprint de Actor)
#define PROCESS_EVENT 0x238        // entrada de ProcessEvent na tabela
static int name_is(const char *obj, const char *want) {
    uint32_t id = *(const uint32_t *)(obj + 0x18);
    const char *block = ((const char **)NAME_BLOCKS)[id >> 16];
    if (!block) return 0;
    const char *entry = block + 2 * (id & 0xffff);
    uint16_t head = *(const uint16_t *)entry;
    size_t len = strlen(want);
    return !(head & 1) && (size_t)(head >> 6) == len && !memcmp(entry + 2, want, len);
}
static char *find_manager(void) {
    char **blocks = *(char ***)OBJECTS;
    int total = *(const int *)(OBJECTS + 20);
    if (!blocks || total <= 0 || total > 4000000) return 0;
    for (int i = 0; i < total; i++) {
        char *o = *(char **)(blocks[i >> 16] + 24 * (size_t)(i & 0xffff));
        if (!o || *(uint64_t *)o != ACTOR_VTABLE || (*(uint32_t *)(o + 8) & 0x30)) continue;  // ignora os modelos
        if (name_is(PTR(o, 0x10), "BP_FastTravel_Manager_C")) return o;
    }
    return 0;
}
static int do_travel(void) {
    if (!travel_ok || !hero()) return -1;
    char *manager = find_manager();
    if (!manager) return -1;
    char *func = PTR(PTR(manager, 0x10), 0x48);  // funcoes da classe
    while (func && !name_is(func, "OpenFastTravelMenu")) func = PTR(func, 0x28);
    if (!func) return -1;
    // ponto de partida: o atual, se ainda estiver carregado; senao, o primeiro carregado
    void **points = (void **)PTR(manager, 0x260);
    int n = *(int *)(manager + 0x268);
    if (!points || n <= 0 || n > 1000) return -1;
    void *current = PTR(manager, 0x330), *point = points[0];
    for (int i = 0; i < n; i++) if (points[i] == current) point = current;
    struct { void *current; uint8_t debug; uint8_t locals[55]; } params = {point, 0, {0}};
    uint64_t call = *(uint64_t *)(PTR(manager, 0) + PROCESS_EVENT);
    if (call < 0x400000 || call >= 0x471c000) return -1;
    ((void (*)(void *, void *, void *))call)(manager, func, &params);
    return 0;
}

// Destrava o mapa: a viagem rapida aberta fora do ponto de meditacao pode deixar IsMapOpening ligado
#define HOLOGRAM_VTABLE 0x4c03760ULL  // SwWorldMapHologramBase
static int do_fix_map(void) {
    char **blocks = *(char ***)OBJECTS;
    int total = *(const int *)(OBJECTS + 20);
    if (!travel_ok || !blocks || total <= 0 || total > 4000000) return -1;
    for (int i = 0; i < total; i++) {
        char *o = *(char **)(blocks[i >> 16] + 24 * (size_t)(i & 0xffff));
        if (!o || *(uint64_t *)o != HOLOGRAM_VTABLE || (*(uint32_t *)(o + 8) & 0x30)) continue;  // ignora os modelos
        if (o[0x5c8]) return -1;  // bIsWorldMapOpen: nao mexe com o mapa aberto
        if (!o[0x880]) return 0;  // IsMapOpening
        o[0x880] = 0;
        return 1;
    }
    return -1;
}

#include "menu.h"

// Funcoes do proprio jogo (CUSA33778 01.03). HUD_SLOT e a entrada de PostRender na tabela da classe HUD.
#define HUD_SLOT 0x4e87cd8ULL
#define POST_RENDER 0x2bad3f8ULL
#define DRAW_RECT 0x2bb0a10ULL
#define DRAW_TEXT 0x2bafbf0ULL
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
    if (local_frame() && menu_open) refresh_view();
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
        d->analogButtons.l2 = d->analogButtons.r2 = 0;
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
    static const uint8_t frame[4] = {0x55, 0x48, 0x89, 0xe5};
    move_ok = matches(TELEPORT_TO, frame, 4) && matches(SAVE_CHECKPOINT, frame, 4);
    travel_ok = matches(0x301d61aULL, frame, 4);  // chamada de evento da HUD, usada como referencia
    restore();
    if (install_panel() != 0) notify("Jedi Menu: painel indisponivel, usando notificações");
    HOOK32(scePadRead);
    HOOK32(scePadReadState);
    notify("Jedi Menu 9 pronto: aperte L2 + R2 + L3 + R3");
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
