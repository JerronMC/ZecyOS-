package com.zecy.os;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** All apps: search box, list, A-Z strip. */
class Drawer extends LinearLayout {
  final List<String> all = new ArrayList<>(), shown = new ArrayList<>();
  Drawer(final MainActivity m) {
    super(m); setOrientation(VERTICAL); setBackgroundColor(0xF2101224); setClickable(true); setFitsSystemWindows(true);
    int d = Ui.dp(m, 16); setPadding(d, d, d / 2, 0);
    all.addAll(m.order);
    Collections.sort(all, new Comparator<String>() { public int compare(String a, String b) { return m.labels.get(a).compareToIgnoreCase(m.labels.get(b)); } });
    shown.addAll(all);
    final BaseAdapter ad = new BaseAdapter() {
      public int getCount() { return shown.size(); }
      public Object getItem(int i) { return shown.get(i); }
      public long getItemId(int i) { return i; }
      public View getView(int i, View old, ViewGroup parent) {
        final String k = shown.get(i);
        LinearLayout row = new LinearLayout(m); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, Ui.dp(m, 8), 0, Ui.dp(m, 8));
        final ImageView img = new ImageView(m); img.setImageDrawable(m.icons.get(k));
        row.addView(img, Ui.dp(m, 48), Ui.dp(m, 48));
        TextView t = Ui.text(m, m.labels.get(k), 16); t.setPadding(Ui.dp(m, 16), 0, 0, 0); row.addView(t);
        row.setOnClickListener(new OnClickListener() { public void onClick(View v) { m.open(k, img); } });
        return row;
      }
    };
    EditText search = new EditText(m); search.setHint("Search apps"); search.setSingleLine();
    search.setTextColor(-1); search.setHintTextColor(0x99FFFFFF); search.setBackground(Ui.round(0x26FFFFFF, Ui.dp(m, 26)));
    search.setPadding(d, d * 3 / 4, d, d * 3 / 4); addView(search, -1, -2);
    LinearLayout body = new LinearLayout(m); addView(body, new LayoutParams(-1, 0, 1));
    final ListView list = new ListView(m); list.setDivider(null); list.setAdapter(ad); list.setVerticalScrollBarEnabled(false);
    body.addView(list, new LayoutParams(0, -1, 1));
    final String az = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    LinearLayout strip = new LinearLayout(m); strip.setOrientation(VERTICAL);
    for (char ch : az.toCharArray()) strip.addView(Ui.text(m, "" + ch, 10), new LayoutParams(-1, 0, 1));
    body.addView(strip, Ui.dp(m, 28), -1);
    strip.setOnTouchListener(new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) {
      char ch = az.charAt(Math.max(0, Math.min(26, (int) (e.getY() * 27 / v.getHeight()))));
      int i = 0;
      while (ch != '#' && i < shown.size() - 1 && Character.toUpperCase(m.labels.get(shown.get(i)).charAt(0)) < ch) i++;
      list.setSelection(i); return true;
    } });
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
      public void afterTextChanged(Editable e) { }
      public void onTextChanged(CharSequence s, int a, int b, int c) {
        shown.clear();
        for (String k : all) if (m.labels.get(k).toLowerCase().contains(s.toString().toLowerCase())) shown.add(k);
        ad.notifyDataSetChanged();
      }
    });
  }
}
