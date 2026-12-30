package app.ecouteurs.batterie;

import android.bluetooth.le.ScanResult;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.util.List;

/** Reçoit les signaux captés en arrière-plan, et le réveil régulier. */
public final class ScanReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Radio.TICK.equals(i.getAction())) { Radio.sync(c); return; }
        int error = i.getIntExtra("android.bluetooth.le.extra.ERROR_CODE", 0);
        if (error != 0) { Log.w(Radio.TAG, "scan : " + error); return; }
        List<ScanResult> list = i.getParcelableArrayListExtra("android.bluetooth.le.extra.LIST_SCAN_RESULT");
        if (list == null || !Radio.consider(c, list)) return;
        Radio.rest(c);
        BatteryWidget.refresh(c);
    }
}
