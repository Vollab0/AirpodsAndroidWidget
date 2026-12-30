package app.ecouteurs.batterie;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.util.Base64;
import android.util.Log;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Tout le Bluetooth : reconnaître les écouteurs, savoir s'ils sont connectés, lire leur batterie. */
final class Radio {
    static final String TAG = "Ecouteurs";
    static final String TICK = "app.ecouteurs.batterie.TICK";
    private static final int FLAG_MUTABLE = 1 << 25;
    private static final long NEXT = 2 * 60000L, SAFETY = 10 * 60000L, WINDOW = 4000L;
    /** Écoute prolongée quand le boîtier s'ouvre ou se referme : c'est là qu'il donne son niveau. */
    private static final long EAGER_ON = 60000L, EAGER_OFF = 3 * 60000L;
    private static final int SAME_PLACE = 20;
    private static final int MIN_RSSI = -78;

    // ---- Autorisations

    static String[] permissions() {
        if (Build.VERSION.SDK_INT >= 31)
            return new String[]{"android.permission.BLUETOOTH_CONNECT", "android.permission.BLUETOOTH_SCAN"};
        if (Build.VERSION.SDK_INT == 29)
            return new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_BACKGROUND_LOCATION"};
        return new String[]{"android.permission.ACCESS_FINE_LOCATION"};
    }

