package br.nmsmenu;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
public class Tela extends Activity {
  TextView info;
  Button botao(LinearLayout l, String t, View.OnClickListener c) { Button b = new Button(this); b.setText(t); b.setAllCaps(false); b.setOnClickListener(c); l.addView(b); return b; }
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    int m = (int) (20 * getResources().getDisplayMetrics().density);
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(m, m, m, m); l.setFitsSystemWindows(true);
    TextView t = new TextView(this); t.setTextSize(17); l.addView(t);
    t.setText("Menu para o No Man's Sky 7.16.7. Use offline. Antes de usar, guarde uma cópia do save com Export saves, nas opções do port.\n\n1. Libere a sobreposição de tela.\n2. No KernelSU, libere o app Menu NMS em Superusuário.\n3. Teste o root.\n4. Ligue o menu, abra o jogo, entre na partida e toque no botão N.\n");
    botao(l, "1. Liberar sobreposição", new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } });
    botao(l, "3. Testar root", new View.OnClickListener() { public void onClick(View v) {
      info.setText("Testando...");
      new Thread(new Runnable() { public void run() {
        final String r = Motor.roda(Tela.this, "estado");
        runOnUiThread(new Runnable() { public void run() { info.setText(r.equals(Motor.SEM_ROOT) || r.contains("Sem acesso root") ? r.substring(5) : r.startsWith("OK|") ? "Root funcionando, e a partida foi encontrada." : "Root funcionando. " + r.substring(5)); } });
      } }).start();
    } });
    botao(l, "4. Ligar o menu", new View.OnClickListener() { public void onClick(View v) {
      if (!Settings.canDrawOverlays(Tela.this)) { info.setText("Libere a sobreposição primeiro (botão 1)."); return; }
      startForegroundService(new Intent(Tela.this, Menu.class)); info.setText("Menu ligado. Agora abra o jogo.");
    } });
    botao(l, "Desligar o menu", new View.OnClickListener() { public void onClick(View v) { stopService(new Intent(Tela.this, Menu.class)); info.setText("Menu desligado."); } });
    info = new TextView(this); info.setTextSize(17); info.setPadding(0, m, 0, 0); l.addView(info);
    ScrollView s = new ScrollView(this); s.addView(l); setContentView(s);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
  }
}
