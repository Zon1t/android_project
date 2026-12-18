package com.example.minigames.core.ranking;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.minigames.R;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.room.RoomSession;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 라운드 도중에 앱을 벗어나면 아직 안 한 사람이 있다고 시스템 알림(Notification)으로 알려준다.
 * 앱으로 돌아오면 알림을 지운다. {@link RoundExit}가 만들어 쓰므로 게임에서 따로 부르지 않는다.
 *
 * <p>앱을 벗어났는지는 화면에 보이는 우리 앱의 Activity가 하나도 없는지로 판단한다.
 * 그래서 게임에서 종합 순위로 넘어갈 때는 알림이 뜨지 않는다.
 */
final class RoundReminder implements Application.ActivityLifecycleCallbacks {

    private static final String CHANNEL_ID = "round";
    private static final int NOTIFICATION_ID = 1;

    private final Activity game;
    private final GameRound round;
    private final ScoreOrder order;
    // 지금 화면에 보이는 우리 앱의 Activity.
    private final Set<Activity> visible = new HashSet<>();

    private RoundReminder(Activity game, GameRound round, ScoreOrder order) {
        this.game = game;
        this.round = round;
        this.order = order;
    }

    /** 게임 화면의 onCreate에서 한 번 부른다. 게임 화면이 닫히면 스스로 멈춘다. */
    static void start(Activity game, GameRound round, ScoreOrder order) {
        game.getApplication().registerActivityLifecycleCallbacks(
                new RoundReminder(game, round, order));
    }

    /** 떠 있는 알림을 지운다. */
    static void dismiss(Context context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        visible.add(activity);
        dismiss(activity);
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        visible.remove(activity);
        // 화면 설정이 바뀌어 다시 만들어지는 중이거나, 화면만 꺼진 것은 앱을 벗어난 게 아니다.
        if (visible.isEmpty() && !activity.isChangingConfigurations() && isScreenOn()) {
            notifyRemaining();
        }
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (activity == game) {
            game.getApplication().unregisterActivityLifecycleCallbacks(this);
        }
    }

    private boolean isScreenOn() {
        PowerManager power = (PowerManager) game.getSystemService(Context.POWER_SERVICE);
        return power.isInteractive();
    }

    private void notifyRemaining() {
        if (RoomSession.isInRoom(game)) {
            return; // 방에서는 RoomNotifier가 방 상태로 알린다.
        }
        List<String> names = RoundRemaining.names(
                new PlayerStore(game).playablePlayers(), round.getLeaderboard(order));
        if (names.isEmpty()) {
            return;
        }
        // 안드로이드 13부터는 사용자가 알림을 허용해야 띄울 수 있다. 거부했으면 조용히 넘어간다.
        if (ContextCompat.checkSelfPermission(game, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManagerCompat manager = NotificationManagerCompat.from(game);
        // 안드로이드 8부터는 알림마다 채널(종류)이 있어야 한다. 이미 있으면 다시 만들지 않는다.
        manager.createNotificationChannel(new NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(game.getString(R.string.ranking_reminder_channel))
                .build());

        String text = game.getString(R.string.ranking_reminder_text, TextUtils.join(", ", names));
        manager.notify(NOTIFICATION_ID, new NotificationCompat.Builder(game, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ranking_reminder)
                .setContentTitle(game.getString(R.string.ranking_reminder_title, game.getTitle()))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text)) // 이름이 많으면 펼쳐서 본다.
                .setPriority(NotificationCompat.PRIORITY_HIGH) // 안드로이드 7용. 8부터는 채널의 중요도를 쓴다.
                .setContentIntent(returnToApp())
                .setAutoCancel(true)
                .build());
    }

    /**
     * 알림을 누르면 새로 시작하지 않고 보던 화면으로 돌아오게 한다.
     * 이 앱을 처음 열었던 Intent와 같은 것을 다시 보내면, 안드로이드가 떠 있던 화면을 그대로 앞으로 가져온다.
     */
    @Nullable
    private PendingIntent returnToApp() {
        ActivityManager manager = (ActivityManager) game.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.AppTask> tasks = manager.getAppTasks();
        if (tasks.isEmpty()) {
            return null;
        }
        Intent intent = new Intent(tasks.get(0).getTaskInfo().baseIntent)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(game, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    // ---------- 쓰지 않는 콜백 ----------

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }
}
