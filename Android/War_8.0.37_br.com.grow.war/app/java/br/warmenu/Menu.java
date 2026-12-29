package br.warmenu;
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
    NotificationChannel c = new NotificationChannel("m", "Menu War", NotificationManager.IMPORTANCE_LOW);
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "m").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("Menu War ligado").setContentText("Toque para abrir e desligar.").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Tela.class), PendingIntent.FLAG_IMMUTABLE)).build());
    bola = texto("W", 22, Color.WHITE); bola.setTypeface(Typeface.DEFAULT_BOLD); bola.setGravity(Gravity.CENTER); bola.setBackground(fundo(0xE6A32020, 26)); bola.setContentDescription("Abrir menu do War");
    int nf = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
    pb = new WindowManager.LayoutParams(px(52), px(52), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, nf, PixelFormat.TRANSLUCENT); pb.gravity = Gravity.TOP | Gravity.LEFT; pb.x = px(12); pb.y = px(120);
    bola.setOnTouchListener(new View.OnTouchListener() { float x0, y0; int px0, py0; boolean moveu;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); px0 = pb.x; py0 = pb.y; moveu = false; }
        else if (e.getAction() == MotionEvent.ACTION_MOVE) { float a = e.getRawX() - x0, b = e.getRawY() - y0; if (Math.abs(a) + Math.abs(b) > px(10)) moveu = true; if (moveu) { pb.x = px0 + (int) a; pb.y = py0 + (int) b; wm.updateViewLayout(bola, pb); } }
        else if (e.getAction() == MotionEvent.ACTION_UP && !moveu) abre(!aberto);
        return true; } });
    painel = new LinearLayout(this); painel.setOrientation(LinearLayout.VERTICAL); painel.setBackground(fundo(0xF21B2430, 14)); painel.setPadding(px(12), px(10), px(12), px(10));
    LinearLayout cab = new LinearLayout(this); cab.setGravity(Gravity.CENTER_VERTICAL); topo = texto("Menu War", 17, Color.WHITE); topo.setTypeface(Typeface.DEFAULT_BOLD); cab.addView(topo, new LinearLayout.LayoutParams(0, -2, 1));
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
  void mostra(String r, String cmd) {
    if (r.startsWith("ERRO|")) { aviso.setText(r.substring(5)); if (cmd.equals("estado")) corpo.removeAllViews(); return; }
    corpo.removeAllViews(); String[] ls = r.split("\n"), o = ls[0].split("\\|"); boolean vez = o[2].equals("1"); int fase = Integer.parseInt(o[3]), tropas = Integer.parseInt(o[4]);
    aviso.setText(!vez ? "Espere a sua vez para usar o menu." : cmd.equals("estado") ? "Sua vez." : cmd.equals("conquista") ? "Pronto. Você deve receber uma carta ao terminar a vez." : "Pronto. O número na tela pode mudar só na próxima jogada.");
    topo.setText(o[1]);
    for (String l : ls) if (l.startsWith("OBJ|")) corpo.addView(texto(l.substring(4), 13, 0xFFC9D3DF));
    corpo.addView(texto("Tropas para distribuir: " + (fase == 0 ? "" + tropas : "só no começo da vez"), 16, Color.WHITE));
    linha(botao("+5", "turno 5"), botao("+20", "turno 20"), botao("+100", "turno 100"));
    StringBuilder c = new StringBuilder(); String[] simb = {"coringa", "símbolo 1", "símbolo 2", "símbolo 3"}; int nc = 0;
    for (String l : ls) if (l.startsWith("CARTA|")) { String[] p = l.split("\\|"); int k = Integer.parseInt(p[1]); c.append(nc++ > 0 ? ", " : "").append(p[2]).append(" (").append(k >= 0 && k < 4 ? simb[k] : "?").append(")"); }
    corpo.addView(texto("Cartas: " + (nc == 0 ? "nenhuma" : c.toString()), 16, Color.WHITE));
    linha(botao("Carta no fim do turno", "conquista"), botao("Ganhar carta agora", "carta"));
    linha(botao("Fazer 3 cartas combinarem", "combina"));
    corpo.addView(texto("Tropas nos seus territórios", 16, Color.WHITE));
    linha(botao("+1 em todos", "todos 1"), botao("+10 em todos", "todos 10"));
    for (String l : ls) if (l.startsWith("TERR|")) { String[] p = l.split("\\|");
      TextView n = texto(p[3] + ": " + p[2], 15, Color.WHITE); n.setPadding(px(4), px(12), 0, px(12)); linha(n, botao("+1", "terr " + p[1] + " 1"), botao("+10", "terr " + p[1] + " 10")); }
  }
  public void onDestroy() { if (aberto) wm.removeView(painel); wm.removeView(bola); super.onDestroy(); }
}
