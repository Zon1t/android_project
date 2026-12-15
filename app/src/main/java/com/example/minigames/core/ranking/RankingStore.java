package com.example.minigames.core.ranking;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.minigames.core.player.Player;

import java.util.List;

/**
 * 게임별 기록을 폰에 저장하고 불러온다. 앱을 껐다 켜도 기록이 남는다.
 *
 * <p>사용법 (게임이 끝났을 때):
 * <pre>
 * RankingStore store = new RankingStore(this);
 * store.addRecord("shuttlerun", player, elapsedMs);
 * List&lt;ScoreRecord&gt; top = store.getLeaderboard("shuttlerun", ScoreOrder.LOWER_IS_BETTER);
 * </pre>
 *
 * <p>gameId는 게임 패키지 이름을 쓴다 (curling, shuttlerun ...). 게임마다 따로 저장된다.
 */
public class RankingStore {

    private static final String PREFS_NAME = "rankings";
    private static final String KEY_PREFIX = "game_";

    private final SharedPreferences prefs;

    public RankingStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 이 게임의 기록 모음을 불러온다. 기록이 없으면 빈 기록 모음. */
    public Ranking load(String gameId) {
        return RankingCodec.decode(prefs.getString(KEY_PREFIX + gameId, null));
    }

    /** 이 게임의 기록 모음을 저장한다. */
    public void save(String gameId, Ranking ranking) {
        prefs.edit().putString(KEY_PREFIX + gameId, RankingCodec.encode(ranking)).apply();
    }

    /** 기록 하나를 추가하고 바로 저장한다. 게임이 끝났을 때 부른다. */
    public void addRecord(String gameId, Player player, long value) {
        Ranking ranking = load(gameId);
        ranking.add(new ScoreRecord(player.getId(), player.getName(), value, System.currentTimeMillis()));
        save(gameId, ranking);
    }

    /** 이 게임의 순위표. 플레이어마다 가장 좋은 기록 하나씩, 좋은 순서대로. */
    public List<ScoreRecord> getLeaderboard(String gameId, ScoreOrder order) {
        return load(gameId).getLeaderboard(order);
    }

    /** 이 게임의 기록을 모두 지운다. */
    public void clear(String gameId) {
        prefs.edit().remove(KEY_PREFIX + gameId).apply();
    }
}
