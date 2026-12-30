package app.ecouteurs.batterie;

/** Le dessin de l'écran de l'app, en dp : fond, cartes, icônes. Sans Android, pour être vérifiable sur ordinateur. */
final class Look {
    static final int GREEN = 0xFF34E06A, MINT = 0xFF79B892, INK = 0xFFF5F6F6, SOFT = 0xFF9B9EA1, SECTION = 0xFF6BA383;
    static final int PHONE = 0, RING = 1, GLASS = 2, BUDS = 3, GLOBE = 4, BLUETOOTH = 5, POWER = 6;
    static final int NONE = 0, BUTTON = 1, CHIPS = 2, CHIP = 3;
    /** Marge de l'écran, écart entre deux cartes, bord intérieur d'une carte. */
    static final float MARGIN = 20, GAP = 13, PAD = 17;

    /** Une carte de réglage. */
    static final class Card {
        int icon, right;
        String title, sub, chip, chip2;
        /** Pour CHIPS : 1 si la première pastille est le choix actuel, 2 si c'est la seconde. */
        int active;
        boolean chevron;
        /** Curseur de 0 à 100, ou -1. */
        int value = -1;
        /** Rempli par card() : hauteur du curseur, pour y poser la zone tactile. */
        float sliderY;

        Card(int icon, String title, String sub) { this.icon = icon; this.title = title; this.sub = sub; }
        boolean big() { return icon == PHONE || icon == RING || icon == GLASS; }
        float textX() { return big() ? 95 : 65; }
    }

    /** Fond presque noir, avec des lueurs vertes. */
    static void ground(Pen p, float w, float h) {
        p.panel(0, 0, w, h, 0, 0xFF07080A, 0xFF07080A, 0);
        p.glow(w * .12f, h * .14f, w * .62f, 0x4A0F4A26);
        p.glow(w * .98f, h * .41f, w * .55f, 0x480F4A26);
        p.glow(0, h * .66f, w * .50f, 0x380F4A26);
        p.glow(w * .92f, h * .90f, w * .60f, 0x480F4A26);
    }

    /** Mesure la carte et, si draw, la dessine. t : taille du texte réglée sur le téléphone. Rend la hauteur. */
    static float card(Pen p, Card c, float w, float t, boolean draw) {
        p.font(Pen.SYSTEM);
        float right = 0;
        if (c.right == BUTTON) right = 44 + p.width(c.chip, 14.5f * t, true);
        else if (c.right == CHIP) right = chipWidth(p, c.chip, t);
        else if (c.right == CHIPS) right = chipWidth(p, c.chip, t) + 17 + chipWidth(p, c.chip2, t);
        float arrow = c.chevron ? 25 : 0, x = c.textX(), room = w - x - PAD - right - arrow - (right + arrow > 0 ? 10 : 0);
        // Traduction longue ou grands caractères : la partie droite passe sous le texte.
        boolean below = right > 0 && room < 112 * t;
        if (below) room = w - x - PAD - arrow - (arrow > 0 ? 10 : 0);
        String[] title = wrap(p, c.title, 16 * t, true, room), sub = wrap(p, c.sub, 14 * t, false, room);
        float text = title.length * 19.8f * t + sub.length * 16.4f * t, under = below ? 36 * t + 4 : 0, slider = c.value >= 0 ? 29 : 0;
        float h = Math.max(c.big() ? 95 : 69, text + under + slider + 32);
        float y = (h - text - under - slider) / 2;
        c.sliderY = y + text + under + 20;
        if (!draw) { p.font(Pen.WIDGET); return h; }

        p.panel(0, 0, w, h, 20, 0xFF1B1D20, 0xFF1D2B26, 0xFF30373A);
        icon(p, c, h);
        for (String s : title) { p.text(s, x, y + 15.6f * t, 16 * t, true, Pen.LEFT, INK); y += 19.8f * t; }
        for (String s : sub) { p.text(s, x, y + 12.6f * t, 14 * t, false, Pen.LEFT, SOFT); y += 16.4f * t; }
        float mid = c.value >= 0 && !below ? 16 + 19 * t : below ? y + 6 + 15 * t : h / 2, rx = below ? x : w - PAD - arrow - right;
        if (c.right == BUTTON) {
            float bh = 31 * t;
            for (int n = 5; n > 0; n--) p.panel(rx - n * 1.6f, mid - bh / 2 - n * 1.6f + 2, right + n * 3.2f, bh + n * 3.2f, bh / 2 + n * 1.6f, 0x1034E06A, 0x1034E06A, 0);
            p.panel(rx, mid - bh / 2, right, bh, bh / 2, 0xFF2FDB66, 0xFF34E06A, 0);
            p.line(new float[]{rx + 16, mid, rx + 26, mid}, 1.7f, 0xFF05240F);
            p.line(new float[]{rx + 21, mid - 5, rx + 21, mid + 5}, 1.7f, 0xFF05240F);
            p.text(c.chip, rx + 33, mid + 5.1f * t, 14.5f * t, true, Pen.LEFT, 0xFF05240F);
        } else if (c.right == CHIP) chip(p, c.chip, rx, mid, t, true);
        else if (c.right == CHIPS) {
            float a = chipWidth(p, c.chip, t);
            chip(p, c.chip, rx, mid, t, c.active == 1);
            p.text("/", rx + a + 8.5f, mid + 5 * t, 14 * t, false, Pen.CENTER, SOFT);
            chip(p, c.chip2, rx + a + 17, mid, t, c.active == 2);
        }
        if (c.chevron) p.line(new float[]{w - PAD - 13, h / 2 - 6, w - PAD - 7, h / 2, w - PAD - 13, h / 2 + 6}, 2, 0xFF7D8285);
        if (c.value >= 0) slider(p, x, w - PAD, c.sliderY, c.value);
        p.font(Pen.WIDGET);
        return h;
    }

