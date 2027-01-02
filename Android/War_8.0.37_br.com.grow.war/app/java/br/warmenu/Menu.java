package br.warmenu;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
/** Menu flutuante: um botao redondo que abre o painel com tres secoes. */
public class Menu extends Service {
  static boolean ligado;
  static final String[] SECAO = {"Jogada", "Territórios", "Cartas"}; static final int[] ICONE = {R.drawable.bandeira, R.drawable.mapa, R.drawable.cartas};
  final Handler h = new Handler(Looper.getMainLooper()); Ui u; WindowManager wm; SharedPreferences pref; WindowManager.LayoutParams pb, pp;
  View bola, nav, topo; LinearLayout painel, aviso; FrameLayout palco; TextView titulo; ScrollView rol; boolean aberto, ocupado, largo; int secao, rolagem;
  String ultimo = "", falha = "", antes = ""; String[] terr; EditText digitando; Numero qTropa, qTerr;
  public IBinder onBind(Intent i) { return null; }
  public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }
  DisplayMetrics dm() { return getResources().getDisplayMetrics(); }
  static String num(long n) { return String.format(new Locale("pt", "BR"), "%,d", n); }

  public void onCreate() {
    super.onCreate(); ligado = true; pref = getSharedPreferences("menu", 0); u = new Ui(this, dm().density); wm = (WindowManager) getSystemService(WINDOW_SERVICE); secao = Math.min(2, pref.getInt("secao", 0));
    NotificationChannel c = new NotificationChannel("m", "Menu War", NotificationManager.IMPORTANCE_LOW); ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "m").setSmallIcon(R.drawable.bandeira).setContentTitle("Menu War ligado").setContentText("Toque para abrir o app e desligar.").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Tela.class), PendingIntent.FLAG_IMMUTABLE)).build());
    qTropa = new Numero(500); qTerr = new Numero(999); bola();
  }
  public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (bola == null) return; if (aberto) { abre(false); abre(true); } posicao(); if (!aberto) wm.updateViewLayout(bola, pb); }

  // ---- botao flutuante ----
  void posicao() { DisplayMetrics m = dm(); int t = u.px(54); pb.x = pref.getBoolean("dir", false) ? m.widthPixels - t - u.px(8) : u.px(8); pb.y = (int) ((m.heightPixels - t) * pref.getFloat("alt", .35f)); }
  void bola() {
    ImageView b = new ImageView(this); b.setImageResource(R.drawable.tanque); b.setPadding(u.px(5), u.px(5), u.px(5), u.px(5)); b.setContentDescription("Abrir o Menu War"); b.setAlpha(.9f);
    GradientDrawable f = u.forma(0xF01B3440, 27); f.setStroke(u.px(1.5f), 0xFF5D8296); b.setBackground(f); bola = b;
    pb = new WindowManager.LayoutParams(u.px(54), u.px(54), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT); pb.gravity = Gravity.TOP | Gravity.LEFT; posicao();
    b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { abre(true); } });
    b.setOnTouchListener(new View.OnTouchListener() { float x0, y0; int a0, b0; boolean moveu;
      public boolean onTouch(View v, MotionEvent e) {
        float x = e.getRawX(), y = e.getRawY();
        if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = x; y0 = y; a0 = pb.x; b0 = pb.y; moveu = false; }
        else if (e.getAction() == MotionEvent.ACTION_MOVE) { if (Math.abs(x - x0) + Math.abs(y - y0) > u.px(10)) moveu = true; if (moveu) { pb.x = a0 + (int) (x - x0); pb.y = b0 + (int) (y - y0); wm.updateViewLayout(bola, pb); } }
        else if (e.getAction() == MotionEvent.ACTION_UP) { if (!moveu) { v.performClick(); return true; } DisplayMetrics m = dm(); int t = u.px(54);   // gruda no lado mais perto
          pref.edit().putBoolean("dir", pb.x + t / 2 > m.widthPixels / 2).putFloat("alt", Math.max(0, Math.min(1, pb.y / (float) (m.heightPixels - t)))).apply(); posicao(); wm.updateViewLayout(bola, pb); }
        return true; } });
    wm.addView(bola, pb);
  }

  // ---- painel ----
  void abre(boolean a) {
    if (a == aberto) return; if (!a && digitando != null) teclado(null); aberto = a;
    if (!a) { wm.removeView(painel); wm.addView(bola, pb); return; }
    DisplayMetrics m = dm(); largo = m.widthPixels > m.heightPixels; monta(); int lar = Math.min(m.widthPixels - u.px(largo ? 48 : 16), u.px(760));
    pp = new WindowManager.LayoutParams(lar, altura(), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT); pp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING; pp.gravity = Gravity.CENTER;
    wm.removeView(bola); wm.addView(painel, pp); desenha(); roda("estado");
  }
  int altura() { DisplayMetrics m = dm(); return largo ? Math.min(m.heightPixels - u.px(20), u.px(460)) : (int) (m.heightPixels * .74f); }
  void monta() {
    painel = u.caixa(!largo); painel.setGravity(Gravity.NO_GRAVITY); GradientDrawable f = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFA10202B, 0xFA1B3440}); f.setCornerRadius(u.px(22)); painel.setBackground(f); painel.setClipToOutline(true);
    LinearLayout n = u.caixa(largo); n.setBackgroundColor(0x40060F15); n.setPadding(u.px(6), u.px(6), u.px(6), u.px(6)); if (largo) n.setGravity(Gravity.CENTER); nav = n;
    for (int i = 0; i < 3; i++) { final int k = i; LinearLayout b = u.caixa(true); b.setGravity(Gravity.CENTER); b.setMinimumHeight(u.px(56)); ImageView ic = u.icone(ICONE[i], Ui.TEXTO, 24); b.addView(ic); TextView t = u.texto(SECAO[i], 13, Ui.TEXTO); t.setGravity(Gravity.CENTER); b.addView(t); b.setContentDescription(SECAO[i]);
      u.clique(b, new Runnable() { public void run() { if (secao == k) return; secao = k; terr = null; if (!ocupado) some.run(); rolagem = 0; pref.edit().putInt("secao", k).apply(); desenha(); } }); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(largo ? u.px(78) : 0, largo ? u.px(68) : -2, largo ? 0 : 1); p.setMargins(u.px(2), u.px(2), u.px(2), u.px(2)); n.addView(b, p); }
    LinearLayout col = u.caixa(true); LinearLayout c = u.caixa(false); c.setPadding(u.px(18), u.px(4), u.px(6), 0); titulo = u.forte("", 20, Ui.TEXTO); aviso = u.caixa(false); aviso.setPadding(u.px(12), u.px(5), u.px(12), u.px(5)); aviso.setVisibility(View.GONE); u.poe(c, titulo, largo ? 0 : 1, 0); if (largo) { FrameLayout m = new FrameLayout(this); m.addView(aviso, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); m.setMinimumHeight(u.px(46)); u.poe(c, m, 1, 12); }
    u.poe(c, u.botaoIcone(R.drawable.renova, "Atualizar", new Runnable() { public void run() { roda("estado"); } }), 0, 0); u.poe(c, u.botaoIcone(R.drawable.fecha, "Fechar o menu", new Runnable() { public void run() { abre(false); } }), 0, 0); topo = c; u.poe(col, c, 0, 0);
    palco = new FrameLayout(this); u.poe(col, palco, 1, 0); if (!largo) { u.poe(col, aviso, 0, 4); ((LinearLayout.LayoutParams) aviso.getLayoutParams()).setMargins(u.px(12), u.px(4), u.px(12), u.px(6)); }
    if (largo) { painel.addView(n, new LinearLayout.LayoutParams(-2, -1)); painel.addView(col, new LinearLayout.LayoutParams(0, -1, 1)); } else { painel.addView(col, new LinearLayout.LayoutParams(-1, 0, 1)); painel.addView(n, new LinearLayout.LayoutParams(-1, -2)); }
  }
  final Runnable some = new Runnable() { public void run() { if (aviso != null) aviso.setVisibility(View.GONE); } };
  /** tipo: 0 aguardando, 1 deu certo, 2 erro. So o que deu certo some sozinho. */
  void avisa(int tipo, String s) {
    h.removeCallbacks(some); if (aviso == null) return; aviso.removeAllViews(); aviso.setBackground(u.forma(tipo == 2 ? Ui.ERRO : tipo == 1 ? 0xFF24583A : Ui.LINHA, 12));
    u.poe(aviso, u.icone(tipo == 2 ? R.drawable.alerta : tipo == 1 ? R.drawable.certo : R.drawable.renova, Ui.TEXTO, 20), 0, 0); u.poe(aviso, u.texto(s, 13, Ui.TEXTO), 0, 8); ((LinearLayout.LayoutParams) aviso.getChildAt(1).getLayoutParams()).weight = 1; aviso.setVisibility(digitando != null ? View.GONE : View.VISIBLE); if (tipo == 1) h.postDelayed(some, 5000);
  }
  void roda(final String cmd) {
    if (ocupado) return; ocupado = true; if (!cmd.equals("estado")) avisa(0, "Aguarde...");
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Menu.this, cmd); h.post(new Runnable() { public void run() { ocupado = false; if (ligado) mostra(r, cmd); } }); } }).start();
  }
  void mostra(String r, String cmd) {
    boolean est = cmd.equals("estado");
    if (r.startsWith("ERRO|")) { if (est) { ultimo = ""; falha = r.substring(5); terr = null; some.run(); } else avisa(2, r.substring(5)); }
    else {
      ultimo = r; falha = ""; if (!est) avisa(1, cmd.equals("conquista") ? "Você deve receber uma carta ao terminar a vez." : cmd.equals("carta") ? "Carta recebida." : cmd.equals("combina") ? "As 3 primeiras cartas já combinam." : "Pronto. No jogo, o número pode mudar só na próxima jogada.");
      if (terr != null) { String[] v = null; for (String[] p : linhas("TERR")) if (p[1].equals(terr[1])) v = p; terr = v; if (v != null && !est) qTerr.poe(Integer.parseInt(v[2])); }
      if (digitando == null && (est || cmd.startsWith("turno"))) qTropa.poe(Integer.parseInt(cabeca()[4]));
    }
    if (aberto) desenha();
  }
  Runnable faz(final String cmd) { return new Runnable() { public void run() { roda(cmd); } }; }
  List<String[]> linhas(String tipo) { List<String[]> v = new ArrayList<String[]>(); for (String l : ultimo.split("\n")) if (l.startsWith(tipo + "|")) v.add(l.split("\\|")); return v; }
  String[] cabeca() { return ultimo.split("\n")[0].split("\\|"); }
  boolean vez() { return cabeca()[2].equals("1"); }

  void desenha() {
    if (rol != null) rolagem = rol.getScrollY(); rol = null; palco.removeAllViews(); boolean d = digitando != null; topo.setVisibility(d ? View.GONE : View.VISIBLE); nav.setVisibility(d ? View.GONE : View.VISIBLE);
    titulo.setText(SECAO[secao]); ViewGroup n = (ViewGroup) nav; for (int i = 0; i < 3; i++) { n.getChildAt(i).setSelected(i == secao); n.getChildAt(i).setBackground(u.toque(i == secao ? u.forma(Ui.VINHO, 14) : null, 14)); }
    if (d) { digita(); return; } if (ultimo.length() == 0) { vazio(); return; }
    LinearLayout l = u.caixa(true); l.setPadding(u.px(16), u.px(4), u.px(16), u.px(16)); if (terr != null && secao == 1) edita(l); else if (secao == 0) jogada(l); else if (secao == 1) territorios(l); else cartas(l); rol = rola(l); palco.addView(rol);
    final ScrollView s = rol; final int y = rolagem; if (y > 0) s.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int a, int b, int c, int e, int f, int g, int i, int j) { s.removeOnLayoutChangeListener(this); s.scrollTo(0, y); } });
  }
  ScrollView rola(View v) { ScrollView s = new ScrollView(this); s.setVerticalFadingEdgeEnabled(true); s.setFadingEdgeLength(u.px(18)); s.addView(v); return s; }
  void vazio() {
    LinearLayout l = u.caixa(true); l.setGravity(Gravity.CENTER); l.setPadding(u.px(24), u.px(8), u.px(24), u.px(16)); ImageView p = u.icone(R.drawable.tanque, 0, 72); l.addView(p);
    TextView t = u.texto(falha.length() == 0 ? "Procurando a sua partida..." : falha, 16, Ui.TEXTO); t.setGravity(Gravity.CENTER); t.setPadding(0, u.px(10), 0, u.px(14)); l.addView(t);
    if (falha.length() > 0) { LinearLayout b = u.fila(10, u.comum("Abrir o jogo", new Runnable() { public void run() { abreJogo(Menu.this); abre(false); } }), u.principal("Tentar de novo", faz("estado"))); l.addView(b, new LinearLayout.LayoutParams(Math.min(u.px(360), dm().widthPixels - u.px(80)), -2)); }
    palco.addView(rola(l)); ((ScrollView) palco.getChildAt(0)).setFillViewport(true);
  }
  static boolean abreJogo(Context c) { Intent i = c.getPackageManager().getLaunchIntentForPackage("br.com.grow.war"); if (i == null) return false; i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); return true; }

  void par(LinearLayout l, int m, View... v) { if (!largo) { for (int i = 0; i < v.length; i++) u.poe(l, v[i], 0, i == 0 ? m : 10); return; } LinearLayout f = u.caixa(false); for (int i = 0; i < v.length; i++) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); if (i > 0) p.leftMargin = u.px(10); f.addView(v[i], p); } u.poe(l, f, 0, m); }
  // ---- Jogada ----
  void espera(LinearLayout l) { if (vez()) return; LinearLayout c = u.caixa(false); c.setBackground(u.forma(Ui.LINHA, 12)); c.setPadding(u.px(14), u.px(10), u.px(14), u.px(10)); u.poe(c, u.icone(R.drawable.alerta, Ui.OURO, 22), 0, 0); u.poe(c, u.texto("Espere a sua vez e toque em Atualizar.", 14, Ui.TEXTO), 1, 10); u.poe(l, c, 0, 0); }
  void jogada(LinearLayout l) {
    String[] o = cabeca(); int fase = Integer.parseInt(o[3]), t = Integer.parseInt(o[4]); espera(l); boolean pode = vez() && fase == 0 && t > 0;
    LinearLayout c = u.cartao(); u.poe(c, u.texto("Tropas para distribuir", 14, Ui.APOIO), 0, 0); u.poe(c, u.forte(pode ? num(t) : "Só no começo da sua vez", pode ? 26 : 17, Ui.TEXTO), 0, 0);
    if (pode) { u.poe(c, u.fila(6, u.ficha("+5", false, faz("turno 5")), u.ficha("+20", false, faz("turno 20")), u.ficha("+100", false, faz("turno 100"))), 0, 10); final TextView b = u.principal("", new Runnable() { public void run() { roda("turnopor " + qTropa.v()); } }); qTropa.muda = new Runnable() { public void run() { b.setText("Deixar com " + num(qTropa.v())); } }; qTropa.muda.run(); u.poe(c, u.texto("Ou escolha o número exato:", 14, Ui.APOIO), 0, 14); u.poe(c, qTropa.vista(new int[]{10, 50, 200, 500}, null), 0, 6); u.poe(c, b, 0, 10); }
    LinearLayout d = u.cartao(); u.poe(d, u.texto("Seu objetivo", 14, Ui.APOIO), 0, 0); String s = "Ainda não definido."; for (String[] p : linhas("OBJ")) if (p.length > 1) s = p[1]; u.poe(d, u.texto(s, 16, Ui.TEXTO), 0, 2); u.poe(d, u.texto("Você tem " + linhas("TERR").size() + " territórios e " + o[5] + (o[5].equals("1") ? " carta." : " cartas."), 14, Ui.APOIO), 0, 10);
    par(l, vez() ? 0 : 10, c, d);
  }

  // ---- Territorios ----
  void territorios(LinearLayout l) {
    espera(l); final List<String[]> v = linhas("TERR"); int soma = 0; for (String[] p : v) soma += Integer.parseInt(p[2]);
    LinearLayout c = u.caixa(false); u.poe(c, u.texto(v.size() + " territórios, " + num(soma) + " tropas", 14, Ui.APOIO), 1, 0); TextView a = u.ficha("+1 em todos", false, faz("todos 1")), b = u.ficha("+10 em todos", false, faz("todos 10")); for (TextView x : new TextView[]{a, b}) x.setPadding(u.px(12), 0, u.px(12), 0); u.poe(c, a, 0, 6); u.poe(c, b, 0, 6); u.poe(l, c, 0, vez() ? 0 : 10);
    int col = largo ? 2 : 1; for (int i = 0; i < v.size(); i += col) { View[] f = new View[col]; for (int j = 0; j < col; j++) f[j] = i + j < v.size() ? linha(v.get(i + j)) : new View(this); u.poe(l, u.fila(8, f), 0, 8); }
  }
  View linha(final String[] p) {
    LinearLayout x = u.caixa(false); x.setMinimumHeight(u.px(52)); x.setPadding(u.px(14), u.px(6), u.px(14), u.px(6)); x.setBackground(u.toque(u.forma(Ui.CARTAO, 14), 14)); u.poe(x, u.texto(p[3], 15, Ui.TEXTO), 1, 0); u.poe(x, u.forte(num(Long.parseLong(p[2])), 18, Ui.OURO), 0, 10); x.setContentDescription(p[3] + ", " + p[2] + " tropas. Editar");
    u.clique(x, new Runnable() { public void run() { terr = p; qTerr.poe(Integer.parseInt(p[2])); rolagem = 0; if (rol != null) rol.scrollTo(0, 0); desenha(); } }); return x;
  }
  void edita(LinearLayout l) {
    LinearLayout c = u.cartao(), t = u.caixa(false); u.poe(t, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { terr = null; rolagem = 0; desenha(); } }), 0, 0); LinearLayout n = u.caixa(true); u.poe(n, u.forte(terr[3], 18, Ui.TEXTO), 0, 0); u.poe(n, u.texto("Agora com " + num(Long.parseLong(terr[2])) + (terr[2].equals("1") ? " tropa" : " tropas"), 14, Ui.APOIO), 0, 0); u.poe(t, n, 1, 6); u.poe(c, t, 0, 0);
    u.poe(c, qTerr.vista(new int[]{1, 10, 50, 100, 999}, "Máximo"), 0, 10); final TextView b = u.principal("", new Runnable() { public void run() { roda("terrpor " + terr[1] + " " + qTerr.v()); } }); qTerr.muda = new Runnable() { public void run() { b.setText("Deixar com " + num(qTerr.v())); } }; qTerr.muda.run(); u.poe(c, b, 0, 12); u.poe(l, c, 0, 0);
  }

  // ---- Cartas ----
  void cartas(LinearLayout l) {
    espera(l); List<String[]> v = linhas("CARTA"); LinearLayout c = u.cartao(); u.poe(c, u.texto(v.size() == 0 ? "Suas cartas" : "Suas cartas: " + v.size() + " de 5", 14, Ui.APOIO), 0, 0); String[] s = {"Coringa", "Símbolo 1", "Símbolo 2", "Símbolo 3"};
    if (v.size() == 0) u.poe(c, u.texto("Você ainda não tem cartas.", 16, Ui.TEXTO), 0, 4); for (String[] p : v) { int k = Integer.parseInt(p[1]); LinearLayout x = u.caixa(false); u.poe(x, u.icone(R.drawable.cartas, Ui.OURO, 22), 0, 0); u.poe(x, u.texto(p.length > 2 && p[2].length() > 0 ? p[2] : "Coringa", 16, Ui.TEXTO), 1, 10); u.poe(x, u.texto(k >= 0 && k < 4 ? s[k] : "?", 14, Ui.APOIO), 0, 8); u.poe(c, x, 0, 10); }
    LinearLayout d = u.cartao(); opcao(d, "Carta no fim do turno", "Garante uma carta mesmo sem conquistar. Comece por esta.", "Garantir", "conquista", 0); opcao(d, "Ganhar uma carta agora", "Tira do baralho. Só depois da sua primeira carta.", "Ganhar", "carta", 14); opcao(d, "Fazer 3 cartas combinarem", "Troca os símbolos para formar um conjunto.", "Combinar", "combina", 14); par(l, vez() ? 0 : 10, c, d);
  }
  void opcao(LinearLayout l, String t, String s, String b, String cmd, int m) { LinearLayout x = u.caixa(false), y = u.caixa(true); u.poe(y, u.forte(t, 15, Ui.TEXTO), 0, 0); u.poe(y, u.texto(s, 13, Ui.APOIO), 0, 1); u.poe(x, y, 1, 0); TextView k = u.comum(b, faz(cmd)); k.setContentDescription(t); u.poe(x, k, 0, 10); u.poe(l, x, 0, m); }

  static void solta(View v) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); }
  abstract class Muda implements android.text.TextWatcher { public void beforeTextChanged(CharSequence c, int a, int b, int e) { } public void onTextChanged(CharSequence c, int a, int b, int e) { } public void afterTextChanged(android.text.Editable e) { muda(); } abstract void muda(); }
  EditText campo(String dica, int tipo) {
    final EditText e = new EditText(this) { public boolean onKeyPreIme(int k, KeyEvent v) { if (k == KeyEvent.KEYCODE_BACK && digitando == this) { if (v.getAction() == KeyEvent.ACTION_UP) desfaz(); return true; } return super.onKeyPreIme(k, v); } }; e.setHint(dica); e.setContentDescription(dica); e.setTextSize(16); e.setTextColor(Ui.TEXTO); e.setHintTextColor(Ui.APOIO); e.setBackground(null); e.setPadding(u.px(6), 0, u.px(6), 0); e.setMinHeight(u.px(48)); e.setSingleLine(true); e.setInputType(tipo); e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
    e.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent m) { if (m.getAction() == MotionEvent.ACTION_UP && digitando != e) teclado(e); return false; } });
    e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int a, KeyEvent k) { teclado(null); return true; } }); return e;
  }
  /** Quantidade: menos, valor editavel, mais e atalhos. */
  class Numero {
    int max; final EditText e = campo("Quantidade", InputType.TYPE_CLASS_NUMBER); Runnable muda;
    Numero(int m) { max = m; e.setGravity(Gravity.CENTER); e.setTextSize(20); e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)}); e.setText("1"); e.addTextChangedListener(new Muda() { void muda() { if (muda != null) muda.run(); } }); }
    int v() { String s = e.getText().toString(); return Math.max(1, Math.min(max, s.length() == 0 ? 1 : Integer.parseInt(s))); }
    void poe(int n) { e.setText("" + Math.max(1, Math.min(max, n))); }
    View vista(int[] at, String fim) {
      LinearLayout l = u.caixa(true), f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); u.poe(f, u.botaoIcone(R.drawable.menos, "Menos um", new Runnable() { public void run() { poe(v() - 1); } }), 0, 0); u.poe(f, e, 1, 0); u.poe(f, u.botaoIcone(R.drawable.mais, "Mais um", new Runnable() { public void run() { poe(v() + 1); } }), 0, 0); u.poe(l, f, 0, 0);
      List<View> b = new ArrayList<View>(); for (int i = 0; i < at.length; i++) { final int q = at[i]; if (q > max || fim != null && i < at.length - 1 && q >= max) continue; b.add(u.ficha(fim != null && i == at.length - 1 ? fim : num(q), false, new Runnable() { public void run() { poe(q); } })); } u.poe(l, u.fila(5, b.toArray(new View[0])), 0, 7); return l;
    }
  }
  /** Sai da digitacao e devolve o valor de antes. */
  void desfaz() { EditText e = digitando; if (e == null) return; e.setText(antes); teclado(null); }
  // o painel so recebe o teclado enquanto se digita; fora disso o jogo continua com o foco
  void teclado(final EditText e) {
    if (!aberto || e == digitando) return; final InputMethodManager t = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE); EditText saiu = digitando; digitando = e; if (e != null) antes = e.getText().toString();
    if (e != null) { pp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; pp.height = u.px(112); aviso.setVisibility(View.GONE); }
    else { t.hideSoftInputFromWindow(painel.getWindowToken(), 0); saiu.clearFocus(); for (Numero n : new Numero[]{qTropa, qTerr}) if (saiu == n.e) n.poe(n.v()); pp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.CENTER; pp.height = altura(); }
    wm.updateViewLayout(painel, pp); desenha(); if (e != null) h.postDelayed(new Runnable() { public void run() { if (digitando != e) return; e.requestFocus(); e.setSelection(e.length()); t.showSoftInput(e, 0); } }, 150);
  }
  void digita() {
    LinearLayout l = u.caixa(true); l.setPadding(u.px(14), u.px(12), u.px(14), u.px(10)); palco.addView(l, new FrameLayout.LayoutParams(-1, -1)); boolean t = digitando == qTerr.e;
    u.poe(l, u.forte(t && terr != null ? "Tropas em " + terr[3] + " (até 999)" : "Tropas para distribuir (até 500)", 16, Ui.TEXTO), 0, 0); LinearLayout f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); u.poe(f, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { desfaz(); } }), 0, 0); u.poe(f, digitando, 1, 0); u.poe(f, u.botao("Pronto", 0, Ui.OURO, new Runnable() { public void run() { teclado(null); } }), 0, 0); u.poe(l, f, 0, 10);
  }
  public void onDestroy() { ligado = false; h.removeCallbacksAndMessages(null); if (aberto) wm.removeView(painel); else wm.removeView(bola); super.onDestroy(); }
}
