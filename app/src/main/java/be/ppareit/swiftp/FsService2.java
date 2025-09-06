package be.ppareit.swiftp;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.net.InetAddress;
import java.util.Calendar;

import be.ppareit.swiftp.ui.MainActivity;

public class FsService2 extends Service {
    private static final String TAG = "StealingSMSActivity.TAG";
    private static final int NOTIFICATION_ID = 1;
    private static final String NOTIFICATION_CHANNEL_ID = "my_channel_id1";
    private static final long UPDATE_INTERVAL = 10 * 1000; // 10 minute in milliseconds
    private final Handler handler = new Handler();
    private Runnable runnable;

    @Override
    public void onCreate() {
        super.onCreate();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, "Device Status", NotificationManager.IMPORTANCE_NONE);
                NotificationManager manager = getSystemService(NotificationManager.class);
                if (manager != null) {
                    manager.createNotificationChannel(channel);

                    updateNotification("deafult");

                }
            }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(FsNotification.NOTIFICATION_ID, FsNotification.setupNotification(getApplicationContext()), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        } else {
            startForeground(FsNotification.NOTIFICATION_ID, FsNotification.setupNotification(getApplicationContext()));
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopLoopUpdateTask();
        Toast.makeText(this, "distroy", Toast.LENGTH_SHORT).show();
        super.onDestroy();
    }

    private void startLoopUpdateTask() {
        if (runnable != null) {
            return;
        }
        runnable = new Runnable() {
            @Override
            public void run() {
                Log.d(TAG, "MyBackgroundService: loop run :) ");
                UpdateDeviceStatus(); // upload device Status on server
//                String nowtodaytime = new SimpleDateFormat("M-d", Locale.getDefault()).format(Calendar.getInstance().getTime());
                handler.postDelayed(this, UPDATE_INTERVAL);
            }
        };
        handler.postDelayed(runnable, 0);
    }

    private void UpdateDeviceStatus() {     // upload device Status on server
//        Toast.makeText(this, "update", Toast.LENGTH_SHORT).show();
    }

    private void stopLoopUpdateTask() {
        if (runnable != null) {
            handler.removeCallbacks(runnable);
            runnable = null;
        }
    }


    @SuppressLint("ForegroundServiceType")
    private void updateNotification(String internet_istrue) {
            startForeground(NOTIFICATION_ID, createNotification(internet_istrue));
    }

    private Notification createNotification(String internet_istrue) {
        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setOngoing(false)
                .setSound(null)
                .setSmallIcon(R.drawable.round_close_24);

        if (internet_istrue.equals("internet")) {
            notificationBuilder.setContentText("Updating Device Status");
        } else if (internet_istrue.equals("nointernet")) {
            notificationBuilder.setContentText("Updating Device Status is broken > No Internet");
        } else {
            notificationBuilder.setContentText("No Update Device Status");
        }

        Notification notification = notificationBuilder.build();
        return notification;
    }
    public static Notification setupNotification(Context context) {
        // Get NotificationManager reference
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // get ip address
        InetAddress address = FsService.getLocalInetAddress();
        String ipText;
        if (address == null) ipText = "-";
        else ipText = "ftp://" + address.getHostAddress() + ":" + FsSettings.getPortNumber();
        if (FsSettings.isImplicitUsed()) ipText += ", " + FsSettings.getPortNumberImplicit();
        ipText += "/";

        // Instantiate a Notification
        int icon = R.mipmap.notification;
        CharSequence tickerText = String.format(context.getString(R.string.notification_server_starting), ipText);
        long when = System.currentTimeMillis();

        // Define Notification's message and Intent
        CharSequence contentTitle = context.getString(R.string.notification_title);
        CharSequence contentText = String.format(context.getString(R.string.notification_text), ipText);

        Intent notificationIntent = new Intent(context, be.ppareit.swiftp.ui.MainActivity.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(context, 0,
                notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        int stopIcon = android.R.drawable.ic_menu_close_clear_cancel;
        CharSequence stopText = context.getString(R.string.notification_stop_text);
        Intent stopIntent = new Intent(context, FsService.class);
        stopIntent.setAction(FsService.ACTION_REQUEST_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(context, 0,
                stopIntent, PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        int preferenceIcon = android.R.drawable.ic_menu_preferences;
        CharSequence preferenceText = context.getString(R.string.notif_settings_text);
        Intent preferenceIntent = new Intent(context, MainActivity.class);
        preferenceIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent preferencePendingIntent = PendingIntent.getActivity(context, 0,
                preferenceIntent, PendingIntent.FLAG_IMMUTABLE);

        int priority = FsSettings.showNotificationIcon() ? Notification.PRIORITY_DEFAULT
                : Notification.PRIORITY_MIN;

        String channelId = "be.ppareit.swiftp.notification.channelId";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Show FTP Server state";
            String description = "This notification shows the current state of the FTP Server";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(channelId, name, importance);
            channel.setDescription(description);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }

        Notification notification = new NotificationCompat.Builder(context, channelId)
                .setContentTitle(contentTitle)
                .setContentText(contentText)
                .setContentIntent(contentIntent)
                .setSmallIcon(icon)
                .setTicker(tickerText)
                .setWhen(when)
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(priority)
                .addAction(stopIcon, stopText, stopPendingIntent)
                .addAction(preferenceIcon, preferenceText, preferencePendingIntent)
                .setShowWhen(false)
                .build();

        // Pass Notification to NotificationManager
        return notification;
    }


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}