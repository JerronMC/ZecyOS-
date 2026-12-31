package com.zecy.os;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Style OS: editor for the open/close transition. */
public class StyleActivity extends Activity {
  SharedPreferences p;
  protected void onCreate(Bundle b) {
    super.onCreate(b); p = getSharedPreferences("z", 0); draw();
  }
  void draw() {
    final LinearLayout l = SettingsActivity.page(this, "Style OS");
    LinearLayout c = SettingsActivity.card(l, "Transition · open curve"); c.addView(new Graph(this, "o"), -1, Ui.dp(this, 240));
    c = SettingsActivity.card(l, "Transition · close curve"); c.addView(new Graph(this, "c"), -1, Ui.dp(this, 240));
    c = SettingsActivity.card(l, "Timing");
    step(c, "Duration (ms)", "dur", 450, 50, 150, 1500); step(c, "Hold before app (ms)", "hold", 1000, 100, 0, 2000);
    c = SettingsActivity.card(l, "Corner radius");
    step(c, "Start", "rs", 16, 4, 0, 80); step(c, "End", "re", 36, 4, 0, 120); step(c, "Close", "rc", 60, 4, 0, 120);
    l.addView(Ui.pill(this, "Preview", new View.OnClickListener() { public void onClick(View v) { preview(v); } }));
    l.addView(Ui.pill(this, "Reset", new View.OnClickListener() { public void onClick(View v) {
      SharedPreferences.Editor e = p.edit();
      for (String k : new String[]{"dur", "hold", "rs", "re", "rc", "o0", "o1", "o2", "o3", "c0", "c1", "c2", "c3"}) e.remove(k);
      e.apply(); draw();
    } }));
  }
  void preview(View v) {
    int[] a = new int[2]; v.getLocationInWindow(a);
    final Rect r = new Rect(a[0], a[1], a[0] + v.getHeight(), a[1] + v.getHeight());
    final ViewGroup top = (ViewGroup) getWindow().getDecorView();
    final View[] card = new View[1];
    card[0] = Anim.run(this, getApplicationInfo().loadIcon(getPackageManager()), r, true, null, new Runnable() { public void run() {
      top.postDelayed(new Runnable() { public void run() {
        top.removeView(card[0]);
        final View[] back = new View[1];
        back[0] = Anim.run(StyleActivity.this, getApplicationInfo().loadIcon(getPackageManager()), r, false, null, new Runnable() { public void run() { top.removeView(back[0]); } });
      } }, p.getInt("hold", 1000));
    } });
  }
  void step(LinearLayout c, String name, final String key, final int def, final int by, final int min, final int max) {
    final int value = p.getInt(key, def);
    LinearLayout row = SettingsActivity.row(c, name, null);
    for (final int s : new int[]{-1, 0, 1}) {
      TextView t = Ui.text(this, s == 0 ? "" + value : s < 0 ? "−" : "+", s == 0 ? 15 : 22);
      if (s != 0) {
        t.setBackground(Ui.round(0x33FFFFFF, Ui.dp(this, 20)));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
          p.edit().putInt(key, Math.max(min, Math.min(max, value + s * by))).apply();
          ScrollView sv = (ScrollView) v.getParent().getParent().getParent().getParent();
          int y = sv.getScrollY(); draw(); restore(y);
        } });
      }
      row.addView(t, Ui.dp(this, s == 0 ? 52 : 40), Ui.dp(this, 40));
    }
  }
  void restore(final int y) {
    final ScrollView s = (ScrollView) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
    s.post(new Runnable() { public void run() { s.scrollTo(0, y); } });
  }

  /** Bezier curve with two draggable circles. */
  class Graph extends View {
    final String key; final float[] c; int drag; final Paint q = new Paint(1);
    Graph(Context x, String key) { super(x); this.key = key; c = Anim.curve(p, key); }
    float pad() { return Ui.dp(getContext(), 24); }
    float x(float v) { return pad() + v * (getWidth() - 2 * pad()); }
    float y(float v) { return getHeight() - pad() - v * (getHeight() - 2 * pad()); }
    protected void onDraw(Canvas g) {
      q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(3); q.setColor(0x55FFFFFF);
      g.drawRect(x(0), y(1), x(1), y(0), q);
      g.drawLine(x(0), y(0), x(c[0]), y(c[1]), q); g.drawLine(x(1), y(1), x(c[2]), y(c[3]), q);
      Path path = new Path(); path.moveTo(x(0), y(0)); path.cubicTo(x(c[0]), y(c[1]), x(c[2]), y(c[3]), x(1), y(1));
      q.setColor(0xFF6CB6FF); q.setStrokeWidth(Ui.dp(getContext(), 4)); g.drawPath(path, q);
      q.setStyle(Paint.Style.FILL);
      for (int i = 0; i < 4; i += 2) { q.setColor(i == 0 ? 0xFFFF6B9A : 0xFF7CFFB2); g.drawCircle(x(c[i]), y(c[i + 1]), Ui.dp(getContext(), 13), q); }
    }
    public boolean onTouchEvent(MotionEvent e) {
      if (e.getAction() == MotionEvent.ACTION_DOWN) {
        drag = Math.hypot(e.getX() - x(c[0]), e.getY() - y(c[1])) < Math.hypot(e.getX() - x(c[2]), e.getY() - y(c[3])) ? 0 : 2;
        getParent().requestDisallowInterceptTouchEvent(true);
      }
      c[drag] = Math.max(0, Math.min(1, (e.getX() - pad()) / (getWidth() - 2 * pad())));
      c[drag + 1] = Math.max(0, Math.min(1, (getHeight() - pad() - e.getY()) / (getHeight() - 2 * pad())));
      p.edit().putFloat(key + drag, c[drag]).putFloat(key + (drag + 1), c[drag + 1]).apply();
      invalidate(); return true;
    }
  }
}
