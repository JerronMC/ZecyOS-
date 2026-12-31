package com.zecy.os;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class SettingsActivity extends Activity {
  SharedPreferences p; LinearLayout list;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("z", 0);
    list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(40, 60, 40, 40);
    list.setFitsSystemWindows(true);
    ScrollView s = new ScrollView(this); s.addView(list); setContentView(s);
    draw();
  }
  void draw() {
    list.removeAllViews();
    TextView t = new TextView(this); t.setText("Zecy Settings"); t.setTextSize(30); list.addView(t);
    toggle("Widgets", "widgets"); toggle("App names", "labels"); toggle("Blur (Android 12+)", "blur");
    row("Grid columns: " + p.getInt("cols", 4), new Runnable() { public void run() { p.edit().putInt("cols", p.getInt("cols", 4) == 4 ? 5 : 4).apply(); } });
    final int speed = p.getInt("speed", 380);
    row("Animation: " + (speed == 380 ? "Normal" : speed > 380 ? "Slow" : "Fast"), new Runnable() { public void run() {
      p.edit().putInt("speed", speed == 380 ? 600 : speed == 600 ? 250 : 380).apply(); } });
    row("Reset app order", new Runnable() { public void run() { p.edit().remove("order").apply(); } });
    row("Show welcome guide again", new Runnable() { public void run() { p.edit().remove("seen").apply(); finish(); } });
    row("Default launcher", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } });
    TextView v = new TextView(this); v.setText("\nZecyOS 1.0 beta"); list.addView(v);
  }
  void toggle(String name, final String key) {
    row(name + ": " + (p.getBoolean(key, true) ? "On" : "Off"), new Runnable() { public void run() {
      p.edit().putBoolean(key, !p.getBoolean(key, true)).apply(); } });
  }
  void row(String s, final Runnable r) {
    Button b = new Button(this); b.setText(s); b.setAllCaps(false);
    b.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { r.run(); if (!isFinishing()) draw(); } });
    list.addView(b);
  }
}
