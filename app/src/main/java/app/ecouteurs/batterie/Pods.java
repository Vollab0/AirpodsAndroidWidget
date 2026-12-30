package app.ecouteurs.batterie;

/**
 * Une lecture du signal Bluetooth public des AirPods (données fabricant Apple 0x004C, type 0x07).
 * Niveaux par paliers de 10 %, -1 si l'élément ne répond pas.
 */
final class Pods {
    static final int APPLE = 0x004C;
    static final byte[] FILTER = {0x07, 0x19};
    static final byte[] MASK = {(byte) 0xFF, (byte) 0xFF};

    int left = -1, right = -1, box = -1;
    boolean leftCharging, rightCharging, boxCharging;

    /** Rend null si ce ne sont pas des AirPods Pro 2 (Lightning ou USB-C). */
    static Pods parse(byte[] d) {
        if (d == null || d.length < 8 || d[0] != 0x07 || d[1] != 0x19 || d[2] != 0x01) return null;
        int model = (d[3] & 0xFF) << 8 | (d[4] & 0xFF);
        if (model != 0x1420 && model != 0x2420) return null;
        // Bit 5 du statut : l'écouteur principal, celui qui émet, est le gauche.
        boolean leftIsMain = (d[5] & 0x20) != 0;
        int high = d[6] >> 4 & 0x0F, low = d[6] & 0x0F, flags = d[7] >> 4 & 0x0F;
        Pods p = new Pods();
        p.left = level(leftIsMain ? low : high);
        p.right = level(leftIsMain ? high : low);
        p.box = level(d[7] & 0x0F);
        p.leftCharging = p.left >= 0 && (flags & (leftIsMain ? 1 : 2)) != 0;
        p.rightCharging = p.right >= 0 && (flags & (leftIsMain ? 2 : 1)) != 0;
        p.boxCharging = p.box >= 0 && (flags & 4) != 0;
        return p.left < 0 && p.right < 0 && p.box < 0 ? null : p;
    }

    /** Un seul des deux écouteurs connaît parfois le niveau du boîtier : on le reprend de l'autre signal. */
    void takeBox(Pods other) {
        if (box >= 0 || other == null || other.box < 0) return;
        box = other.box;
        boxCharging = other.boxCharging;
    }

    private static int level(int n) { return n <= 10 ? n * 10 : -1; }
}
