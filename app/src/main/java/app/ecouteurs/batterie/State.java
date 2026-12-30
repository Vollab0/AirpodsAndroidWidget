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

    Words words = Words.of("en");

    String status() { return !ready ? words.toSetUp() : connected ? words.connected() : words.notConnected(); }

    String spoken() {
        return status() + ". " + say(0, left, leftCharging) + ", " + say(1, right, rightCharging) + ", " + say(2, box, boxCharging) + ".";
    }

    private String say(int i, int v, boolean charging) {
        return words.name(i) + " " + (v < 0 ? words.unknown() : words.percent(v) + (charging ? " " + words.charging() : ""));
    }
}
