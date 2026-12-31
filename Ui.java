package com.zecy.os;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.TextView;

class Ui {
  static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density); }
  static GradientDrawable round(int color, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(r); return g; }
  static GradientDrawable grad(int a, int b, float r) { GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b}); g.setCornerRadius(r); return g; }
  static TextView text(Context c, String s, int size) {
    TextView t = new TextView(c); t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER); return t;
  }
  static TextView pill(Context c, String s, View.OnClickListener l) {
    TextView t = text(c, s, 16); t.setPadding(dp(c, 24), dp(c, 14), dp(c, 24), dp(c, 14));
    t.setBackground(grad(0xFF6C63FF, 0xFF3D8BFF, dp(c, 30))); t.setOnClickListener(l); return t;
  }
}
