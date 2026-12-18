package com.example.minigames.core.player;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.minigames.core.room.RoomMember;
import com.example.minigames.core.room.RoomSession;

import java.util.ArrayList;
import java.util.List;

/**
 * 명단을 폰에 저장하고 불러온다. 앱을 껐다 켜도 등록한 플레이어가 남는다.
 *
 * <p>사용법:
 * <pre>
 * PlayerStore store = new PlayerStore(this);
 * PlayerRoster roster = store.load();
 * roster.add("예은");
 * store.save(roster);
 * </pre>
 *
 * <p>SharedPreferences는 안드로이드가 주는 작은 키-값 저장소다. 앱 전용 파일에 저장되고 앱을 지우면 함께 지워진다.
 *
 * <p>여러 폰으로 하는 방에 들어가 있으면 명단은 방 참가자다. 이때는 이 폰에서 명단을 고치지 않는다.
 */
public class PlayerStore {

    private static final String PREFS_NAME = "players";
    private static final String KEY_ROSTER = "roster";

    private final Context context;
    private final SharedPreferences prefs;

    public PlayerStore(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 저장된 명단을 불러온다. 저장된 게 없으면 빈 명단. 방에 있으면 방 참가자 전체. */
    public PlayerRoster load() {
        if (RoomSession.isInRoom(context)) {
            List<Player> players = new ArrayList<>();
            for (RoomMember member : RoomSession.getMembers(context)) {
                players.add(member.toPlayer());
            }
            PlayerRoster roster = new PlayerRoster();
            roster.restore(players, 1); // 방에서는 새로 등록하지 않으므로 다음 번호는 쓰지 않는다.
            return roster;
        }
        return PlayerCodec.decode(prefs.getString(KEY_ROSTER, null));
    }

    /**
     * 이 폰의 게임 화면에서 고를 수 있는 사람. 방에서는 진행자도 참가자도 자기 자신만 고른다(각자 자기 폰으로 한다).
     * 폰 한 대로 할 때는 명단 전체다. 진행자 폰 하나로 하는 컬링은 {@link #load()}로 방 참가자 전체를 고른다.
     */
    public List<Player> playablePlayers() {
        PlayerRoster roster = load();
        if (RoomSession.isInRoom(context)) {
            List<Player> me = new ArrayList<>();
            String uid = RoomSession.getUid(context);
            Player player = uid == null ? null : roster.findById(RoomMember.playerId(uid));
            if (player != null) {
                me.add(player);
            }
            return me;
        }
        return roster.getPlayers();
    }

    /** 명단을 저장한다. 등록이나 삭제 뒤에 부른다. 방에 있으면 저장하지 않는다(명단은 방이 정한다). */
    public void save(PlayerRoster roster) {
        if (RoomSession.isInRoom(context)) {
            return;
        }
        prefs.edit().putString(KEY_ROSTER, PlayerCodec.encode(roster)).apply();
    }
}
