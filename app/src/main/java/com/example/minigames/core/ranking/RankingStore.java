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
 * GameRound round = new GameRound(store, "shuttlerun"); // 게임 화면에 들어올 때 한 번
 * round.record(player, elapsedMs);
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

    /**
     * 기록을 바로 저장한다. 이미 기록이 있는 사람이면 새 기록으로 덮어쓴다.
     * 게임에서는 직접 부르지 않고 {@link GameRound#record}를 쓴다.
     */
    public void addRecord(String gameId, Player player, long value) {
        Ranking ranking = load(gameId);
        ranking.replace(new ScoreRecord(player.getId(), player.getName(), value, System.currentTimeMillis()));
        save(gameId, ranking);
    }

    /**
     * 이 게임의 순위표. 플레이어마다 기록 하나씩, 좋은 순서대로.
     * 지금 명단에 없는 사람(지운 플레이어)의 기록은 빠진다. 이름은 명단의 지금 이름을 쓴다.
     */
    public List<ScoreRecord> getLeaderboard(String gameId, ScoreOrder order) {
        PlayerRoster roster = playerStore.load();
        List<ScoreRecord> result = new ArrayList<>();
        for (ScoreRecord record : load(gameId).getLeaderboard(order)) {
            Player player = roster.findById(record.getPlayerId());
            if (player != null) {
                result.add(new ScoreRecord(player.getId(), player.getName(),
                        record.getValue(), record.getRecordedAt()));
            }
        }
        return result;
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