    private static float chipWidth(Pen p, String s, float t) { return p.width(s, 14 * t, true) + 18 * t; }

    private static void chip(Pen p, String s, float x, float mid, float t, boolean on) {
        float w = chipWidth(p, s, t), h = 25 * t;
        p.panel(x, mid - h / 2, w, h, h / 2, on ? 0xFF17352A : 0xFF2A2D30, on ? 0xFF17352A : 0xFF2A2D30, on ? 0xFF22613C : 0xFF43484B);
        p.text(s, x + w / 2, mid + 4.9f * t, 14 * t, true, Pen.CENTER, on ? 0xFF66E08F : 0xFFC4C8CA);
    }

    private static void slider(Pen p, float x0, float x1, float y, int v) {
        float x = x0 + (x1 - x0) * v / 100;
        p.panel(x0, y - 3, x1 - x0, 6, 3, 0xFF34373A, 0xFF34373A, 0);
        if (v > 1) {
            for (int n = 4; n > 0; n--) p.panel(x0 - n, y - 3 - n * 1.3f, x - x0 + 2 * n, 6 + n * 2.6f, 3 + n * 1.3f, 0x1434E06A, 0x1434E06A, 0);
            p.panel(x0, y - 3, x - x0, 6, 3, 0xFF1FC457, 0xFF52E583, 0);
        }
        for (int n = 4; n > 0; n--) p.ellipse(x, y, 9.3f + n * 1.6f, 9.3f + n * 1.6f, 0x1434E06A);
        p.ellipse(x, y, 9.3f, 9.3f, 0xFF45E278);
    }

    private static void icon(Pen p, Card c, float h) {
        float cx = c.big() ? 48.5f : 34, cy = h / 2;
        switch (c.icon) {
            case PHONE: phone(p, 17, 16, h - 1); break;
            case RING:
                ring(p, cx, cy, 28.5f, 7, 100, 6);
                Face.icon(p, 0, cx - 11, cy, 40, 0xFF7FCB9B);
                ring(p, cx + 9, cy, 8.6f, 2.2f, 75, 0);
                p.text("%", cx + 9, cy + 3.3f, 9, true, Pen.CENTER, 0xFF7FE0A0);
                break;
            case GLASS:
                p.panel(16.5f, cy - 32, 64, 64, 10, 0xFF4A5250, 0xFF272D2C, 0xFF6C7472);
                ring(p, cx, cy, 18, 5, 63, 0);
                break;
            case BUDS:
                Face.icon(p, 0, cx - 9.5f, cy, 44, INK);
                Face.icon(p, 1, cx + 9.5f, cy, 44, INK);
                break;
            case GLOBE:
                for (int n = 4; n > 0; n--) p.ellipse(cx, cy, 13 + n * 2, 13 + n * 2, 0x0A34E06A);
                oval(p, cx, cy, 13.2f, 13.2f, MINT);
                oval(p, cx, cy, 6, 13.2f, MINT);
                p.line(new float[]{cx - 13.2f, cy, cx + 13.2f, cy}, 1.7f, MINT);
                p.line(new float[]{cx - 11.4f, cy - 6.6f, cx + 11.4f, cy - 6.6f}, 1.7f, MINT);
                p.line(new float[]{cx - 11.4f, cy + 6.6f, cx + 11.4f, cy + 6.6f}, 1.7f, MINT);
                break;
            case BLUETOOTH:
                p.line(new float[]{cx - 6.5f, cy - 6.5f, cx + 6.5f, cy + 6.5f, cx, cy + 13, cx, cy - 13, cx + 6.5f, cy - 6.5f, cx - 6.5f, cy + 6.5f}, 2, MINT);
                break;
            default: battery(p, cx, cy, false);
        }
    }

