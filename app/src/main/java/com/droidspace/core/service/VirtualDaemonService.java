package com.droidspace.core.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class VirtualDaemonService extends Service {
    @Override
    public void onCreate() {
        super.onCreate();
        String channelId = "droidspace_daemon";
        NotificationManager mgr = getSystemService(NotificationManager.class);
        if (mgr != null) {
            mgr.createNotificationChannel(
                    new NotificationChannel(channelId, "DroidSpace VM Daemon", NotificationManager.IMPORTANCE_LOW));
        }
        Notification n = new Notification.Builder(this, channelId)
                .setContentTitle("DroidSpace VM")
                .setContentText("Sandbox engine active")
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .build();
        startForeground(1001, n);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
