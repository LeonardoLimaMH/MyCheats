package br.nmsmenu;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
public class Menu extends Service {
  WindowManager wm; TextView bola, topo, aviso; LinearLayout painel, corpo, cab; WindowManager.LayoutParams pb, pp; boolean aberto, ocupado; float d;
  final Handler h = new Handler(Looper.getMainLooper());
  public IBinder onBind(Intent i) { return null; }
  public int onStartCommand(Intent i, int f, int id) { return START_NOT_STICKY; }
  int px(float x) { return (int) (x * d + .5f); }
  GradientDrawable fundo(int cor, float raio) { GradientDrawable g = new GradientDrawable(); g.setColor(cor); g.setCornerRadius(px(raio)); return g; }
  TextView texto(String s, float t, int cor) { TextView v = new TextView(this); v.setText(s); v.setTextSize(t); v.setTextColor(cor); v.setPadding(0, px(3), 0, px(3)); return v; }
  TextView botao(String s, final String cmd) {
    TextView v = texto(s, 15, Color.WHITE); v.setGravity(Gravity.CENTER); v.setBackground(fundo(0xFF2F5D8C, 8)); v.setPadding(px(10), px(12), px(10), px(12));
    v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { roda(cmd); } }); return v;
  }
  void linha(View... vs) {
    LinearLayout l = new LinearLayout(this);
    for (View v : vs) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(px(3), px(3), px(3), px(3)); l.addView(v, p); }
    corpo.addView(l);
  }
  public void onCreate() {
    super.onCreate(); d = getResources().getDisplayMetrics().density; wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    NotificationChannel c = new NotificationChannel("m", "Menu NMS", NotificationManager.IMPORTANCE_LOW);
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "m").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("Menu NMS ligado").setContentText("Toque para abrir e desligar.").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Tela.class), PendingIntent.FLAG_IMMUTABLE)).build());
    bola = texto("N", 22, Color.WHITE); bola.setTypeface(Typeface.DEFAULT_BOLD); bola.setGravity(Gravity.CENTER); bola.setBackground(fundo(0xE6B0451E, 26)); bola.setContentDescription("Abrir menu do No Man's Sky");
    int nf = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
    pb = new WindowManager.LayoutParams(px(52), px(52), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, nf, PixelFormat.TRANSLUCENT); pb.gravity = Gravity.TOP | Gravity.LEFT; pb.x = px(12); pb.y = px(120);
    bola.setOnTouchListener(new View.OnTouchListener() { float x0, y0; int px0, py0; boolean moveu;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); px0 = pb.x; py0 = pb.y; moveu = false; }
        else if (e.getAction() == MotionEvent.ACTION_MOVE) { float a = e.getRawX() - x0, b = e.getRawY() - y0; if (Math.abs(a) + Math.abs(b) > px(10)) moveu = true; if (moveu) { pb.x = px0 + (int) a; pb.y = py0 + (int) b; wm.updateViewLayout(bola, pb); } }
        else if (e.getAction() == MotionEvent.ACTION_UP && !moveu) abre(!aberto);
        return true; } });
    painel = new LinearLayout(this); painel.setOrientation(LinearLayout.VERTICAL); painel.setBackground(fundo(0xF21B2430, 14)); painel.setPadding(px(12), px(10), px(12), px(10));
    cab = new LinearLayout(this); cab.setGravity(Gravity.CENTER_VERTICAL); topo = texto("Menu NMS", 17, Color.WHITE); topo.setTypeface(Typeface.DEFAULT_BOLD); cab.addView(topo, new LinearLayout.LayoutParams(0, -2, 1));
    TextView at = botao("Atualizar", "estado"); cab.addView(at); TextView fx = botao("Fechar", ""); fx.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { abre(false); } });
    LinearLayout.LayoutParams lf = new LinearLayout.LayoutParams(-2, -2); lf.leftMargin = px(6); cab.addView(fx, lf); painel.addView(cab);
    aviso = texto("", 15, 0xFFFFD27A); painel.addView(aviso);
    busca = campo("Buscar item ou material", android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, android.view.inputmethod.EditorInfo.IME_ACTION_DONE); busca.setContentDescription("Buscar item ou material");
    quanto = campo("Quantidade", android.text.InputType.TYPE_CLASS_NUMBER, android.view.inputmethod.EditorInfo.IME_ACTION_DONE); quanto.setText("1"); quanto.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(5)});
    achados = new LinearLayout(this); achados.setOrientation(LinearLayout.VERTICAL);
    busca.addTextChangedListener(new android.text.TextWatcher() { public void beforeTextChanged(CharSequence c, int a, int b, int e) { } public void onTextChanged(CharSequence c, int a, int b, int e) { } public void afterTextChanged(android.text.Editable e) { procura(); } });
    corpo = new LinearLayout(this); corpo.setOrientation(LinearLayout.VERTICAL); ScrollView s = new ScrollView(this); s.addView(corpo); painel.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
    wm.addView(bola, pb);
  }
  void abre(boolean a) {
    if (a == aberto) return; if (!a && digitando) teclado(busca, false); aberto = a;
    if (a) { android.util.DisplayMetrics m = getResources().getDisplayMetrics();
      pp = new WindowManager.LayoutParams(Math.min(m.widthPixels - px(24), px(400)), altura(), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT); pp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING; pp.gravity = Gravity.CENTER; wm.addView(painel, pp);
      wm.removeView(bola); wm.addView(bola, pb); roda("estado");
    } else wm.removeView(painel);
  }
  void roda(final String cmd) {
    if (ocupado) return; ocupado = true; aviso.setText("Aguarde...");
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Menu.this, cmd); h.post(new Runnable() { public void run() { ocupado = false; mostra(r, cmd); } }); } }).start();
  }
  // lista de itens lida do proprio jogo: {tipo, id, nome, texto sem acento para a busca}
  java.util.List<String[]> todos = new java.util.ArrayList<String[]>(); String[] escolhido; EditText busca, quanto; LinearLayout achados; boolean digitando;
  static String limpa(String x) { return java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT); }
  EditText campo(String dica, int tipo, int acao) {
    final EditText e = new EditText(this); e.setHint(dica); e.setTextSize(16); e.setTextColor(Color.WHITE); e.setHintTextColor(0xFFA9B5C3); e.setBackground(fundo(0xFF0F151D, 8)); e.setPadding(px(12), px(12), px(12), px(12)); e.setSingleLine(true); e.setInputType(tipo);
    e.setImeOptions(acao | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);
    e.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent m) { if (m.getAction() == MotionEvent.ACTION_UP && !digitando) teclado(e, true); return false; } });
    e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int a, KeyEvent k) { teclado(e, false); return true; } });
    return e;
  }
  // o painel so recebe o teclado enquanto se digita; fora disso o jogo continua com o foco
  void teclado(final EditText e, boolean on) {
    if (on == digitando || !aberto) return; digitando = on; android.util.DisplayMetrics m = getResources().getDisplayMetrics(); final android.view.inputmethod.InputMethodManager t = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
    if (on) { pp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; pp.height = (int) (m.heightPixels * (m.widthPixels > m.heightPixels ? .42 : .5)); }
    else { t.hideSoftInputFromWindow(painel.getWindowToken(), 0); e.clearFocus(); pp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; pp.gravity = Gravity.CENTER; pp.height = altura(); }
    cab.setVisibility(on ? View.GONE : View.VISIBLE); aviso.setVisibility(on ? View.GONE : View.VISIBLE); wm.updateViewLayout(painel, pp); desenha();
    if (on) h.postDelayed(new Runnable() { public void run() { if (!digitando) return; e.requestFocus(); e.setSelection(e.length()); t.showSoftInput(e, 0); } }, 150);
  }
  int altura() { android.util.DisplayMetrics m = getResources().getDisplayMetrics(); return (int) (m.heightPixels * (m.widthPixels > m.heightPixels ? .88 : .7)); }
  void poe(View v) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); linha(v); }
  void procura() {
    achados.removeAllViews(); String q = limpa(busca.getText().toString().trim()); final String[] ps = q.split("\\s+"); int n = 0, mais = 0;
    if (q.length() < 2) { achados.addView(texto("Digite pelo menos 2 letras. São " + num("" + todos.size()) + " itens.", 13, 0xFFC9D3DF)); return; }
    java.util.List<String[]> a = new java.util.ArrayList<String[]>();
    for (String[] x : todos) { boolean ok = true; for (String w : ps) ok &= x[3].contains(w); if (ok) a.add(x); }
    final String q2 = q; java.util.Collections.sort(a, new java.util.Comparator<String[]>() { int k(String[] x) { if (limpa(x[2]).equals(q2)) return -1; if (x[3].startsWith(q2 + " ")) return 0; if (x[3].startsWith(q2)) return 1; boolean ini = true; for (String w : ps) ini &= (" " + x[3]).contains(" " + w); return ini ? 2 : 3; } public int compare(String[] x, String[] y) { int c = k(x) - k(y); return c != 0 ? c : x[3].compareTo(y[3]); } });
    for (final String[] x : a) { if (n >= 40) { mais++; continue; } n++;
      TextView v = troca(x[2] + "\n" + x[1], false, new Runnable() { public void run() { escolhido = x; if (digitando) teclado(busca, false); else desenha(); } }); v.setGravity(Gravity.LEFT); v.setTextSize(14);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(px(3), px(3), px(3), px(3)); achados.addView(v, lp); }
    achados.addView(texto(n == 0 ? "Nada encontrado. Tente só uma parte do nome." : mais > 0 ? "Mais " + num("" + mais) + ". Digite mais letras para filtrar." : n == 1 ? "1 item." : n + " itens.", 13, 0xFFC9D3DF));
  }
  static final String[] TRAVA = {"Vida (personagem e nave)", "Escudo do traje", "Suporte de vida, proteção, armas e combustível", "Jetpack"};
  static final String[][] LING = {{"Português do Brasil", "BrazilianPortuguese"}, {"Português de Portugal", "Portuguese"}, {"Inglês (EUA)", "USEnglish"}, {"Inglês (Reino Unido)", "English"}, {"Espanhol (América Latina)", "LatinAmericanSpanish"}, {"Francês", "French"}, {"Padrão do celular", "Default"}};
  static String nomeRaca(int k) { return k == 0 ? "Gek" : k == 1 ? "Vy'keen" : k == 2 ? "Korvax" : k == 8 ? "Autófagos" : "Atlas"; }
  int raca = 0; String qtd = "";
  int aba = 0, alvo = 0, travas = 0; String ultimo = ""; volatile java.lang.Process guarda;
  String nome(String id) { for (String[] x : todos) if (x[1].equals(id)) return x[2]; return id; }
  TextView troca(String s, boolean on, final Runnable r) { TextView v = botao(s, ""); v.setBackground(fundo(on ? 0xFFB0451E : 0xFF3A4656, 8)); v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } }); return v; }
  void titulo(String s) { corpo.addView(texto(s, 16, Color.WHITE)); }
  void nota(String s) { corpo.addView(texto(s, 13, 0xFFC9D3DF)); }
  static String num(String n) { return String.format(new java.util.Locale("pt", "BR"), "%,d", Long.parseLong(n)); }
  void mostra(String r, String cmd) {
    if (r.startsWith("ERRO|")) { aviso.setText(r.substring(5)); if (cmd.equals("estado")) { todos.clear(); escolhido = null; } }
    else if (cmd.equals("salvar")) aviso.setText("Jogo salvo aqui, no save manual.");
    else if (cmd.equals("itens")) { todos.clear(); for (String l : r.split("\n")) if (l.startsWith("ITEMDB|")) { String[] p = l.split("\\|", -1); String n = p[3].trim().length() == 0 ? "(sem nome)" : p[3].trim(); todos.add(new String[]{p[1], p[2], n, limpa(n + " " + p[2])}); } aviso.setText(""); procura(); }
    else if (cmd.startsWith("dar ")) { ultimo = r; for (String l : r.split("\n")) if (l.startsWith("DADO|")) { String[] p = l.split("\\|"); aviso.setText(p[1].equals(p[2]) ? "Pronto: " + num(p[1]) + " no inventário." : p[1].equals("0") ? "Não coube. Libere espaço nesse inventário ou escolha outro." : "Couberam " + num(p[1]) + " de " + num(p[2]) + ". Falta espaço."); } }
    else if (cmd.startsWith("idioma")) aviso.setText("Pronto. O idioma novo vale na próxima vez que abrir o jogo.");
    else { if (cmd.startsWith("aprender")) qtd = ""; ultimo = r; aviso.setText(cmd.equals("estado") ? "" : cmd.startsWith("aprender") ? "Pronto. Salve o jogo para guardar as palavras." : cmd.startsWith("perigo") ? "Pronto." : "Pronto. Se o número não mudar na tela, feche e abra o inventário."); }
    if (r.startsWith("ERRO|") && cmd.equals("estado")) ultimo = "";
    desenha(); if (cmd.equals("estado")) lista();
  }
  void lista() { if (aba == 1 && todos.size() == 0 && ultimo.length() > 0 && !ocupado) roda("itens"); }
  void desenha() {
    corpo.removeAllViews();
    if (digitando) { if (aba == 1 && escolhido != null) { nota(escolhido[2] + ": quantidade"); poe(quanto); } else { poe(busca); poe(achados); } return; }
    String[] ab = {"Valores", "Itens", "Travar", "Línguas", "Perigos"}; View[] bs = new View[5];
    for (int i = 0; i < 5; i++) { final int k = i; bs[i] = troca(ab[i], aba == i, new Runnable() { public void run() { aba = k; desenha(); lista(); } }); bs[i].setPadding(0, px(12), 0, px(12)); ((TextView) bs[i]).setTextSize(13); } linha(bs);
    if (aba == 0) { linha(botao("Salvar o jogo aqui", "salvar")); nota("Grava no save manual, como o farol. Use com o jogo rodando, sem menu do jogo aberto."); }
    if (aba == 3) {
      titulo("Línguas das raças");
      if (ultimo.length() == 0) nota("Abra o jogo, entre na partida e toque em Atualizar.");
      else {
        nota("1. Escolha a raça"); int falta = 0; java.util.List<View> v = new java.util.ArrayList<View>();
        for (String l : ultimo.split("\n")) if (l.startsWith("LINGUA|")) { String[] p = l.split("\\|"); final int k = Integer.parseInt(p[1]); if (k == raca) falta = Math.max(0, Integer.parseInt(p[3]) - Integer.parseInt(p[2]));
          TextView t = troca(nomeRaca(k) + "\n" + p[2] + " de " + p[3], k == raca, new Runnable() { public void run() { raca = k; qtd = ""; desenha(); } }); t.setTextSize(13); v.add(t); if (v.size() == 3) { linha(v.toArray(new View[0])); v.clear(); } }
        if (v.size() > 0) linha(v.toArray(new View[0]));
        if (falta == 0) nota("Você já sabe todas as palavras desta raça.");
        else {
          nota("2. Digite quantas palavras aprender (faltam " + num("" + falta) + ")"); int n = qtd.length() == 0 ? 0 : Integer.parseInt(qtd); if (n > falta) { n = falta; qtd = "" + n; } final int f = falta;
          TextView q = texto(n == 0 ? "0" : num("" + n), 24, Color.WHITE); q.setGravity(Gravity.CENTER); q.setBackground(fundo(0xFF0F151D, 8)); linha(q);
          String[][] tec = {{"1", "2", "3", "4", "5"}, {"6", "7", "8", "9", "0"}};
          for (String[] fl : tec) { View[] b = new View[5]; for (int i = 0; i < 5; i++) { final String c = fl[i]; b[i] = troca(c, false, new Runnable() { public void run() { if (qtd.length() < 4) qtd = (qtd + c).replaceFirst("^0+", ""); desenha(); } }); b[i].setContentDescription("Dígito " + c); } linha(b); }
          linha(troca("Apagar", false, new Runnable() { public void run() { if (qtd.length() > 0) qtd = qtd.substring(0, qtd.length() - 1); desenha(); } }), troca("Todas", false, new Runnable() { public void run() { qtd = "" + f; desenha(); } }));
          if (n > 0) linha(botao("Aprender " + num("" + n) + (n == 1 ? " palavra: " : " palavras: ") + nomeRaca(raca), "aprender " + raca + " " + n));
          nota("Use com o jogo rodando, a pé e sem menu do jogo aberto. Não dá para desaprender.");
        }
      }
      titulo("Idioma dos textos do jogo"); nota("Feche o jogo por completo antes de escolher."); for (String[] l : LING) linha(botao(l[0], "idioma " + l[1])); return; }
    if (aba == 4) {
      titulo("Reduzir perigos do ambiente"); nota("Com 75%, a proteção dura 4 vezes mais e o dano vem 4 vezes mais devagar. Com 100%, o perigo para de agir. Volta ao normal quando o jogo fecha.");
      if (ultimo.length() == 0) { nota("Abra o jogo, entre na partida e toque em Atualizar."); return; }
      final int[] PCT = {0, 50, 75, 90, 100}; String[] pn = {"Todos", "Falta de oxigênio (água e espaço)", "Calor", "Frio", "Toxicidade", "Radiação"}; int[] at = {-1, -1, -1, -1, -1, -1};
      for (String l : ultimo.split("\n")) if (l.startsWith("PERIGO|")) { String[] p = l.split("\\|"); at[Integer.parseInt(p[1])] = Integer.parseInt(p[2]); }
      at[0] = at[1]; for (int i = 2; i < 6; i++) if (at[i] != at[1]) at[0] = -1;
      for (int i = 0; i < 6; i++) { titulo(pn[i]); View[] b = new View[5]; for (int j = 0; j < 5; j++) { final String c = "perigo " + i + " " + PCT[j]; b[j] = troca(PCT[j] == 0 ? "Normal" : "-" + PCT[j] + "%", at[i] == PCT[j], new Runnable() { public void run() { roda(c); } }); b[j].setPadding(0, px(12), 0, px(12)); ((TextView) b[j]).setTextSize(13); } linha(b); }
      return; }
    if (aba == 2) { titulo("Travar enquanto o menu estiver ligado"); nota("Trava no maior valor visto desde que você ligou. Ligue com a vida e o jetpack cheios.");
      for (int i = 0; i < 4; i++) { final int b = 1 << i; linha(troca(TRAVA[i] + ((travas & b) != 0 ? ": ligado" : ": desligado"), (travas & b) != 0, new Runnable() { public void run() { travas ^= b; vigia(); desenha(); } })); } return; }
    if (ultimo.length() == 0) { nota("Abra o jogo, entre na partida e toque em Atualizar."); return; }
    String[] ls = ultimo.split("\n"), o = ls[0].split("\\|");
    if (aba == 0) {
      titulo("Unidades: " + num(o[3])); linha(botao("+100 mil", "unidades 100000"), botao("+1 milhão", "unidades 1000000"), botao("+100 milhões", "unidades 100000000"));
      titulo("Nanites: " + num(o[4])); linha(botao("+1 mil", "nanites 1000"), botao("+10 mil", "nanites 10000"), botao("+100 mil", "nanites 100000"));
      titulo("Mercúrio: " + num(o[5])); linha(botao("+500", "mercurio 500"), botao("+5 mil", "mercurio 5000"));
      titulo("Vida: " + o[1] + "   Nave: " + o[2]); linha(botao("Recarregar tecnologias agora", "carregar")); return;
    }
    final String[] in = {"Traje", "Nave", "Porão"}; View[] vs = new View[3]; for (int i = 0; i < 3; i++) { final int k = i; vs[i] = troca(in[i], alvo == i, new Runnable() { public void run() { alvo = k; desenha(); } }); } linha(vs);
    for (String l : ls) if (l.startsWith("INV|" + alvo + "|")) { String[] p = l.split("\\|"); titulo(p[2] + ": " + p[3] + " de " + p[4] + " espaços usados"); }
    titulo("Adicionar item");
    if (todos.size() == 0) nota("Lendo a lista de itens do jogo...");
    else if (escolhido == null) { poe(busca); poe(achados); }
    else {
      titulo(escolhido[2]); nota("Código: " + escolhido[1] + ". Destino: " + in[alvo] + "."); poe(quanto); String[] qs = {"1", "10", "100", "1000", "9999"}; View[] b = new View[5];
      for (int i = 0; i < 5; i++) { final String q = qs[i]; b[i] = troca(num(q), false, new Runnable() { public void run() { quanto.setText(q); } }); b[i].setPadding(0, px(12), 0, px(12)); ((TextView) b[i]).setTextSize(13); } linha(b);
      TextView ad = botao("Adicionar", ""); ad.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { String q = quanto.getText().toString(); int n = q.length() == 0 ? 0 : Integer.parseInt(q); if (n < 1) { aviso.setText("Digite uma quantidade."); return; } roda("dar " + alvo + " " + escolhido[0] + " " + escolhido[1] + " " + n); } });
      linha(troca("Outro item", false, new Runnable() { public void run() { escolhido = null; desenha(); } }), ad); nota("Itens que não empilham ocupam um espaço cada. Use com o jogo rodando, sem menu do jogo aberto.");
    }
    titulo("No inventário");
    linha(botao("Completar tudo", "completar " + alvo)); if (alvo == 0) linha(botao("Liberar os 120 espaços do traje", "espacos"));
    for (String l : ls) if (l.startsWith("ITEM|" + alvo + "|")) { String[] p = l.split("\\|"); nota(nome(p[3]) + ": " + num(p[4]) + " de " + num(p[5])); }
  }
  void solta() { java.lang.Process p = guarda; guarda = null; if (p != null) { try { p.getOutputStream().close(); } catch (Exception e) { } } }   // o motor para quando a entrada fecha
  void vigia() {
    solta(); if (travas == 0) { aviso.setText("Travas desligadas."); return; } final int t = travas; aviso.setText("Ligando...");
    new Thread(new Runnable() { public void run() {
      String r = Motor.SEM_ROOT; java.lang.Process p = null;
      try { p = Runtime.getRuntime().exec(new String[]{"su", "-c", getApplicationInfo().nativeLibraryDir + "/libmotor.so manter " + t}); final java.lang.Process q = p;
        h.post(new Runnable() { public void run() { if (travas == t) guarda = q; else try { q.getOutputStream().close(); } catch (Exception e) { } } });
        java.io.BufferedReader b = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), "UTF-8")); String l;
        while ((l = b.readLine()) != null) { r = l; if (l.startsWith("OK|")) h.post(new Runnable() { public void run() { if (travas == t) aviso.setText("Trava ligada."); } }); }
      } catch (Exception e) { }
      final String f = r; final java.lang.Process q = p;
      h.post(new Runnable() { public void run() { if (guarda != q || q == null && travas != t) return; guarda = null; travas = 0; aviso.setText(f.startsWith("ERRO|") ? f.substring(5) : "As travas pararam porque a partida ou o jogo fechou."); if (aba == 2) desenha(); } });
    } }).start();
  }
  public void onDestroy() { travas = 0; solta(); if (aberto) wm.removeView(painel); wm.removeView(bola); super.onDestroy(); }
}
