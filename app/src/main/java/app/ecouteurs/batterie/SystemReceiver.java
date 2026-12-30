package app.ecouteurs.batterie;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Connexion et déconnexion des écouteurs, redémarrage du téléphone. */
public final class SystemReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String action = String.valueOf(i.getAction());
        if (!action.startsWith("android.bluetooth.")) { Radio.sync(c); return; }
        BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if (!Radio.allowed(c) || !Radio.isMine(c, d)) return;
        if (action.equals(BluetoothDevice.ACTION_ACL_CONNECTED)) on(c);
        else if (action.equals(BluetoothDevice.ACTION_ACL_DISCONNECTED)) {
            // Une liaison secondaire peut se fermer alors que les écouteurs restent connectés.
            if (Boolean.TRUE.equals(Radio.askConnected(c))) Radio.recheck(c); else Radio.setConnected(c, false);
        } else if (i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1) == BluetoothProfile.STATE_CONNECTED) on(c);
    }

    private static void on(Context c) { if (!Store.connected(c)) Radio.setConnected(c, true); }
}
