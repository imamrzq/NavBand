package id.navband;

import android.app.Notification;
import android.service.notification.*;
import java.util.Locale;
import java.util.regex.*;

public class MapsListener extends NotificationListenerService {
    private static final Pattern DIST = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s?(km|m)\\b");

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (!sbn.getPackageName().equals("com.google.android.apps.maps")) return;
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_ONGOING_EVENT) == 0) return;
        String raw = text(n, Notification.EXTRA_TITLE) + " | " + text(n, Notification.EXTRA_TEXT);
        String s = raw.toLowerCase(Locale.ROOT);

        String turn = "";
        if (s.contains("putar balik") || s.contains("u-turn")) turn = "PUTAR BALIK";
        else if (s.matches(".*\\b(kanan|right)\\b.*")) turn = ">> KANAN";
        else if (s.matches(".*\\b(kiri|left)\\b.*")) turn = "<< KIRI";
        else if (s.matches(".*\\b(lurus|straight|continue)\\b.*")) turn = "^^ LURUS";

        Matcher m = DIST.matcher(s);
        String dist = "";
        int meters = -1;
        if (m.find()) {
            dist = m.group(1) + " " + m.group(2);
            float v = Float.parseFloat(m.group(1).replace(',', '.'));
            meters = Math.round(m.group(2).equals("km") ? v * 1000 : v);
        }
        TripService.onMaps(turn.isEmpty() ? text(n, Notification.EXTRA_TITLE) : turn, dist, meters, raw);
    }

    private static String text(Notification n, String key) {
        CharSequence c = n.extras.getCharSequence(key);
        return c == null ? "" : c.toString();
    }
}
