package com.zecy.os;
import android.content.Context;
import android.view.*;
import android.widget.Scroller;

/** Horizontal home pages with snap. */
public class Pager extends ViewGroup {
  int page; float downX, downY, lastX; final Scroller scroller; final int slop; Runnable onPage;
  Pager(Context c) { super(c); scroller = new Scroller(c); slop = ViewConfiguration.get(c).getScaledTouchSlop(); }
  protected void onMeasure(int w, int h) {
    super.onMeasure(w, h);
    for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(w, h);
  }
  protected void onLayout(boolean b, int l, int t, int r, int bt) {
    int w = r - l;
    for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(i * w, 0, (i + 1) * w, bt - t);
    scrollTo(page * w, 0);
  }
  public boolean onInterceptTouchEvent(MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = lastX = e.getX(); downY = e.getY(); scroller.forceFinished(true); }
    return e.getAction() == MotionEvent.ACTION_MOVE && Math.abs(e.getX() - downX) > slop
        && Math.abs(e.getX() - downX) > Math.abs(e.getY() - downY);
  }
  public boolean onTouchEvent(MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
    if (e.getAction() == MotionEvent.ACTION_MOVE) { scrollBy((int) (lastX - e.getX()), 0); lastX = e.getX(); }
    else {
      float d = e.getX() - downX;
      go(Math.abs(d) > getWidth() / 5 ? page + (d < 0 ? 1 : -1) : page);
    }
    return true;
  }
  void go(int p) {
    page = Math.max(0, Math.min(p, getChildCount() - 1));
    scroller.startScroll(getScrollX(), 0, page * getWidth() - getScrollX(), 0, 300);
    invalidate();
    if (onPage != null) onPage.run();
  }
  public void computeScroll() { if (scroller.computeScrollOffset()) { scrollTo(scroller.getCurrX(), 0); postInvalidate(); } }

  /** Cell grid shared by icons and widgets so they line up. Tag = {col,row,spanX,spanY}. */
  static class Grid extends ViewGroup {
    final int cols, rows; int icon, label;
    Grid(Context c, int cols, int rows) { super(c); this.cols = cols; this.rows = rows; }
    void add(View v, int col, int row, int sx, int sy) { v.setTag(new int[]{col, row, sx, sy}); addView(v); }
    protected void onLayout(boolean b, int l, int t, int r, int bt) {
      int w = (r - l) / cols, h = (bt - t) / rows;
      for (int i = 0; i < getChildCount(); i++) {
        View v = getChildAt(i); int[] p = (int[]) v.getTag();
        if (p[2] > 1) { int x = Math.max(0, (w - icon) / 2), y = Math.max(0, (h - icon - label) / 2); v.setPadding(x, y, x, y + label); }
        v.measure(MeasureSpec.makeMeasureSpec(w * p[2], MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h * p[3], MeasureSpec.EXACTLY));
        v.layout(p[0] * w, p[1] * h, (p[0] + p[2]) * w, (p[1] + p[3]) * h);
      }
    }
  }
}
