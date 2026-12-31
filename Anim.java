package com.zecy.os;
import android.animation.*;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

/** ColorOS-style open and close transition drawn over the whole window. */
class Anim {
  static final float[] OPEN = {.2f, .8f, .2f, 1f}, CLOSE = {.3f, .7f, .1f, 1f};
  static float[] curve(SharedPreferences p, String k) {
    float[] d = k.equals("o") ? OPEN : CLOSE, c = new float[4];
    for (int i = 0; i < 4; i++) c[i] = p.getFloat(k + i, d[i]);
    return c;
  }
  static int color(Drawable d) {
    Bitmap b = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
    d.setBounds(0, 0, 48, 48); d.draw(new Canvas(b));
    int c = b.getPixel(24, 7);
    return Color.alpha(c) < 200 ? 0xFFF4F5F8 : c;
  }
  static float mix(float a, float b, float t) { return a + (b - a) * t; }

  static View run(final Activity a, Drawable source, final Rect from, final boolean open, final View home, final Runnable end) {
    final SharedPreferences p = a.getSharedPreferences("z", 0);
    final ViewGroup top = (ViewGroup) a.getWindow().getDecorView();
    final Drawable d = source.getConstantState().newDrawable().mutate();
    final GradientDrawable bg = Ui.round(color(d), 0);
    final FrameLayout card = new FrameLayout(a); card.setBackground(bg); card.setClickable(true);
    final ImageView img = new ImageView(a); img.setImageDrawable(d);
    card.addView(img, new FrameLayout.LayoutParams(from.width(), from.height(), Gravity.CENTER));
    top.addView(card, new FrameLayout.LayoutParams(from.width(), from.height()));
    ValueAnimator v = ValueAnimator.ofFloat(0, 1);
    float[] c = curve(p, open ? "o" : "c");
    v.setInterpolator(new PathInterpolator(c[0], c[1], c[2], c[3]));
    v.setDuration(p.getInt("dur", 450));
    v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(ValueAnimator x) {
      float raw = (Float) x.getAnimatedValue(), t = open ? raw : 1 - raw;
      FrameLayout.LayoutParams l = (FrameLayout.LayoutParams) card.getLayoutParams();
      l.width = (int) mix(from.width(), top.getWidth(), t); l.height = (int) mix(from.height(), top.getHeight(), t);
      card.setLayoutParams(l);
      card.setTranslationX(from.left * (1 - t)); card.setTranslationY(from.top * (1 - t));
      bg.setCornerRadius(Ui.dp(a, mix(p.getInt("rs", 16), p.getInt(open ? "re" : "rc", open ? 36 : 60), t)));
      float s = 1 + (open ? .6f : .25f) * t; img.setScaleX(s); img.setScaleY(s);
      // closing: the window melts back into the real icon
      if (!open) card.setAlpha(Math.max(0, Math.min(1, t * 5)));
      if (home != null) { float h = 1 - (open ? .1f : .16f) * t; home.setScaleX(h); home.setScaleY(h); blur(p, home, 30 * t); }
    } });
    v.addListener(new AnimatorListenerAdapter() { public void onAnimationEnd(Animator x) {
      if (open) bg.setCornerRadius(0);
      if (end != null) end.run();
    } });
    v.start();
    return card;
  }
  static void blur(SharedPreferences p, View v, float r) {
    if (Build.VERSION.SDK_INT < 31 || !p.getBoolean("blur", true)) return;
    try {
      Class<?> fx = Class.forName("android.graphics.RenderEffect");
      Object e = r < 1 ? null : fx.getMethod("createBlurEffect", float.class, float.class, Shader.TileMode.class).invoke(null, r, r, Shader.TileMode.CLAMP);
      View.class.getMethod("setRenderEffect", fx).invoke(v, e);
    } catch (Exception ignored) { }
  }
}
