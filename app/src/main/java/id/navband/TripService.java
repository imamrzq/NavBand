package id.navband;

import android.annotation.SuppressLint;
import android.app.*;
import android.content.Intent;
import android.location.*;
import android.os.*;
import java.util.Locale;

public class TripService extends Service implements LocationListener {
    private static TripService active;
    private static String turn = "", dist = "", raw = "(belum ada data Maps)";
    private static int meters = -1;

    private Location last;
    private float totalMeters;
    private int kmh, lastStage = -1;
    private String lastTurn = "";
    private long lastSent;

    static void onMaps(String t, String d, int m, String r) {
        turn = t; dist = d; meters = m; raw = r;
        if (active != null) active.send();
    }

    static String screen() {
        if (active == null) return "Berhenti";
        return turn + " " + dist + "\n" + active.kmh + " km/j\ntempuh " + active.km() + " km\n\nMaps: " + raw;
    }

    private String km() { return String.format(new Locale("id"), "%.1f", totalMeters / 1000); }

    @SuppressLint("MissingPermission")
    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("run", "NavBand aktif", NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel("band", "Kirim ke band", NotificationManager.IMPORTANCE_DEFAULT));
        startForeground(1, new Notification.Builder(this, "run")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("NavBand merekam perjalanan").build());
        getSystemService(LocationManager.class)
                .requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
        turn = ""; dist = ""; meters = -1;
        active = this;
    }

    @Override public void onLocationChanged(Location l) {
        if (!l.hasAccuracy() || l.getAccuracy() > 25) return;
        float speed = l.hasSpeed() ? l.getSpeed() : 0;
        kmh = Math.round(speed * 3.6f);
        if (last != null && speed > 1) totalMeters += last.distanceTo(l);
        last = l;
        send();
    }

    // Kirim hanya saat arah berubah, mendekati belokan (500/200/50 m), atau tiap 60 detik.
    private void send() {
        int stage = meters < 0 || meters > 500 ? 0 : meters > 200 ? 1 : meters > 50 ? 2 : 3;
        long now = SystemClock.elapsedRealtime();
        boolean changed = !turn.equals(lastTurn) || stage > lastStage;
        if (!changed && now - lastSent < 60000) { lastStage = stage; return; }
        if (now - lastSent < 3000) return;
        lastTurn = turn; lastStage = stage; lastSent = now;

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(2);
        String title = turn.isEmpty() ? "PERJALANAN" : turn;
        String body = "\n" + (dist.isEmpty() ? "" : dist + "\n") + kmh + " km/j\ntempuh " + km() + " km";
        nm.notify(2, new Notification.Builder(this, "band")
                .setSmallIcon(android.R.drawable.ic_menu_directions)
                .setContentTitle(title).setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body)).build());
    }

    @Override public void onDestroy() {
        getSystemService(LocationManager.class).removeUpdates(this);
        getSystemService(NotificationManager.class).cancel(2);
        active = null;
        super.onDestroy();
    }

    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}
    @Override public void onStatusChanged(String p, int s, Bundle e) {}
    @Override public IBinder onBind(Intent i) { return null; }
}
