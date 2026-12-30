package app.ecouteurs.batterie;

import android.content.Context;
import android.content.SharedPreferences;

/** Mémoire de l'app : la dernière valeur de chaque élément, et l'état de connexion. */
final class Store {
    private static final long FRESH = 15 * 60000L;
    /** Le boîtier parle rarement et se vide lentement : sa valeur reste valable plus longtemps. */
    private static final long BOX_FRESH = 3 * 3600000L;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("etat", Context.MODE_PRIVATE); }

    static Words words(Context c) { return Words.of(prefs(c).getString("language", "en")); }

    static boolean connected(Context c) { return prefs(c).getBoolean("connected", false); }

    static void setConnected(Context c, boolean on) { prefs(c).edit().putBoolean("connected", on).apply(); }

    static void save(Context c, Pods p) {
        long now = System.currentTimeMillis();
        SharedPreferences.Editor e = prefs(c).edit().putLong("at", now);
        put(e, "l", p.left, p.leftCharging, now);
        put(e, "r", p.right, p.rightCharging, now);
        put(e, "b", p.box, p.boxCharging, now);
        e.apply();
    }

    private static void put(SharedPreferences.Editor e, String k, int v, boolean charging, long now) {
        if (v < 0) e.putBoolean(k + "c", false);
        else e.putInt(k, v).putBoolean(k + "c", charging).putLong(k + "t", now);
    }

    /** Le boîtier a-t-il donné son niveau à la dernière lecture ? */
    static boolean boxJustRead(Context c) {
        SharedPreferences s = prefs(c);
        return s.getLong("bt", 0) != 0 && s.getLong("bt", 0) == s.getLong("at", -1);
    }

    static State read(Context c) {
        SharedPreferences s = prefs(c);
        State o = new State();
        o.words = words(c);
        o.style = s.getInt("centre", State.ICONS);
        o.opacity = s.getInt("fond", 85);
        o.ready = Radio.allowed(c);
        o.connected = o.ready && s.getBoolean("connected", false);
        o.left = s.getInt("l", -1);
        o.right = s.getInt("r", -1);
        o.box = s.getInt("b", -1);
        o.leftCharging = s.getBoolean("lc", false);
        o.rightCharging = s.getBoolean("rc", false);
        o.boxCharging = s.getBoolean("bc", false) && !old(s, "b", FRESH);
        o.leftOld = old(s, "l", FRESH);
        o.rightOld = old(s, "r", FRESH);
        o.boxOld = old(s, "b", BOX_FRESH);
        return o;
    }

    private static boolean old(SharedPreferences s, String k, long fresh) {
        return Math.abs(System.currentTimeMillis() - s.getLong(k + "t", 0)) > fresh;
    }
}
