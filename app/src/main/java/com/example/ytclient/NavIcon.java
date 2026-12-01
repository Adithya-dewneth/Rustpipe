package com.example.ytclient;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** A bottom-bar button whose icon is drawn with Canvas (no image files, works on API 19). */
public class NavIcon extends View {
    public static final int HOME = 0, SEARCH = 1, SUBS = 2, LIBRARY = 3, MENU = 4;

    private final int type;
    private String label;
    private boolean selected;
    private boolean modern;
    private float sel; // 0..1, animated in modern mode
    private ValueAnimator anim;

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();
    private final float density;

    public NavIcon(Context c, int type, String label) {
        super(c);
        this.type = type;
        this.label = label;
        density = c.getResources().getDisplayMetrics().density;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2f);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
        pill.setStyle(Paint.Style.FILL);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(10f * c.getResources().getDisplayMetrics().scaledDensity);
        setClickable(true);
    }

    public void setModern(boolean m) {
        modern = m;
        sel = selected ? 1f : 0f;
        invalidate();
    }

    public void setLabel(String l) {
        label = l;
        invalidate();
    }

    public void setSelectedItem(boolean s) {
        if (selected == s) return;
        selected = s;
        if (anim != null) anim.cancel();
        if (modern) {
            anim = ValueAnimator.ofFloat(sel, s ? 1f : 0f);
            anim.setDuration(200);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    sel = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        } else {
            sel = s ? 1f : 0f;
            invalidate();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    @Override
    protected void onDraw(Canvas c) {
        int col = lerp(0xFF9E9E9E, 0xFFFFFFFF, sel);
        stroke.setColor(col);
        fill.setColor(col);
        text.setColor(col);

        float icon = 24f * density;
        float left = (getWidth() - icon) / 2f;
        float top = 6f * density;

        if (modern && sel > 0f) {
            pill.setColor(0xFFFFFFFF);
            pill.setAlpha((int) (46 * sel));
            float cx = getWidth() / 2f;
            float cy = top + icon / 2f;
            float hw = 30f * density * (0.6f + 0.4f * sel);
            float hh = 16f * density;
            pillRect.set(cx - hw, cy - hh, cx + hw, cy + hh);
            c.drawRoundRect(pillRect, hh, hh, pill);
        }

        c.save();
        c.translate(left, top);
        float s = icon / 24f;
        c.scale(s, s);
        if (modern) {
            float k = 1f + 0.1f * sel;
            c.scale(k, k, 12f, 12f);
        }
        switch (type) {
            case HOME: {
                Path roof = new Path();
                roof.moveTo(3, 11); roof.lineTo(12, 3); roof.lineTo(21, 11);
                c.drawPath(roof, stroke);
                Path body = new Path();
                body.moveTo(5, 10); body.lineTo(5, 20); body.lineTo(19, 20); body.lineTo(19, 10);
                c.drawPath(body, stroke);
                c.drawRect(10, 14, 14, 20, stroke);
                break;
            }
            case SEARCH:
                c.drawCircle(10, 10, 6, stroke);
                c.drawLine(14.5f, 14.5f, 20, 20, stroke);
                break;
            case SUBS: {
                c.drawLine(5, 3, 19, 3, stroke);
                c.drawRoundRect(new RectF(3, 6, 21, 20), 2, 2, stroke);
                Path tri = new Path();
                tri.moveTo(10, 10); tri.lineTo(10, 16); tri.lineTo(15, 13); tri.close();
                c.drawPath(tri, fill);
                break;
            }
            case LIBRARY: {
                c.drawLine(4, 6, 20, 6, stroke);
                c.drawLine(4, 12, 20, 12, stroke);
                c.drawLine(4, 18, 12, 18, stroke);
                Path tri = new Path();
                tri.moveTo(15, 15); tri.lineTo(15, 21); tri.lineTo(20, 18); tri.close();
                c.drawPath(tri, fill);
                break;
            }
            default:
                c.drawCircle(12, 5, 2, fill);
                c.drawCircle(12, 12, 2, fill);
                c.drawCircle(12, 19, 2, fill);
                break;
        }
        c.restore();

        if (label != null) {
            c.drawText(label, getWidth() / 2f, top + icon + 14f * density, text);
        }
    }
}
