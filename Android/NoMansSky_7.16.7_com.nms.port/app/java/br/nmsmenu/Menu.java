package br.nmsmenu;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
/** Menu flutuante: um botao redondo que abre o painel com quatro secoes. */
public class Menu extends Service {
  static boolean ligado;
  static final String[] SECAO = {"Início", "Itens", "Proteção", "Línguas"}; static final int[] ICONE = {R.drawable.casa, R.drawable.caixa, R.drawable.escudo, R.drawable.fala};
  static final String[] DESTINO = {"Traje", "Nave", "Porão"}, AO = {"ao traje", "à nave", "ao porão"};
  final Handler h = new Handler(Looper.getMainLooper()); Ui u; WindowManager wm; SharedPreferences pref; WindowManager.LayoutParams pb, pp;
  View bola, nav, topo; LinearLayout painel, aviso; FrameLayout palco; TextView titulo; ScrollView rol; boolean aberto, ocupado, largo; int secao, rolagem; boolean depois;
  String ultimo = "", falha = ""; int alvo, raca, travas; volatile java.lang.Process guarda;
  List<String[]> todos = new ArrayList<String[]>(); String[] escolhido, vaga; boolean trocando; String antes = ""; EditText busca; LinearLayout achados; EditText digitando; Numero qItem, qPal, qEdit; boolean confirma;
  public IBinder onBind(Intent i) { return null; }
  public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }
  DisplayMetrics dm() { return getResources().getDisplayMetrics(); }
  static String num(long n) { return String.format(new Locale("pt", "BR"), "%,d", n); }
  static String limpa(String x) { return java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT); }

  public void onCreate() {
    super.onCreate(); ligado = true; pref = getSharedPreferences("menu", 0); u = new Ui(this, dm().density); wm = (WindowManager) getSystemService(WINDOW_SERVICE); secao = pref.getInt("secao", 0) & 3;
    NotificationChannel c = new NotificationChannel("m", "Menu NMS", NotificationManager.IMPORTANCE_LOW); ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "m").setSmallIcon(R.drawable.planeta).setContentTitle("Menu NMS ligado").setContentText("Toque para abrir o app e desligar.").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Tela.class), PendingIntent.FLAG_IMMUTABLE)).build());
    busca = campo("Buscar item ou material", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); achados = u.caixa(true); qItem = new Numero(99999); qEdit = new Numero(1); qPal = new Numero(1);
    busca.addTextChangedListener(new Muda() { void muda() { procura(); } });
    bola();
  }
  public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (bola == null) return; if (aberto) { abre(false); abre(true); } posicao(); if (!aberto) wm.updateViewLayout(bola, pb); }

  // ---- botao flutuante ----
  void posicao() { DisplayMetrics m = dm(); int t = u.px(54); pb.x = pref.getBoolean("dir", false) ? m.widthPixels - t - u.px(8) : u.px(8); pb.y = (int) ((m.heightPixels - t) * pref.getFloat("alt", .35f)); }
  void bola() {
    ImageView b = new ImageView(this); b.setImageResource(R.drawable.planeta); b.setPadding(u.px(5), u.px(5), u.px(5), u.px(5)); b.setContentDescription("Abrir o Menu NMS"); b.setAlpha(.9f);
    GradientDrawable f = u.forma(0xF0371A33, 27); f.setStroke(u.px(1.5f), 0xFF8A5A80); b.setBackground(f); bola = b;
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
    painel = u.caixa(!largo); painel.setGravity(Gravity.NO_GRAVITY); GradientDrawable f = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFA211524, 0xFA371A33}); f.setCornerRadius(u.px(22)); painel.setBackground(f); painel.setClipToOutline(true);
    LinearLayout n = u.caixa(largo); n.setBackgroundColor(0x40100812); n.setPadding(u.px(6), u.px(6), u.px(6), u.px(6)); if (largo) n.setGravity(Gravity.CENTER); nav = n;
    for (int i = 0; i < 4; i++) { final int k = i; LinearLayout b = u.caixa(true); b.setGravity(Gravity.CENTER); b.setMinimumHeight(u.px(56)); ImageView ic = u.icone(ICONE[i], Ui.TEXTO, 24); b.addView(ic); TextView t = u.texto(SECAO[i], 13, Ui.TEXTO); t.setGravity(Gravity.CENTER); b.addView(t); b.setContentDescription(SECAO[i]);
      u.clique(b, new Runnable() { public void run() { if (secao == k) return; secao = k; larga(); if (!ocupado) some.run(); rolagem = 0; confirma = false; pref.edit().putInt("secao", k).apply(); desenha(); lista(); } }); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(largo ? u.px(78) : 0, largo ? u.px(68) : -2, largo ? 0 : 1); p.setMargins(u.px(2), u.px(2), u.px(2), u.px(2)); n.addView(b, p); }
    LinearLayout col = u.caixa(true); LinearLayout c = u.caixa(false); c.setPadding(u.px(18), u.px(4), u.px(6), 0); titulo = u.forte("", 20, Ui.TEXTO); aviso = u.caixa(false); aviso.setPadding(u.px(12), u.px(5), u.px(12), u.px(5)); aviso.setVisibility(View.GONE); u.poe(c, titulo, largo ? 0 : 1, 0); if (largo) { FrameLayout m = new FrameLayout(this); m.addView(aviso, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); m.setMinimumHeight(u.px(46)); u.poe(c, m, 1, 12); }
    u.poe(c, u.botaoIcone(R.drawable.renova, "Atualizar", new Runnable() { public void run() { roda("estado"); } }), 0, 0); u.poe(c, u.botaoIcone(R.drawable.fecha, "Fechar o menu", new Runnable() { public void run() { abre(false); } }), 0, 0); topo = c; u.poe(col, c, 0, 0);
    palco = new FrameLayout(this); u.poe(col, palco, 1, 0); if (!largo) { u.poe(col, aviso, 0, 4); ((LinearLayout.LayoutParams) aviso.getLayoutParams()).setMargins(u.px(12), u.px(4), u.px(12), u.px(6)); }
    if (largo) { painel.addView(n, new LinearLayout.LayoutParams(-2, -1)); painel.addView(col, new LinearLayout.LayoutParams(0, -1, 1)); } else { painel.addView(col, new LinearLayout.LayoutParams(-1, 0, 1)); painel.addView(n, new LinearLayout.LayoutParams(-1, -2)); }
  }
  final Runnable some = new Runnable() { public void run() { if (aviso != null) aviso.setVisibility(View.GONE); } };
  /** tipo: 0 aguardando, 1 deu certo, 2 erro. So o que deu certo some sozinho. */
  void avisa(int tipo, String s) {
    h.removeCallbacks(some); if (aviso == null) return; aviso.removeAllViews(); aviso.setBackground(u.forma(tipo == 2 ? Ui.ERRO : tipo == 1 ? 0xFF1F5A54 : Ui.LINHA, 12));
    u.poe(aviso, u.icone(tipo == 2 ? R.drawable.alerta : tipo == 1 ? R.drawable.certo : R.drawable.renova, Ui.TEXTO, 20), 0, 0); u.poe(aviso, u.texto(s, 13, Ui.TEXTO), 0, 8); ((LinearLayout.LayoutParams) aviso.getChildAt(1).getLayoutParams()).weight = 1; aviso.setVisibility(digitando != null ? View.GONE : View.VISIBLE); if (tipo == 1) h.postDelayed(some, 5000);
  }
  void roda(final String cmd) {
    if (ocupado) return; ocupado = true; if (!cmd.equals("estado") && !cmd.equals("itens")) avisa(0, cmd.startsWith("aprender") ? "Aprendendo..." : cmd.equals("salvar") ? "Salvando..." : "Aguarde...");
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Menu.this, cmd); h.post(new Runnable() { public void run() { ocupado = false; if (ligado) mostra(r, cmd); } }); } }).start();
  }
  void mostra(String r, String cmd) {
    boolean est = cmd.equals("estado");
    if (r.startsWith("ERRO|")) { String m = r.substring(5); if (est) { ultimo = ""; falha = m; todos.clear(); escolhido = null; larga(); some.run(); } else { avisa(2, m); confirma = false; if (cmd.startsWith("mudar") || cmd.startsWith("fora") || cmd.startsWith("trocar")) depois = true; } }
    else if (cmd.equals("itens")) { todos.clear(); for (String l : r.split("\n")) if (l.startsWith("ITEMDB|")) { String[] p = l.split("\\|", -1); String n = p[3].trim().length() == 0 ? "(sem nome)" : p[3].trim(); todos.add(new String[]{p[1], p[2], n, limpa(n + " " + p[2])}); } }
    else if (cmd.equals("salvar")) avisa(1, "Jogo salvo neste lugar, no save manual.");
    else {
      ultimo = r; falha = ""; String ok = cmd.startsWith("aprender") ? "Palavras aprendidas. Salve o jogo para guardar." : cmd.startsWith("perigo") ? "Proteção ajustada." : cmd.equals("carregar") ? "Tudo recarregado." : "Pronto. Se o número não mudar no jogo, feche e abra o inventário."; boolean parte = false; boolean fora = cmd.startsWith("fora "), troca = cmd.startsWith("trocar "), muda = cmd.startsWith("mudar ");
      if (fora) ok = "Item jogado fora."; if (troca || muda) for (String[] p : linhas("DADO")) { parte = !p[1].equals(p[2]); ok = parte ? "O limite por espaço é " + num(Long.parseLong(p[1])) + ". Ficou nesse valor." : troca ? "Item trocado." : "Quantidade alterada."; }
      if (cmd.startsWith("dar ")) for (String l : r.split("\n")) if (l.startsWith("DADO|")) { String[] p = l.split("\\|"); parte = !p[1].equals(p[2]); ok = !parte ? num(Long.parseLong(p[1])) + " no inventário." : p[1].equals("0") ? "Não coube. Libere espaço ou escolha outro destino." : "Couberam " + num(Long.parseLong(p[1])) + " de " + num(Long.parseLong(p[2])) + ". Falta espaço."; }
      if (!est) { avisa(parte && !troca && !muda ? 2 : 1, ok); confirma = false; } if (fora || troca) { larga(); escolhido = null; if (troca) busca.setText(""); }
      if (vaga != null) { String[] v = null; for (String[] p : linhas("ITEM")) if (p[1].equals(vaga[1]) && p[7].equals(vaga[7]) && p[8].equals(vaga[8]) && p[3].equals(vaga[3])) v = p; if (v == null) larga(); else { boolean mudou = !v[4].equals(vaga[4]); vaga = v; if (mudou && !trocando) edita(); } }
    }
    if (aberto) desenha(); if (depois) { depois = false; roda("estado"); } else if (!cmd.equals("itens")) lista();
  }
  void larga() { vaga = null; trocando = false; }
  void edita() { qEdit.max = Math.max(1, Math.max(Integer.parseInt(vaga[5]), Integer.parseInt(vaga[4]))); qEdit.poe(Integer.parseInt(vaga[4])); }
  String onde() { return vaga[1] + " " + vaga[7] + " " + vaga[8] + " '" + vaga[3] + "'"; }
  void sobe() { if (rol != null) rol.scrollTo(0, 0); }
  void lista() { if (aberto && secao == 1 && todos.size() == 0 && ultimo.length() > 0 && !ocupado) roda("itens"); }
  Runnable faz(final String cmd) { return new Runnable() { public void run() { roda(cmd); } }; }
  List<String[]> linhas(String tipo) { List<String[]> v = new ArrayList<String[]>(); for (String l : ultimo.split("\n")) if (l.startsWith(tipo + "|")) v.add(l.split("\\|")); return v; }
  String nome(String id) { for (String[] x : todos) if (x[1].equals(id)) return x[2]; return id; }

  void desenha() {
    if (rol != null) rolagem = rol.getScrollY(); rol = null; palco.removeAllViews(); boolean d = digitando != null; topo.setVisibility(d ? View.GONE : View.VISIBLE); nav.setVisibility(d ? View.GONE : View.VISIBLE);
    titulo.setText(SECAO[secao]); ViewGroup n = (ViewGroup) nav; for (int i = 0; i < 4; i++) { n.getChildAt(i).setSelected(i == secao); n.getChildAt(i).setBackground(u.toque(i == secao ? u.forma(Ui.VINHO, 14) : null, 14)); }
    if (d) { digita(); return; } if (ultimo.length() == 0) { vazio(); return; }
    if (secao == 1 && largo) { itensLargo(); return; }
    LinearLayout l = u.caixa(true); l.setPadding(u.px(16), u.px(4), u.px(16), u.px(16)); if (secao == 0) inicio(l); else if (secao == 1) itens(l); else if (secao == 2) protecao(l); else linguas(l); rol = rola(l); palco.addView(rol);
    final ScrollView s = rol; final int y = rolagem; if (y > 0) s.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int a, int b, int c, int e, int f, int g, int i, int j) { s.removeOnLayoutChangeListener(this); s.scrollTo(0, y); } });
  }
  ScrollView rola(View v) { ScrollView s = new ScrollView(this); s.setVerticalFadingEdgeEnabled(true); s.setFadingEdgeLength(u.px(18)); s.addView(v); return s; }
  void vazio() {
    LinearLayout l = u.caixa(true); l.setGravity(Gravity.CENTER); l.setPadding(u.px(24), u.px(8), u.px(24), u.px(16)); ImageView p = u.icone(R.drawable.planeta, 0, 72); l.addView(p);
    TextView t = u.texto(falha.length() == 0 ? "Procurando a sua partida..." : falha, 16, Ui.TEXTO); t.setGravity(Gravity.CENTER); t.setPadding(0, u.px(10), 0, u.px(14)); l.addView(t);
    if (falha.length() > 0) { LinearLayout b = u.fila(10, u.comum("Abrir o jogo", new Runnable() { public void run() { abreJogo(Menu.this); abre(false); } }), u.principal("Tentar de novo", faz("estado"))); l.addView(b, new LinearLayout.LayoutParams(Math.min(u.px(360), dm().widthPixels - u.px(80)), -2)); }
    palco.addView(rola(l)); ((ScrollView) palco.getChildAt(0)).setFillViewport(true);
  }
  static boolean abreJogo(Context c) { Intent i = c.getPackageManager().getLaunchIntentForPackage("com.nms.port"); if (i == null) return false; i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); return true; }

  // ---- Inicio ----
  LinearLayout acao(int ic, String t, String s, TextView b) { LinearLayout c = u.cartao(), x = u.caixa(false), y = u.caixa(true); u.poe(x, u.icone(ic, Ui.OURO, 26), 0, 0); u.poe(y, u.forte(t, 16, Ui.TEXTO), 0, 0); u.poe(y, u.texto(s, 13, Ui.APOIO), 0, 1); u.poe(x, y, 1, 12); u.poe(c, x, 1, 0); u.poe(c, b, 0, 10); return c; }
  LinearLayout moeda(String n, String v, String cmd, String[] r, long[] q) { LinearLayout c = u.cartao(); u.poe(c, u.texto(n, 14, Ui.APOIO), 0, 0); TextView x = u.forte(num(Long.parseLong(v)), 22, Ui.TEXTO); x.setSingleLine(true); u.poe(c, x, 0, 0); View[] b = new View[r.length]; for (int i = 0; i < r.length; i++) { b[i] = u.ficha(r[i], false, faz(cmd + " " + q[i])); b[i].setPadding(0, 0, 0, 0); b[i].setContentDescription(n + " " + r[i]); } u.poe(c, u.fila(5, b), 0, 10); return c; }
  void par(LinearLayout l, int m, View... v) { if (!largo) { for (int i = 0; i < v.length; i++) u.poe(l, v[i], 0, i == 0 ? m : 10); return; } LinearLayout f = u.caixa(false); for (int i = 0; i < v.length; i++) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); if (i > 0) p.leftMargin = u.px(10); f.addView(v[i], p); } u.poe(l, f, 0, m); }
  void inicio(LinearLayout l) {
    String[] o = ultimo.split("\n")[0].split("\\|");
    par(l, 0, acao(R.drawable.salva, "Salvar em qualquer lugar", "Substitui o save manual, como o farol.", u.principal("Salvar aqui", faz("salvar"))), acao(R.drawable.raio, "Recarregar traje e nave", "Vida " + o[1] + ", nave " + o[2] + ". Enche proteção, armas e combustível.", u.comum("Recarregar tudo", faz("carregar"))));
    par(l, 10, moeda("Unidades", o[3], "unidades", new String[]{"+100 mil", "+1 mi", "+100 mi"}, new long[]{100000, 1000000, 100000000}), moeda("Nanites", o[4], "nanites", new String[]{"+1 mil", "+10 mil", "+100 mil"}, new long[]{1000, 10000, 100000}), moeda("Mercúrio", o[5], "mercurio", new String[]{"+500", "+5 mil"}, new long[]{500, 5000}));
  }

  // ---- Itens ----
  int[] espaco(int k) { for (String[] p : linhas("INV")) if (p[1].equals("" + k)) return new int[]{Integer.parseInt(p[3]), Integer.parseInt(p[4])}; return new int[]{0, 0}; }
  View destinos() { View[] v = new View[3]; for (int i = 0; i < 3; i++) { final int k = i; int[] e = espaco(i); v[i] = u.ficha(DESTINO[i] + "\n" + (e[1] == 0 ? "sem espaços" : e[0] + " de " + e[1]), alvo == i, new Runnable() { public void run() { if (alvo != k) larga(); alvo = k; confirma = false; desenha(); } }); if (e[1] == 0) v[i].setAlpha(.6f); } return u.fila(6, v); }
  View campoBusca() {
    LinearLayout f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); f.setPadding(u.px(12), 0, 0, 0); f.setMinimumHeight(u.px(48)); if (digitando != null) { f.setPadding(0, 0, 0, 0); u.poe(f, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { desfaz(); } }), 0, 0); } else u.poe(f, u.icone(R.drawable.busca, Ui.APOIO, 22), 0, 0); u.poe(f, busca, 1, 2);
    u.poe(f, digitando != null ? u.botao("Pronto", 0, Ui.OURO, new Runnable() { public void run() { teclado(null); } }) : busca.length() > 0 ? u.botaoIcone(R.drawable.fecha, "Limpar busca", new Runnable() { public void run() { busca.setText(""); escolhido = null; desenha(); } }) : new Space(this), 0, 0); return f;
  }
  void itensLargo() {
    LinearLayout f = u.caixa(false); f.setGravity(Gravity.NO_GRAVITY); f.setPadding(u.px(16), u.px(2), u.px(16), u.px(12)); LinearLayout e = u.caixa(true); u.poe(e, campoBusca(), 0, 0); procura(); solta(achados); u.poe(e, rola(achados), 1, 8); f.addView(e, new LinearLayout.LayoutParams(0, -1, 1));
    LinearLayout r = u.caixa(true); boolean ed = vaga != null; if (!ed) u.poe(r, destinos(), 0, 0); u.poe(r, cartaoItem(), 0, ed ? 0 : 8); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.leftMargin = u.px(12); f.addView(rola(r), p); palco.addView(f);
  }
  void itens(LinearLayout l) { u.poe(l, destinos(), 0, 0); u.poe(l, campoBusca(), 0, 10); boolean ha = escolhido != null || vaga != null; if (ha) u.poe(l, cartaoItem(), 0, 10); procura(); u.poe(l, achados, 0, 10); if (!ha) u.poe(l, dica(), 0, 10); }
  View cartaoItem() { return trocando && escolhido == null ? cartaoTroca() : vaga != null && !trocando ? cartaoEdita() : escolhido != null ? ficha() : dica(); }
  static void solta(View v) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); }
  /** Cabecalho com seta de voltar, igual em todos os cartoes que se abrem por cima da lista. */
  View volta(String t, String s, Runnable r) { LinearLayout l = u.caixa(false), x = u.caixa(true); u.poe(l, u.botaoIcone(R.drawable.volta, "Voltar", r), 0, 0); ((LinearLayout.LayoutParams) l.getChildAt(0).getLayoutParams()).leftMargin = u.px(-10); TextView a = u.forte(t, 16, Ui.TEXTO), b = u.texto(s, 13, Ui.APOIO); a.setSingleLine(true); a.setEllipsize(android.text.TextUtils.TruncateAt.END); b.setSingleLine(true); b.setEllipsize(android.text.TextUtils.TruncateAt.END); u.poe(x, a, 0, 0); u.poe(x, b, 0, 0); u.poe(l, x, 1, 2); return l; }
  View cartaoEdita() {
    final LinearLayout c = u.cartao(); c.setPadding(u.px(14), u.px(6), u.px(14), u.px(12)); final String[] x = vaga; boolean tec = x[6].equals("1"); final int atual = Integer.parseInt(x[4]);
    u.poe(c, volta(nome(x[3]), tec ? "Tecnologia instalada" : "Tem " + num(atual) + ". Limite: " + num(Long.parseLong(x[5])), new Runnable() { public void run() { larga(); confirma = false; desenha(); } }), 0, 0);
    Runnable fora = new Runnable() { public void run() { if (confirma) roda("fora " + onde()); else { confirma = true; desenha(); } } };
    if (confirma) { u.poe(c, u.texto(tec ? "Jogar fora esta tecnologia? O traje ou a nave perde a função dela." : "Jogar fora " + num(atual) + " de " + nome(x[3]) + "?", 15, Ui.TEXTO), 0, 8); u.poe(c, u.fila(8, u.comum("Cancelar", new Runnable() { public void run() { confirma = false; desenha(); } }), u.botao("Jogar fora", Ui.ERRO, Ui.TEXTO, fora)), 0, 12); return c; }
    if (!tec) {
      final TextView b = u.principal("", null); qEdit.muda = new Runnable() { public void run() { int q = qEdit.v(); b.setText(q == atual ? "Mude a quantidade acima" : "Deixar com " + num(q)); b.setAlpha(q == atual ? .5f : 1); } };
      u.poe(c, qEdit.vista(new int[]{1, 10, 100, 1000, qEdit.max}, "Máximo"), 0, 6); qEdit.muda.run(); u.clique(b, new Runnable() { public void run() { if (qEdit.v() != atual) roda("mudar " + onde() + " " + qEdit.v()); } }); u.poe(c, b, 0, 8);
    }
    TextView f = u.comum("Jogar fora", fora); if (tec) u.poe(c, f, 0, 10); else u.poe(c, u.fila(8, u.comum("Trocar por outro", new Runnable() { public void run() { trocando = true; escolhido = null; busca.setText(""); teclado(busca); } }), f), 0, 8); return c;
  }
  View cartaoTroca() {
    LinearLayout c = u.cartao(); c.setPadding(u.px(14), u.px(6), u.px(14), u.px(14)); u.poe(c, volta("Trocar " + nome(vaga[3]), "Busque o item que entra no lugar", new Runnable() { public void run() { trocando = false; busca.setText(""); desenha(); } }), 0, 0);
    u.poe(c, u.principal("Buscar item", new Runnable() { public void run() { teclado(busca); } }), 0, 8); return c;
  }
  View dica() {
    LinearLayout c = u.cartao(); u.poe(c, u.forte("Ajustes do inventário", 15, Ui.TEXTO), 0, 0); u.poe(c, u.texto("Toque num item para editar ou busque outro para adicionar.", 13, Ui.APOIO), 0, 2); u.poe(c, u.comum("Completar as quantidades", faz("completar " + alvo)), 0, 10);
    if (alvo == 0 && espaco(0)[1] < 120) u.poe(c, u.botao(confirma ? "Confirmar: não dá para desfazer" : "Liberar os 120 espaços", confirma ? Ui.ERRO : Ui.LINHA, Ui.TEXTO, new Runnable() { public void run() { if (confirma) roda("espacos"); else { confirma = true; desenha(); } } }), 0, 8); return c;
  }
  View ficha() {
    LinearLayout c = u.cartao(); c.setPadding(u.px(14), u.px(6), u.px(14), u.px(12)); final String[] x = escolhido; final boolean tr = trocando && vaga != null;
    u.poe(c, volta(x[2], tr ? "No lugar de " + nome(vaga[3]) : (x[0].equals("0") ? "Material" : "Produto") + ", código " + x[1], new Runnable() { public void run() { escolhido = null; desenha(); } }), 0, 0);
    final TextView b = u.principal("", null); qItem.muda = new Runnable() { public void run() { b.setText(tr ? "Trocar por " + num(qItem.v()) : "Adicionar " + num(qItem.v()) + " " + AO[alvo]); } }; u.poe(c, qItem.vista(new int[]{1, 10, 100, 1000, 9999}, null), 0, 6); qItem.muda.run();
    u.clique(b, new Runnable() { public void run() { if (tr) roda("trocar " + onde() + " " + x[0] + " " + x[1] + " " + qItem.v()); else roda("dar " + alvo + " " + x[0] + " " + x[1] + " " + qItem.v()); } }); u.poe(c, b, 0, 8); return c;
  }
  View linhaItem(String n, String sub, String fim, boolean on, Runnable r) {
    LinearLayout l = u.caixa(false), t = u.caixa(true); l.setMinimumHeight(u.px(50)); l.setPadding(u.px(12), u.px(5), u.px(12), u.px(5)); l.setBackground(u.toque(u.forma(on ? Ui.VINHO : Ui.CARTAO, 12), 12)); u.poe(t, u.texto(n, 15, Ui.TEXTO), 0, 0); if (sub != null) u.poe(t, u.texto(sub, 13, on ? Ui.TEXTO : Ui.APOIO), 0, 0); u.poe(l, t, 1, 0); if (fim != null) u.poe(l, u.texto(fim, 14, Ui.TEXTO), 0, 8); u.clique(l, r); return l;
  }
  Runnable escolhe(final String[] x) { return x == null ? null : new Runnable() { public void run() { if (escolhido != x) qItem.poe(1); escolhido = x; if (!trocando) vaga = null; sobe(); confirma = false; if (digitando != null) teclado(null); else desenha(); } }; }
  void procura() {
    achados.removeAllViews(); final String q = limpa(busca.getText().toString().trim()); final String[] ps = q.split("\\s+");
    if (q.length() < 2) {
      if (digitando != null || trocando) { u.poe(achados, u.texto("Digite 2 letras ou mais. Pode ser sem acento.", 14, Ui.APOIO), 0, 4); return; } int n = 0;
      for (final String[] p : linhas("ITEM")) if (p[1].equals("" + alvo)) u.poe(achados, linhaItem(nome(p[3]), null, p[6].equals("1") ? "tecnologia" : num(Long.parseLong(p[4])) + " / " + num(Long.parseLong(p[5])), vaga != null && vaga[7].equals(p[7]) && vaga[8].equals(p[8]), new Runnable() { public void run() { larga(); escolhido = null; confirma = false; vaga = p; edita(); sobe(); desenha(); } }), 0, n++ == 0 ? 0 : 6);
      if (n == 0) u.poe(achados, u.texto(espaco(alvo)[1] == 0 ? "Este inventário não tem espaços." : "Nada aqui ainda. Busque um item para adicionar.", 14, Ui.APOIO), 0, 6); return;
    }
    List<String[]> a = new ArrayList<String[]>(); for (String[] x : todos) { boolean ok = true; for (String w : ps) ok &= x[3].contains(w); if (ok) a.add(x); }
    Collections.sort(a, new Comparator<String[]>() { int k(String[] x) { if (limpa(x[2]).equals(q)) return -1; if (x[3].startsWith(q + " ")) return 0; if (x[3].startsWith(q)) return 1; boolean i = true; for (String w : ps) i &= (" " + x[3]).contains(" " + w); return i ? 2 : 3; } public int compare(String[] x, String[] y) { int c = k(x) - k(y); if (c == 0) c = x[2].length() - y[2].length(); return c != 0 ? c : x[3].compareTo(y[3]); } });
    int n = Math.min(40, a.size()); boolean dois = digitando != null && largo; LinearLayout f = null;
    for (int i = 0; i < n; i++) { String[] x = a.get(i); View v = linhaItem(x[2], x[1], null, x == escolhido, escolhe(x)); if (!dois) u.poe(achados, v, 0, i == 0 ? 0 : 6); else { if (i % 2 == 0) { f = u.caixa(false); u.poe(achados, f, 0, i == 0 ? 0 : 6); } u.poe(f, v, 1, i % 2 == 0 ? 0 : 6); if (i == n - 1 && i % 2 == 0) u.poe(f, new Space(this), 1, 6); } }
    u.poe(achados, u.texto(todos.size() == 0 ? "Lendo a lista de itens do jogo..." : n == 0 ? "Nada encontrado. Tente só uma parte do nome." : a.size() > n ? "Mais " + num(a.size() - n) + " resultados. Digite mais letras." : "", 13, Ui.APOIO), 0, 6);
  }

  // ---- Protecao ----
  static final String[][] TRAVA = {{"Vida", "Personagem e nave"}, {"Escudo", "Do traje"}, {"Cargas", "Proteção e armas"}, {"Jetpack", "Sem acabar"}};
  void protecao(LinearLayout l) {
    LinearLayout t = u.cartao(); u.poe(t, u.forte("Não deixar cair", 16, Ui.TEXTO), 0, 0); u.poe(t, u.texto("Ligue com a barra cheia.", 13, Ui.APOIO), 0, 1);
    for (int i = 0; i < 4; i++) { final int b = 1 << i; u.poe(t, u.linhaChave(TRAVA[i][0], TRAVA[i][1], (travas & b) != 0, new Runnable() { public void run() { travas ^= b; vigia(); desenha(); } }), 0, i == 0 ? 6 : 0); }
    LinearLayout p = u.cartao(); u.poe(p, u.forte("Reduzir perigos do ambiente", 16, Ui.TEXTO), 0, 0); u.poe(p, u.texto("Com 100%, o perigo para. Vale até fechar o jogo.", 13, Ui.APOIO), 0, 1);
    final int[] PCT = {0, 50, 75, 90, 100}; String[] pn = {"Todos", "Oxigênio", "Calor", "Frio", "Tóxico", "Radiação"}; int[] at = {-1, -1, -1, -1, -1, -1}; for (String[] x : linhas("PERIGO")) at[Integer.parseInt(x[1])] = Integer.parseInt(x[2]); at[0] = at[1]; for (int i = 2; i < 6; i++) if (at[i] != at[1]) at[0] = -1;
    for (int i = 0; i < 6; i++) { LinearLayout f = u.caixa(false); TextView n = u.texto(pn[i], 15, Ui.TEXTO); n.setSingleLine(true); n.setLayoutParams(new LinearLayout.LayoutParams(u.px(78), -2)); u.poe(f, n, 0, 0); for (int j = 0; j < 5; j++) { TextView b = u.ficha(PCT[j] + "%", at[i] == PCT[j], faz("perigo " + i + " " + PCT[j])); b.setContentDescription(pn[i] + ": " + (PCT[j] == 0 ? "não reduzir" : "reduzir " + PCT[j] + "%")); b.setPadding(0, 0, 0, 0); u.poe(f, b, 1, j == 0 ? 0 : 4); } u.poe(p, f, 0, i == 0 ? 10 : i == 1 ? 12 : 5); }
    if (!largo) { u.poe(l, t, 0, 0); u.poe(l, p, 0, 10); return; }
    LinearLayout f = u.caixa(false); f.setGravity(Gravity.TOP); u.poe(f, t, 4, 0); u.poe(f, p, 6, 10); u.poe(l, f, 0, 0);
  }

  // ---- Linguas ----
  static String nomeRaca(int k) { return k == 0 ? "Gek" : k == 1 ? "Vy'keen" : k == 2 ? "Korvax" : k == 8 ? "Autófagos" : "Atlas"; }
  void linguas(LinearLayout l) {
    LinearLayout e = u.caixa(true); int falta = 0, n = 0;
    for (String[] p : linhas("LINGUA")) { final int k = Integer.parseInt(p[1]); int s = Integer.parseInt(p[2]), t = Integer.parseInt(p[3]); boolean on = k == raca; if (on) falta = Math.max(0, t - s);
      LinearLayout b = u.caixa(true), c = u.caixa(false); b.setPadding(u.px(14), u.px(8), u.px(14), u.px(11)); b.setBackground(u.toque(u.forma(on ? Ui.VINHO : Ui.CARTAO, 14), 14)); u.poe(c, u.forte(nomeRaca(k), 16, Ui.TEXTO), 1, 0); u.poe(c, u.texto(s >= t ? "completa" : num(s) + " de " + num(t), 14, on ? Ui.TEXTO : Ui.APOIO), 0, 8); u.poe(b, c, 0, 0); u.poe(b, u.barra(t == 0 ? 0 : s / (float) t), 0, 6);
      u.clique(b, new Runnable() { public void run() { if (raca != k) { raca = k; qPal.max = 99999; qPal.poe(10); } desenha(); } }); u.poe(e, b, 0, n++ == 0 ? 0 : 7); }
    LinearLayout c = u.cartao(); u.poe(c, u.forte("Aprender " + nomeRaca(raca), 17, Ui.TEXTO), 0, 0);
    if (falta == 0) u.poe(c, u.texto("Você já sabe todas as palavras desta raça.", 14, Ui.APOIO), 0, 4);
    else {
      u.poe(c, u.texto(falta == 1 ? "Falta 1 palavra. Não dá para desaprender." : "Faltam " + num(falta) + " palavras. Não dá para desaprender.", 13, Ui.APOIO), 0, 1); qPal.max = falta; if (qPal.v() > falta) qPal.poe(falta);
      final TextView b = u.principal("", null); qPal.muda = new Runnable() { public void run() { int q = qPal.v(); b.setText("Aprender " + num(q) + (q == 1 ? " palavra" : " palavras")); } }; u.poe(c, qPal.vista(new int[]{10, 50, 100, falta}, "Todas"), 0, 10); qPal.muda.run();
      u.clique(b, new Runnable() { public void run() { roda("aprender " + raca + " " + qPal.v()); } }); u.poe(c, b, 0, 10); u.poe(c, u.texto("Use a pé, sem menu do jogo aberto.", 13, Ui.APOIO), 0, 8);
    }
    if (!largo) { u.poe(l, e, 0, 0); u.poe(l, c, 0, 12); return; }
    LinearLayout f = u.caixa(false); f.setGravity(Gravity.TOP); u.poe(f, e, 1, 0); u.poe(f, c, 1, 12); u.poe(l, f, 0, 0);
  }

  // ---- campos e teclado ----
  abstract class Muda implements android.text.TextWatcher { public void beforeTextChanged(CharSequence c, int a, int b, int e) { } public void onTextChanged(CharSequence c, int a, int b, int e) { } public void afterTextChanged(android.text.Editable e) { muda(); } abstract void muda(); }
  EditText campo(String dica, int tipo) {
    final EditText e = new EditText(this) { public boolean onKeyPreIme(int k, KeyEvent v) { if (k == KeyEvent.KEYCODE_BACK && digitando == this) { if (v.getAction() == KeyEvent.ACTION_UP) desfaz(); return true; } return super.onKeyPreIme(k, v); } }; e.setHint(dica); e.setContentDescription(dica); e.setTextSize(16); e.setTextColor(Ui.TEXTO); e.setHintTextColor(Ui.APOIO); e.setBackground(null); e.setPadding(u.px(6), 0, u.px(6), 0); e.setMinHeight(u.px(48)); e.setSingleLine(true); e.setInputType(tipo); e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
    e.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent m) { if (m.getAction() == MotionEvent.ACTION_UP && digitando != e) teclado(e); return false; } });
    e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int a, KeyEvent k) { teclado(null); return true; } }); return e;
  }
  /** Quantidade: menos, valor editavel, mais e atalhos. */
  class Numero {
    int max; final EditText e = campo("Quantidade", InputType.TYPE_CLASS_NUMBER); Runnable muda;
    Numero(int m) { max = m; e.setGravity(Gravity.CENTER); e.setTextSize(20); e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(5)}); e.setText("1"); e.addTextChangedListener(new Muda() { void muda() { if (muda != null) muda.run(); } }); }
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
    if (e != null) { pp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; pp.height = e != busca ? u.px(112) : (int) (dm().heightPixels * (largo ? .42f : .5f)); aviso.setVisibility(View.GONE); }
    else { t.hideSoftInputFromWindow(painel.getWindowToken(), 0); saiu.clearFocus(); for (Numero n : new Numero[]{qItem, qPal, qEdit}) if (saiu == n.e) n.poe(n.v()); pp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.CENTER; pp.height = altura(); }
    wm.updateViewLayout(painel, pp); desenha(); if (e != null) h.postDelayed(new Runnable() { public void run() { if (digitando != e) return; e.requestFocus(); e.setSelection(e.length()); t.showSoftInput(e, 0); } }, 150);
  }
  void digita() {
    LinearLayout l = u.caixa(true); l.setPadding(u.px(14), u.px(12), u.px(14), u.px(10)); palco.addView(l, new FrameLayout.LayoutParams(-1, -1));
    if (digitando == busca) { u.poe(l, campoBusca(), 0, 0); procura(); solta(achados); u.poe(l, rola(achados), 1, 8); return; }
    u.poe(l, u.forte(digitando == qEdit.e ? "Quantidade de " + nome(vaga[3]) + " (até " + num(qEdit.max) + ")" : digitando == qItem.e ? "Quantidade: " + escolhido[2] : "Quantas palavras: " + nomeRaca(raca) + " (até " + num(qPal.max) + ")", 16, Ui.TEXTO), 0, 0); LinearLayout f = u.caixa(false); f.setBackground(u.forma(Ui.CAMPO, 14)); u.poe(f, u.botaoIcone(R.drawable.volta, "Voltar", new Runnable() { public void run() { desfaz(); } }), 0, 0); u.poe(f, digitando, 1, 0); u.poe(f, u.botao("Pronto", 0, Ui.OURO, new Runnable() { public void run() { teclado(null); } }), 0, 0); u.poe(l, f, 0, 10);
  }

  // ---- travas: um processo do motor que fica rodando; ele para quando a entrada fecha ----
  void paraTrava() { java.lang.Process p = guarda; guarda = null; if (p != null) { try { p.getOutputStream().close(); } catch (Exception e) { } } }
  void vigia() {
    paraTrava(); if (travas == 0) { avisa(1, "Travas desligadas."); return; } final int t = travas; avisa(0, "Ligando...");
    new Thread(new Runnable() { public void run() {
      String r = Motor.SEM_ROOT; java.lang.Process p = null;
      try { p = Motor.manter(Menu.this, t); final java.lang.Process q = p;
        h.post(new Runnable() { public void run() { if (travas == t) guarda = q; else try { q.getOutputStream().close(); } catch (Exception e) { } } });
        java.io.BufferedReader b = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), "UTF-8")); String l;
        while ((l = b.readLine()) != null) { r = l; if (l.startsWith("OK|")) h.post(new Runnable() { public void run() { if (travas == t) avisa(1, "Trava ligada."); } }); }
      } catch (Exception e) { }
      final String f = r; final java.lang.Process q = p;
      h.post(new Runnable() { public void run() { if (!ligado || guarda != q || q == null && travas != t) return; guarda = null; travas = 0; avisa(2, f.startsWith("ERRO|") ? f.substring(5) : "As travas pararam porque a partida ou o jogo fechou."); if (aberto && secao == 2 && digitando == null) desenha(); } });
    } }).start();
  }
  public void onDestroy() { ligado = false; travas = 0; paraTrava(); h.removeCallbacksAndMessages(null); if (aberto) wm.removeView(painel); else wm.removeView(bola); super.onDestroy(); }
}
