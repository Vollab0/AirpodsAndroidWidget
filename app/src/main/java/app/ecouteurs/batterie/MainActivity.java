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
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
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
import android.view.WindowInsets;
import android.widget.FrameLayout;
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
    private TextView note;
    private CardView allow, background, battery, widget, style, ground, choose;
    private Drawn pill;
    private SeekBar bar;
    private BluetoothLeScanner scanner;
    /** Vrai pendant que le doigt déplace le curseur. */
    private boolean dragging;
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
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(w.title(), 32, Look.INK);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        pill = new Drawn(this) {
            @Override void draw(Pen p, float width, float height) {
                p.move(4, 12);
                Look.pill(p, 41, 25, unrestricted());
                p.move(-4, -12);
            }
        };
        pill.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (unrestricted()) appSettings(); else unrestrict(); } });
        head.addView(pill, new LinearLayout.LayoutParams(dp(49), dp(49)));
        Drawn gear = new Drawn(this) {
            @Override void draw(Pen p, float width, float height) { Look.gear(p, width / 2, height / 2); }
        };
        gear.setContentDescription(w.appSettings());
        gear.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { appSettings(); } });
        LinearLayout.LayoutParams g = new LinearLayout.LayoutParams(dp(48), dp(49));
        g.rightMargin = -dp(12);
        head.addView(gear, g);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = dp(10);
        col.addView(head, hp);

        preview = new Preview(this);
        col.addView(preview, new LinearLayout.LayoutParams(-1, dp(190)));
        note = text("", 14, Look.SOFT);
        LinearLayout.LayoutParams n = new LinearLayout.LayoutParams(-1, -2);
        n.setMargins(dp(4), dp(13), dp(4), dp(18));
        col.addView(note, n);

        allow = card(col, new Look.Card(Look.BLUETOOTH, w.allow(), w.allowHint()), new Runnable() { public void run() { requestPermissions(Radio.permissions(), 1); } });
        background = card(col, new Look.Card(Look.POWER, w.allowBackground(), w.keepHint()), new Runnable() { public void run() { askBackground(); } });
        battery = card(col, new Look.Card(Look.POWER, w.keepRunning(), w.keepHint()), new Runnable() { public void run() { unrestrict(); } });
        allow.card.chevron = background.card.chevron = battery.card.chevron = true;

        section(col, w.widgetSettings());
        Look.Card c = new Look.Card(Look.PHONE, w.addWidget(), w.addHint());
        c.right = Look.BUTTON;
        c.chip = w.add();
        widget = card(col, c, new Runnable() { public void run() { pin(); } });
        c = new Look.Card(Look.RING, w.changeCenter(), w.centerHint());
        c.right = Look.CHIPS;
        c.chip = w.icon();
        c.chip2 = "%";
        c.chevron = true;
        style = card(col, c, new Runnable() { public void run() { style(); } });
        c = new Look.Card(Look.GLASS, w.background(), w.backgroundHint());
        c.right = Look.CHIP;
        c.value = Store.read(this).opacity;
        c.chip = w.percent(c.value);
        ground = card(null, c, null);
        col.addView(slider(), below());

        section(col, w.preferences());
        c = new Look.Card(Look.BUDS, w.chooseEarbuds(), w.earbudsHint());
        c.right = Look.CHIP;
        c.chip = "AirPods Pro";
        c.chevron = true;
        choose = card(col, c, new Runnable() { public void run() { choose(); } });
        // « Language » reste lisible, quelle que soit la langue choisie.
        c = new Look.Card(Look.GLOBE, w.index() == 0 ? w.language() : w.language() + " · Language", Words.LANGUAGES[w.index()]);
        c.chevron = true;
        card(col, c, new Runnable() { public void run() { language(); } });

        final ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(col);
        FrameLayout root = new FrameLayout(this);
        Drawn wall = new Drawn(this) {
            @Override void draw(Pen p, float width, float height) { Look.ground(p, width, height); }
        };
        wall.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(wall, new FrameLayout.LayoutParams(-1, -1));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        // Le fond passe sous les barres du système, le contenu reste dégagé.
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                scroll.setPadding(dp(Look.MARGIN) + i.getSystemWindowInsetLeft(), dp(24) + i.getSystemWindowInsetTop(),
                        dp(Look.MARGIN) + i.getSystemWindowInsetRight(), dp(12) + i.getSystemWindowInsetBottom());
                return i;
            }
        });
        setContentView(root);
    }

    /** La carte de transparence : le dessin, et par-dessus un vrai curseur invisible qui reçoit le doigt. */
    private View slider() {
        bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(ground.card.value);
        bar.setProgressDrawable(new ColorDrawable(0));
        bar.setThumb(new ColorDrawable(0));
        bar.setBackground(null);
        bar.setPadding(dp(20), 0, dp(20), 0);
        bar.setContentDescription(w.background());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) {
                ground.card.value = v;
                ground.card.chip = w.percent(v);
                ground.update();
                ground.invalidate();
                show();
                if (!dragging) save(v);
            }
            @Override public void onStartTrackingTouch(SeekBar b) { dragging = true; }
            @Override public void onStopTrackingTouch(SeekBar b) { dragging = false; save(b.getProgress()); }
            private void save(int v) {
                if (Store.read(MainActivity.this).opacity == v) return;
                Store.prefs(MainActivity.this).edit().putInt("fond", v).apply();
                BatteryWidget.refresh(MainActivity.this);
            }
        });
        FrameLayout box = new FrameLayout(this) {
            @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                int y = dp(ground.card.sliderY), x = dp(ground.card.textX()) - dp(20);
                bar.layout(x, y - dp(20), r - l - dp(Look.PAD) + dp(20), y + dp(20));
            }
        };
        box.addView(ground, new FrameLayout.LayoutParams(-1, -2));
        box.addView(bar, new FrameLayout.LayoutParams(-1, dp(40)));
        return box;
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
        if (dragging) s.opacity = bar.getProgress();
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
        visible(battery, s.ready && !unrestricted());
        pill.setContentDescription(unrestricted() ? w.unrestricted() : w.keepRunning());
        pill.invalidate();
        style.card.chip2 = s.style == State.LETTERS ? w.letter(0) + " " + w.letter(1) : s.style == State.OBJECTS ? "3D" : "%";
        style.card.active = s.style == State.ICONS ? 1 : 2;
        style.update();
        choose.card.chip = device();
        choose.update();
    }

    /** Le nom de mes écouteurs, raccourci s'il est long. */
    private String device() {
        if (Radio.allowed(this)) for (BluetoothDevice d : Radio.bonded(this)) if (Radio.isMine(this, d)) {
            String name = null;
            try { name = d.getName(); } catch (SecurityException e) { Log.w(Radio.TAG, e); }
            if (name != null && !name.trim().isEmpty()) return name.length() > 14 ? name.substring(0, 13).trim() + "…" : name;
        }
        return "AirPods Pro";
    }

    private boolean unrestricted() {
        return ((PowerManager) getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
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

    private static LinearLayout.LayoutParams below() { return new LinearLayout.LayoutParams(-1, -2); }

    private void section(LinearLayout parent, String label) {
        TextView t = text(label, 13.5f, Look.SECTION);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setLetterSpacing(.02f);
        LinearLayout.LayoutParams p = below();
        p.topMargin = dp(12);
        p.bottomMargin = dp(10);
        parent.addView(t, p);
    }

    private CardView card(LinearLayout parent, Look.Card c, final Runnable action) {
        CardView v = new CardView(this, c);
        if (action != null) v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { action.run(); } });
        if (parent != null) parent.addView(v, below());
        return v;
    }

    /** Une vue dessinée avec Pen, en dp. */
    private abstract static class Drawn extends View {
        Drawn(Context c) { super(c); }
        abstract void draw(Pen p, float width, float height);
        @Override protected void onDraw(Canvas canvas) {
            float k = getResources().getDisplayMetrics().density;
            canvas.scale(k, k);
            draw(new AndroidPen(getContext(), canvas), getWidth() / k, getHeight() / k);
        }
    }

    /** Une carte de réglage, avec l'écart qui la sépare de la suivante. */
    private static final class CardView extends Drawn {
        final Look.Card card;
        private String shown = "";

        CardView(Context c, Look.Card card) {
            super(c);
            this.card = card;
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(0xFFFFFFFF);
            float k = getResources().getDisplayMetrics().density;
            mask.setCornerRadius(20 * k);
            setForeground(new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, new InsetDrawable(mask, 0, 0, 0, Math.round(Look.GAP * k))));
            update();
        }

        /** À appeler quand un texte de la carte change. */
        void update() {
            String now = card.title + ". " + card.sub + (card.chip == null || card.right == Look.BUTTON ? "" : ". " + (card.active == 2 ? card.chip2 : card.chip));
            if (now.equals(shown)) return;
            shown = now;
            setContentDescription(now);
            requestLayout();
            invalidate();
        }

        private float scale() { return Math.max(.9f, Math.min(getResources().getConfiguration().fontScale, 1.5f)); }

        @Override protected void onMeasure(int w, int h) {
            float k = getResources().getDisplayMetrics().density;
            int width = MeasureSpec.getSize(w);
            setMeasuredDimension(width, Math.round((Look.card(new AndroidPen(getContext(), new Canvas()), card, width / k, scale(), false) + Look.GAP) * k));
        }

        @Override void draw(Pen p, float width, float height) { Look.card(p, card, width, scale(), true); }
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
