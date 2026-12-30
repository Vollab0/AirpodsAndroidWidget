package app.ecouteurs.batterie;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Sur ordinateur : teste le décodage et dessine le widget avec le même code que le téléphone. */
final class Apercu implements Pen {
    static Font normal, strong, systemNormal, systemStrong, systemBold;
    boolean system;
    final Graphics2D g;
    Font f(boolean b) { return system ? (b ? systemStrong : systemNormal) : b ? strong : normal; }
    Apercu(Graphics2D g) { this.g = g; }
    boolean shade;
    public void shade(boolean on) { shade = on; }
    void fill(Shape s, int k) {
        if (shade) for (float r = .6f; r < 2.6f; r += .6f) for (int n = 0; n < 8; n++) {
            c(0x0B000000);
            g.fill(AffineTransform.getTranslateInstance(r * Math.cos(n * Math.PI / 4), .6 + r * Math.sin(n * Math.PI / 4)).createTransformedShape(s));
        }
        c(k); g.fill(s);
    }
    void c(int color) { g.setColor(new Color(color, true)); }
    static final BufferedImage[] IMG = new BufferedImage[2];
    public void glass(float w, float h, float r, int top, int bottom, int edge) {
        g.setPaint(new GradientPaint(0, 0, new Color(top, true), 0, h, new Color(bottom, true)));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 2 * r, 2 * r));
        c(edge); g.setStroke(new BasicStroke(1)); g.draw(new RoundRectangle2D.Float(.5f, .5f, w - 1, h - 1, 2 * r - 1, 2 * r - 1));
    }
    public void image(int n, float cx, float cy, float size, boolean high, boolean mirror, float alpha) {
        BufferedImage b = IMG[n];
        double k = size / (double) (high ? b.getHeight() : b.getWidth()), z = g.getTransform().getScaleX();
        int w = (int) Math.round(b.getWidth() * k * z), h = (int) Math.round(b.getHeight() * k * z);
        Image im = b.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING);
        Graphics2D q = (Graphics2D) g.create();
        q.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        q.translate(cx, cy); q.scale((mirror ? -1 : 1) / z, 1 / z); q.drawImage(im, -w / 2, -h / 2, null); q.dispose();
    }
    public void ellipse(float x, float y, float rx, float ry, int k) { fill(new Ellipse2D.Float(x - rx, y - ry, 2 * rx, 2 * ry), k); }
    public void arc(float x, float y, float r, float st, float a, float sw, int k) {
        c(k); g.setStroke(new BasicStroke(st, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Float(x - r, y - r, 2 * r, 2 * r, -a, -sw, Arc2D.OPEN));
    }
    public void font(int which) { system = which == SYSTEM; }
    public void move(float x, float y) { g.translate(x, y); }
    public void panel(float x, float y, float w, float h, float r, int from, int to, int edge) {
        g.setPaint(new GradientPaint(x, y, new Color(from, true), x + w, y + h * .5f, new Color(to, true)));
        g.fill(new RoundRectangle2D.Float(x, y, w, h, 2 * r, 2 * r));
        if (edge == 0) return;
        c(edge); g.setStroke(new BasicStroke(1)); g.draw(new RoundRectangle2D.Float(x + .5f, y + .5f, w - 1, h - 1, 2 * r - 1, 2 * r - 1));
    }
    public void sheet(float x, float y, float w, float h, float r, int from, int to, int edge) {
        Path2D q = new Path2D.Float();
        q.moveTo(x, y + h); q.lineTo(x, y + r); q.append(new Arc2D.Float(x, y, 2 * r, 2 * r, 180, -90, Arc2D.OPEN), true);
        q.append(new Arc2D.Float(x + w - 2 * r, y, 2 * r, 2 * r, 90, -90, Arc2D.OPEN), true); q.lineTo(x + w, y + h);
        g.setPaint(new GradientPaint(0, y, new Color(from, true), 0, y + h, new Color(to, true))); g.fill(q);
        if (edge != 0) { c(edge); g.setStroke(new BasicStroke(1)); g.draw(q); }
    }
    public void glow(float x, float y, float r, int k) {
        g.setPaint(new RadialGradientPaint(x, y, r, new float[]{0, 1}, new Color[]{new Color(k, true), new Color(k & 0xFFFFFF, true)}));
        g.fill(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r));
    }
    public void line(float[] v, float st, int k) {
        Path2D q = new Path2D.Float(); q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        c(k); g.setStroke(new BasicStroke(st, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(q);
    }
    public void polygon(float[] v, int k) {
        Path2D q = new Path2D.Float(); q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        q.closePath(); fill(q, k);
    }
    public void text(String s, float x, float y, float size, boolean b, int al, int k) {
        fill(f(b).deriveFont(size).createGlyphVector(g.getFontRenderContext(), s).getOutline(al == CENTER ? x - width(s, size, b) / 2 : x, y), k);
    }
    public float width(String s, float size, boolean b) {
        return (float) f(b).deriveFont(size).getStringBounds(s, new java.awt.font.FontRenderContext(null, true, true)).getWidth();
    }

    static State st(boolean on, int l, int r, int b) { State s = new State(); s.connected = on; s.left = l; s.right = r; s.box = b; return s; }

    static byte[] hex(String h) { byte[] o = new byte[h.length() / 2]; for (int i = 0; i < o.length; i++) o[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16); return o; }
    static void check(String name, String h, String want) {
        Pods p = Pods.parse(h == null ? null : hex(h));
        String got = p == null ? "null" : p.left + "/" + p.right + "/" + p.box + " " + p.leftCharging + p.rightCharging + p.boxCharging;
        System.out.println((got.equals(want) ? "ok    " : "ÉCHEC ") + name + " : " + got);
        if (!got.equals(want)) System.exit(1);
    }

    static BufferedImage image(int w, int h) { return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); }
    static Graphics2D pen(BufferedImage b) {
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    public static void main(String[] a) throws Exception {
        String z = "00".repeat(16);
        check("gauche principal", "071901142020" + "89" + "05" + z, "90/80/50 falsefalsefalse");
        check("droite principal", "071901142000" + "89" + "05" + z, "80/90/50 falsefalsefalse");
        check("USB-C, tout en charge", "071901242020" + "AA" + "7A" + z, "100/100/100 truetruetrue");
        check("gauche seul en charge", "071901142020" + "89" + "15" + z, "90/80/50 truefalsefalse");
        check("boîtier absent", "071901142020" + "89" + "0F" + z, "90/80/-1 falsefalsefalse");
        check("un seul écouteur", "071901142020" + "F3" + "4F" + z, "30/-1/-1 falsefalsefalse");
        check("autre modèle", "0719010E2020" + "89" + "05" + z, "null");
        check("trop court", "071901", "null");
        check("vide", null, "null");
        Pods worn = Pods.parse(hex("071901142020" + "89" + "0F" + z)), inBox = Pods.parse(hex("071901142000" + "89" + "45" + z));
        worn.takeBox(inBox);
        if (worn.box != 50 || !worn.boxCharging || worn.left != 90) { System.out.println("ÉCHEC boîtier repris"); System.exit(1); }
        System.out.println("ok    boîtier repris de l'autre écouteur");
        normal = Font.createFont(Font.TRUETYPE_FONT, new File(a[0]));
        strong = Font.createFont(Font.TRUETYPE_FONT, new File(a[1]));

        IMG[BUD] = ImageIO.read(new File(a[2], "bud.png")); IMG[BOX] = ImageIO.read(new File(a[2], "box.png"));

        State ok = st(true, 90, 80, 50), charge = st(true, 100, 60, 20), off = st(false, 70, 70, 20);
        charge.leftCharging = charge.boxCharging = true;
        off.leftOld = off.rightOld = off.boxOld = true;
        // L'image du sélecteur de widgets, sans fond d'écran
        sheet(new File(a[2], "widget_preview.png"), 340, 185, 1000 / 340f, false, new Object[][]{{ok, 0, 0, 340, 185, State.ICONS}});
        File d = new File(a[3]);
        // L'écran de l'app demande la police Roboto, absente de la plupart des ordinateurs.
        if (System.getenv("ROBOTO") != null) {
            systemNormal = Font.createFont(Font.TRUETYPE_FONT, new File(System.getenv("ROBOTO"), "r.ttf"));
            systemStrong = Font.createFont(Font.TRUETYPE_FONT, new File(System.getenv("ROBOTO"), "m.ttf"));
            systemBold = Font.createFont(Font.TRUETYPE_FONT, new File(System.getenv("ROBOTO"), "b.ttf"));
            app(new File(d, "app.png"), Words.of("en"), 1, 448, true);
            for (String code : Words.CODES) app(new File(a[4]).toPath().resolveSibling("app-" + code + ".png").toFile(), Words.of(code), code.equals("en") ? 1.3f : 1, 360, false);
        }
        if (a.length > 4) languages(new File(a[4]));
        sheet(new File(d, "widget.png"), 400, 245, 3, true, new Object[][]{{ok, 30, 30, 340, 185, State.ICONS}});
        sheet(new File(d, "states.png"), 760, 225, 2, true, new Object[][]{{charge, 20, 20, 340, 185, State.ICONS}, {off, 400, 20, 340, 185, State.ICONS}});
        sheet(new File(d, "styles.png"), 760, 205, 2, true, new Object[][]{{ok, 20, 20, 165, 165, State.ICONS}, {ok, 205, 20, 165, 165, State.NUMBERS},
            {ok, 390, 20, 165, 165, State.LETTERS}, {ok, 575, 20, 165, 165, State.OBJECTS}});
        sheet(new File(d, "sizes.png"), 565, 205, 2, true, new Object[][]{{ok, 20, 20, 165, 165, State.ICONS}, {ok, 205, 20, 340, 72, State.ICONS}, {ok, 205, 112, 165, 73, State.ICONS}});
    }

    /** L'écran de l'app, dans l'ordre et avec les marges de MainActivity. */
    static void app(File out, Words w, float t, float width, boolean ready) throws Exception {
        float height = ready ? 1000 : 1330, in = width - 2 * Look.MARGIN, y = 88;
        BufferedImage b = image(Math.round(width * 2), Math.round(height * 2));
        Graphics2D g = pen(b); g.scale(2, 2);
        Apercu p = new Apercu(g);
        Look.ground(p, width, height);
        p.move(Look.MARGIN, 0);
        p.c(Look.INK); g.setFont(systemBold.deriveFont(32f)); g.drawString(w.title(), 0, y + 41);
        p.move(in - 85, y + 17); Look.pill(p, 41, 25, ready); p.move(85 - in, -y - 17);
        Look.gear(p, in - 12, y + 29.5f);
        y += 69;
        State s = st(false, 100, 100, 60); s.leftCharging = s.rightCharging = true; s.words = w;
        p.move(0, y);
        g.setPaint(new GradientPaint(0, 0, new Color(0x7E7A72), in, 190, new Color(0x6E3A20))); g.fill(new RoundRectangle2D.Float(0, 0, in, 190, 46, 46));
        Face.draw(p, s, in, 190);
        y = 190 + 13;
        p.font(SYSTEM); p.text(w.lastRead(13 * 60000), 4, y + 13, 14, false, LEFT, Look.SOFT); y += 35;
        java.util.List<Object> all = new java.util.ArrayList<>();
        Look.Card c;
        if (!ready) for (int i = 0; i < 2; i++) { c = i == 0 ? new Look.Card(Look.BLUETOOTH, w.allow(), w.allowHint()) : new Look.Card(Look.POWER, w.keepRunning(), w.keepHint()); c.chevron = true; all.add(c); }
        all.add(w.widgetSettings());
        c = new Look.Card(Look.PHONE, w.addWidget(), w.addHint()); c.right = Look.BUTTON; c.chip = w.add(); all.add(c);
        c = new Look.Card(Look.RING, w.changeCenter(), w.centerHint()); c.right = Look.CHIPS; c.chip = w.icon(); c.chip2 = "%"; c.active = 1; c.chevron = true; all.add(c);
        c = new Look.Card(Look.GLASS, w.background(), w.backgroundHint()); c.right = Look.CHIP; c.value = 85; c.chip = w.percent(85); all.add(c);
        all.add(w.preferences());
        c = new Look.Card(Look.BUDS, w.chooseEarbuds(), w.earbudsHint()); c.right = Look.CHIP; c.chip = "AirPods Pro"; c.chevron = true; all.add(c);
        c = new Look.Card(Look.GLOBE, w.language(), Words.LANGUAGES[w.index()]); c.chevron = true; all.add(c);
        for (Object o : all) {
            p.move(0, y);
            if (o instanceof String) { p.font(SYSTEM); p.text((String) o, 0, 12 + 13, 13.5f * t, true, LEFT, Look.SECTION); y = 12 + 16 + 10; }
            else y = Look.card(p, (Look.Card) o, in, t, true) + Look.GAP;
        }
        ImageIO.write(b, "png", out);
    }

    /** Contrôle visuel : chaque langue, dans les mises en page les plus serrées. */
    static void languages(File out) throws Exception {
        Object[][] v = new Object[Words.CODES.length * 6][];
        for (int i = 0; i < Words.CODES.length; i++) {
            State on = st(true, 100, 80, 50), off = st(false, 70, 70, 20), none = st(false, -1, -1, -1), wide = st(false, 100, 80, 50), strip = st(true, 100, 80, 50), tiny = st(true, 100, 80, 50);
            none.ready = false;
            State[] all = {wide, on, off, none, strip, tiny};
            int[][] box = {{10, 340, 185}, {360, 150, 150}, {520, 150, 150}, {680, 150, 150}, {840, 310, 72}, {840, 120, 70}};
            for (int n = 0; n < 6; n++) {
                all[n].words = Words.of(Words.CODES[i]);
                v[6 * i + n] = new Object[]{all[n], box[n][0], 10 + 195 * i + (n == 5 ? 82 : 0), box[n][1], box[n][2], n == 0 ? State.LETTERS : State.NUMBERS};
            }
        }
        sheet(out, 1160, 10 + 195 * Words.CODES.length, 1.4f, true, v);
    }

    /** Une planche : { état, x, y, largeur, hauteur, style }. */
    static void sheet(File out, int w, int h, float k, boolean wall, Object[][] items) throws Exception {
        BufferedImage b = image(Math.round(w * k), Math.round(h * k));
        Graphics2D g = pen(b);
        g.scale(k, k);
        if (wall) {
            g.setPaint(new GradientPaint(0, 0, new Color(0x8D9A93), w, h, new Color(0xB5683C)));
            g.fillRect(0, 0, w, h);
        }
        for (Object[] o : items) {
            Graphics2D q = (Graphics2D) g.create();
            q.translate((int) o[1], (int) o[2]);
            ((State) o[0]).style = (int) o[5];
            Face.draw(new Apercu(q), (State) o[0], (int) o[3], (int) o[4]);
        }
        ImageIO.write(b, "png", out);
    }
}
