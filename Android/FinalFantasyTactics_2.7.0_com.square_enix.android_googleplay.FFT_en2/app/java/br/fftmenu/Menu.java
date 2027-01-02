package br.fftmenu;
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
  static final String[] SECAO = {"Início", "Grupo", "Itens"}; static final int[] ICONE = {R.drawable.casa, R.drawable.grupo, R.drawable.caixa};
  final Handler h = new Handler(Looper.getMainLooper()); Ui u; WindowManager wm; SharedPreferences pref; WindowManager.LayoutParams pb, pp;
  View bola, nav, topo; LinearLayout painel, aviso; FrameLayout palco; TextView titulo; ScrollView rol; boolean aberto, ocupado, largo; int secao, rolagem;
  String ultimo = "", falha = "", antes = ""; String[] terr, item; EditText digitando, busca; LinearLayout achados; Numero qGil, qCampo, qItem; int campo; List<String[]> nomes = new ArrayList<String[]>(); Map<String, String> prof = new HashMap<String, String>();
  static final String[] CAMPO = {"nivel", "exp", "bravura", "fe", "pp"}, CNOME = {"Nível", "Experiência", "Bravura", "Fé", "PP"}; static final int[] CMAX = {99, 99, 97, 94, 9999}, CCOL = {4, 5, 6, 7, 8};
  public IBinder onBind(Intent i) { return null; }
  public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }
  DisplayMetrics dm() { return getResources().getDisplayMetrics(); }
  static String limpa(String x) { return java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT); }
  static String num(long n) { return String.format(new Locale("pt", "BR"), "%,d", n); }

  public void onCreate() {
    super.onCreate(); ligado = true; pref = getSharedPreferences("menu", 0); u = new Ui(this, dm().density); wm = (WindowManager) getSystemService(WINDOW_SERVICE); secao = Math.min(2, pref.getInt("secao", 0));
    NotificationChannel c = new NotificationChannel("m", "Menu FFT", NotificationManager.IMPORTANCE_LOW); ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "m").setSmallIcon(R.drawable.espada_linha).setContentTitle("Menu FFT ligado").setContentText("Toque para abrir o app e desligar.").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Tela.class), PendingIntent.FLAG_IMMUTABLE)).build());
    qGil = new Numero(99999999); qCampo = new Numero(99); qItem = new Numero(99); achados = u.caixa(true); busca = campo("Buscar item", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); busca.addTextChangedListener(new Muda() { void muda() { procura(); } });
    try { java.io.BufferedReader b = new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("nomes.txt"), "UTF-8")); String l; while ((l = b.readLine()) != null) { String[] p = l.split("\\|"); if (p[0].equals("I")) nomes.add(new String[]{p[1], p[2], p[3], limpa(p[2] + " " + p[3])}); else if (p[0].equals("P")) prof.put(p[1], p[2]); } b.close(); } catch (Exception e) { } bola();
  }
  public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (bola == null) return; if (aberto) { abre(false); abre(true); } posicao(); if (!aberto) wm.updateViewLayout(bola, pb); }

  // ---- botao flutuante ----
  void posicao() { DisplayMetrics m = dm(); int t = u.px(54); pb.x = pref.getBoolean("dir", false) ? m.widthPixels - t - u.px(8) : u.px(8); pb.y = (int) ((m.heightPixels - t) * pref.getFloat("alt", .35f)); }
  void bola() {
    ImageView b = new ImageView(this); b.setImageResource(R.drawable.espada); b.setPadding(u.px(5), u.px(5), u.px(5), u.px(5)); b.setContentDescription("Abrir o Menu FFT"); b.setAlpha(.9f);
    GradientDrawable f = u.forma(0xF02E2820, 27); f.setStroke(u.px(1.5f), 0xFF8C7850); b.setBackground(f); bola = b;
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
    painel = u.caixa(!largo); painel.setGravity(Gravity.NO_GRAVITY); GradientDrawable f = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFA1E1A16, 0xFA2E2820}); f.setCornerRadius(u.px(22)); painel.setBackground(f); painel.setClipToOutline(true);
    LinearLayout n = u.caixa(largo); n.setBackgroundColor(0x400D0A06); n.setPadding(u.px(6), u.px(6), u.px(6), u.px(6)); if (largo) n.setGravity(Gravity.CENTER); nav = n;
    for (int i = 0; i < 3; i++) { final int k = i; LinearLayout b = u.caixa(true); b.setGravity(Gravity.CENTER); b.setMinimumHeight(u.px(56)); ImageView ic = u.icone(ICONE[i], Ui.TEXTO, 24); b.addView(ic); TextView t = u.texto(SECAO[i], 13, Ui.TEXTO); t.setGravity(Gravity.CENTER); b.addView(t); b.setContentDescription(SECAO[i]);
      u.clique(b, new Runnable() { public void run() { if (secao == k) return; secao = k; terr = null; item = null; if (!ocupado) some.run(); rolagem = 0; pref.edit().putInt("secao", k).apply(); desenha(); } }); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(largo ? u.px(78) : 0, largo ? u.px(68) : -2, largo ? 0 : 1); p.setMargins(u.px(2), u.px(2), u.px(2), u.px(2)); n.addView(b, p); }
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
    if (r.startsWith("ERRO|")) { if (est) { ultimo = ""; falha = r.substring(5); terr = null; item = null; some.run(); } else avisa(2, r.substring(5)); }
    else {
      ultimo = r; falha = ""; if (!est) avisa(1, "Pronto. Salve o jogo para guardar.");
      if (terr != null) { String[] v = null; for (String[] p : linhas("UNID")) if (p[1].equals(terr[1])) v = p; terr = v; if (v != null && !est) valorCampo(); }
      if (digitando == null && (est || cmd.startsWith("gil"))) qGil.poe((int) gil()); if (item != null && !est) qItem.poe(tem(item[0]));
    }
    if (aberto) desenha();
  }
  long gil() { return Long.parseLong(cabeca()[1]); }
  int tem(String id) { for (String[] p : linhas("ITEM")) if (p[1].equals(id)) return Integer.parseInt(p[2]); return 0; }
  void valorCampo() { qCampo.max = CMAX[campo]; qCampo.min = campo == 1 || campo == 4 ? 0 : 1; qCampo.e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(("" + qCampo.max).length())}); qCampo.poe(Integer.parseInt(terr[CCOL[campo]])); }
  Runnable faz(final String cmd) { return new Runnable() { public void run() { roda(cmd); } }; }
  List<String[]> linhas(String tipo) { List<String[]> v = new ArrayList<String[]>(); for (String l : ultimo.split("\n")) if (l.startsWith(tipo + "|")) v.add(l.split("\\|")); return v; }
  String[] cabeca() { return ultimo.split("\n")[0].split("\\|"); }

  void desenha() {
    if (rol != null) rolagem = rol.getScrollY(); rol = null; palco.removeAllViews(); boolean d = digitando != null; topo.setVisibility(d ? View.GONE : View.VISIBLE); nav.setVisibility(d ? View.GONE : View.VISIBLE);
    titulo.setText(SECAO[secao]); ViewGroup n = (ViewGroup) nav; for (int i = 0; i < 3; i++) { n.getChildAt(i).setSelected(i == secao); n.getChildAt(i).setBackground(u.toque(i == secao ? u.forma(Ui.VINHO, 14) : null, 14)); }
    if (d) { digita(); return; } if (ultimo.length() == 0) { vazio(); return; }
    LinearLayout l = u.caixa(true); l.setPadding(u.px(16), u.px(4), u.px(16), u.px(16)); if (secao == 0) inicio(l); else if (secao == 1) { if (terr != null) edita(l); else grupo(l); } else if (item != null) editaItem(l); else itens(l); rol = rola(l); palco.addView(rol);
    final ScrollView s = rol; final int y = rolagem; if (y > 0) s.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int a, int b, int c, int e, int f, int g, int i, int j) { s.removeOnLayoutChangeListener(this); s.scrollTo(0, y); } });
  }
  ScrollView rola(View v) { ScrollView s = new ScrollView(this); s.setVerticalFadingEdgeEnabled(true); s.setFadingEdgeLength(u.px(18)); s.addView(v); return s; }
  void vazio() {
    LinearLayout l = u.caixa(true); l.setGravity(Gravity.CENTER); l.setPadding(u.px(24), u.px(8), u.px(24), u.px(16)); ImageView p = u.icone(R.drawable.espada, 0, 72); l.addView(p);
    TextView t = u.texto(falha.length() == 0 ? "Procurando a sua partida..." : falha, 16, Ui.TEXTO); t.setGravity(Gravity.CENTER); t.setPadding(0, u.px(10), 0, u.px(14)); l.addView(t);
    if (falha.length() > 0) { LinearLayout b = u.fila(10, u.comum("Abrir o jogo", new Runnable() { public void run() { abreJogo(Menu.this); abre(false); } }), u.principal("Tentar de novo", faz("estado"))); l.addView(b, new LinearLayout.LayoutParams(Math.min(u.px(360), dm().widthPixels - u.px(80)), -2)); }
    palco.addView(rola(l)); ((ScrollView) palco.getChildAt(0)).setFillViewport(true);
  }
  static boolean abreJogo(Context c) { Intent i = c.getPackageManager().getLaunchIntentForPackage("com.square_enix.android_googleplay.FFT_en2"); if (i == null) return false; i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); return true; }

  void par(LinearLayout l, int m, View... v) { if (!largo) { for (int i = 0; i < v.length; i++) u.poe(l, v[i], 0, i == 0 ? m : 10); return; } LinearLayout f = u.caixa(false); for (int i = 0; i < v.length; i++) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); if (i > 0) p.leftMargin = u.px(10); f.addView(v[i], p); } u.poe(l, f, 0, m); }
  // ---- Inicio ----
  void inicio(LinearLayout l) {
    LinearLayout c = u.cartao(); u.poe(c, u.texto("Gil", 14, Ui.APOIO), 0, 0); u.poe(c, u.forte(num(gil()), 26, Ui.TEXTO), 0, 0); final long g = gil(); int[] s = {1000, 10000, 100000}; View[] f = new View[3]; for (int i = 0; i < 3; i++) f[i] = u.ficha("+" + num(s[i]), false, faz("gil " + Math.min(99999999L, g + s[i]))); u.poe(c, u.fila(6, f), 0, 10);
    final TextView b = u.principal("", new Runnable() { public void run() { roda("gil " + qGil.v()); } }); qGil.min = 0; qGil.muda = new Runnable() { public void run() { b.setText("Deixar com " + num(qGil.v())); } }; qGil.muda.run(); u.poe(c, u.texto("Ou escolha o valor exato:", 14, Ui.APOIO), 0, 14); u.poe(c, qGil.vista(new int[]{50000, 1000000, 99999999}, "Máximo"), 0, 6); u.poe(c, b, 0, 10);
    LinearLayout d = u.cartao(); u.poe(d, u.forte("Grupo todo", 16, Ui.TEXTO), 0, 0); u.poe(d, u.texto("Vale para os " + linhas("UNID").size() + " personagens. PP serve para aprender habilidades.", 13, Ui.APOIO), 0, 2);
    u.poe(d, u.comum("9.999 PP em todas as profissões", faz("todos pp 9999")), 0, 10); u.poe(d, u.fila(6, u.comum("Bravura 97", faz("todos bravura 97")), u.comum("Fé 70", faz("todos fe 70"))), 0, 8);
    u.poe(d, u.texto("Use no mapa, fora de batalha. Depois, salve no jogo.", 13, Ui.APOIO), 0, 12); par(l, 0, c, d);
  }

  // ---- Grupo ----
  String job(String[] p) { String s = prof.get(p[3]); return s == null ? "Profissão " + p[3] : s; }
  String nome(String[] p) { return p[2].length() == 0 ? "Personagem " + (Integer.parseInt(p[1]) + 1) : p[2]; }
  void grupo(LinearLayout l) {
    final List<String[]> v = linhas("UNID"); u.poe(l, u.texto("Toque em alguém para editar.", 14, Ui.APOIO), 0, 0); int col = largo ? 2 : 1; for (int i = 0; i < v.size(); i += col) { View[] f = new View[col]; for (int j = 0; j < col; j++) f[j] = i + j < v.size() ? pessoa(v.get(i + j)) : new View(this); u.poe(l, u.fila(8, f), 0, 8); }
  }
  View pessoa(final String[] p) {
    LinearLayout x = u.caixa(false), t = u.caixa(true); x.setMinimumHeight(u.px(60)); x.setPadding(u.px(14), u.px(8), u.px(14), u.px(8)); x.setBackground(u.toque(u.forma(Ui.CARTAO, 14), 14)); u.poe(t, u.forte(nome(p), 16, Ui.TEXTO), 0, 0); u.poe(t, u.texto(job(p), 13, Ui.APOIO), 0, 0); u.poe(x, t, 1, 0); u.poe(x, u.forte("Nv. " + p[4], 16, Ui.OURO), 0, 10); x.setContentDescription(nome(p) + ", editar");
    u.clique(x, new Runnable() { public void run() { terr = p; if (p[9].equals("1") && campo == 4) campo = 0; valorCampo(); rolagem = 0; if (rol != null) rol.scrollTo(0, 0); desenha(); } }); return x;
  }
  LinearLayout topoEdita(String a, String b) { LinearLayout t = u.caixa(false), n = u.caixa(true); u.poe(t, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { terr = null; item = null; rolagem = 0; desenha(); } }), 0, 0); u.poe(n, u.forte(a, 18, Ui.TEXTO), 0, 0); u.poe(n, u.texto(b, 14, Ui.APOIO), 0, 0); u.poe(t, n, 1, 6); return t; }
  void edita(LinearLayout l) {
    LinearLayout c = u.cartao(); u.poe(c, topoEdita(nome(terr), job(terr)), 0, 0); int n = terr[9].equals("1") ? 4 : 5; View[] f = new View[n];
    for (int i = 0; i < n; i++) { final int k = i; f[i] = u.ficha((i == 1 ? "Exp." : CNOME[i]) + "\n" + num(Long.parseLong(terr[CCOL[i]])), campo == i, new Runnable() { public void run() { campo = k; valorCampo(); desenha(); } }); f[i].setContentDescription(CNOME[i]); } u.poe(c, u.fila(5, f), 0, 10);
    String[] nota = {"Os atributos não crescem com a mudança, e inimigos de encontros acompanham o nível.", "Com 100 pontos, sobe de nível.", "Abaixo de 6, a pessoa pode abandonar o grupo.", "Aumenta a magia que faz e a que recebe. Alta demais, a pessoa pode deixar o grupo.", "Pontos para aprender, em todas as profissões. Mostra os da profissão atual."}; u.poe(c, u.texto(nota[campo], 13, Ui.APOIO), 0, 10);
    int[][] at = {{1, 25, 50, 99}, {0, 50, 99}, {50, 70, 97}, {40, 70, 94}, {500, 2000, 9999}}; u.poe(c, qCampo.vista(at[campo], "Máximo"), 0, 8); final TextView b = u.principal("", new Runnable() { public void run() { roda("um " + terr[1] + " " + CAMPO[campo] + " " + qCampo.v()); } }); qCampo.muda = new Runnable() { public void run() { b.setText("Deixar " + CNOME[campo] + " em " + num(qCampo.v())); } }; qCampo.muda.run(); u.poe(c, b, 0, 12); u.poe(l, c, 0, 0);
  }

  // ---- Itens ----
  View campoBusca() {
    LinearLayout f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); f.setMinimumHeight(u.px(48)); if (digitando != null) u.poe(f, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { desfaz(); } }), 0, 0); else { f.setPadding(u.px(12), 0, 0, 0); u.poe(f, u.icone(R.drawable.busca, Ui.APOIO, 22), 0, 0); }
    u.poe(f, busca, 1, 2); if (busca.length() > 0) u.poe(f, u.botaoIcone(R.drawable.fecha, "Limpar busca", new Runnable() { public void run() { busca.setText(""); if (digitando == null) desenha(); } }), 0, 0); return f;
  }
  void itens(LinearLayout l) { u.poe(l, campoBusca(), 0, 0); u.poe(l, u.texto(busca.length() == 0 ? "No estoque do grupo. Busque para adicionar outros." : "Toque no item para mudar a quantidade.", 14, Ui.APOIO), 0, 8); procura(); solta(achados); u.poe(l, achados, 0, 4); if (busca.length() == 0 && linhas("ITEM").size() > 0) u.poe(l, u.comum("99 de cada item do estoque", faz("itens 99")), 0, 12); }
  void procura() {
    if (achados == null || ultimo.length() == 0) return; achados.removeAllViews(); String b = limpa(busca.getText().toString().trim()); List<View> v = new ArrayList<View>();
    for (final String[] x : nomes) { int t = tem(x[0]); if (b.length() == 0 ? t == 0 : !x[3].contains(b)) continue; v.add(linhaItem(x, t)); if (b.length() > 0 && v.size() >= 60) break; }
    if (v.size() == 0) { u.poe(achados, u.texto(b.length() == 0 ? "O estoque está vazio." : "Nenhum item com esse nome.", 15, Ui.TEXTO), 0, 8); return; } int col = largo ? 2 : 1; for (int i = 0; i < v.size(); i += col) { View[] f = new View[col]; for (int j = 0; j < col; j++) f[j] = i + j < v.size() ? v.get(i + j) : new View(this); u.poe(achados, u.fila(8, f), 0, 6); }
  }
  View linhaItem(final String[] x, final int t) {
    LinearLayout c = u.caixa(false), n = u.caixa(true); c.setMinimumHeight(u.px(52)); c.setPadding(u.px(14), u.px(6), u.px(14), u.px(6)); c.setBackground(u.toque(u.forma(Ui.CARTAO, 14), 14)); u.poe(n, u.texto(x[1], 15, Ui.TEXTO), 0, 0); if (!x[1].equals(x[2])) u.poe(n, u.texto(x[2], 12, Ui.APOIO), 0, 0); u.poe(c, n, 1, 0); u.poe(c, u.forte("" + t, 17, t > 0 ? Ui.OURO : Ui.APOIO), 0, 10); c.setContentDescription(x[1] + ", " + t);
    u.clique(c, new Runnable() { public void run() { if (digitando != null) teclado(null); item = x; qItem.min = 0; qItem.poe(t == 0 ? 1 : t); rolagem = 0; desenha(); } }); return c;
  }
  void editaItem(LinearLayout l) {
    LinearLayout c = u.cartao(); int t = tem(item[0]); u.poe(c, topoEdita(item[1], (item[1].equals(item[2]) ? "" : item[2] + ". ") + "No estoque: " + t), 0, 0); u.poe(c, qItem.vista(new int[]{1, 10, 50, 99}, "Máximo"), 0, 10); final TextView b = u.principal("", new Runnable() { public void run() { roda("item " + item[0] + " " + qItem.v()); } }); qItem.muda = new Runnable() { public void run() { b.setText(qItem.v() == 0 ? "Tirar do estoque" : "Deixar com " + qItem.v()); } }; qItem.muda.run(); u.poe(c, b, 0, 12); u.poe(c, u.texto("O que os personagens têm equipado não entra nesta conta.", 13, Ui.APOIO), 0, 10); u.poe(l, c, 0, 0);
  }

  static void solta(View v) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); }
  abstract class Muda implements android.text.TextWatcher { public void beforeTextChanged(CharSequence c, int a, int b, int e) { } public void onTextChanged(CharSequence c, int a, int b, int e) { } public void afterTextChanged(android.text.Editable e) { muda(); } abstract void muda(); }
  EditText campo(String dica, int tipo) {
    final EditText e = new EditText(this) { public boolean onKeyPreIme(int k, KeyEvent v) { if (k == KeyEvent.KEYCODE_BACK && digitando == this) { if (v.getAction() == KeyEvent.ACTION_UP) desfaz(); return true; } return super.onKeyPreIme(k, v); } }; e.setHint(dica); e.setContentDescription(dica); e.setTextSize(16); e.setTextColor(Ui.TEXTO); e.setHintTextColor(Ui.APOIO); e.setBackground(null); e.setPadding(u.px(6), 0, u.px(6), 0); e.setMinHeight(u.px(48)); e.setSingleLine(true); e.setInputType(tipo); e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
    e.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent m) { if (m.getAction() == MotionEvent.ACTION_UP && digitando != e) teclado(e); return false; } });
    e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int a, KeyEvent k) { teclado(null); return true; } }); return e;
  }
  /** Quantidade: menos, valor editavel, mais e atalhos. */
  class Numero {
    int min = 1, max; final EditText e = campo("Quantidade", InputType.TYPE_CLASS_NUMBER); Runnable muda;
    Numero(int m) { max = m; e.setGravity(Gravity.CENTER); e.setTextSize(20); e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(("" + m).length())}); e.setText("1"); e.addTextChangedListener(new Muda() { void muda() { if (muda != null) muda.run(); } }); }
    int v() { String s = e.getText().toString(); return Math.max(min, Math.min(max, s.length() == 0 ? min : Integer.parseInt(s))); }
    void poe(int n) { e.setText("" + Math.max(min, Math.min(max, n))); }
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
    if (e != null) { pp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; pp.height = e != busca ? u.px(112) : (int) (dm().heightPixels * (largo ? .42f : .5f)); aviso.setVisibility(View.GONE); }
    else { t.hideSoftInputFromWindow(painel.getWindowToken(), 0); saiu.clearFocus(); for (Numero n : new Numero[]{qGil, qCampo, qItem}) if (saiu == n.e) n.poe(n.v()); pp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.CENTER; pp.height = altura(); }
    wm.updateViewLayout(painel, pp); desenha(); if (e != null) h.postDelayed(new Runnable() { public void run() { if (digitando != e) return; e.requestFocus(); e.setSelection(e.length()); t.showSoftInput(e, 0); } }, 150);
  }
  void digita() {
    LinearLayout l = u.caixa(true); l.setPadding(u.px(14), u.px(12), u.px(14), u.px(10)); palco.addView(l, new FrameLayout.LayoutParams(-1, -1)); if (digitando == busca) { u.poe(l, campoBusca(), 0, 0); procura(); solta(achados); u.poe(l, rola(achados), 1, 8); return; }
    u.poe(l, u.forte(digitando == qGil.e ? "Gil (até 99.999.999)" : digitando == qItem.e && item != null ? item[1] + " (até 99)" : CNOME[campo] + " (até " + num(CMAX[campo]) + ")", 16, Ui.TEXTO), 0, 0); LinearLayout f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); u.poe(f, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { desfaz(); } }), 0, 0); u.poe(f, digitando, 1, 0); u.poe(f, u.botao("Pronto", 0, Ui.OURO, new Runnable() { public void run() { teclado(null); } }), 0, 0); u.poe(l, f, 0, 10);
  }
  public void onDestroy() { ligado = false; h.removeCallbacksAndMessages(null); if (aberto) wm.removeView(painel); else wm.removeView(bola); super.onDestroy(); }
}
