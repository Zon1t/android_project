package com.example.minigames.core.player;

import android.content.Context;
import android.content.SharedPreferences;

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
 */
public class PlayerStore {

    private static final String PREFS_NAME = "players";
    private static final String KEY_ROSTER = "roster";

    private final SharedPreferences prefs;

    public PlayerStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 저장된 명단을 불러온다. 저장된 게 없으면 빈 명단. */
    public PlayerRoster load() {
        return PlayerCodec.decode(prefs.getString(KEY_ROSTER, null));
    }

    /** 명단을 저장한다. 등록이나 삭제 뒤에 부른다. */
    public void save(PlayerRoster roster) {
        prefs.edit().putString(KEY_ROSTER, PlayerCodec.encode(roster)).apply();
    }
}
