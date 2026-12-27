package dev.thalisson.thumbhop;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.util.Log;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;

final class Updater extends BroadcastReceiver {
    private static final String LATEST = "https://api.github.com/repos/thalissonbarbosas/thumbhop/releases/latest";
    private static final String INSTALL_STATUS = "dev.thalisson.thumbhop.INSTALL_STATUS";
    private static final int TIMEOUT_MS = 10_000;

    private record Release(String version, String notes, String apk) {
    }

    private final Activity activity;
    private final Runnable onChange;
    private int progress;

    Updater(Activity activity, Runnable onChange) {
        this.activity = activity;
        this.onChange = onChange;
        activity.registerReceiver(this, new IntentFilter(INSTALL_STATUS), Context.RECEIVER_NOT_EXPORTED);
    }

    void close() {
        activity.unregisterReceiver(this);
    }

    String status() {
        return progress == 0 ? installedVersion() : activity.getString(progress);
    }

    void check() {
        if (progress != 0) return;
        run(R.string.update_checking, R.string.update_check_failed, () -> {
            Release latest = latest();
            boolean newer = Version.isNewer(latest.version, installedVersion());
            return newer ? () -> offer(latest) : () -> toast(R.string.update_none);
        });
    }

    private void offer(Release release) {
        new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.update_available, release.version))
                .setMessage(release.notes)
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(R.string.update_install, (d, which) -> run(R.string.update_downloading, R.string.update_failed, () -> {
                    install(release.apk);
                    return () -> { };
                }))
                .show();
    }

    private void run(int label, int failure, Callable<Runnable> work) {
        showProgress(label);
        new Thread(() -> {
            Runnable result;
            try {
                result = work.call();
            } catch (Exception e) {
                Log.w("ThumbHop", "update", e);
                result = () -> toast(failure);
            }
            Runnable next = result;
            activity.runOnUiThread(() -> {
                if (activity.isDestroyed()) return;
                showProgress(0);
                next.run();
            });
        }).start();
    }

    private void showProgress(int label) {
        progress = label;
        onChange.run();
    }

    private static Release latest() throws IOException, JSONException {
        JSONObject release;
        try (InputStream in = open(LATEST)) {
            release = new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        String notes = release.getString("body").split("\n---")[0].replaceAll("(?m)^#+ ", "").replace("`", "").strip();
        return new Release(release.getString("tag_name").replaceFirst("^v", ""), notes, apkUrl(release.getJSONArray("assets")));
    }

    private static String apkUrl(JSONArray assets) throws JSONException {
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            if (asset.getString("name").endsWith(".apk")) return asset.getString("browser_download_url");
        }
        throw new JSONException("no APK in the release");
    }

    private void install(String apk) throws IOException {
        PackageInstaller installer = activity.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(activity.getPackageName());
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (InputStream in = open(apk); OutputStream out = session.openWrite("apk", 0, -1)) {
                in.transferTo(out);
                session.fsync(out);
            }
            Intent status = new Intent(INSTALL_STATUS).setPackage(activity.getPackageName());
            session.commit(PendingIntent.getBroadcast(activity, id, status, PendingIntent.FLAG_MUTABLE).getIntentSender());
        } catch (IOException | RuntimeException e) {
            installer.abandonSession(id);
            throw e;
        }
    }

    private static InputStream open(String url) throws IOException {
        URLConnection connection = new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", "ThumbHop");
        connection.setRequestProperty("Connection", "close");
        return connection.getInputStream();
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        switch (status) {
            case PackageInstaller.STATUS_PENDING_USER_ACTION -> activity.startActivity(intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class));
            case PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> { }
            default -> {
                Log.w("ThumbHop", "install: " + intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                toast(R.string.update_failed);
            }
        }
    }

    private String installedVersion() {
        try {
            return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private void toast(int message) {
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
