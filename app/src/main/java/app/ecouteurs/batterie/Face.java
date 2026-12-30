package app.ecouteurs.batterie;

/** Le dessin du widget, en dp : verre fumé, anneaux lumineux. Trois mises en page : carré, large, bandeau. */
final class Face {
    private static final int TOP = 0x202020, BOTTOM = 0x202020, EDGE = 0x4DFFFFFF;
    private static final int INK = 0xFFFAFAFA, TRACK = 0x24FFFFFF;
    private static final int GREEN = 0xFF45E06A, GREEN_DIM = 0xFF33713E, RED = 0xFFFF5A4F, RED_DIM = 0xFF8A3A34;
    private static final int LEFT = 0, RIGHT = 1, BOX = 2;
    private final Pen p;
    /** Fond très transparent : textes plus clairs et ombrés. */
    private final boolean clear;
    private final int soft;

    private Face(Pen p, State s) {
        this.p = p;
        clear = s.opacity < 60;
        soft = clear ? 0xFFE6E5E2 : 0xFFA9A8A4;
    }

    static void draw(Pen pen, State s, float w, float h) {
        int a = Math.round(2.55f * s.opacity) << 24;
        pen.glass(w, h, Math.min(23, h / 2), a | TOP, a | BOTTOM, EDGE);
        Face f = new Face(pen, s);
        if (h < 135) f.strip(s, w, h);
        else if (w < 220) f.square(s, w, h);
        else f.wide(s, w, h);
    }

    /** 4 x 2 : l'état en tête, puis trois anneaux avec leur nom. */
    private void wide(State s, float w, float h) {
        float k = Math.max(.85f, Math.min(Math.min(w / 340, h / 185), 1.3f)), pad = 15 * k;
        text("AirPods Pro", pad, 26 * k, 13.5f * k, true, Pen.LEFT, INK);
        float size = 11 * k, sw = p.width(s.status(), size, false);
        text(s.status(), w - pad - sw, 25.5f * k, size, false, Pen.LEFT, soft);
        dot(s, w - pad - sw - 9 * k, 21.7f * k, k);
        float top = 36 * k, room = h - top - 13 * k;
        boolean inside = s.style == State.NUMBERS;
        float text = (inside ? 19 : 32) * k;
        float d = Math.min(room - text - 6 * k, w * (inside ? .258f : .236f));
        float y = top + (room - d - text) / 2;
        for (int i = 0; i < 3; i++) {
            float cx = w * (.194f + .306f * i);
            ring(s, i, cx, y + d / 2, d);
            if (!inside) text(percent(s, i), cx, y + d + 16.5f * k, 13.5f * k, true, Pen.CENTER, tone(s, i));
            text(s.words.name(i), cx, y + d + (inside ? 18 : 30) * k, (inside ? 11.5f : 10.5f) * k, false, Pen.CENTER, soft);
        }
    }

    /** 2 x 2 : trois anneaux, et l'état dans la quatrième case. */
    private void square(State s, float w, float h) {
        float pad = 11, cw = (w - 2 * pad) / 2, ch = (h - 2 * pad) / 2;
        float d = Math.max(26, Math.min(Math.min(cw - 12, ch - 23), 84));
        for (int i = 0; i < 4; i++) {
            float cx = pad + cw * (i % 2 + .5f), y = pad + ch * (i / 2) + (ch - d - 18) / 2;
            if (i < 3) {
                ring(s, i, cx, y + d / 2, d);
                caption(s, i, cx, y + d + 16, 13, Pen.CENTER, cw - 4);
            } else {
                String[] lines = (!s.ready ? s.words.openApp() : s.connected ? s.words.connected() : s.words.notConnected().replace(' ', '\n')).split("\n");
                String a = lines[0], b = lines.length > 1 ? lines[1] : null;
                float size = fit(a, 11.5f, cw - 2);
                if (b != null) size = Math.min(size, fit(b, 11.5f, cw - 2));
                dot(s, cx, y + d / 2 - (b == null ? 0 : 5), 1.2f);
                text(a, cx, y + d / 2 + (b == null ? 20 : 14), size, false, Pen.CENTER, soft);
                if (b != null) text(b, cx, y + d / 2 + 27, size, false, Pen.CENTER, soft);
            }
        }
    }

