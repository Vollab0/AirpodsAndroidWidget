package app.ecouteurs.batterie;

/** Ce que le widget affiche. */
final class State {
    /** Au centre des anneaux. */
    static final int NUMBERS = 0, LETTERS = 1, OBJECTS = 2, ICONS = 3;
    int style = ICONS;
    /** Opacité du fond, en %. */
    int opacity = 85;
    boolean connected, ready = true;
    int left = -1, right = -1, box = -1;
    boolean leftCharging, rightCharging, boxCharging;
    /** Vrai quand la valeur est la dernière connue, et non une lecture récente. */
    boolean leftOld, rightOld, boxOld;

    String status() { return !ready ? "À configurer" : connected ? "Connectés" : "Non connectés"; }

    String spoken() {
        return status() + ". Gauche " + say(left, leftCharging) + ", droite " + say(right, rightCharging)
                + ", boîtier " + say(box, boxCharging) + ".";
    }

    private static String say(int v, boolean charging) {
        return v < 0 ? "inconnu" : v + " %" + (charging ? " en charge" : "");
    }
}
