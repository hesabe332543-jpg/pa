package com.sokoon.player;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public final class SokoonPlaybackService extends Service {
    public static final String ACTION_PLAY = "com.sokoon.player.PLAY";
    public static final String ACTION_PAUSE = "com.sokoon.player.PAUSE";
    public static final String ACTION_RESUME = "com.sokoon.player.RESUME";
    public static final String ACTION_STOP = "com.sokoon.player.STOP";
    public static final String ACTION_VOLUME = "com.sokoon.player.VOLUME";
    public static final String EXTRA_SCORE = "score_json";
    public static final String EXTRA_VOLUME = "volume";

    private static final String CHANNEL_ID = "sokoon_playback";
    private static final int NOTIFICATION_ID = 61;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService scoreExecutor = Executors.newSingleThreadExecutor();
    private final AtomicLong requestGeneration = new AtomicLong(0);
    private final Object playbackLock = new Object();

    private AudioEngine engine;
    private volatile String currentTitle = "مشغّل المقطوعات";

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        engine = new AudioEngine();
        engine.setListener(() -> mainHandler.post(() -> updateNotification("انتهت المقطوعة")));
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        String action = intent.getAction();

        if (ACTION_PLAY.equals(action)) {
            startAsForeground("جارٍ فحص المقطوعة وتجهيز الصوت");
            String json = intent.getStringExtra(EXTRA_SCORE);
            float volume = intent.getFloatExtra(EXTRA_VOLUME, 0.78f);
            long token = requestGeneration.incrementAndGet();

            scoreExecutor.execute(() -> {
                try {
                    ScoreParser.Score score = ScoreParser.parse(json);
                    synchronized (playbackLock) {
                        if (token != requestGeneration.get()) return;
                        currentTitle = score.title;
                        engine.setVolume(volume);
                        engine.play(score);
                    }
                    mainHandler.post(() -> {
                        if (token == requestGeneration.get()) updateNotification("يعزف الآن");
                    });
                } catch (Exception e) {
                    String message = e.getMessage() == null ? "تعذر تجهيز الصوت." : e.getMessage();
                    mainHandler.post(() -> {
                        if (token == requestGeneration.get()) {
                            updateNotification("تعذر تشغيل المقطوعة: " + message);
                            engine.stop();
                        }
                    });
                }
            });

        } else if (ACTION_PAUSE.equals(action)) {
            engine.pause();
            updateNotification("متوقف مؤقتًا");

        } else if (ACTION_RESUME.equals(action)) {
            engine.resume();
            updateNotification("يعزف الآن");

        } else if (ACTION_STOP.equals(action)) {
            synchronized (playbackLock) {
                requestGeneration.incrementAndGet();
                engine.stop();
            }
            stopForeground(true);
            stopSelf();

        } else if (ACTION_VOLUME.equals(action)) {
            engine.setVolume(intent.getFloatExtra(EXTRA_VOLUME, 0.78f));
        }

        return START_NOT_STICKY;
    }

    private void startAsForeground(String state) {
        Notification notification = buildNotification(state);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void updateNotification(String state) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID, buildNotification(state));
    }

    private Notification buildNotification(String state) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, pendingFlags());
        boolean paused = !engine.isPlaying();
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);

        builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("سكون · " + currentTitle)
            .setContentText(state)
            .setContentIntent(content)
            .setOngoing(!"انتهت المقطوعة".equals(state))
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_media_pause,
                paused ? "متابعة" : "إيقاف مؤقت",
                servicePending(paused ? ACTION_RESUME : ACTION_PAUSE, 2))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,
                "إيقاف", servicePending(ACTION_STOP, 3));
        return builder.build();
    }

    private PendingIntent servicePending(String action, int requestCode) {
        Intent intent = new Intent(this, SokoonPlaybackService.class).setAction(action);
        return PendingIntent.getService(this, requestCode, intent, pendingFlags());
    }

    private int pendingFlags() {
        return PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "تشغيل سكون", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("التحكم في تشغيل المقطوعات الموسيقية");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() {
        scoreExecutor.shutdownNow();
        synchronized (playbackLock) {
            requestGeneration.incrementAndGet();
            if (engine != null) engine.stop();
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
