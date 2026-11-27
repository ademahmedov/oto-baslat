package com.otobaslat.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/** Telefon acildiginda sistem bu sinifi cagirir; secili uygulamalari baslatan servisi calistirir. */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "OtoBaslat";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : null;
        Log.i(TAG, "Acilis sinyali alindi: " + action);

        if (!Prefs.isEnabled(context) || Prefs.getApps(context).isEmpty()) {
            Log.i(TAG, "Otomatik baslatma kapali veya liste bos.");
            return;
        }
        startLaunchService(context, Prefs.getDelay(context));
    }

    public static void startLaunchService(Context context, int delaySec) {
        Intent svc = new Intent(context, LaunchService.class);
        svc.putExtra(LaunchService.EXTRA_DELAY, delaySec);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        } catch (Exception e) {
            Log.e(TAG, "Servis baslatilamadi", e);
        }
    }
}
