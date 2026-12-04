package com.aegis.hangman;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

public class GallowsView extends View {
  final Paint wood = new Paint(Paint.ANTI_ALIAS_FLAG), rope = new Paint(Paint.ANTI_ALIAS_FLAG),
      body = new Paint(Paint.ANTI_ALIAS_FLAG), face = new Paint(Paint.ANTI_ALIAS_FLAG), conf = new Paint();
  final RectF rf = new RectF();
  int wrong; float anim = 1f; boolean won, lost;
  final ArrayList<float[]> parts = new ArrayList<>(); // x,y,vx,vy,size,colorIdx
  long last;
  static final int[] COL = {0xFFFFC857, 0xFF3DDC97, 0xFFFF5A5F, 0xFF6C8CFF, 0xFFFF8AD8};

  public GallowsView(Context c) {
    super(c);
    for (Paint p : new Paint[]{wood, rope, body, face}) { p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); }
    wood.setColor(0xFF8D6E63); rope.setColor(0xFFD7CCC8); body.setColor(Ui.TEXT); face.setColor(Ui.TEXT);
  }

  public void set(int w, boolean won, boolean lost, boolean animate) {
    boolean grew = animate && w > wrong;
    wrong = w; this.won = won; this.lost = lost;
    body.setColor(lost ? Ui.BAD : Ui.TEXT); face.setColor(lost ? Ui.BAD : Ui.TEXT);
    if (grew) {
      anim = 0f;
      ValueAnimator a = ValueAnimator.ofFloat(0f, 1f); a.setDuration(350);
      a.addUpdateListener(v -> { anim = (Float) v.getAnimatedValue(); invalidate(); });
      a.start();
    } else anim = 1f;
    if (won && animate) burst();
    invalidate();
  }

  void burst() {
    Random r = new Random(); int W = Math.max(getWidth(), 600), H = Math.max(getHeight(), 600);
    for (int i = 0; i < 70; i++)
      parts.add(new float[]{r.nextFloat() * W, -r.nextFloat() * H * 0.5f, (r.nextFloat() - 0.5f) * 120,
          120 + r.nextFloat() * 220, Ui.dp(getContext(), 5 + r.nextInt(6)), r.nextInt(COL.length)});
    last = 0;
  }

  void seg(Canvas c, int n, float x1, float y1, float x2, float y2) {
    if (wrong < n) return;
    float s = (wrong == n) ? anim : 1f;
    c.drawLine(x1, y1, x1 + (x2 - x1) * s, y1 + (y2 - y1) * s, body);
  }

  void drawFace(Canvas c, float x, float y, float r) {
    float e = r * 0.35f, ey = y - r * 0.2f, k = r * 0.15f;
    if (lost) {
      for (int s = -1; s <= 1; s += 2) {
        float ex = x + s * e;
        c.drawLine(ex - k, ey - k, ex + k, ey + k, face); c.drawLine(ex - k, ey + k, ex + k, ey - k, face);
      }
    } else {
      face.setStyle(Paint.Style.FILL);
      c.drawCircle(x - e, ey, r * 0.08f, face); c.drawCircle(x + e, ey, r * 0.08f, face);
      face.setStyle(Paint.Style.STROKE);
    }
    if (won) { rf.set(x - r * .45f, y - r * .15f, x + r * .45f, y + r * .5f); c.drawArc(rf, 20, 140, false, face); }
    else if (lost) { rf.set(x - r * .4f, y + r * .3f, x + r * .4f, y + r * .9f); c.drawArc(rf, 200, 140, false, face); }
    else c.drawLine(x - r * .3f, y + r * .4f, x + r * .3f, y + r * .4f, face);
  }

  @Override protected void onDraw(Canvas c) {
    float W = getWidth(), H = getHeight(), sw = Math.min(W, H) * 0.035f;
    wood.setStrokeWidth(sw * 1.6f); rope.setStrokeWidth(sw * 0.7f); body.setStrokeWidth(sw); face.setStrokeWidth(sw * 0.6f);
    float bx = W * 0.22f, by = H * 0.95f, top = H * 0.05f, cx = W * 0.62f;
    c.drawLine(W * 0.08f, by, W * 0.55f, by, wood);
    c.drawLine(bx, by, bx, top, wood);
    c.drawLine(bx - sw, top, cx + sw, top, wood);
    c.drawLine(bx, top + H * 0.14f, bx + W * 0.12f, top, wood);
    float ry = top + H * 0.12f, hr = Math.min(W * 0.09f, H * 0.08f), cy = ry + hr;
    c.drawLine(cx, top, cx, ry, rope);
    if (wrong >= 1) {
      float s = wrong == 1 ? anim : 1f;
      c.drawCircle(cx, cy, hr * s, body);
      if (s > 0.9f) drawFace(c, cx, cy, hr);
    }
    float ny = cy + hr, hy = ny + H * 0.2f, ay = ny + H * 0.04f, ax = W * 0.13f, lx = W * 0.1f;
    seg(c, 2, cx, ny, cx, hy);
    seg(c, 3, cx, ay, cx - ax, ay + H * 0.1f);
    seg(c, 4, cx, ay, cx + ax, ay + H * 0.1f);
    seg(c, 5, cx, hy, cx - lx, hy + H * 0.2f);
    seg(c, 6, cx, hy, cx + lx, hy + H * 0.2f);

    if (!parts.isEmpty()) {
      long now = System.nanoTime();
      float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1e9f); last = now;
      conf.setStyle(Paint.Style.FILL);
      Iterator<float[]> it = parts.iterator();
      while (it.hasNext()) {
        float[] p = it.next();
        p[0] += p[2] * dt; p[1] += p[3] * dt;
        conf.setColor(COL[(int) p[5]]);
        c.drawRect(p[0], p[1], p[0] + p[4], p[1] + p[4] * 0.6f, conf);
        if (p[1] > H) it.remove();
      }
      if (parts.isEmpty()) last = 0; else postInvalidateOnAnimation();
    }
  }
}
