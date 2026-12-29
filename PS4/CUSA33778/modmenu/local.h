// Pagina "Local": pontos de teleporte e salvar onde estiver.
// Quem inclui define player_pos, do_teleport, do_save, do_travel, do_fix_map e notify. As acoes rodam em local_frame (thread do jogo).
#define NSPOTS 5
#define STILL_FRAMES 20
enum { REQ_NONE, REQ_MARK, REQ_TELEPORT, REQ_SAVE, REQ_TRAVEL, REQ_FIXMAP };
#define LOCAL_ROWS 6
#define TRAVEL_ROW 4
#define FIXMAP_ROW 5
struct spot { int used; uint64_t world; float pos[3], yaw; };
static struct spot spots[NSPOTS];
static int slot, armed, still;
static volatile int request;  // pedido pelo controle, atendido no proximo quadro
static float last_pos[3];

static const char *local_name(int k) {
    static const char *names[] = {"Ponto", "Marcar posição aqui", "Teleportar para o ponto", "Salvar o progresso", "Abrir viagem rápida", "Destravar o mapa"};
    return names[k];
}
static void local_value(char *out, int size, int k) {
    if (k == 0) snprintf(out, size, "%d", slot + 1);
    else if (k == 1 || k == 2) snprintf(out, size, "%s", spots[slot].used ? "marcado" : "vazio");
    else snprintf(out, size, "%s", k == 3 && armed ? "X = sim" : "");
}
static void local_change(int cursor, int dir) {
    if (cursor == 0) { if (dir) slot = (slot + dir + NSPOTS) % NSPOTS; return; }
    if (dir) return;
    if (cursor == 1) request = REQ_MARK;
    else if (cursor == 2) request = REQ_TELEPORT;
    else if (cursor == TRAVEL_ROW) request = REQ_TRAVEL;
    else if (cursor == FIXMAP_ROW) request = REQ_FIXMAP;
    else if (!armed) armed = 1;
    else { armed = 0; request = REQ_SAVE; }
}
// chamada a cada quadro; devolve 1 se algo mudou na tela
static int local_frame(void) {
    float pos[3], yaw;
    uint64_t world;
    int ok = player_pos(pos, &yaw, &world) == 0;
    if (ok) {
        float d = 0;
        for (int i = 0; i < 3; i++) { float x = pos[i] - last_pos[i]; d += x < 0 ? -x : x; last_pos[i] = pos[i]; }
        still = d < 1.0f ? (still < STILL_FRAMES ? still + 1 : still) : 0;
    } else still = 0;
    int r = request;
    if (!r) return 0;
    request = REQ_NONE;
    char m[96];
    if (r == REQ_FIXMAP) {
        int f = do_fix_map();
        notify(f > 0 ? "Mapa destravado: toque no touchpad" : f == 0 ? "O mapa não estava travado" : "Mapa não encontrado ou já aberto");
        return 1;
    }
    if (r == REQ_TRAVEL) {
        if (do_travel() != 0) notify("Viagem indisponível aqui: abra uma vez pelo ponto de meditação");
        return 1;
    }
    if (!ok) { notify("Jedi Menu: personagem não encontrado (entre no jogo a pé)"); return 0; }
    if (r == REQ_MARK) {
        spots[slot] = (struct spot){1, world, {pos[0], pos[1], pos[2]}, yaw};
        snprintf(m, sizeof(m), "Ponto %d marcado", slot + 1);
    } else if (r == REQ_TELEPORT) {
        if (!spots[slot].used) snprintf(m, sizeof(m), "Ponto %d está vazio", slot + 1);
        else if (spots[slot].world != world) snprintf(m, sizeof(m), "Ponto %d é de outro mapa", slot + 1);
        else if (do_teleport(spots[slot].pos, spots[slot].yaw) != 0) snprintf(m, sizeof(m), "O jogo recusou o teleporte");
        else snprintf(m, sizeof(m), "Teleportado para o ponto %d", slot + 1);
    } else {
        if (still < STILL_FRAMES) snprintf(m, sizeof(m), "Não salvei: fique parado no chão");
        else if (do_save(pos, yaw) != 0) snprintf(m, sizeof(m), "Não foi possível salvar");
        else snprintf(m, sizeof(m), "Progresso salvo (ao carregar, volta no último ponto de meditação)");
    }
    notify(m);
    return 1;
}
