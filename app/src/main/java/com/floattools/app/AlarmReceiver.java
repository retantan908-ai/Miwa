package com.floattools.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String title=intent==null?"Alarm FloatTools":intent.getStringExtra("title");
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel("floattools_alarm","FloatTools alarm",NotificationManager.IMPORTANCE_HIGH);
            ((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,"floattools_alarm"):new Notification.Builder(context);
        Notification n=b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("FloatTools")
            .setContentText(title==null?"Waktu alarm tiba":title).setAutoCancel(true).build();
        ((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int)System.currentTimeMillis(),n);
    }
}
