package app.ecouteurs.batterie;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Preview preview;
    private TextView note, allow, background, battery, widget, choose, style, ground;
    private BluetoothLeScanner scanner;
    private boolean dark;
    private Words w;

    private final ScanCallback live = new ScanCallback() {
        @Override public void onScanResult(int type, ScanResult r) {
            if (Radio.consider(MainActivity.this, Collections.singletonList(r))) {
                BatteryWidget.refresh(MainActivity.this);
                show();
            }
        }
        @Override public void onScanFailed(int code) { Log.w(Radio.TAG, "écoute directe : " + code); }
    };

    private final Runnable every = new Runnable() {
        @Override public void run() {
            Boolean on = Radio.askConnected(MainActivity.this);
            if (on != null && on != Store.connected(MainActivity.this)) Radio.setConnected(MainActivity.this, on);
            if (scanner == null) startLive();
            show();
            ui.postDelayed(this, 3000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = Store.words(this);
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(28));

        TextView title = text(w.title(), 32, dark ? 0xFFFFFFFF : 0xFF1C1C1E);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        col.addView(title);
        preview = new Preview(this);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(190));
        p.topMargin = dp(16);
        col.addView(preview, p);
        note = text("", 14, dark ? 0xFFAEAEB2 : 0xFF6C6C70);
        LinearLayout.LayoutParams n = new LinearLayout.LayoutParams(-1, -2);
        n.setMargins(dp(4), dp(12), dp(4), dp(12));
        col.addView(note, n);

        allow = row(col, w.allow(), new Runnable() { public void run() { requestPermissions(Radio.permissions(), 1); } });
        background = row(col, w.allowBackground(), new Runnable() { public void run() { askBackground(); } });
        widget = row(col, w.addWidget(), new Runnable() { public void run() { pin(); } });
        battery = row(col, w.keepRunning(), new Runnable() { public void run() { unrestrict(); } });
        style = row(col, w.changeCenter(), new Runnable() { public void run() { style(); } });
        ground = row(col, w.background(), new Runnable() { public void run() { ground(); } });
        choose = row(col, w.chooseEarbuds(), new Runnable() { public void run() { choose(); } });
        // « Language » reste lisible, quelle que soit la langue choisie.
        row(col, w.index() == 0 ? w.language() : w.language() + " · Language", new Runnable() { public void run() { language(); } });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(col);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        Radio.sync(this);
        ui.post(every);
    }

    @Override protected void onPause() {
        super.onPause();
        ui.removeCallbacks(every);
        if (scanner != null) try { scanner.stopScan(live); } catch (RuntimeException e) { Log.w(Radio.TAG, e); }
        scanner = null;
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        // Refus définitif : seuls les réglages permettent encore d'accepter.
        if (code == 1 && !Radio.allowed(this) && names.length > 0 && !shouldShowRequestPermissionRationale(names[0])) appSettings();
        Radio.sync(this);
        show();
    }

    private void startLive() {
        if (!Radio.allowed(this) || !Radio.isOn(this)) return;
        try {
            BluetoothAdapter a = Radio.adapter(this);
            BluetoothLeScanner s = a == null ? null : a.getBluetoothLeScanner();
            if (s == null) return;
            s.startScan(Radio.filters(), Radio.settings(ScanSettings.SCAN_MODE_LOW_LATENCY), live);
            scanner = s;
        } catch (RuntimeException e) { Log.w(Radio.TAG, e); }
    }

    private void show() {
        State s = Store.read(this);
        preview.set(s);
        long at = Store.prefs(this).getLong("at", 0);
        String t;
        if (!s.ready) t = w.needsBluetooth();
        else if (!Radio.isOn(this)) t = w.bluetoothOff();
        else if (at == 0) t = w.searching();
        else if (System.currentTimeMillis() - at < 60000) t = w.justNow();
        else t = w.lastRead(System.currentTimeMillis() - at);
        if (s.ready && at != 0 && (s.box < 0 || s.boxOld)) t += "\n" + w.caseHint();
        if (!t.contentEquals(note.getText())) note.setText(t);
        visible(allow, !s.ready);
        visible(background, s.ready && Build.VERSION.SDK_INT == 30 && !Radio.has(this, "android.permission.ACCESS_BACKGROUND_LOCATION"));
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        visible(battery, s.ready && !pm.isIgnoringBatteryOptimizations(getPackageName()));
        visible(widget, s.ready);
        visible(choose, s.ready);
    }

    private static void visible(View v, boolean on) { v.setVisibility(on ? View.VISIBLE : View.GONE); }

    // ---- Actions

    private void askBackground() { requestPermissions(new String[]{"android.permission.ACCESS_BACKGROUND_LOCATION"}, 2); }

    private void pin() {
        try { // API 26
            AppWidgetManager m = AppWidgetManager.getInstance(this);
            Object ok = AppWidgetManager.class.getMethod("requestPinAppWidget", ComponentName.class, Bundle.class, PendingIntent.class)
                    .invoke(m, new ComponentName(this, BatteryWidget.class), null, null);
            if (Boolean.TRUE.equals(ok)) return;
        } catch (Exception e) { Log.w(Radio.TAG, e); }
        Toast.makeText(this, w.addByHand(), Toast.LENGTH_LONG).show();
    }

    private void style() {
        final int[] styles = {State.ICONS, State.NUMBERS, State.LETTERS, State.OBJECTS};
        int now = 0;
        for (int i = 0; i < styles.length; i++) if (styles[i] == Store.read(this).style) now = i;
        new AlertDialog.Builder(this).setTitle(w.centerTitle())
                .setSingleChoiceItems(new String[]{w.icons(), w.percentage(), w.letters(), w.models()}, now, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int i) {
                        Store.prefs(MainActivity.this).edit().putInt("centre", styles[i]).apply();
                        dialog.dismiss();
                        BatteryWidget.refresh(MainActivity.this);
                        show();
                    }
                }).setNegativeButton(w.cancel(), null).show();
    }

    private void language() {
        new AlertDialog.Builder(this).setTitle(w.language())
                .setSingleChoiceItems(Words.LANGUAGES, w.index(), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int i) {
                        Store.prefs(MainActivity.this).edit().putString("language", Words.CODES[i]).apply();
                        dialog.dismiss();
                        BatteryWidget.refresh(MainActivity.this);
                        recreate();
                    }
                }).setNegativeButton(w.cancel(), null).show();
    }

    private void ground() {
        final TextView label = text("", 16, dark ? 0xFFFFFFFF : 0xFF1C1C1E);
        final SeekBar bar = new SeekBar(this);
        final int before = Store.read(this).opacity;
        bar.setMax(100);
        bar.setProgress(before);
        label.setText(w.opacity(before));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) {
                label.setText(w.opacity(v));
                State s = Store.read(MainActivity.this);
                s.opacity = v;
                preview.set(s);
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(16), dp(24), 0);
        box.addView(label);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        box.addView(bar, p);
        new AlertDialog.Builder(this).setTitle(w.backgroundTitle()).setView(box)
                .setPositiveButton(w.apply(), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        Store.prefs(MainActivity.this).edit().putInt("fond", bar.getProgress()).apply();
                        BatteryWidget.refresh(MainActivity.this);
                        show();
                    }
                }).setNegativeButton(w.cancel(), null).show();
    }

    private void unrestrict() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (RuntimeException e) { appSettings(); }
    }

    private void appSettings() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }

    private void choose() {
        final List<String> names = new ArrayList<>(), addresses = new ArrayList<>();
        names.add(w.automatic());
        addresses.add(null);
        String chosen = Store.prefs(this).getString("device", null);
        int at = 0;
        for (BluetoothDevice d : Radio.bonded(this)) {
            String name = null;
            try { name = d.getName(); } catch (SecurityException e) { Log.w(Radio.TAG, e); }
            if (d.getAddress().equals(chosen)) at = names.size();
            names.add(name == null ? d.getAddress() : name);
            addresses.add(d.getAddress());
        }
        new AlertDialog.Builder(this).setTitle(w.myEarbuds())
                .setSingleChoiceItems(names.toArray(new String[0]), at, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int i) {
                        Store.prefs(MainActivity.this).edit().putString("device", addresses.get(i)).apply();
                        dialog.dismiss();
                        Radio.sync(MainActivity.this);
                        show();
                    }
                }).setNegativeButton(w.cancel(), null).show();
    }

    // ---- Vues

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private TextView row(LinearLayout parent, String label, final Runnable action) {
        TextView t = text(label, 17, dark ? 0xFFFFFFFF : 0xFF1C1C1E);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(54));
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(dark ? 0xFF1C1C1E : 0xFFFFFFFF);
        g.setCornerRadius(dp(16));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x1A000000), g, null));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { action.run(); } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        parent.addView(t, p);
        return t;
    }

    /** La même carte que le widget. */
    private final class Preview extends View {
        private State s = new State();
        Preview(Context c) { super(c); }
        void set(State next) { s = next; setContentDescription(next.spoken()); invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            float k = getResources().getDisplayMetrics().density;
            canvas.scale(k, k);
            // Un faux fond d'écran, pour juger la transparence.
            android.graphics.Paint wall = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            wall.setShader(new android.graphics.LinearGradient(0, 0, getWidth() / k, getHeight() / k, 0xFF7E7A72, 0xFF6E3A20, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new android.graphics.RectF(0, 0, getWidth() / k, getHeight() / k), 23, 23, wall);
            Face.draw(new AndroidPen(getContext(), canvas), s, getWidth() / k, getHeight() / k);
        }
    }
}
