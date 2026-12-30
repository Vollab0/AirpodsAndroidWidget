package app.ecouteurs.batterie;

/** Le strict nécessaire pour dessiner. Sur le téléphone : AndroidPen. Pour les aperçus sur ordinateur : tools/.../Apercu.java. */
interface Pen {
    int LEFT = 0, CENTER = 1;
    int BUD = 0, BOX = 1;
    /** Plaque de verre : dégradé vertical et fin liseré clair. */
    void glass(float w, float h, float r, int top, int bottom, int edge);
    void ellipse(float cx, float cy, float rx, float ry, int color);
    /** Angles en degrés, 0 à droite, sens horaire. */
    void arc(float cx, float cy, float r, float stroke, float start, float sweep, int color);
    void polygon(float[] xy, int color);
    /** Image centrée, de hauteur h si fixedHeight, sinon de largeur h. */
    void image(int which, float cx, float cy, float size, boolean fixedHeight, boolean mirror, float alpha);
    /** Ombre douce sous les textes et les icônes, pour rester lisible sur un fond très transparent. */
    void shade(boolean on);
    void text(String s, float x, float baseline, float size, boolean strong, int align, int color);
    /** Police du widget (Rubik), ou celle du téléphone : écran de l'app. */
    int WIDGET = 0, SYSTEM = 1;
    void font(int which);
    /** Rectangle arrondi, dégradé de gauche à droite, liseré si edge n'est pas 0. */
    void panel(float x, float y, float w, float h, float r, int from, int to, int edge);
    /** Le même, arrondi en haut seulement, dégradé de haut en bas. */
    void sheet(float x, float y, float w, float h, float r, int from, int to, int edge);
    /** Lueur ronde qui s'éteint vers le bord. */
    void glow(float cx, float cy, float r, int color);
    /** Déplace l'origine. */
    void move(float x, float y);
    void line(float[] xy, float stroke, int color);
    float width(String s, float size, boolean strong);
}
