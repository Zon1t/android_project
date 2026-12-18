package com.example.minigames.core.room;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.example.minigames.core.ranking.RankingStore;

import java.util.Collections;
import java.util.List;

/**
 * 이 폰이 지금 들어가 있는 방. 앱을 껐다 켜도 같은 방에 남도록 폰에 저장한다.
 * 방에 들어가 있지 않으면 지금처럼 "폰 한 대로 하기"로 동작한다.
 *
 * <p>참가자 목록과 지금 열린 라운드도 여기에 담아 둔다. {@link RoomSync}가 Firebase에서 받아 채우고,
 * 명단과 라운드를 쓰는 곳은 인터넷을 기다리지 않고 바로 여기서 읽는다.
 */
public final class RoomSession {

    private static final String PREFS_NAME = "room";
    private static final String KEY_CODE = "code";
    private static final String KEY_HOST = "host";
    private static final String KEY_NAME = "name";
    private static final String KEY_UID = "uid";
    private static final String KEY_MEMBERS = "members";
    private static final String KEY_OPEN_GAME = "openGame";
    private static final String KEY_OPEN_ROUND = "openRound";
    private static final String KEY_OPEN_TITLE = "openTitle";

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

    /** 이 폰의 Firebase uid. 방에 들어갈 때 저장한다. */
    @Nullable
    public static String getUid(Context context) {
        return prefs(context).getString(KEY_UID, null);
    }

    /** 방 참가자. 들어온 순서대로. */
    public static List<RoomMember> getMembers(Context context) {
        return RoomRosterCodec.decode(prefs(context).getString(KEY_MEMBERS, null));
    }

    /** 플레이어 번호로 참가자의 uid를 찾는다. 없으면 null. 진행자가 대신 기록할 때 쓴다. */
    @Nullable
    public static String findUid(Context context, int playerId) {
        for (RoomMember m : getMembers(context)) {
            if (RoomMember.playerId(m.getUid()) == playerId) {
                return m.getUid();
            }
        }
        return null;
    }

    /** 진행자가 지금 연 게임. 없으면 null. */
    @Nullable
    public static String getOpenGame(Context context) {
        return prefs(context).getString(KEY_OPEN_GAME, null);
    }

    /** 진행자가 지금 연 게임의 이름(화면에 보일 글자). 없으면 null. */
    @Nullable
    public static String getOpenTitle(Context context) {
        return prefs(context).getString(KEY_OPEN_TITLE, null);
    }

    /** 진행자가 지금 연 라운드 번호. 열린 라운드가 없으면 0. */
    public static long getOpenRound(Context context) {
        return prefs(context).getLong(KEY_OPEN_ROUND, 0L);
    }

    static void enter(Context context, String code, boolean host, String name, String uid) {
        // 다른 방의 기록이 섞이지 않게 비우고 시작한다. 이 방의 기록은 RoomSync가 받아 온다.
        RankingStore.clearRoomCache(context);
        prefs(context).edit()
                .putString(KEY_CODE, code)
                .putBoolean(KEY_HOST, host)
                .putString(KEY_NAME, name)
                .putString(KEY_UID, uid)
                // 목록을 받기 전에도 내 이름은 바로 보이게 한다.
                .putString(KEY_MEMBERS, RoomRosterCodec.encode(
                        Collections.singletonList(new RoomMember(uid, name))))
                .remove(KEY_OPEN_GAME)
                .remove(KEY_OPEN_ROUND)
                .remove(KEY_OPEN_TITLE)
                .apply();
    }

    static void setUid(Context context, String uid) {
        prefs(context).edit().putString(KEY_UID, uid).apply();
    }

    static void setMembers(Context context, List<RoomMember> members) {
        prefs(context).edit().putString(KEY_MEMBERS, RoomRosterCodec.encode(members)).apply();
    }

    static void setOpenRound(Context context, @Nullable String gameId, long roundId,
                             @Nullable String title) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (gameId == null) {
            editor.remove(KEY_OPEN_GAME).remove(KEY_OPEN_ROUND).remove(KEY_OPEN_TITLE);
        } else {
            editor.putString(KEY_OPEN_GAME, gameId).putLong(KEY_OPEN_ROUND, roundId)
                    .putString(KEY_OPEN_TITLE, title);
        }
        editor.apply();
    }

    /** 방에서 나간다. 방과 기록은 Firebase에 그대로 남고, 같은 번호로 다시 들어올 수 있다. */
    public static void leave(Context context) {
        RoomSync.closeRound(context); // 진행자가 나가면 열린 라운드도 끝낸다.
        RoomSync.stop();
        RankingStore.clearRoomCache(context);
        prefs(context).edit().remove(KEY_CODE).remove(KEY_HOST).remove(KEY_MEMBERS)
                .remove(KEY_OPEN_GAME).remove(KEY_OPEN_ROUND).remove(KEY_OPEN_TITLE).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
