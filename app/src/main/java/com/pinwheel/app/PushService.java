package com.pinwheel.app;

import android.app.*;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class PushService extends FirebaseMessagingService {
    @Override public void onMessageReceived(RemoteMessage m) {
        String t = m.getNotification() != null ? m.getNotification().getTitle() : m.getData().get("title");
        String b = m.getNotification() != null ? m.getNotification().getBody() : m.getData().get("body");
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel("main", "Notifications", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify((int) System.currentTimeMillis(), new NotificationCompat.Builder(this, "main")
            .setSmallIcon(getApplicationInfo().icon).setContentTitle(t).setContentText(b)
            .setAutoCancel(true).setContentIntent(pi).build());
    }
    @Override public void onNewToken(String token) {
        getSharedPreferences("app", 0).edit().putString("fcm", token).apply();
    }
}
