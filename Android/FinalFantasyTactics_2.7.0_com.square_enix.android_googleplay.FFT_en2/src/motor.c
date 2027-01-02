// Motor do Menu FFT: le e altera a partida do Final Fantasy Tactics WotL (Android 2.7.0).
// Uso (root): libmotor.so estado | gil N | item ID QTD | itens QTD | um IDX CAMPO N | todos CAMPO N | idioma liga|desliga|estado
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <dirent.h>
#define JOGO "com.square_enix.android_googleplay.FFT_en2"
typedef uint8_t u8; typedef uint16_t u16; typedef uint32_t u32; typedef uint64_t u64;
static int M = -1, PID; static u64 B, U, I, F, W;
static void erro(const char *s) { printf("ERRO|%s\n", s); fflush(stdout); exit(1); }
static void le(u64 a, void *p, size_t n) { if (pread64(M, p, n, a) != (ssize_t)n) erro("Não consegui ler a memória do jogo."); }
static void grava(u64 a, const void *p, size_t n) { if (pwrite64(M, p, n, a) != (ssize_t)n) erro("Não consegui alterar a memória do jogo."); }
static u64 q(u64 a) { u64 v; le(a, &v, 8); return v; }
static void acha(void) {
  DIR *d = opendir("/proc"); struct dirent *e; char n[300], b[600]; if (!d) erro("Sem acesso root.");
  while ((e = readdir(d))) { int p = atoi(e->d_name); if (!p) continue; snprintf(n, sizeof n, "/proc/%d/cmdline", p); int f = open(n, O_RDONLY); if (f < 0) continue; int k = read(f, b, 200); close(f); if (k > 0) { b[k] = 0; if (!strcmp(b, JOGO)) { PID = p; break; } } }
  closedir(d); if (!PID) erro("O Final Fantasy Tactics não está aberto.");
  snprintf(n, sizeof n, "/proc/%d/maps", PID); FILE *f = fopen(n, "r"); if (!f) erro("Sem acesso root.");
  while (fgets(b, sizeof b, f)) { u64 a, z, o; char pr[8]; if (sscanf(b, "%lx-%lx %7s %lx", &a, &z, pr, &o) == 4 && o == 0x160000 && strstr(b, "split_config.arm64")) { B = a; break; } }
  fclose(f); if (!B) erro("O jogo ainda está abrindo. Espere a tela de título.");
  snprintf(n, sizeof n, "/proc/%d/mem", PID); M = open(n, O_RDWR); if (M < 0) erro("Sem acesso root.");
  // confere a versao: a funcao que devolve a unidade tem sempre estes bytes
  U = q(B + 0x394a40); I = q(B + 0x393bb8); F = q(B + 0x393a38); W = q(B + 0x394e20);
  if (U != B + 0x5d7200 || I != B + 0x5d8e00 || F != B + 0x534ab8) erro("A versão do jogo mudou. O menu foi feito para a 2.7.0.");
}
static u32 gil(void) { u32 v; le(F + 0xb0, &v, 4); return v; }
static int existe(const u8 *u) { return u[1] != 255 && u[0x1d] >= 1 && u[0x1d] <= 99; }
// so ha partida quando Ramza (personagem 1 a 3) esta no grupo
static void partida(void) { u8 u[256]; for (int i = 0; i < 28; i++) { le(U + i * 256, u, 256); if (existe(u) && u[0] >= 1 && u[0] <= 3) return; } erro("Carregue uma partida primeiro."); }
static int lim(int v, int a, int b) { return v < a ? a : v > b ? b : v; }
static int local(int job) { return job >= 0x4a && job < 0x5e ? job - 0x4a : job == 0xa0 || job == 0xa1 ? job - 0x8c : 0; }
static void nome(const u8 *u, char *o) {
  static const char *ac[256]; int k = 0; for (int i = 0; i < 16 && u[0xdc + i] != 0xfe; i++) { int c = u[0xdc + i];
    if (c < 10) o[k++] = '0' + c; else if (c < 36) o[k++] = 'A' + c - 10; else if (c < 62) o[k++] = 'a' + c - 36; else if (c == 0x95 || c == 0xfa) o[k++] = ' '; else if (c == 0x93) o[k++] = '\''; else if (c == 0x5f) o[k++] = '.'; else if (c >= 0xd0) i++; }
  (void)ac; o[k] = 0;
}
static void estado(void) {
  u8 u[256], it[316]; char n[40]; printf("OK|%u\n", gil());
  for (int i = 0; i < 28; i++) { le(U + i * 256, u, 256); if (!existe(u)) continue; nome(u, n); int l = local(u[2]); u16 jp; memcpy(&jp, u + 0x80 + 2 * l, 2);
    printf("UNID|%d|%s|%d|%d|%d|%d|%d|%d|%d\n", i, n, u[2], u[0x1d], u[0x1c], u[0x1e], u[0x1f], jp, (u[4] & 0x20) != 0); }
  le(I, it, 316); for (int i = 1; i < 316; i++) if (it[i]) printf("ITEM|%d|%d\n", i, it[i]);
}
static void muda(int i, const char *c, int v) {
  u8 u[256]; u64 a = U + i * 256; if (i < 0 || i > 27) erro("Personagem inválido."); le(a, u, 256); if (!existe(u)) erro("Esse personagem não está mais no grupo."); u8 b;
  if (!strcmp(c, "nivel")) { b = lim(v, 1, 99); grava(a + 0x1d, &b, 1); }
  else if (!strcmp(c, "exp")) { b = lim(v, 0, 99); grava(a + 0x1c, &b, 1); }
  else if (!strcmp(c, "bravura")) { b = lim(v, 1, 97); grava(a + 0x1e, &b, 1); }
  else if (!strcmp(c, "fe")) { b = lim(v, 1, 94); grava(a + 0x1f, &b, 1); }
  else if (!strcmp(c, "pp")) { if (u[4] & 0x20) return; u16 p = lim(v, 0, 9999); le(a + 0x80, u, 46); for (int k = 0; k < 22; k++) memcpy(u + 2 * k, &p, 2); grava(a + 0x80, u, 44); }   // monstros nao usam PP
  else erro("Opção desconhecida.");
}
int main(int n, char **v) {
  setvbuf(stdout, 0, _IOFBF, 65536); const char *c = n > 1 ? v[1] : "estado"; 
  if (!strcmp(c, "idioma")) { const char *o = n > 2 ? v[2] : "estado"; if (strcmp(o, "liga") && strcmp(o, "desliga")) o = "estado"; if (access("/data/adb/fftpt/fft-pt.sh", F_OK)) erro("A tradução não está instalada neste celular."); execl("/system/bin/sh", "sh", "/data/adb/fftpt/fft-pt.sh", o, (char *)0); erro("Não consegui trocar o idioma."); }
  acha(); partida(); int a = n > 2 ? atoi(v[2]) : 0, b = n > 3 ? atoi(v[3]) : 0;
  if (!strcmp(c, "gil")) { u32 g = lim(a, 0, 99999999); grava(F + 0xb0, &g, 4); }
  else if (!strcmp(c, "item")) { if (a < 1 || a > 315 || a == 254 || a == 255) erro("Item inválido."); u8 x = lim(b, 0, 99); grava(I + a, &x, 1); }
  else if (!strcmp(c, "itens")) { u8 it[316]; le(I, it, 316); for (int i = 1; i < 316; i++) if (it[i]) it[i] = lim(a, 1, 99); grava(I, it, 316); }
  else if (!strcmp(c, "um") && n > 4) muda(a, v[3], atoi(v[4]));
  else if (!strcmp(c, "todos") && n > 3) { u8 u[256]; for (int i = 0; i < 28; i++) { le(U + i * 256, u, 256); if (existe(u)) muda(i, v[2], b); } }
  else if (strcmp(c, "estado")) erro("Opção desconhecida.");
  estado(); return 0;
}
