package br.fftmenu;
import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
/** Tela do app: confere as permissoes, liga o menu e abre o jogo. */
public class Tela extends Activity {
  Ui u; int root = 0; String recado = ""; boolean erro; int pt = 0;   // root: 0 nao testado, 1 testando, 2 ok, 3 falhou
  protected void onCreate(Bundle b) {
    super.onCreate(b); u = new Ui(this, getResources().getDisplayMetrics().density); getWindow().setStatusBarColor(Ui.FUNDO); getWindow().setNavigationBarColor(Ui.FUNDO2);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1); if (getPreferences(0).getBoolean("root", false)) testa();
  }
  protected void onResume() { super.onResume(); desenha(); }
  void diz(String s, boolean e) { recado = s; erro = e; desenha(); }
  void testa() {
    if (root == 1) return; root = 1; desenha();
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Tela.this, "estado"); runOnUiThread(new Runnable() { public void run() { boolean ok = !r.equals(Motor.SEM_ROOT) && !r.contains("Sem acesso root"); root = ok ? 2 : 3; if (ok) idioma("estado"); getPreferences(0).edit().putBoolean("root", ok).apply(); desenha(); } }); } }).start();
  }
  /** pt: 0 nao sei, 1 portugues, 2 ingles, 3 trocando. */
  void idioma(final String o) {
    if (pt == 3) return; final int antes = pt; pt = 3; desenha();
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Tela.this, "idioma " + o).trim(); runOnUiThread(new Runnable() { public void run() { if (r.startsWith("OK|")) { pt = r.contains("desligada") ? 2 : 1; if (!o.equals("estado")) diz(pt == 1 ? "Jogo em português." : "Jogo em inglês.", false); else desenha(); } else { pt = antes; diz(r.startsWith("ERRO|") ? r.substring(5) : "Não consegui trocar o idioma.", true); } } }); } }).start();
  }
  View passo(boolean ok, String t, String s, String b, Runnable r) {
    LinearLayout l = u.caixa(false); l.setBackground(u.forma(Ui.CARTAO, 16)); l.setPadding(u.px(16), u.px(12), u.px(12), u.px(12)); ImageView i = u.icone(ok ? R.drawable.certo : R.drawable.alerta, ok ? Ui.VERDE : Ui.OURO, 26); u.poe(l, i, 0, 0);
    LinearLayout x = u.caixa(true); u.poe(x, u.forte(t, 16, Ui.TEXTO), 0, 0); u.poe(x, u.texto(s, 14, Ui.APOIO), 0, 1); u.poe(l, x, 1, 14); if (b != null) u.poe(l, u.comum(b, r), 0, 10); return l;
  }
  void desenha() {
    final boolean sob = Settings.canDrawOverlays(this), on = Menu.ligado; LinearLayout l = u.caixa(true); l.setPadding(u.px(20), u.px(20), u.px(20), u.px(28));
    LinearLayout c = u.caixa(false); u.poe(c, u.icone(R.drawable.espada, 0, 76), 0, 0); LinearLayout t = u.caixa(true); u.poe(t, u.forte("Menu FFT", 28, Ui.TEXTO), 0, 0); u.poe(t, u.texto(on ? "Ligado. Toque na espada, sobre o jogo." : "Para o Final Fantasy Tactics 2.7.0", 15, on ? Ui.VERDE : Ui.APOIO), 0, 2); u.poe(c, t, 1, 14); u.poe(l, c, 0, 0);
    u.poe(l, passo(sob, "Aparecer sobre o jogo", sob ? "Permitido" : "Falta permitir", sob ? null : "Permitir", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } }), 0, 22);
    u.poe(l, passo(root == 2, "Acesso root", root == 2 ? "Funcionando" : root == 1 ? "Testando..." : root == 3 ? "Libere o Menu FFT no KernelSU, em Superusuário" : "Ainda não testado", root == 2 || root == 1 ? null : "Testar", new Runnable() { public void run() { testa(); } }), 0, 10);
    if (root == 2) u.poe(l, passo(pt == 1, "Textos em português", pt == 1 ? "Ligados" : pt == 2 ? "Desligados. Religue sempre que reiniciar o celular" : pt == 3 ? "Aguarde..." : "Não consegui verificar", pt == 3 ? null : pt == 1 ? "Desligar" : "Ligar", new Runnable() { public void run() { idioma(pt == 1 ? "desliga" : "liga"); } }), 0, 10);
    TextView p = u.principal(on ? "Abrir o jogo" : "Ligar e abrir o jogo", new Runnable() { public void run() {
      if (!sob) { diz("Permita primeiro que o menu apareça sobre o jogo.", true); return; } startForegroundService(new Intent(Tela.this, Menu.class)); Menu.ligado = true; recado = ""; desenha(); if (!Menu.abreJogo(Tela.this)) diz("Menu ligado, mas não achei o jogo instalado.", true); } }); p.setTextSize(17); p.setMinHeight(u.px(56)); u.poe(l, p, 0, 20);
    u.poe(l, on ? u.comum("Desligar o menu", new Runnable() { public void run() { stopService(new Intent(Tela.this, Menu.class)); Menu.ligado = false; diz("Menu desligado.", false); } }) : u.comum("Só ligar o menu", new Runnable() { public void run() { if (!sob) { diz("Permita primeiro que o menu apareça sobre o jogo.", true); return; } startForegroundService(new Intent(Tela.this, Menu.class)); Menu.ligado = true; diz("", false); } }), 0, 10);
    if (recado.length() > 0) { TextView r = u.texto(recado, 15, Ui.TEXTO); r.setBackground(u.forma(erro ? Ui.ERRO : 0xFF24583A, 12)); r.setPadding(u.px(14), u.px(12), u.px(14), u.px(12)); u.poe(l, r, 0, 12); }
    u.poe(l, u.forte("Antes de usar", 17, Ui.TEXTO), 0, 28); u.poe(l, u.texto("Carregue uma partida e use o menu no mapa, fora de batalha. Depois, salve no jogo para guardar.", 14, Ui.APOIO), 0, 2);
    ScrollView s = new ScrollView(this); s.setFillViewport(true); s.setFitsSystemWindows(true); GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.FUNDO, Ui.FUNDO2}); s.setBackground(g);
    FrameLayout f = new FrameLayout(this); int w = getResources().getDisplayMetrics().widthPixels; FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(Math.min(w, u.px(560)), -2, Gravity.CENTER_HORIZONTAL); f.addView(l, q); s.addView(f); setContentView(s);
  }
}
