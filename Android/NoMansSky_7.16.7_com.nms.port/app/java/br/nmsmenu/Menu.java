package br.nmsmenu;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
public class Menu extends Service {
  WindowManager wm; TextView bola, topo, aviso; LinearLayout painel, corpo; WindowManager.LayoutParams pb, pp; boolean aberto, ocupado; float d;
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
    LinearLayout cab = new LinearLayout(this); cab.setGravity(Gravity.CENTER_VERTICAL); topo = texto("Menu NMS", 17, Color.WHITE); topo.setTypeface(Typeface.DEFAULT_BOLD); cab.addView(topo, new LinearLayout.LayoutParams(0, -2, 1));
    TextView at = botao("Atualizar", "estado"); cab.addView(at); TextView fx = botao("Fechar", ""); fx.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { abre(false); } });
    LinearLayout.LayoutParams lf = new LinearLayout.LayoutParams(-2, -2); lf.leftMargin = px(6); cab.addView(fx, lf); painel.addView(cab);
    aviso = texto("", 15, 0xFFFFD27A); painel.addView(aviso);
    corpo = new LinearLayout(this); corpo.setOrientation(LinearLayout.VERTICAL); ScrollView s = new ScrollView(this); s.addView(corpo); painel.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
    wm.addView(bola, pb);
  }
  void abre(boolean a) {
    if (a == aberto) return; aberto = a;
    if (a) { android.util.DisplayMetrics m = getResources().getDisplayMetrics();
      pp = new WindowManager.LayoutParams(Math.min(m.widthPixels - px(24), px(400)), (int) (m.heightPixels * (m.widthPixels > m.heightPixels ? .88 : .7)), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT); pp.gravity = Gravity.CENTER; wm.addView(painel, pp);
      wm.removeView(bola); wm.addView(bola, pb); roda("estado");
    } else wm.removeView(painel);
  }
  void roda(final String cmd) {
    if (ocupado) return; ocupado = true; aviso.setText("Aguarde...");
    new Thread(new Runnable() { public void run() { final String r = Motor.roda(Menu.this, cmd); h.post(new Runnable() { public void run() { ocupado = false; mostra(r, cmd); } }); } }).start();
  }
  static final String[][] SUB = {
    {"Carbono", "FUEL1"}, {"Carbono condensado", "FUEL2"}, {"Oxigênio", "OXYGEN"}, {"Pó de ferrita", "LAND1"}, {"Ferrita pura", "LAND2"}, {"Ferrita magnetizada", "LAND3"},
    {"Sódio", "CATALYST1"}, {"Nitrato de sódio", "CATALYST2"}, {"Di-hidrogênio", "LAUNCHSUB"}, {"Deutério", "LAUNCHSUB2"}, {"Trítio", "ROCKETSUB"}, {"Cobalto", "CAVE1"}, {"Cobalto iônico", "CAVE2"},
    {"Sal", "WATER1"}, {"Cloro", "WATER2"}, {"Cobre", "YELLOW2"}, {"Cádmio", "RED2"}, {"Emeril", "GREEN2"}, {"Índio", "BLUE2"}, {"Metal cromático", "STELLAR2"},
    {"Prata", "ASTEROID1"}, {"Ouro", "ASTEROID2"}, {"Platina", "ASTEROID3"}, {"Parafínio", "LUSH1"}, {"Pirita", "DUSTY1"}, {"Amônia", "TOXIC1"}, {"Urânio", "RADIO1"}, {"Fósforo", "HOT1"}, {"Dioxita", "COLD1"},
    {"Enxofre (gás)", "GAS1"}, {"Radônio (gás)", "GAS2"}, {"Nitrogênio (gás)", "GAS3"}, {"Pugneum", "ROBOT1"}};
  static final String[] TRAVA = {"Vida (personagem e nave)", "Escudo do traje", "Suporte de vida, proteção, armas e combustível", "Jetpack"};
  static final String[][] LING = {{"Português do Brasil", "BrazilianPortuguese"}, {"Português de Portugal", "Portuguese"}, {"Inglês (EUA)", "USEnglish"}, {"Inglês (Reino Unido)", "English"}, {"Espanhol (América Latina)", "LatinAmericanSpanish"}, {"Francês", "French"}, {"Padrão do celular", "Default"}};
  static String nomeRaca(int k) { return k == 0 ? "Gek" : k == 1 ? "Vy'keen" : k == 2 ? "Korvax" : k == 8 ? "Autófagos" : "Atlas"; }
  int raca = 0; String qtd = "";
  int aba = 0, alvo = 0, travas = 0; String ultimo = ""; volatile java.lang.Process guarda;
  String nome(String id) { for (String[] x : SUB) if (x[1].equals(id)) return x[0]; return id; }
  TextView troca(String s, boolean on, final Runnable r) { TextView v = botao(s, ""); v.setBackground(fundo(on ? 0xFFB0451E : 0xFF3A4656, 8)); v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } }); return v; }
  void titulo(String s) { corpo.addView(texto(s, 16, Color.WHITE)); }
  void nota(String s) { corpo.addView(texto(s, 13, 0xFFC9D3DF)); }
  static String num(String n) { return String.format(new java.util.Locale("pt", "BR"), "%,d", Long.parseLong(n)); }
  void mostra(String r, String cmd) {
    if (r.startsWith("ERRO|")) aviso.setText(r.substring(5));
    else if (cmd.startsWith("idioma")) aviso.setText("Pronto. O idioma novo vale na próxima vez que abrir o jogo.");
    else { if (cmd.startsWith("aprender")) qtd = ""; ultimo = r; aviso.setText(cmd.equals("estado") ? "" : cmd.startsWith("aprender") ? "Pronto. Salve o jogo para guardar as palavras." : cmd.startsWith("perigo") ? "Pronto." : "Pronto. Se o número não mudar na tela, feche e abra o inventário."); }
    if (r.startsWith("ERRO|") && cmd.equals("estado")) ultimo = "";
    desenha();
  }
  void desenha() {
    corpo.removeAllViews(); String[] ab = {"Valores", "Itens", "Travar", "Línguas", "Perigos"}; View[] bs = new View[5];
    for (int i = 0; i < 5; i++) { final int k = i; bs[i] = troca(ab[i], aba == i, new Runnable() { public void run() { aba = k; desenha(); } }); bs[i].setPadding(0, px(12), 0, px(12)); ((TextView) bs[i]).setTextSize(13); } linha(bs);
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
    linha(botao("Completar tudo", "completar " + alvo)); if (alvo == 0) linha(botao("Liberar os 120 espaços do traje", "espacos"));
    for (String l : ls) if (l.startsWith("ITEM|" + alvo + "|")) { String[] p = l.split("\\|"); nota(nome(p[3]) + ": " + num(p[4]) + " de " + num(p[5])); }
    titulo("Adicionar recurso"); nota("O inventário precisa ter pelo menos um item.");
    for (String[] x : SUB) { TextView n = texto(x[0], 15, Color.WHITE); n.setPadding(px(4), px(12), 0, px(12)); linha(n, botao("+250", "novo " + alvo + " " + x[1] + " 250"), botao("+9.999", "novo " + alvo + " " + x[1] + " 9999")); }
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
