package com.example.minigames.core.ranking;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerRoster;
import com.example.minigames.core.player.PlayerStore;

import java.util.ArrayList;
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
 *
 * <p>순위표에는 지금 명단에 있는 플레이어만 나온다. 플레이어를 지우면 {@link #removePlayer}로 기록도 지운다.
 */
public class RankingStore {

    private static final String PREFS_NAME = "rankings";
    private static final String KEY_PREFIX = "game_";

    private final SharedPreferences prefs;
    private final PlayerStore playerStore;

    public RankingStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.playerStore = new PlayerStore(context);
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

    /**
     * 이 게임의 순위표. 플레이어마다 가장 좋은 기록 하나씩, 좋은 순서대로.
     * 지금 명단에 없는 사람(지운 플레이어)의 기록은 빠진다.
     */
    public List<ScoreRecord> getLeaderboard(String gameId, ScoreOrder order) {
        PlayerRoster roster = playerStore.load();
        List<ScoreRecord> result = new ArrayList<>();
        for (ScoreRecord record : load(gameId).getLeaderboard(order)) {
            if (roster.findById(record.getPlayerId()) != null) {
                result.add(record);
            }
        }
        return result;
    }

    /**
     * 이 게임에서 이 시각 이후에 세운 기록을 모두 지운다. 게임 중 "라운드 전체 취소"에 쓴다.
     * 게임 화면에 들어올 때 {@code System.currentTimeMillis()}를 기억해 두었다가 넘긴다.
     */
    public void removeRecordsSince(String gameId, long sinceMs) {
        Ranking ranking = load(gameId);
        if (ranking.removeSince(sinceMs)) {
            save(gameId, ranking);
        }
    }

    /** 모든 게임에서 이 플레이어의 기록을 지운다. 플레이어를 명단에서 지울 때 부른다. */
    public void removePlayer(int playerId) {
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (!key.startsWith(KEY_PREFIX)) {
                continue;
            }
            Ranking ranking = RankingCodec.decode(prefs.getString(key, null));
            if (ranking.removePlayer(playerId)) {
                editor.putString(key, RankingCodec.encode(ranking));
            }
        }
        editor.apply();
    }

    /** 이 게임의 기록을 모두 지운다. */
    public void clear(String gameId) {
        prefs.edit().remove(KEY_PREFIX + gameId).apply();
    }
}
