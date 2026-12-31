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
  static final String[] WIDGETS = {"Clock", "Battery", "Calendar", "Storage", "Greeting"};
  final Handler handler = new Handler(); Drawer drawer; float startX, startY; Runnable launch;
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
  protected void onStop() {
    super.onStop();
    if (launch != null) { handler.removeCallbacks(launch); launch = null; pending = false; }
  }
  protected void onResume() {
    super.onResume();
    load(); build();
    if (!prefs.getBoolean("seen", false)) showGuide(step);
    if (pending) { pending = false; root.post(new Runnable() { public void run() { close(); } }); }
  }
  protected void onNewIntent(Intent i) { super.onNewIntent(i); if (launch != null) { handler.removeCallbacks(launch); launch = null; pending = false; build(); }
    if (!pending && hasWindowFocus()) { editing = false; pager.page = 0; build(); } }
  public void onBackPressed() { if (drawer != null) { root.removeView(drawer); drawer = null; } else if (editing) { editing = false; picked = null; build(); } }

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
    for (ResolveInfo r : list) if (!r.activityInfo.name.endsWith(".MainActivity") || !r.activityInfo.packageName.equals(getPackageName()))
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

  View widget(int kind) {
    LinearLayout w = new LinearLayout(this); w.setOrientation(LinearLayout.VERTICAL); w.setGravity(Gravity.CENTER);
    int[][] colors = {{0xEE343848, 0xEE10121C}, {0xEE3DDC97, 0xEE0F8F6B}, {0xEEFF7A7A, 0xEED63A5B}, {0xEFA98BFF, 0xEE5B45D6}, {0xEEFFB35C, 0xEEF0682E}};
    w.setBackground(Ui.grad(colors[kind][0], colors[kind][1], dp(26)));
    Date now = new Date(); String big, small;
    if (kind == 0) {
      TextClock c = new TextClock(this); c.setTextSize(34); c.setTextColor(Color.WHITE); c.setGravity(Gravity.CENTER); w.addView(c);
      w.addView(text(new java.text.SimpleDateFormat("EEEE").format(now), 13));
    } else {
      if (kind == 1) { big = ((BatteryManager) getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%"; small = "Battery"; }
      else if (kind == 2) { big = new java.text.SimpleDateFormat("d").format(now); small = new java.text.SimpleDateFormat("MMMM yyyy").format(now); }
      else if (kind == 3) { StatFs f = new StatFs(Environment.getDataDirectory().getPath()); big = f.getAvailableBytes() / 1000000000L + " GB"; small = "Free storage"; }
      else { int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); big = h < 12 ? "Morning" : h < 18 ? "Afternoon" : "Evening"; small = "Good to see you"; }
      w.addView(text(big, kind == 4 ? 24 : 34)); w.addView(text(small, 13));
    }
    FrameLayout f = new FrameLayout(this); f.addView(w); f.setOnLongClickListener(edit); return f;
  }

  void build() {
    int keep = pager == null ? 0 : pager.page;
    root.removeAllViews(); guide = null; drawer = null;
    if (card != null) ((ViewGroup) card.getParent()).removeView(card);
    card = null;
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
    int cols = prefs.getInt("cols", 4), rows = 6, dockSize = prefs.getInt("dock", 4), i = Math.min(dockSize, order.size());
    boolean labelsOn = prefs.getBoolean("labels", true);
    do {
      Pager.Grid g = new Pager.Grid(this, cols, rows);
      int cell = 0;
      g.icon = dp(cols == 5 ? 50 : 58); g.label = labelsOn ? dp(16) : 0;
      if (pager.getChildCount() == 0) {
        int n = 0;
        for (int k = 0; k < WIDGETS.length && n < 4; k++) if (prefs.getBoolean("w" + k, k < 2)) {
          g.add(widget(k), n % 2 * 2, n / 2 * 2, n % 2 == 0 ? 2 : cols - 2, 2); n++;
        }
        cell = (n + 1) / 2 * 2 * cols;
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
    LinearLayout dock = new LinearLayout(this); int style = prefs.getInt("dockStyle", 0); dock.setBackground(round(style == 0 ? 0x55FFFFFF : style == 1 ? 0xCC10121C : 0, dp(32))); dock.setPadding(0, dp(12), 0, dp(12));
    for (int d = 0; d < Math.min(dockSize, order.size()); d++) dock.addView(icon(order.get(d), false), new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(dp(12), dp(4), dp(12), dp(12));
    home.addView(dock, lp);
  }

  void open(final String key, View v) {
    if (card != null) return;
    int[] a = new int[2]; v.getLocationInWindow(a);
    from = new Rect(a[0], a[1], a[0] + v.getWidth(), a[1] + v.getHeight());
    fromIcon = icons.get(key);
    ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0);
    launch = new Runnable() { public void run() {
      launch = null;
      try {
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName.unflattenFromString(key))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED | Intent.FLAG_ACTIVITY_NO_ANIMATION),
            ActivityOptions.makeCustomAnimation(MainActivity.this, 0, 0).toBundle());
        overridePendingTransition(0, 0);
      } catch (Exception e) { pending = false; build(); Toast.makeText(MainActivity.this, "Can't open app", Toast.LENGTH_SHORT).show(); }
    } };
    card = Anim.run(this, fromIcon, from, true, home, new Runnable() { public void run() {
      pending = true; handler.postDelayed(launch, prefs.getInt("hold", 1000));
    } });
  }
  void close() {
    if (from == null) return;
    card = Anim.run(this, fromIcon, from, false, home, new Runnable() { public void run() {
      ((ViewGroup) card.getParent()).removeView(card); card = null; Anim.blur(prefs, home, 0);
    } });
  }
  public boolean dispatchTouchEvent(MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) { startX = e.getX(); startY = e.getY(); }
    float up = startY - e.getY();
    if (e.getAction() == MotionEvent.ACTION_UP && up > dp(100) && up > 2 * Math.abs(e.getX() - startX)
        && !editing && drawer == null && guide == null && card == null) {
      drawer = new Drawer(this); root.addView(drawer);
      drawer.setTranslationY(root.getHeight()); drawer.animate().translationY(0).setDuration(350).setInterpolator(new DecelerateInterpolator(2));
    }
    return super.dispatchTouchEvent(e);
  }

  void showGuide(final int n) {
    step = n;
    final String[][] s = {
      {"✦", "Welcome to ZecyOS", "A clean home screen with a smooth feel."},
      {"☝", "How to use ZecyOS", "Swipe sideways for pages\nSwipe up for all apps\nHold to edit home\nTap the gear for Zecy Settings"},
      {"✓", "Requirements", "Android 6.0 or newer\nAndroid 12+ for blur\nYour phone: Android " + Build.VERSION.RELEASE},
      {"⌂", "Make it your home", "Set ZecyOS as your default launcher."},
      {"★", "You’re ready", "Try Style OS to shape your animations."}};
    final int[][] colors = {{0xFF4527A0, 0xFF0B1026}, {0xFF00695C, 0xFF07131F}, {0xFF1565C0, 0xFF0B1026}, {0xFFAD1457, 0xFF17091F}, {0xFF6A1B9A, 0xFF0B1026}};
    if (guide != null) root.removeView(guide);
    LinearLayout g = new LinearLayout(this); g.setOrientation(LinearLayout.VERTICAL); g.setGravity(Gravity.CENTER_HORIZONTAL);
    g.setPadding(dp(28), dp(56), dp(28), dp(28)); g.setBackground(Ui.grad(colors[n][0], colors[n][1], 0)); g.setClickable(true);
    TextView badge = text(s[n][0], 48); badge.setBackground(round(0x33FFFFFF, dp(36))); g.addView(badge, dp(112), dp(112));
    TextView title = text(s[n][1], 30); title.setPadding(0, dp(28), 0, dp(20)); g.addView(title);
    TextView body = text(s[n][2], 17); body.setLineSpacing(dp(10), 1); body.setPadding(dp(20), dp(24), dp(20), dp(24));
    body.setBackground(round(0x1FFFFFFF, dp(28))); g.addView(body, -1, -2);
    g.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
    String d = ""; for (int k = 0; k < s.length; k++) d += k == n ? "━ " : "• ";
    TextView progress = text(d, 16); progress.setPadding(0, 0, 0, dp(16)); g.addView(progress);
    if (n == 3) g.addView(Ui.pill(this, "Set as default", new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } }), -1, -2);
    TextView next = Ui.pill(this, n == 4 ? "Start" : "Continue", new View.OnClickListener() { public void onClick(View v) {
      if (n < 4) showGuide(n + 1); else { prefs.edit().putBoolean("seen", true).apply(); step = 0; build(); }
    } });
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(10); g.addView(next, lp);
    for (int k = 0; k < g.getChildCount(); k++) {
      View v = g.getChildAt(k); v.setAlpha(0); v.setTranslationY(dp(40));
      v.animate().alpha(1).translationY(0).setStartDelay(k * 70).setDuration(420).setInterpolator(new DecelerateInterpolator(2));
    }
    badge.setScaleX(.4f); badge.setScaleY(.4f); badge.animate().scaleX(1).scaleY(1);
    guide = g; root.addView(g);
  }
}
