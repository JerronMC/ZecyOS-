package com.zecy.os;
import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  static final int DOCK = 4;
  final Map<String, Drawable> icons = new HashMap<>();
  final Map<String, String> labels = new HashMap<>();
  final List<String> order = new ArrayList<>();
  SharedPreferences prefs; FrameLayout root; LinearLayout home; Pager pager; TextView dots;
  View guide, card; boolean editing, pending; int step; String picked; Rect from; Drawable fromIcon;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("z", 0);
    root = new FrameLayout(this); root.setFitsSystemWindows(true);
    setContentView(root);
  }
  protected void onResume() {
    super.onResume();
    load(); build();
    if (!prefs.getBoolean("seen", false)) showGuide(step);
    if (pending) { pending = false; root.post(new Runnable() { public void run() { zoom(false, null); } }); }
  }
  protected void onNewIntent(Intent i) { super.onNewIntent(i); if (!pending && hasWindowFocus()) { editing = false; pager.page = 0; build(); } }
  public void onBackPressed() { if (editing) { editing = false; picked = null; build(); } }

  int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }
  static GradientDrawable round(int color, int radius) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(radius); return g; }
  TextView text(String s, int size) {
    TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
    t.setGravity(Gravity.CENTER); t.setShadowLayer(6, 0, 1, 0x99000000); return t;
  }

  void load() {
    Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    Map<String, ResolveInfo> found = new LinkedHashMap<>();
    List<ResolveInfo> list = getPackageManager().queryIntentActivities(q, 0);
    Collections.sort(list, new ResolveInfo.DisplayNameComparator(getPackageManager()));
    for (ResolveInfo r : list) if (!r.activityInfo.packageName.equals(getPackageName()))
      found.put(new ComponentName(r.activityInfo.packageName, r.activityInfo.name).flattenToString(), r);
    for (String k : found.keySet()) if (!icons.containsKey(k)) {
      icons.put(k, found.get(k).loadIcon(getPackageManager()));
      labels.put(k, found.get(k).loadLabel(getPackageManager()).toString());
    }
    order.clear();
    for (String k : prefs.getString("order", "").split("\n")) if (found.containsKey(k)) order.add(k);
    if (order.isEmpty()) { // first run: phone, messages, browser, camera in the dock
      Intent[] dock = {new Intent(Intent.ACTION_DIAL), new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
          new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), new Intent("android.media.action.STILL_IMAGE_CAMERA")};
      for (Intent i : dock) {
        ResolveInfo r = getPackageManager().resolveActivity(i, 0);
        if (r == null) continue;
        for (String k : found.keySet()) if (k.startsWith(r.activityInfo.packageName + "/") && !order.contains(k)) { order.add(k); break; }
      }
    }
    for (String k : found.keySet()) if (!order.contains(k)) order.add(k);
  }

  View icon(final String key, boolean label) {
    LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
    final ImageView img = new ImageView(this); img.setImageDrawable(icons.get(key));
    img.setScaleType(ImageView.ScaleType.FIT_CENTER);
    img.setOutlineProvider(new ViewOutlineProvider() { public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), v.getWidth() * .23f); } });
    img.setClipToOutline(true);
    int size = dp(prefs.getInt("cols", 4) == 5 ? 50 : 58);
    box.addView(img, size, size);
    if (label) { TextView t = text(labels.get(key), 11); t.setSingleLine(); box.addView(t); }
    if (key.equals(picked)) box.setBackground(round(0x66FFFFFF, dp(18)));
    if (editing) {
      ObjectAnimator a = ObjectAnimator.ofFloat(img, "rotation", -2.5f, 2.5f);
      a.setDuration(130); a.setRepeatCount(-1); a.setRepeatMode(ValueAnimator.REVERSE); a.start();
    }
    box.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (editing) swap(key); else open(key, img); } });
    box.setOnLongClickListener(edit);
    return box;
  }
  final View.OnLongClickListener edit = new View.OnLongClickListener() {
    public boolean onLongClick(View v) { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); editing = true; build(); return true; }
  };
  void swap(String key) {
    if (picked == null) picked = key;
    else {
      Collections.swap(order, order.indexOf(picked), order.indexOf(key)); picked = null;
      StringBuilder s = new StringBuilder(); for (String k : order) s.append(k).append('\n');
      prefs.edit().putString("order", s.toString()).apply();
    }
    build();
  }

  View widget(boolean clock) {
    LinearLayout w = new LinearLayout(this); w.setOrientation(LinearLayout.VERTICAL); w.setGravity(Gravity.CENTER);
    GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        clock ? new int[]{0xEE2B2D3A, 0xEE11121A} : new int[]{0xEE6FB6FF, 0xEE2F74E0});
    bg.setCornerRadius(dp(24)); w.setBackground(bg);
    if (clock) {
      TextClock c = new TextClock(this); c.setTextSize(36); c.setTextColor(Color.WHITE); c.setGravity(Gravity.CENTER);
      w.addView(c); w.addView(text(new java.text.SimpleDateFormat("EEE, d MMM").format(new Date()), 13));
    } else {
      int pct = ((BatteryManager) getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
      w.addView(text(pct + "%", 36)); w.addView(text("Battery", 13));
    }
    FrameLayout f = new FrameLayout(this); f.setPadding(dp(8), dp(8), dp(8), dp(8)); f.addView(w);
    f.setOnLongClickListener(edit); return f;
  }

  void build() {
    int keep = pager == null ? 0 : pager.page;
    root.removeAllViews(); guide = card = null;
    home = new LinearLayout(this); home.setOrientation(LinearLayout.VERTICAL);
    root.addView(home);
    if (editing) {
      LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER); bar.setPadding(dp(16), dp(8), dp(16), dp(8));
      ImageView gear = new ImageView(this); gear.setImageResource(getResources().getIdentifier("ic_gear", "drawable", getPackageName()));
      gear.setContentDescription("Zecy Settings");
      gear.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { editing = false; startActivity(new Intent(MainActivity.this, SettingsActivity.class)); } });
      bar.addView(gear, dp(52), dp(52));
      bar.addView(text("  Zecy Settings\n  Tap 2 apps to swap", 13), new LinearLayout.LayoutParams(0, -2, 1));
      TextView done = text("Done", 16); done.setPadding(dp(16), dp(10), dp(16), dp(10)); done.setBackground(round(0x88000000, dp(20)));
      done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onBackPressed(); } });
      bar.addView(done); home.addView(bar);
    }
    pager = new Pager(this); pager.page = keep;
    home.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
    int cols = prefs.getInt("cols", 4), rows = 6, i = Math.min(DOCK, order.size());
    boolean labelsOn = prefs.getBoolean("labels", true), widgets = prefs.getBoolean("widgets", true);
    do {
      Pager.Grid g = new Pager.Grid(this, cols, rows);
      int cell = 0;
      if (pager.getChildCount() == 0 && widgets) {
        g.add(widget(true), 0, 0, 2, 2); g.add(widget(false), 2, 0, cols - 2, 2); cell = cols * 2;
      }
      for (; cell < cols * rows && i < order.size(); cell++, i++) g.add(icon(order.get(i), labelsOn), cell % cols, cell / cols, 1, 1);
      g.setOnLongClickListener(edit);
      pager.addView(g);
    } while (i < order.size());
    dots = text("", 14); home.addView(dots);
    pager.onPage = new Runnable() { public void run() {
      StringBuilder s = new StringBuilder();
      for (int p = 0; p < pager.getChildCount(); p++) s.append(p == pager.page ? "● " : "○ ");
      dots.setText(s);
    } };
    pager.page = Math.min(keep, pager.getChildCount() - 1); pager.onPage.run();
    LinearLayout dock = new LinearLayout(this); dock.setBackground(round(0x55FFFFFF, dp(32))); dock.setPadding(0, dp(12), 0, dp(12));
    for (int d = 0; d < Math.min(DOCK, order.size()); d++) dock.addView(icon(order.get(d), false), new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(dp(12), dp(4), dp(12), dp(12));
    home.addView(dock, lp);
  }

  void open(final String key, View v) {
    if (card != null) return;
    int[] a = new int[2], r = new int[2]; v.getLocationInWindow(a); root.getLocationInWindow(r);
    from = new Rect(a[0] - r[0], a[1] - r[1], a[0] - r[0] + v.getWidth(), a[1] - r[1] + v.getHeight());
    fromIcon = icons.get(key).getConstantState().newDrawable();
    zoom(true, new Runnable() { public void run() {
      try {
        pending = true;
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName.unflattenFromString(key)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            ActivityOptions.makeCustomAnimation(MainActivity.this, android.R.anim.fade_in, 0).toBundle());
      } catch (Exception e) { pending = false; build(); Toast.makeText(MainActivity.this, "Can't open app", Toast.LENGTH_SHORT).show(); }
    } });
  }

  /** Icon grows into a window (open) or shrinks back (close) while home blurs and scales. */
  void zoom(final boolean opening, final Runnable end) {
    if (from == null) return;
    final FrameLayout c = new FrameLayout(this); card = c;
    final GradientDrawable bg = round(0xFF181B24, 0); c.setBackground(bg);
    final ImageView img = new ImageView(this); img.setImageDrawable(fromIcon);
    c.addView(img, new FrameLayout.LayoutParams(from.width(), from.height(), Gravity.CENTER));
    root.addView(c, new FrameLayout.LayoutParams(from.width(), from.height()));
    ValueAnimator a = ValueAnimator.ofFloat(opening ? 0 : 1, opening ? 1 : 0);
    a.setDuration(prefs.getInt("speed", 380)); a.setInterpolator(new DecelerateInterpolator(1.8f));
    a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(ValueAnimator x) {
      float t = (Float) x.getAnimatedValue();
      FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) c.getLayoutParams();
      p.width = (int) (from.width() + (root.getWidth() - from.width()) * t);
      p.height = (int) (from.height() + (root.getHeight() - from.height()) * t);
      c.setLayoutParams(p);
      c.setTranslationX(from.left * (1 - t)); c.setTranslationY(from.top * (1 - t));
      bg.setCornerRadius(dp(14) + dp(20) * t);
      img.setAlpha(1 - t * .8f); img.setScaleX(1 + t); img.setScaleY(1 + t);
      home.setScaleX(1 - .1f * t); home.setScaleY(1 - .1f * t);
      blur(home, 30 * t);
    } });
    a.addListener(new AnimatorListenerAdapter() { public void onAnimationEnd(Animator x) {
      if (end != null) end.run(); else { root.removeView(c); card = null; blur(home, 0); }
    } });
    a.start();
  }
  /** Real blur on Android 12+. Reflection keeps older phones safe. */
  void blur(View v, float radius) {
    if (Build.VERSION.SDK_INT < 31 || !prefs.getBoolean("blur", true)) return;
    try {
      Class<?> fx = Class.forName("android.graphics.RenderEffect");
      Object e = radius < 1 ? null : fx.getMethod("createBlurEffect", float.class, float.class, Shader.TileMode.class).invoke(null, radius, radius, Shader.TileMode.CLAMP);
      View.class.getMethod("setRenderEffect", fx).invoke(v, e);
    } catch (Exception ignored) { }
  }

  void showGuide(final int n) {
    step = n;
    final int step = n;
    final String[][] s = {
      {"Welcome to ZecyOS", "A clean, simple home screen.\nFirst update (beta)."},
      {"How to use ZecyOS", "• Swipe left or right for app pages\n• Tap an app to open it\n• Hold the screen to edit home\n• Tap 2 apps to swap them\n• Tap the gear for Zecy Settings"},
      {"ZecyOS Requirements", "• Android 6.0 or newer\n• Android 12+ for blur\n\nYour phone: Android " + Build.VERSION.RELEASE},
      {"Make ZecyOS your home", "Tap the button below and choose ZecyOS."},
      {"You're ready!", "Enjoy ZecyOS."}};
    if (guide != null) root.removeView(guide);
    LinearLayout g = new LinearLayout(this); g.setOrientation(LinearLayout.VERTICAL); g.setGravity(Gravity.CENTER);
    g.setPadding(dp(28), dp(28), dp(28), dp(28)); g.setBackgroundColor(0xF20E1020); g.setClickable(true);
    g.addView(text((step + 1) + " / " + s.length, 13));
    g.addView(text(s[step][0], 28));
    TextView body = text(s[step][1], 17); body.setPadding(0, dp(20), 0, dp(32)); g.addView(body);
    if (step == 3) {
      Button set = new Button(this); set.setText("Set as default launcher");
      set.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } });
      g.addView(set);
    }
    Button next = new Button(this); next.setText(step == 4 ? "Start" : "Next");
    next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      if (step < 4) showGuide(step + 1); else { prefs.edit().putBoolean("seen", true).apply(); MainActivity.this.step = 0; build(); }
    } });
    g.addView(next);
    guide = g; root.addView(g);
  }
}
