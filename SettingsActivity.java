package com.zecy.os;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class SettingsActivity extends Activity {
  SharedPreferences p;
  static LinearLayout page(Activity a, String title) {
    LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL);
    int d = Ui.dp(a, 16); l.setPadding(d, d * 2, d, d * 2);
    TextView t = Ui.text(a, title, 32); t.setGravity(Gravity.LEFT); l.addView(t);
    ScrollView s = new ScrollView(a); s.setBackgroundColor(0xFF0B0D17); s.setFitsSystemWindows(true); s.addView(l);
    a.setContentView(s); return l;
  }
  static LinearLayout card(LinearLayout page, String name) {
    Context c = page.getContext();
    TextView t = Ui.text(c, name, 13); t.setTextColor(0xFF8FA8FF); t.setGravity(Gravity.LEFT); t.setPadding(Ui.dp(c, 8), Ui.dp(c, 20), 0, Ui.dp(c, 8)); page.addView(t);
    LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(Ui.round(0xFF191C2B, Ui.dp(c, 24)));
    l.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 4)); page.addView(l, -1, -2); return l;
  }
  static LinearLayout row(LinearLayout card, String name, View.OnClickListener click) {
    Context c = card.getContext();
    LinearLayout r = new LinearLayout(c); r.setGravity(Gravity.CENTER_VERTICAL); r.setMinimumHeight(Ui.dp(c, 58));
    TextView t = Ui.text(c, name, 16); t.setGravity(Gravity.LEFT); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    r.setOnClickListener(click); card.addView(r, -1, -2); return r;
  }
  protected void onCreate(Bundle b) { super.onCreate(b); p = getSharedPreferences("z", 0); draw(); }
  void draw() {
    LinearLayout l = page(this, "Zecy Settings");
    LinearLayout c = card(l, "Look and feel");
    link(c, "Style OS (open and close)", new Runnable() { public void run() { startActivity(new Intent(SettingsActivity.this, StyleActivity.class)); } });
    toggle(c, "Blur (Android 12+)", "blur", true); toggle(c, "App names", "labels", true);
    choice(c, "Grid columns", "cols", 4, new int[]{4, 5}, new String[]{"4", "5"});
    c = card(l, "Dock");
    choice(c, "Dock apps", "dock", 4, new int[]{3, 4, 5}, new String[]{"3", "4", "5"});
    choice(c, "Dock style", "dockStyle", 0, new int[]{0, 1, 2}, new String[]{"Glass", "Dark", "Clear"});
    c = card(l, "Widgets (up to 4)");
    for (int i = 0; i < MainActivity.WIDGETS.length; i++) toggle(c, MainActivity.WIDGETS[i], "w" + i, i < 2);
    c = card(l, "General");
    link(c, "Default launcher", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } });
    link(c, "Show welcome guide", new Runnable() { public void run() { p.edit().remove("seen").apply(); finish(); } });
    link(c, "Reset app order", new Runnable() { public void run() { p.edit().remove("order").apply(); } });
  }
  void link(LinearLayout c, String name, final Runnable r) {
    row(c, name, new View.OnClickListener() { public void onClick(View v) { r.run(); } }).addView(Ui.text(this, "›", 24));
  }
  void toggle(LinearLayout c, String name, final String key, boolean def) {
    final Switch s = new Switch(this); s.setChecked(p.getBoolean(key, def));
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton v, boolean on) { p.edit().putBoolean(key, on).apply(); } });
    row(c, name, new View.OnClickListener() { public void onClick(View v) { s.toggle(); } }).addView(s);
  }
  void choice(LinearLayout c, String name, final String key, int def, final int[] values, String[] names) {
    int at = 0; for (int i = 0; i < values.length; i++) if (values[i] == p.getInt(key, def)) at = i;
    final int next = values[(at + 1) % values.length];
    row(c, name, new View.OnClickListener() { public void onClick(View v) { p.edit().putInt(key, next).apply(); draw(); } }).addView(Ui.text(this, names[at] + "  ›", 15));
  }
}