    private static void ring(Pen p, float cx, float cy, float r, float stroke, int v, float gap) {
        float start = -90 + gap * 1.6f, full = 360 - gap * 3.2f;
        p.arc(cx, cy, r, stroke, start, full, 0xFF4A504E);
        for (int n = 3; n > 0; n--) p.arc(cx, cy, r, stroke + n * stroke * .4f, start, full * v / 100, 0x1234E06A);
        p.arc(cx, cy, r, stroke, start, full * v / 100, GREEN);
    }

    private static void oval(Pen p, float cx, float cy, float rx, float ry, int color) {
        float[] xy = new float[98];
        for (int i = 0; i < 49; i++) {
            xy[2 * i] = cx + rx * (float) Math.cos(i * Math.PI / 24);
            xy[2 * i + 1] = cy + ry * (float) Math.sin(i * Math.PI / 24);
        }
        p.line(xy, 1.7f, color);
    }

    /** Un téléphone générique, coupé par le bas de la carte. */
    private static void phone(Pen p, float x, float y, float bottom) {
        float w = 63, h = bottom - y;
        p.sheet(x, y, w, h, 10, 0xFF0B0D0F, 0xFF0B0D0F, 0xFF6A7276);
        p.sheet(x + 2.5f, y + 2.5f, w - 5, h - 2.5f, 8, 0xFF3F9C8E, 0xFF5B4B9A, 0);
        float cx = x + w / 2;
        p.ellipse(cx, y + 6.6f, 1.6f, 1.6f, 0xFF0B0D0F);
        p.panel(x + 6.5f, y + 12, w - 13, 27, 5, 0xD6202424, 0xD6202424, 0x30FFFFFF);
        for (int i = 0; i < 3; i++) {
            float rx = x + 15.5f + i * 16;
            p.arc(rx, y + 23, 5.2f, 1.5f, 0, 360, 0xFF4A504E);
            p.arc(rx, y + 23, 5.2f, 1.5f, -90, i == 2 ? 216 : 324, GREEN);
            Face.icon(p, i, rx, y + 23, 12, INK);
            p.panel(rx - 4, y + 32.5f, 8, 2, 1, 0xB0FFFFFF, 0xB0FFFFFF, 0);
        }
        for (int row = 0; row < 3; row++) for (int i = 0; i < 4; i++) {
            float ay = y + 46 + row * 13;
            if (ay + 9 < bottom - 1) p.panel(x + 8 + i * 12.7f, ay, 9, 9, 2.5f, 0x70FFFFFF, 0x70FFFFFF, 0);
        }
    }

    /** La pastille de l'en-tête : verte si Android laisse tourner l'app, orange sinon. */
    static void pill(Pen p, float w, float h, boolean ok) {
        p.panel(0, 0, w, h, h / 2, ok ? 0xFF10271A : 0xFF33260F, ok ? 0xFF10271A : 0xFF33260F, ok ? 0xFF1F4A30 : 0xFF6B4E1C);
        battery(p, w / 2, h / 2, ok);
    }

    private static void battery(Pen p, float cx, float cy, boolean ok) {
        int c = ok ? GREEN : 0xFFFFB340;
        p.panel(cx - 11.5f, cy - 6, 21, 12, 3.6f, 0, 0, c);
        p.panel(cx - 9, cy - 3.5f, ok ? 16 : 6, 7, 1.8f, c, c, 0);
        p.panel(cx + 10.6f, cy - 2, 1.7f, 4, .8f, c, c, 0);
    }

    static void gear(Pen p, float cx, float cy) {
        float[] xy = new float[2 * 97];
        for (int i = 0; i < 97; i++) {
            double a = i * Math.PI / 48, s = Math.cos(8 * a);
            float r = 9.4f + 1.5f * (float) Math.max(-1, Math.min(1, s * 1.9));
            xy[2 * i] = cx + r * (float) Math.sin(a);
            xy[2 * i + 1] = cy - r * (float) Math.cos(a);
        }
        p.line(xy, 1.6f, MINT);
        oval(p, cx, cy, 3.5f, 3.5f, MINT);
    }

    private static String[] wrap(Pen p, String s, float size, boolean strong, float room) {
        StringBuilder out = new StringBuilder(), line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (line.length() > 0 && p.width(line + " " + word, size, strong) > room) {
                out.append(line).append('\n');
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        return out.append(line).toString().split("\n");
    }
}
