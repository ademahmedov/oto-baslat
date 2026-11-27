package com.otobaslat.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private final List<AppItem> allApps = new ArrayList<>();
    private final List<AppItem> shownApps = new ArrayList<>();
    private List<String> selected;
    private AppAdapter adapter;

    private TextView txtStatus, txtCount;
    private Button btnOverlay, btnBattery;
    private ProgressBar progress;

    static class AppItem {
        String pkg;
        String label;
        Drawable icon;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        selected = Prefs.getApps(this);

        Switch swEnabled = findViewById(R.id.swEnabled);
        EditText edDelay = findViewById(R.id.edDelay);
        EditText edInterval = findViewById(R.id.edInterval);
        EditText edSearch = findViewById(R.id.edSearch);
        txtStatus = findViewById(R.id.txtStatus);
        txtCount = findViewById(R.id.txtCount);
        btnOverlay = findViewById(R.id.btnOverlay);
        btnBattery = findViewById(R.id.btnBattery);
        progress = findViewById(R.id.progress);
        ListView list = findViewById(R.id.list);

        swEnabled.setChecked(Prefs.isEnabled(this));
        swEnabled.setOnCheckedChangeListener((b, v) -> Prefs.setEnabled(this, v));

        edDelay.setText(String.valueOf(Prefs.getDelay(this)));
        edInterval.setText(String.valueOf(Prefs.getInterval(this)));
        edDelay.addTextChangedListener(new SimpleWatcher(s -> Prefs.setDelay(this, parse(s, 15))));
        edInterval.addTextChangedListener(new SimpleWatcher(s -> Prefs.setInterval(this, parse(s, 4))));
        edSearch.addTextChangedListener(new SimpleWatcher(this::filter));

        btnOverlay.setOnClickListener(v -> openOverlaySettings());
        btnBattery.setOnClickListener(v -> openBatterySettings());
        findViewById(R.id.btnAutostart).setOnClickListener(v -> openVendorAutostart());
        findViewById(R.id.btnTest).setOnClickListener(v -> {
            if (selected.isEmpty()) {
                toast("Önce en az bir uygulama seçin");
                return;
            }
            toast("3 saniye sonra seçili uygulamalar açılacak");
            BootReceiver.startLaunchService(this, 3);
        });

        adapter = new AppAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, view, pos, id) -> toggle(shownApps.get(pos)));

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    // ---------- Uygulama listesi ----------

    private void loadApps() {
        progress.setVisibility(View.VISIBLE);
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
            List<AppItem> items = new ArrayList<>();
            List<String> seen = new ArrayList<>();
            for (ResolveInfo ri : infos) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || seen.contains(pkg)) continue;
                seen.add(pkg);
                AppItem it = new AppItem();
                it.pkg = pkg;
                it.label = ri.loadLabel(pm).toString();
                it.icon = ri.loadIcon(pm);
                items.add(it);
            }
            Collections.sort(items, (a, b) -> a.label.compareToIgnoreCase(b.label));
            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(items);
                progress.setVisibility(View.GONE);
                filter("");
            });
        }).start();
    }

    private void filter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.getDefault());
        shownApps.clear();
        // Secili olanlar ustte gorunsun
        for (AppItem a : allApps) if (selected.contains(a.pkg) && matches(a, query)) shownApps.add(a);
        for (AppItem a : allApps) if (!selected.contains(a.pkg) && matches(a, query)) shownApps.add(a);
        adapter.notifyDataSetChanged();
        updateCount();
    }

    private boolean matches(AppItem a, String q) {
        return q.isEmpty() || a.label.toLowerCase(Locale.getDefault()).contains(q) || a.pkg.contains(q);
    }

    private void toggle(AppItem a) {
        if (selected.contains(a.pkg)) selected.remove(a.pkg);
        else selected.add(a.pkg);
        Prefs.setApps(this, selected);
        adapter.notifyDataSetChanged();
        updateCount();
    }

    private void updateCount() {
        txtCount.setText("Seçili uygulama: " + selected.size()
                + (selected.isEmpty() ? "" : "  (açılış sırası seçim sırasıdır)"));
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return shownApps.size(); }
        @Override public Object getItem(int i) { return shownApps.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View v, ViewGroup parent) {
            if (v == null) v = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_app, parent, false);
            AppItem a = shownApps.get(i);
            ((ImageView) v.findViewById(R.id.icon)).setImageDrawable(a.icon);
            ((TextView) v.findViewById(R.id.label)).setText(a.label);
            int order = selected.indexOf(a.pkg);
            ((TextView) v.findViewById(R.id.pkg)).setText(order >= 0 ? (order + 1) + ". sırada  •  " + a.pkg : a.pkg);
            CheckBox cb = v.findViewById(R.id.check);
            cb.setChecked(order >= 0);
            cb.setOnClickListener(x -> toggle(a));
            return v;
        }
    }

    // ---------- Izinler ve durum ----------

    private boolean hasOverlay() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
    }

    private boolean ignoresBattery() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void updateStatus() {
        boolean ov = hasOverlay();
        boolean bat = ignoresBattery();
        btnOverlay.setText(ov ? "✓ Diğer uygulamaların üzerinde gösterme izni verildi"
                : "1) Diğer uygulamaların üzerinde gösterme iznini ver (gerekli)");
        btnBattery.setText(bat ? "✓ Pil optimizasyonu kapalı"
                : "2) Pil optimizasyonunu kapat (önerilir)");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !ov) {
            txtStatus.setText("⚠ İzin olmadan Android 10+ uygulamaları kendiliğinden açamaz; sadece dokunarak açılan bildirim gösterilir.");
        } else {
            txtStatus.setText("Hazır. Telefon yeniden başladığında seçili uygulamalar sırayla açılacak.");
        }
    }

    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) { toast("Bu sürümde gerekmez"); return; }
        tryStart(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
    }

    private void openBatterySettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) { toast("Bu sürümde gerekmez"); return; }
        Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + getPackageName()));
        if (!tryStart(i)) tryStart(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    }

    /** Xiaomi, Huawei, Oppo, Vivo vb. cihazlarin kendi "Otomatik baslatma" ekranlari. */
    private void openVendorAutostart() {
        String[][] targets = {
                {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
                {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"},
                {"com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"},
                {"com.asus.mobilemanager", "com.asus.mobilemanager.entry.FunctionActivity"},
                {"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"},
        };
        for (String[] t : targets) {
            Intent i = new Intent().setComponent(new ComponentName(t[0], t[1]));
            if (tryStart(i)) {
                toast("Listede \"" + getString(R.string.app_name) + "\" uygulamasını açık konuma getirin");
                return;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Otomatik başlatma")
                .setMessage("Bu cihazda özel bir otomatik başlatma ekranı bulunamadı. Uygulama ayarlarında "
                        + "\"Otomatik başlat\", \"Arka planda çalışma\" veya \"Pil: Kısıtlama yok\" seçeneklerini açın.")
                .setPositiveButton("Uygulama ayarları", (d, w) -> tryStart(new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private boolean tryStart(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Yardimcilar ----------

    private static int parse(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    interface OnText { void on(String s); }

    static class SimpleWatcher implements TextWatcher {
        private final OnText cb;
        SimpleWatcher(OnText cb) { this.cb = cb; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable e) { cb.on(e.toString()); }
    }
}
