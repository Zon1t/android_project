package com.example.minigames.core.room;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.minigames.R;

import java.util.List;

/**
 * 방에 들어가 있고 라운드가 진행 중일 때, 앱을 벗어나면 상태를 시스템 알림으로 알려준다.
 * 알림 내용은 {@link RoomNotice}가 정한다. 앱 밖에 있는 동안 다른 폰의 기록이 들어오면 알림도 바뀐다.
 * 앱으로 돌아오거나 라운드가 끝나면 알림을 지운다.
 *
 * <p>폰 한 대로 할 때의 라운드 알림({@code RoundReminder})은 그대로 두고, 방에서는 이 알림만 쓴다.
 * 앱을 벗어났는지는 화면에 보이는(onStart~onStop) 우리 앱의 Activity 수로 판단한다.
 */
public final class RoomNotifier implements Application.ActivityLifecycleCallbacks {

    private static final String CHANNEL_ID = "room";
    private static final int NOTIFICATION_ID = 2;

    private static Context app;
    private static int startedCount;
    // 마지막으로 띄운 내용. 같은 내용이면 다시 띄우지 않아 소리와 진동이 반복되지 않는다.
    private static String lastText;

    private RoomNotifier() {
    }

    /** 앱에서 한 번 부른다(메인 화면 onCreate). 두 번 불러도 한 번만 등록한다. */
    public static void install(Activity activity) {
        if (app != null) {
            return;
        }
        app = activity.getApplicationContext();
        activity.getApplication().registerActivityLifecycleCallbacks(new RoomNotifier());
    }

    /** 방의 상태가 바뀌었다. {@link RoomSync}가 부른다. */
    static void update() {
        if (app == null) {
            return;
        }
        String code = RoomSession.getCode(app);
        String title = RoomSession.getOpenTitle(app);
        if (startedCount > 0 || code == null || title == null) {
            cancel();
            return;
        }
        long round = RoomSession.getOpenRound(app);
        List<RoomMember> members = RoomSession.getMembers(app);
        int done = 0;
        for (RoomMember m : members) {
            if (RoomSync.hasRecord(round, m.getUid())) {
                done++;
            }
        }
        String uid = RoomSession.getUid(app);
        boolean meDone = uid != null && RoomSync.hasRecord(round, uid);
        boolean hostOnly = RoomConfig.HOST_ONLY_GAME_ID.equals(RoomSession.getOpenGame(app));
        RoomNotice.Kind kind = RoomNotice.decide(RoomSession.isHost(app), hostOnly, meDone,
                done, members.size());

        String text;
        if (kind == RoomNotice.Kind.ALL_DONE) {
            text = app.getString(R.string.room_notice_all_done);
        } else if (kind == RoomNotice.Kind.NOT_PLAYED) {
            text = app.getString(R.string.room_notice_not_played);
        } else {
            text = app.getString(R.string.room_notice_in_progress, done, members.size());
        }
        show(app.getString(R.string.room_notice_title, code, title), text);
    }

    static void cancel() {
        if (app != null) {
            NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID);
        }
        lastText = null;
    }

    private static void show(String title, String text) {
        if (text.equals(lastText)) {
            return;
        }
        // 안드로이드 13부터는 사용자가 알림을 허용해야 띄울 수 있다. 거부했으면 조용히 넘어간다.
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        lastText = text;
        NotificationManagerCompat manager = NotificationManagerCompat.from(app);
        manager.createNotificationChannel(new NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(app.getString(R.string.room_notice_channel))
                .build());
        manager.notify(NOTIFICATION_ID, new NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ranking_reminder)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH) // 안드로이드 7용. 8부터는 채널의 중요도를 쓴다.
                .setContentIntent(returnToApp())
                .setAutoCancel(true)
                .build());
    }

    // 알림을 누르면 앱을 처음부터 다시 열지 않고 보던 화면으로 돌아온다.
    @Nullable
    private static PendingIntent returnToApp() {
        Intent intent = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        if (intent == null) {
            return null;
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(app, NOTIFICATION_ID, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        startedCount++;
        cancel();
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        startedCount--;
        // 화면 설정이 바뀌어 다시 만들어지는 중이면 앱을 벗어난 것이 아니다.
        if (startedCount == 0 && !activity.isChangingConfigurations()) {
            update();
        }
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

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
