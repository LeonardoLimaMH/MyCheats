package br.nmsmenu;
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
  static final String[][] LING = {{"Português do Brasil", "BrazilianPortuguese"}, {"Português de Portugal", "Portuguese"}, {"Inglês (EUA)", "USEnglish"}, {"Inglês (Reino Unido)", "English"}, {"Espanhol (América Latina)", "LatinAmericanSpanish"}, {"Francês", "French"}, {"Padrão do celular", "Default"}};
  Ui u; int root = 0; String recado = ""; boolean erro;   // root: 0 nao testado, 1 testando, 2 ok, 3 falhou
  protected void onCreate(Bundle b) {
    super.onCreate(b); u = new Ui(this, getResources().getDisplayMetrics().density); getWindow().setStatusBarColor(Ui.FUNDO); getWindow().setNavigationBarColor(Ui.FUNDO2);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1); if (getPreferences(0).getBoolean("root", false)) testa();
  }
  protected void onResume() { super.onResume(); desenha(); }
  void diz(String s, boolean e) { recado = s; erro = e; desenha(); }
  void testa() {
    if (root == 1) return; root = 1; desenha();
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Tela.this, "estado"); runOnUiThread(new Runnable() { public void run() { boolean ok = !r.equals(Motor.SEM_ROOT) && !r.contains("Sem acesso root"); root = ok ? 2 : 3; getPreferences(0).edit().putBoolean("root", ok).apply(); desenha(); } }); } }).start();
  }
  View passo(boolean ok, String t, String s, String b, Runnable r) {
    LinearLayout l = u.caixa(false); l.setBackground(u.forma(Ui.CARTAO, 16)); l.setPadding(u.px(16), u.px(12), u.px(12), u.px(12)); ImageView i = u.icone(ok ? R.drawable.certo : R.drawable.alerta, ok ? Ui.VERDE : Ui.OURO, 26); u.poe(l, i, 0, 0);
    LinearLayout x = u.caixa(true); u.poe(x, u.forte(t, 16, Ui.TEXTO), 0, 0); u.poe(x, u.texto(s, 14, Ui.APOIO), 0, 1); u.poe(l, x, 1, 14); if (b != null) u.poe(l, u.comum(b, r), 0, 10); return l;
  }
  void desenha() {
    final boolean sob = Settings.canDrawOverlays(this), on = Menu.ligado; LinearLayout l = u.caixa(true); l.setPadding(u.px(20), u.px(20), u.px(20), u.px(28));
    LinearLayout c = u.caixa(false); u.poe(c, u.icone(R.drawable.planeta, 0, 76), 0, 0); LinearLayout t = u.caixa(true); u.poe(t, u.forte("Menu NMS", 28, Ui.TEXTO), 0, 0); u.poe(t, u.texto(on ? "Ligado. Toque no planeta, sobre o jogo." : "Para No Man's Sky 7.16.7, offline", 15, on ? Ui.VERDE : Ui.APOIO), 0, 2); u.poe(c, t, 1, 14); u.poe(l, c, 0, 0);
    u.poe(l, passo(sob, "Aparecer sobre o jogo", sob ? "Permitido" : "Falta permitir", sob ? null : "Permitir", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } }), 0, 22);
    u.poe(l, passo(root == 2, "Acesso root", root == 2 ? "Funcionando" : root == 1 ? "Testando..." : root == 3 ? "Libere o Menu NMS no KernelSU, em Superusuário" : "Ainda não testado", root == 2 || root == 1 ? null : "Testar", new Runnable() { public void run() { testa(); } }), 0, 10);
    TextView p = u.principal(on ? "Abrir o jogo" : "Ligar e abrir o jogo", new Runnable() { public void run() {
      if (!sob) { diz("Permita primeiro que o menu apareça sobre o jogo.", true); return; } startForegroundService(new Intent(Tela.this, Menu.class)); Menu.ligado = true; recado = ""; desenha(); if (!Menu.abreJogo(Tela.this)) diz("Menu ligado, mas não achei o jogo instalado.", true); } }); p.setTextSize(17); p.setMinHeight(u.px(56)); u.poe(l, p, 0, 20);
    u.poe(l, on ? u.comum("Desligar o menu", new Runnable() { public void run() { stopService(new Intent(Tela.this, Menu.class)); Menu.ligado = false; diz("Menu desligado.", false); } }) : u.comum("Só ligar o menu", new Runnable() { public void run() { if (!sob) { diz("Permita primeiro que o menu apareça sobre o jogo.", true); return; } startForegroundService(new Intent(Tela.this, Menu.class)); Menu.ligado = true; diz("", false); } }), 0, 10);
    if (recado.length() > 0) { TextView r = u.texto(recado, 15, Ui.TEXTO); r.setBackground(u.forma(erro ? Ui.ERRO : 0xFF1F5A54, 12)); r.setPadding(u.px(14), u.px(12), u.px(14), u.px(12)); u.poe(l, r, 0, 12); }
    u.poe(l, u.forte("Idioma dos textos do jogo", 17, Ui.TEXTO), 0, 28); u.poe(l, u.texto("Feche o jogo por completo antes de trocar.", 14, Ui.APOIO), 0, 2); u.poe(l, u.comum("Escolher idioma", new Runnable() { public void run() { idioma(); } }), 0, 10);
    u.poe(l, u.forte("Antes de usar", 17, Ui.TEXTO), 0, 28); u.poe(l, u.texto("Guarde uma cópia do save com Export saves, nas opções do port. Deixe o multiplayer desligado: o menu não confere isso.", 14, Ui.APOIO), 0, 2);
    ScrollView s = new ScrollView(this); s.setFillViewport(true); s.setFitsSystemWindows(true); GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.FUNDO, Ui.FUNDO2}); s.setBackground(g);
    FrameLayout f = new FrameLayout(this); int w = getResources().getDisplayMetrics().widthPixels; FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(Math.min(w, u.px(560)), -2, Gravity.CENTER_HORIZONTAL); f.addView(l, q); s.addView(f); setContentView(s);
  }
  void idioma() {
    String[] n = new String[LING.length]; for (int i = 0; i < n.length; i++) n[i] = LING[i][0];
    new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Idioma dos textos do jogo").setItems(n, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, final int i) {
      diz("Trocando...", false); new Thread(new Runnable() { public void run() { final String r = Motor.roda(Tela.this, "idioma " + LING[i][1]); runOnUiThread(new Runnable() { public void run() { boolean e = r.startsWith("ERRO|"); diz(e ? r.substring(5) : "Pronto: " + LING[i][0] + ". Vale na próxima vez que abrir o jogo.", e); } }); } }).start(); } }).setNegativeButton("Cancelar", null).show();
  }
}