    static boolean has(Context c, String permission) {
        return c.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT >= 31)
            return has(c, "android.permission.BLUETOOTH_CONNECT") && has(c, "android.permission.BLUETOOTH_SCAN");
        return has(c, "android.permission.ACCESS_FINE_LOCATION");
    }

    // ---- Les écouteurs

    static BluetoothAdapter adapter(Context c) {
        BluetoothManager m = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
        return m == null ? null : m.getAdapter();
    }

    static boolean isOn(Context c) {
        try { BluetoothAdapter a = adapter(c); return a != null && a.isEnabled(); }
        catch (SecurityException e) { return false; }
    }

    static Set<BluetoothDevice> bonded(Context c) {
        try {
            BluetoothAdapter a = adapter(c);
            Set<BluetoothDevice> s = a == null ? null : a.getBondedDevices();
            if (s != null) return s;
        } catch (SecurityException e) { Log.w(TAG, e); }
        return Collections.emptySet();
    }

    /** L'appareil choisi à la main, sinon celui dont le nom ou le service est celui d'AirPods. */
    static boolean isMine(Context c, BluetoothDevice d) {
        if (d == null) return false;
        String chosen = Store.prefs(c).getString("device", null);
        if (chosen != null) return chosen.equals(d.getAddress());
        try {
            String name = d.getName();
            if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("airpods")) return true;
            ParcelUuid[] ids = d.getUuids();
            if (ids != null) for (ParcelUuid id : ids)
                if ("74ec2172-0bad-4d01-8f77-997b2be0722a".equalsIgnoreCase(id.toString())) return true;
        } catch (SecurityException e) { Log.w(TAG, e); }
        return false;
    }

    /** Demande au système si les écouteurs sont connectés. null : il ne sait pas le dire. */
    static Boolean askConnected(Context c) {
        if (!allowed(c)) return null;
        if (!isOn(c)) return false;
        try {
            for (BluetoothDevice d : bonded(c))
                if (isMine(c, d) && Boolean.TRUE.equals(BluetoothDevice.class.getMethod("isConnected").invoke(d))) return true;
            return false;
        } catch (Exception e) {
            Log.w(TAG, "isConnected", e);
            return null;
        }
    }

    // ---- Le cycle : connecté -> écoute -> lecture -> pause de 2 minutes -> écoute...

    static void sync(Context c) {
        Boolean now = askConnected(c);
        setConnected(c, now == null ? Store.connected(c) : now);
    }

    static void setConnected(Context c, boolean on) {
        boolean changed = Store.connected(c) != on;
        Store.setConnected(c, on);
        if (changed) Store.prefs(c).edit().putLong("eager", SystemClock.elapsedRealtime() + (on ? EAGER_ON : EAGER_OFF)).apply();
        if (allowed(c) && isOn(c) && (on || changed)) {
            listen(c);
            alarm(c, on ? SAFETY : EAGER_OFF);
        } else {
            stop(c);
            alarms(c).cancel(tick(c));
        }
        BatteryWidget.refresh(c);
    }

    /** Écoute confiée au système : elle continue même quand l'app est fermée. */
    private static void listen(Context c) {
        stop(c);
        forget(c);
        try {
            BluetoothAdapter a = adapter(c);
            BluetoothLeScanner s = a == null ? null : a.getBluetoothLeScanner();
            if (s == null) return;
            // API 26, appelée par réflexion pour compiler aussi avec un SDK plus ancien.
            Object code = BluetoothLeScanner.class.getMethod("startScan", List.class, ScanSettings.class, PendingIntent.class)
                    .invoke(s, filters(), settings(ScanSettings.SCAN_MODE_BALANCED), scan(c));
            if (!Integer.valueOf(0).equals(code)) Log.w(TAG, "startScan : " + code);
        } catch (Exception e) { Log.w(TAG, "startScan", e); }
    }

    static void stop(Context c) {
        try {
            BluetoothAdapter a = adapter(c);
            BluetoothLeScanner s = a == null ? null : a.getBluetoothLeScanner();
            if (s != null) BluetoothLeScanner.class.getMethod("stopScan", PendingIntent.class).invoke(s, scan(c));
        } catch (Exception e) { Log.w(TAG, "stopScan", e); }
    }

    static List<ScanFilter> filters() {
        return Collections.singletonList(new ScanFilter.Builder().setManufacturerData(Pods.APPLE, Pods.FILTER, Pods.MASK).build());
    }

    static ScanSettings settings(int mode) { return new ScanSettings.Builder().setScanMode(mode).setReportDelay(0).build(); }

    static byte[] payload(ScanResult r) {
        ScanRecord record = r == null ? null : r.getScanRecord();
        return record == null ? null : record.getManufacturerSpecificData(Pods.APPLE);
    }

    /**
     * Garde le signal le plus fort pendant quelques secondes, pour ne pas lire les AirPods d'un voisin.
     * Rend vrai quand une lecture vient d'être retenue.
     */
    static boolean consider(Context c, List<ScanResult> results) {
        SharedPreferences s = Store.prefs(c);
        long now = SystemClock.elapsedRealtime(), since = s.getLong("pickSince", 0);
        int best = s.getInt("pickRssi", -999);
        String data = s.getString("pick", null);
        int boxBest = s.getInt("pickBoxRssi", -999);
        String box = s.getString("pickBox", null);
        if (data == null || since > now || now - since > 60000L) { since = now; best = boxBest = -999; data = box = null; }
        for (ScanResult r : results) {
            byte[] d = payload(r);
            Pods p = Pods.parse(d);
            if (p == null || r.getRssi() < MIN_RSSI) continue;
            if (r.getRssi() > best) {
                best = r.getRssi();
                data = Base64.encodeToString(d, Base64.NO_WRAP);
            }
            if (p.box >= 0 && r.getRssi() > boxBest) {
                boxBest = r.getRssi();
                box = Base64.encodeToString(d, Base64.NO_WRAP);
            }
        }
        if (data == null) return false;
        if (now - since < WINDOW) {
            s.edit().putLong("pickSince", since).putInt("pickRssi", best).putString("pick", data)
                    .putInt("pickBoxRssi", boxBest).putString("pickBox", box).apply();
            return false;
        }
        forget(c);
        Pods p = Pods.parse(Base64.decode(data, Base64.NO_WRAP));
        if (box != null && best - boxBest <= SAME_PLACE) p.takeBox(Pods.parse(Base64.decode(box, Base64.NO_WRAP)));
        Store.save(c, p);
        return true;
    }

    static void forget(Context c) { Store.prefs(c).edit().remove("pick").remove("pickSince").remove("pickRssi")
            .remove("pickBox").remove("pickBoxRssi").apply(); }

    /** Une lecture est faite : on repose la radio, puis on recommence. */
    static void rest(Context c) {
        long left = Store.prefs(c).getLong("eager", 0) - SystemClock.elapsedRealtime();
        boolean eager = left > 0 && left <= EAGER_OFF;     // au-delà : valeur d'avant un redémarrage
        if (eager && !Store.boxJustRead(c)) return;        // le boîtier n'a pas encore parlé : on continue
        stop(c);
        if (!Store.connected(c)) { alarms(c).cancel(tick(c)); return; }
        alarm(c, NEXT);
    }

    /** Le système n'est pas toujours à jour à l'instant de la coupure : on revérifie peu après. */
    static void recheck(Context c) { alarm(c, 10000); }

    private static AlarmManager alarms(Context c) { return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); }

    private static void alarm(Context c, long delay) {
        alarms(c).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + delay, tick(c));
    }

    private static PendingIntent tick(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, ScanReceiver.class).setAction(TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Modifiable : le système y ajoute les résultats de l'écoute. */
    private static PendingIntent scan(Context c) {
        return PendingIntent.getBroadcast(c, 2, new Intent(c, ScanReceiver.class).setAction("app.ecouteurs.batterie.SCAN"),
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? FLAG_MUTABLE : 0));
    }
}
