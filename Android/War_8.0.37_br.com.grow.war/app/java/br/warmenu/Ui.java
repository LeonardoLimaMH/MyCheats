package br.warmenu;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
/** Cores e pecas de interface, usadas pelo menu flutuante e pela tela do app. Cores de mapa de guerra: azul-petroleo, vermelho e dourado. */
class Ui {
  static final int FUNDO = 0xFF10202B, FUNDO2 = 0xFF1B3440, CARTAO = 0xFF213C4A, CAMPO = 0xFF0B161E, LINHA = 0xFF35566A, TEXTO = 0xFFF4F1E8, APOIO = 0xFFB4C7D1, VINHO = 0xFFA83232, OURO = 0xFFF2C14E, VERDE = 0xFF6CC08B, ERRO = 0xFF8E2A2A, ESCURO = 0xFF14222B;
  final Context c; final float d;
  Ui(Context c, float d) { this.c = c; this.d = d; }
  int px(float x) { return (int) (x * d + .5f); }
  GradientDrawable forma(int cor, float raio) { GradientDrawable g = new GradientDrawable(); g.setColor(cor); g.setCornerRadius(raio * d); return g; }
  Drawable toque(Drawable f, float raio) { return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), f, forma(0xFFFFFFFF, raio)); }
  TextView texto(String s, float t, int cor) { TextView v = new TextView(c); v.setText(s); v.setTextSize(t); v.setTextColor(cor); return v; }
  TextView forte(String s, float t, int cor) { TextView v = texto(s, t, cor); v.setTypeface(Typeface.create("sans-serif-medium", 0)); return v; }
  TextView botao(String s, int fundo, int cor, final Runnable r) {
    TextView v = forte(s, 15, cor); v.setGravity(Gravity.CENTER); v.setMinHeight(px(46)); v.setPadding(px(12), px(8), px(12), px(8)); v.setBackground(toque(forma(fundo, 12), 12)); clique(v, r); return v;
  }
  TextView principal(String s, Runnable r) { return botao(s, OURO, ESCURO, r); }
  TextView comum(String s, Runnable r) { return botao(s, LINHA, TEXTO, r); }
  TextView ficha(String s, boolean on, Runnable r) { TextView v = botao(s, on ? VINHO : LINHA, TEXTO, r); v.setTextSize(13); v.setMinHeight(px(44)); v.setPadding(px(4), px(6), px(4), px(6)); v.setSelected(on); return v; }
  void clique(View v, final Runnable r) { if (r != null) v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } }); }
  ImageView icone(int id, int cor, int tam) { ImageView v = new ImageView(c); v.setImageResource(id); if (cor != 0) v.setColorFilter(cor); v.setLayoutParams(new LinearLayout.LayoutParams(px(tam), px(tam))); return v; }
  ImageView botaoIcone(int id, String nome, Runnable r) { ImageView v = icone(id, TEXTO, 46); v.setPadding(px(12), px(12), px(12), px(12)); v.setBackground(toque(null, 23)); v.setContentDescription(nome); clique(v, r); return v; }
  LinearLayout caixa(boolean vertical) { LinearLayout l = new LinearLayout(c); l.setOrientation(vertical ? 1 : 0); if (!vertical) l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  LinearLayout cartao() { LinearLayout l = caixa(true); l.setBackground(forma(CARTAO, 16)); l.setPadding(px(14), px(12), px(14), px(14)); return l; }
  /** Poe v em l: peso > 0 divide a largura (ou altura); m = espaco antes. */
  <T extends View> T poe(LinearLayout l, T v, float peso, int m) {
    if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
    boolean vert = l.getOrientation() == 1; ViewGroup.LayoutParams a = v.getLayoutParams(); LinearLayout.LayoutParams p = vert ? new LinearLayout.LayoutParams(a != null && a.width > 0 ? a.width : -1, peso > 0 ? 0 : a != null && a.height > 0 ? a.height : -2, peso) : new LinearLayout.LayoutParams(peso > 0 ? 0 : a != null && a.width > 0 ? a.width : -2, a != null && a.height > 0 ? a.height : -2, peso);
    if (vert) p.topMargin = px(m); else p.leftMargin = px(m); l.addView(v, p); return v;
  }
  LinearLayout fila(int espaco, View... vs) { LinearLayout l = caixa(false); for (int i = 0; i < vs.length; i++) poe(l, vs[i], 1, i == 0 ? 0 : espaco); return l; }
  /** Barra de progresso, de 0 a 1. */
  View barra(final float q) {
    View v = new View(c) { final Paint p = new Paint(1); protected void onDraw(Canvas k) { float h = getHeight(), w = getWidth(); p.setColor(CAMPO); k.drawRoundRect(0, 0, w, h, h / 2, h / 2, p); if (q > 0) { p.setColor(VERDE); k.drawRoundRect(0, 0, Math.max(h, w * Math.min(1, q)), h, h / 2, h / 2, p); } } };
    v.setLayoutParams(new LinearLayout.LayoutParams(-1, px(6))); return v;
  }
  View chave(final boolean on) {
    View v = new View(c) { final Paint p = new Paint(1); protected void onDraw(Canvas k) { float h = getHeight(), w = getWidth(); p.setColor(on ? VERDE : CAMPO); k.drawRoundRect(0, 0, w, h, h / 2, h / 2, p); p.setColor(on ? ESCURO : APOIO); k.drawCircle(on ? w - h / 2 : h / 2, h / 2, h / 2 - 4 * d, p); } };
    v.setLayoutParams(new LinearLayout.LayoutParams(px(48), px(28))); return v;
  }
  LinearLayout linhaChave(String nome, String nota, boolean on, Runnable r) {
    LinearLayout l = caixa(false); l.setMinimumHeight(px(52)); LinearLayout t = caixa(true); poe(t, texto(nome, 15, TEXTO), 0, 0); if (nota != null) poe(t, texto(nota, 13, APOIO), 0, 0); poe(l, t, 1, 0); poe(l, chave(on), 0, 10);
    l.setBackground(toque(null, 10)); l.setContentDescription(nome + (on ? ", ligado" : ", desligado")); clique(l, r); return l;
  }
}