    /** Peu de hauteur : les anneaux et leur pourcentage sur une ligne. */
    private void strip(State s, float w, float h) {
        float pad = 14, cell = (w - 2 * pad) / 3;
        boolean beside = cell >= 90;
        float d = beside ? Math.max(24, Math.min(Math.min(h - 20, cell - 52), 62)) : Math.max(20, Math.min(Math.min(h - 34, cell - 12), 64));
        for (int i = 0; i < 3; i++) {
            float mid = pad + cell * (i + .5f);
            if (beside) {
                float tw = s.style == State.NUMBERS ? p.width(s.words.name(i), Math.min(12, fit(s.words.name(i), 12, cell - d - 10)), false) : p.width(percent(s, i), 14, true), x = mid - (d + 7 + tw) / 2;
                ring(s, i, x + d / 2, h / 2, d);
                caption(s, i, x + d + 7, h / 2 + 5, 14, Pen.LEFT, cell - d - 10);
            } else {
                float y = (h - d - 16) / 2, size = Math.min(12, 12 * (cell - 3) / p.width("100 %", 12, true));
                ring(s, i, mid, y + d / 2, d);
                caption(s, i, mid, y + d + 14, size, Pen.CENTER, cell - 4);
            }
        }
        dot(s, w - 12, 12, 1);
    }

    /** Le texte près de l'anneau : le nom si le pourcentage est au centre, sinon le pourcentage. */
    private void caption(State s, int i, float x, float y, float size, int align, float room) {
        if (s.style == State.NUMBERS) text(s.words.name(i), x, y, fit(s.words.name(i), size * .86f, room), false, align, soft);
        else text(percent(s, i), x, y, size, true, align, tone(s, i));
    }

    /** La taille voulue, ou moins si le texte dépasse la place. */
    private float fit(String t, float size, float room) { return Math.min(size, size * room / p.width(t, size, false)); }

    private void center(State s, int i, float cx, float cy, float d) {
        int v = value(s, i), color = tone(s, i);
        if (s.style == State.NUMBERS) {
            float size = d * (v == 100 ? .31f : .36f);
            text(v < 0 ? "–" : "" + v, cx, cy + size * .35f, size, true, Pen.CENTER, color);
        } else if (s.style == State.OBJECTS) {
            float alpha = v < 0 ? .45f : 1;
            if (i == BOX) p.image(Pen.BOX, cx, cy, d * .5f, false, false, alpha);
            else p.image(Pen.BUD, cx, cy, d * .47f, true, i == RIGHT, alpha);
        } else if (s.style == State.ICONS) {
            // Deux passes : l'ombre d'abord, puis la forme nette par-dessus.
            for (int pass = clear ? 0 : 1; pass < 2; pass++) {
                p.shade(pass == 0);
                if (i == BOX) box(cx, cy, d * .021f, color); else bud(cx, cy, d * .022f, i == LEFT ? 1 : -1, color);
            }
        } else if (i == BOX) {                      // symbole de pile
            float u = d * .01f;
            bar(cx - 2 * u, cy, 34 * u, 20 * u, 5.5f * u, color);
            bar(cx + 18.5f * u, cy, 3.4f * u, 8 * u, 1.6f * u, color);
        } else text(s.words.letter(i), cx, cy + d * .14f, d * .4f, true, Pen.CENTER, color);
    }

    /** Les mêmes pictogrammes, pour l'écran de l'app. i : 0 gauche, 1 droite, 2 boîtier. d : taille de l'anneau qui l'entourerait. */
    static void icon(Pen p, int i, float cx, float cy, float d, int color) {
        Face f = new Face(p, new State());
        if (i == BOX) f.box(cx, cy, d * .021f, color); else f.bud(cx, cy, d * .022f, i == LEFT ? 1 : -1, color);
    }

    /** Un écouteur, pictogramme générique. side : 1 = gauche, -1 = droite. */
    private void bud(float cx, float cy, float u, int side, int color) {
        p.ellipse(cx - .6f * u * side, cy - 4.6f * u, 5.9f * u, 5.9f * u, color);
        bar(cx + 3.4f * u * side, cy + 2.8f * u, 3.8f * u, 16.4f * u, 1.9f * u, color);
        p.ellipse(cx - 6.2f * u * side, cy - 2.8f * u, 2.5f * u, 3.3f * u, color);
    }

