package com.example.minigames.core.ranking;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerRoster;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.room.RoomSync;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 게임별 기록을 폰에 저장하고 불러온다. 앱을 껐다 켜도 기록이 남는다.
 *
 * <p>사용법 (게임이 끝났을 때):
 * <pre>
 * RankingStore store = new RankingStore(this);
 * GameRound round = new GameRound(store, "shuttlerun"); // 게임 화면에 들어올 때마다 새 라운드
 * round.record(player, elapsedMs);
 * List&lt;ScoreRecord&gt; top = round.getLeaderboard(ScoreOrder.LOWER_IS_BETTER); // 이번 라운드 순위
 * </pre>
 *
 * <p>gameId는 게임 패키지 이름을 쓴다 (curling, shuttlerun ...). 게임마다 따로 저장된다.
 *
 * <p>순위표에는 지금 명단에 있는 플레이어만 나온다. 플레이어를 지우면 {@link #removePlayer}로 기록도 지운다.
 *
 * <p>여러 폰으로 하는 방에 들어가 있으면 방 전용 파일에 저장한다. 폰 한 대로 한 기록과 섞이지 않는다.
 * 이때 기록과 취소는 {@link RoomSync}로 Firebase에도 올리고, 다른 폰의 기록은 RoomSync가 이 파일에 채운다.
 */
public class RankingStore {

    private static final String PREFS_NAME = "rankings";
    private static final String ROOM_PREFS_NAME = "rankings_room";
    private static final String KEY_PREFIX = "game_";

    private final Context context;
    private final boolean inRoom;
    private final SharedPreferences prefs;
    private final PlayerStore playerStore;

    public RankingStore(Context context) {
        this.context = context.getApplicationContext();
        this.inRoom = RoomSession.isInRoom(this.context);
        this.prefs = this.context.getSharedPreferences(
                inRoom ? ROOM_PREFS_NAME : PREFS_NAME, Context.MODE_PRIVATE);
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
     * 기록을 바로 저장한다. 같은 라운드에 이미 기록이 있는 사람이면 새 기록으로 덮어쓴다.
     * 게임에서는 직접 부르지 않고 {@link GameRound#record}를 쓴다.
     */
    public void addRecord(String gameId, long roundId, Player player, long value) {
        if (inRoom && !RoomSession.isHost(context) && RoomSession.getOpenRound(context) != roundId) {
            return; // 방의 참가자: 진행자가 이미 끝낸 라운드에는 기록하지 않는다.
        }
        Ranking ranking = load(gameId);
        ScoreRecord record = new ScoreRecord(player.getId(), player.getName(), value,
                System.currentTimeMillis(), roundId);
        ranking.replace(record);
        save(gameId, ranking);
        if (inRoom) {
            RoomSync.pushRecord(context, gameId, record);
        }
    }

    /**
     * 이 게임의 가장 최근 라운드 순위표. 게임이 끝난 직후에는 지금 라운드의 순위표다.
     * 라운드를 정확히 고르려면 {@link GameRound#getLeaderboard}를 쓴다.
     */
    public List<ScoreRecord> getLeaderboard(String gameId, ScoreOrder order) {
        return inRoster(load(gameId).getLeaderboard(order));
    }

    /**
     * 이 라운드의 순위표. 플레이어마다 기록 하나씩, 좋은 순서대로.
     * 지금 명단에 없는 사람(지운 플레이어)의 기록은 빠진다. 이름은 명단의 지금 이름을 쓴다.
     */
    public List<ScoreRecord> getLeaderboard(String gameId, long roundId, ScoreOrder order) {
        return inRoster(load(gameId).getLeaderboard(order, roundId));
    }

    /** 이 게임에서 기록이 있는 라운드들의 순위표. 오래된 라운드부터. 종합 점수에 쓴다. */
    public List<List<ScoreRecord>> getRoundLeaderboards(String gameId, ScoreOrder order) {
        Ranking ranking = load(gameId);
        List<List<ScoreRecord>> rounds = new ArrayList<>();
        for (long roundId : ranking.getRoundIds()) {
            rounds.add(inRoster(ranking.getLeaderboard(order, roundId)));
        }
        return rounds;
    }

    /** 이 라운드의 기록을 모두 지운다. 라운드 전체 취소에 쓴다. */
    public void removeRound(String gameId, long roundId) {
        if (inRoom) {
            RoomSync.cancelRound(context, gameId, roundId); // 지운 결과를 이 파일에도 다시 저장한다.
            return;
        }
        Ranking ranking = load(gameId);
        if (ranking.removeRound(roundId)) {
            save(gameId, ranking);
        }
    }

    /**
     * 새 라운드 번호. 게임 화면에 들어온 시각이라 나중 라운드일수록 크다.
     * 방에서는 진행자가 번호를 정해 라운드를 열고, 참가자는 진행자가 연 라운드 번호를 함께 쓴다.
     */
    long newRoundId(String gameId) {
        long now = System.currentTimeMillis();
        if (!inRoom) {
            return now;
        }
        if (RoomSession.isHost(context)) {
            RoomSync.openRound(context, gameId, now);
            return now;
        }
        if (gameId.equals(RoomSession.getOpenGame(context))) {
            return RoomSession.getOpenRound(context);
        }
        return now; // 메인 화면에서 막으므로 오지 않는다.
    }

    /** 모든 게임의 기록을 받은 것으로 바꾼다. 방의 기록을 받았을 때 {@link RoomSync}가 부른다. */
    public void replaceAll(Map<String, List<ScoreRecord>> recordsByGame) {
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith(KEY_PREFIX)) {
                editor.remove(key);
            }
        }
        for (Map.Entry<String, List<ScoreRecord>> entry : recordsByGame.entrySet()) {
            Ranking ranking = new Ranking();
            ranking.restore(entry.getValue());
            editor.putString(KEY_PREFIX + entry.getKey(), RankingCodec.encode(ranking));
        }
        editor.apply();
    }

    /** 방에서 받아 둔 기록을 지운다. 방에 들어가거나 나갈 때 부른다. */
    public static void clearRoomCache(Context context) {
        context.getApplicationContext().getSharedPreferences(ROOM_PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().apply();
    }

    // 지금 명단에 있는 사람의 기록만 남기고, 이름은 명단의 지금 이름으로 바꾼다.
    private List<ScoreRecord> inRoster(List<ScoreRecord> board) {
        PlayerRoster roster = playerStore.load();
        List<ScoreRecord> result = new ArrayList<>();
        for (ScoreRecord record : board) {
            Player player = roster.findById(record.getPlayerId());
            if (player != null) {
                result.add(new ScoreRecord(player.getId(), player.getName(),
                        record.getValue(), record.getRecordedAt(), record.getRoundId()));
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
