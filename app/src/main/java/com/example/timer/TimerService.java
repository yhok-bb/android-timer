package com.example.timer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class TimerService extends Service {
    private static final String TAG = "TimerService";

    public static final String ACTION_START = "ACTION_START";
    public static final String ACTION_PAUSE = "ACTION_PAUSE";
    public static final String ACTION_RESET = "ACTION_RESET";
    public static final String ACTION_STOP = "ACTION_STOP";

    public static final String BROADCAST_TIMER_UPDATE = "TIMER_UPDATE";

    private static final String CHANNEL_ID = "timer_channel";
    private static final int NOTIFICATION_ID = 1;

    private static final String CHANNEL_ID_FINISHED = "timer_finished_channel";
    private static final int NOTIFICATION_ID_FINISHED = 2;
    private NotificationManager notificationManager;
    private long remainingTimeMillis = 0;
    private boolean isRunning = false;

    private final Handler handler = new Handler();
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRunning && remainingTimeMillis > 0) {
                remainingTimeMillis -= 1000;

                sendTimerUpdate();

                long totalSeconds = remainingTimeMillis / 1000;
                long minutes = totalSeconds / 60;
                long seconds = totalSeconds % 60;
                Log.d(TAG, String.format("残り時間: %02d:%02d", minutes, seconds));

                handler.postDelayed(this, 1000);
            } else if (remainingTimeMillis <= 0) {
                timerFinished();
            }
        }
    };
    public TimerService() {
    }

    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
        createFinishedNotificationChannel();
        Log.d(TAG, "Service onCreate");
    }

    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service onDestroy");
        handler.removeCallbacks(timerRunnable);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if(intent != null && intent.getAction() != null) {
            String action = intent.getAction();
            Log.d(TAG, "onStartCommand" + "."+ action);

            switch (action) {
                case ACTION_START:
                    long duration = intent.getLongExtra("duration", 0);
                    startTimer(duration);
                    break;
                case ACTION_PAUSE:
                    pauseTimer();
                    break;
                case ACTION_RESET:
                    resetTimer();
                    break;
                case ACTION_STOP:
                    stopTimer();
                    break;
            }
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startTimer(long duration) {
        remainingTimeMillis = duration;
        isRunning = true;

        Notification notification = createNotification("残り時間： " + TimerUtils.formatTime(remainingTimeMillis));
        startForeground(NOTIFICATION_ID, notification);

        Log.d(TAG, "タイマー開始：" + duration + "ms");

        sendTimerUpdate();
        handler.postDelayed(timerRunnable, 1000);
    }

    private void pauseTimer() {
        isRunning = false;
        handler.removeCallbacks(timerRunnable);

        sendTimerUpdate();
        Log.d(TAG, "タイマー停止");
    }

    private void resetTimer() {
        isRunning = false;
        handler.removeCallbacks(timerRunnable);
        remainingTimeMillis = 0;

        sendTimerUpdate();
        stopForeground(true);
        stopSelf();

        Log.d(TAG, "タイマーリセット");
    }

    private void stopTimer() {
        isRunning = false;
        handler.removeCallbacks(timerRunnable);
        remainingTimeMillis = 0;

        Log.d(TAG, "タイマー停止");

        // Service自身を停止
        stopSelf();
    }

    private void timerFinished() {
        isRunning = false;
        remainingTimeMillis = 0;
        sendTimerUpdate();

        stopForeground(true);
        showFinishedNotification();

        Log.d(TAG, "タイマー終了");
        stopSelf();
    }

    private void sendTimerUpdate() {
        Log.d(TAG, "★送信アクション名: [" + BROADCAST_TIMER_UPDATE + "]");
        Intent intent = new Intent(BROADCAST_TIMER_UPDATE);
        intent.setPackage(getPackageName());  // 明示的ブロードキャストにする
        intent.putExtra("remainingTime", remainingTimeMillis);
        intent.putExtra("isRunning", isRunning);
        sendBroadcast(intent);

        updateNotification();
        Log.d(TAG, "Broadcast送信" + remainingTimeMillis + "ms");
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "タイマー通知",
                    NotificationManager.IMPORTANCE_LOW  // 音なし、バイブなし
            );
            channel.setDescription("タイマー実行中の通知");
            notificationManager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification(String content) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("タイマー実行中")
                .setContentText(content)  // "残り時間 00:59"
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setOngoing(true)  // スワイプで削除できない
                .build();
    }

    private void updateNotification() {
        if (isRunning) {
            String content = "残り時間： " + TimerUtils.formatTime(remainingTimeMillis);
            Notification notification = createNotification(content);
            notificationManager.notify(NOTIFICATION_ID, notification);
        }
    }

    private void createFinishedNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_FINISHED,
                    "タイマー完了通知",
                    NotificationManager.IMPORTANCE_HIGH  // 音・バイブあり
            );
            channel.setDescription("タイマー完了時の通知");

            // 音・バイブの設定（デフォルトを使用）
            channel.enableVibration(true);
            channel.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    null
            );

            notificationManager.createNotificationChannel(channel);
        }
    }

    private void showFinishedNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);

        // FLAG_ACTIVITY_CLEAR_TOP: 既にMainActivityがある場合、最前面に
        // FLAG_ACTIVITY_SINGLE_TOP: 複数のMainActivityインスタンスを作らない
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID_FINISHED)
                .setContentTitle("タイマー終了")
                .setContentText("タイマーが終了しました")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)  // タップで自動的に消える
                .setPriority(NotificationCompat.PRIORITY_HIGH)  // Android 7以下用
                .build();

        notificationManager.notify(NOTIFICATION_ID_FINISHED, notification);

        Log.d(TAG, "完了通知を表示");
    }
}