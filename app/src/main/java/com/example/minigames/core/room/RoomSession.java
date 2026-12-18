package com.example.minigames.core.room;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

/**
 * 이 폰이 지금 들어가 있는 방. 앱을 껐다 켜도 같은 방에 남도록 폰에 저장한다.
 * 방에 들어가 있지 않으면 지금처럼 "폰 한 대로 하기"로 동작한다.
 */
public final class RoomSession {

    private static final String PREFS_NAME = "room";
    private static final String KEY_CODE = "code";
    private static final String KEY_HOST = "host";
    private static final String KEY_NAME = "name";

    private RoomSession() {
    }

    /** 들어가 있는 방 번호. 방에 없으면 null. */
    @Nullable
    public static String getCode(Context context) {
        return prefs(context).getString(KEY_CODE, null);
    }

    public static boolean isInRoom(Context context) {
        return getCode(context) != null;
    }

    /** 이 폰이 방을 만든 진행자인지. */
    public static boolean isHost(Context context) {
        return isInRoom(context) && prefs(context).getBoolean(KEY_HOST, false);
    }

    /** 마지막으로 쓴 이름. 다음에 방에 들어갈 때 미리 채워 준다. 방을 나가도 남긴다. */
    public static String getName(Context context) {
        return prefs(context).getString(KEY_NAME, "");
    }

    static void enter(Context context, String code, boolean host, String name) {
        prefs(context).edit()
                .putString(KEY_CODE, code)
                .putBoolean(KEY_HOST, host)
                .putString(KEY_NAME, name)
                .apply();
    }

    /** 방에서 나간다. 방과 기록은 Firebase에 그대로 남고, 같은 번호로 다시 들어올 수 있다. */
    public static void leave(Context context) {
        prefs(context).edit().remove(KEY_CODE).remove(KEY_HOST).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