    private void box(float cx, float cy, float u, int color) {
        bar(cx, cy, 22 * u, 17 * u, 6 * u, color, -99999, cy - 3 * u);
        bar(cx, cy, 22 * u, 17 * u, 6 * u, color, cy - 1.5f * u, 99999);
        p.ellipse(cx, cy + 2.4f * u, 1.3f * u, 1.3f * u, 0xFF2B2D2C);
    }

    /** Rectangle arrondi centré. */
    private void bar(float cx, float cy, float w, float h, float r, int color) { bar(cx, cy, w, h, r, color, -99999, 99999); }

    /** Le même, coupé entre deux hauteurs. */
    private void bar(float cx, float cy, float w, float h, float r, int color, float from, float to) {
        float[] xy = new float[72];
        for (int n = 0; n < 36; n++) {
            int q = n / 9;
            double a = Math.toRadians(q * 90 + n % 9 * 11.25);
            xy[2 * n] = cx + (q == 0 || q == 3 ? 1 : -1) * (w / 2 - r) + r * (float) Math.cos(a);
            xy[2 * n + 1] = Math.max(from, Math.min(to, cy + (q < 2 ? 1 : -1) * (h / 2 - r) + r * (float) Math.sin(a)));
        }
        p.polygon(xy, color);
    }

    private void text(String t, float x, float y, float size, boolean strong, int align, int color) {
        p.shade(clear);
        p.text(t, x, y, size, strong, align, color);
        p.shade(false);
    }

    private void dot(State s, float x, float y, float k) {
        if (s.connected && s.ready) {
            p.ellipse(x, y, 5.6f * k, 5.6f * k, GREEN & 0x30FFFFFF);
            p.ellipse(x, y, 3.2f * k, 3.2f * k, GREEN);
        } else p.arc(x, y, 2.6f * k, 1.4f * k, 0, 360, soft);
    }

    private void ring(State s, int i, float cx, float cy, float d) {
        float stroke = Math.max(3.5f, d * .1f), r = (d - stroke) / 2;
        int v = value(s, i);
        boolean dim = v < 0 || old(s, i), charging = !dim && (i == LEFT ? s.leftCharging : i == RIGHT ? s.rightCharging : s.boxCharging);
        // En charge, l'anneau s'ouvre en haut pour laisser place à l'éclair.
        float gap = charging ? (float) Math.toDegrees((stroke * .5f + bolt(stroke) * 7) / r) : 0, full = 360 - 2 * gap;
        if (clear) p.arc(cx, cy, r, stroke, -90 + gap, full, 0x40000000);
        p.arc(cx, cy, r, stroke, -90 + gap, full, TRACK);
        if (v > 0) {
            boolean low = v <= 20 && !charging;
            int c = low ? (dim ? RED_DIM : RED) : dim ? GREEN_DIM : GREEN;
            float sweep = full * v / 100;
            if (!dim) for (int n = 4; n >= 1; n--)      // halo
                p.arc(cx, cy, r, stroke + n * d * .035f, -90 + gap, sweep, c & 0x00FFFFFF | 0x0E000000);
            p.arc(cx, cy, r, stroke, -90 + gap, sweep, c);
        }
        center(s, i, cx, cy, d);
        if (charging) {
            float k = bolt(stroke), y = cy - r;
            float[] b = {1.6f, -8, -5, 1.2f, -.6f, 1.2f, -1.6f, 8, 5, -1.4f, .6f, -1.4f};
            for (int j = 0; j < b.length; j += 2) { b[j] = cx + b[j] * k; b[j + 1] = y + b[j + 1] * k; }
            p.polygon(b, GREEN);
        }
    }

    private static float bolt(float stroke) { return Math.max(stroke * 1.3f, 6.5f) / 10; }
    private static int value(State s, int i) { return i == LEFT ? s.left : i == RIGHT ? s.right : s.box; }
    private static boolean old(State s, int i) { return i == LEFT ? s.leftOld : i == RIGHT ? s.rightOld : s.boxOld; }
    private static String percent(State s, int i) { return value(s, i) < 0 ? "–" : s.words.percent(value(s, i)); }
    private int tone(State s, int i) { return value(s, i) < 0 ? soft : INK; }
}
