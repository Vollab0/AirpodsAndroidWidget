package app.ecouteurs.batterie;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

final class AndroidPen implements Pen {
    private static final Typeface SYSTEM_STRONG = Typeface.create("sans-serif-medium", Typeface.NORMAL), SYSTEM_NORMAL = Typeface.create("sans-serif", Typeface.NORMAL);
    private static Typeface strong, normal;
    private boolean system;
    private static final Bitmap[] IMAGES = new Bitmap[2];
    private final Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    AndroidPen(Context context, Canvas c) {
        this.c = c;
        if (strong != null) return;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        IMAGES[BUD] = BitmapFactory.decodeResource(context.getResources(), R.drawable.bud, o);
        IMAGES[BOX] = BitmapFactory.decodeResource(context.getResources(), R.drawable.box, o);
        normal = Typeface.createFromAsset(context.getAssets(), "rubik-regular.ttf");
        strong = Typeface.createFromAsset(context.getAssets(), "rubik-medium.ttf");
    }

    private Paint fill(int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); return p; }

    public void glass(float w, float h, float r, int top, int bottom, int edge) {
        fill(0xFF000000).setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1);
        p.setColor(edge);
        c.drawRoundRect(new RectF(.5f, .5f, w - .5f, h - .5f), r - .5f, r - .5f, p);
    }

    public void ellipse(float cx, float cy, float rx, float ry, int color) {
        c.drawOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), fill(color));
    }

    public void arc(float cx, float cy, float r, float stroke, float start, float sweep, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), start, sweep, false, p);
    }

    public void polygon(float[] xy, int color) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        c.drawPath(path, fill(color));
    }

    public void image(int which, float cx, float cy, float size, boolean fixedHeight, boolean mirror, float alpha) {
        Bitmap b = IMAGES[which];
        if (b == null) return;
        float k = size / (fixedHeight ? b.getHeight() : b.getWidth()), w = b.getWidth() * k / 2, h = b.getHeight() * k / 2;
        c.save();
        c.translate(cx, cy);
        if (mirror) c.scale(-1, 1);
        fill(0xFF000000).setAlpha(Math.round(255 * alpha));
        c.drawBitmap(b, null, new RectF(-w, -h, w, h), p);
        c.restore();
    }

    public void font(int which) { system = which == SYSTEM; }

    public void panel(float x, float y, float w, float h, float r, int from, int to, int edge) {
        RectF box = new RectF(x, y, x + w, y + h);
        fill(0xFF000000).setShader(new LinearGradient(x, y, x + w, y + h * .5f, from, to, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, r, r, p);
        p.setShader(null);
        if (edge == 0) return;
        edge(edge);
        box.inset(.5f, .5f);
        c.drawRoundRect(box, r - .5f, r - .5f, p);
    }

    public void sheet(float x, float y, float w, float h, float r, int from, int to, int edge) {
        Path path = new Path();
        path.moveTo(x, y + h);
        path.lineTo(x, y + r);
        path.arcTo(new RectF(x, y, x + 2 * r, y + 2 * r), 180, 90);
        path.arcTo(new RectF(x + w - 2 * r, y, x + w, y + 2 * r), 270, 90);
        path.lineTo(x + w, y + h);
        fill(0xFF000000).setShader(new LinearGradient(0, y, 0, y + h, from, to, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        if (edge == 0) return;
        edge(edge);
        c.drawPath(path, p);
    }

    private void edge(int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1);
        p.setColor(color);
    }

    public void glow(float cx, float cy, float r, int color) {
        fill(0xFF000000).setShader(new RadialGradient(cx, cy, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
    }

    public void move(float x, float y) { c.translate(x, y); }

    public void line(float[] xy, float stroke, int color) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        edge(color);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(path, p);
    }

    public void shade(boolean on) {
        if (on) p.setShadowLayer(2.4f, 0, .6f, 0xA0000000); else p.clearShadowLayer();
    }

    private Paint font(float size, boolean bold) {
        p.setTextSize(size);
        p.setTypeface(system ? (bold ? SYSTEM_STRONG : SYSTEM_NORMAL) : bold ? strong : normal);
        return p;
    }

    public void text(String s, float x, float baseline, float size, boolean bold, int align, int color) {
        fill(color);
        font(size, bold);
        p.setTextAlign(align == CENTER ? Paint.Align.CENTER : Paint.Align.LEFT);
        c.drawText(s, x, baseline, p);
    }

    public float width(String s, float size, boolean bold) { return font(size, bold).measureText(s); }
}
