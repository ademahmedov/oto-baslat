package com.otobaslat.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import java.util.List;

/**
 * Kisa sureli on plan servisi: belirlenen gecikmeden sonra secili uygulamalari
 * sirayla acar, ardindan kendini kapatir.
 */
public class LaunchService extends Service {
    public static final String EXTRA_DELAY = "delay";
    private static final String TAG = "OtoBaslat";
    private static final String CH_RUN = "otobaslat_run";
    private static final String CH_FALLBACK = "otobaslat_fallback";
    private static final int NOTIF_ID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createChannels();
        Notification n = new NotifBuilder(this, CH_RUN)
                .title(getString(R.string.app_name))
                .text("Seçili uygulamalar başlatılıyor…")
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Exception e) {
            Log.e(TAG, "startForeground hatasi", e);
        }

        if (running) return START_NOT_STICKY;
        running = true;

        int delaySec = intent != null ? intent.getIntExtra(EXTRA_DELAY, Prefs.getDelay(this)) : Prefs.getDelay(this);
        final List<String> apps = Prefs.getApps(this);
        final long interval = Prefs.getInterval(this) * 1000L;

        long t = delaySec * 1000L;
        for (final String pkg : apps) {
            handler.postDelayed(() -> launch(pkg), t);
            t += interval;
        }
        handler.postDelayed(this::finish, t + 1500);
        return START_NOT_STICKY;
    }

    private void launch(String pkg) {
        PackageManager pm = getPackageManager();
        Intent li = pm.getLaunchIntentForPackage(pkg);
        if (li == null) {
            Log.w(TAG, "Uygulama bulunamadi (silinmis olabilir): " + pkg);
            return;
        }
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);

        boolean canStartFromBackground = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || Settings.canDrawOverlays(this);
        if (canStartFromBackground) {
            try {
                startActivity(li);
                Log.i(TAG, "Baslatildi: " + pkg);
                return;
            } catch (Exception e) {
                Log.e(TAG, "Baslatma hatasi: " + pkg, e);
            }
        }
        // Izin yoksa: dokununca uygulamayi acan bir bildirim goster.
        showFallbackNotification(pkg, li);
    }

    private void showFallbackNotification(String pkg, Intent li) {
        String label = pkg;
        try {
            label = getPackageManager()
                    .getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ignored) {}

        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, pkg.hashCode(), li, piFlags);

        Notification n = new NotifBuilder(this, CH_FALLBACK)
                .title(label)
                .text("Açmak için dokunun (otomatik açma izni verilmemiş)")
                .intent(pi)
                .autoCancel()
                .build();
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(pkg.hashCode(), n);
    }

    private void finish() {
        running = false;
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(
                CH_RUN, "Açılışta çalışma", NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(
                CH_FALLBACK, "Uygulama açma hatırlatması", NotificationManager.IMPORTANCE_HIGH));
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    /** Eski ve yeni Android surumleri icin basit bildirim olusturucu. */
    private static class NotifBuilder {
        private final Notification.Builder b;

        @SuppressWarnings("deprecation")
        NotifBuilder(Context c, String channel) {
            b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(c, channel)
                    : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_notif);
        }
        NotifBuilder title(CharSequence s) { b.setContentTitle(s); return this; }
        NotifBuilder text(CharSequence s) { b.setContentText(s); return this; }
        NotifBuilder intent(PendingIntent pi) { b.setContentIntent(pi); return this; }
        NotifBuilder autoCancel() { b.setAutoCancel(true); return this; }
        Notification build() { return b.build(); }
    }
}
