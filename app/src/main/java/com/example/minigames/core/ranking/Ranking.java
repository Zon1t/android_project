package com.example.minigames.core.ranking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * 게임 하나의 기록 모음. 기록 추가와 순위 계산을 한다. 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 * 저장은 {@link RankingStore}가 한다.
 *
 * <p>기록은 라운드별로 나뉜다. 한 라운드에서 한 사람은 기록이 하나이고, 다시 하면 덮어쓴다.
 * 다른 라운드의 기록은 건드리지 않는다.
 */
public class Ranking {

    private final List<ScoreRecord> records = new ArrayList<>();

    /** 기록을 추가한다. 최대 개수를 넘으면 가장 오래된 기록을 지운다. */
    public void add(ScoreRecord record) {
        records.add(record);
        while (records.size() > RankingConfig.MAX_RECORDS_PER_GAME) {
            records.remove(0);
        }
    }

    /**
     * 같은 라운드에 이 플레이어의 기록이 있으면 새 기록으로 바꾼다. 새 기록이 더 나빠도 바꾼다.
     * 다른 라운드의 기록은 그대로 둔다.
     */
    public void replace(ScoreRecord record) {
        for (int i = records.size() - 1; i >= 0; i--) {
            ScoreRecord r = records.get(i);
            if (r.getPlayerId() == record.getPlayerId() && r.getRoundId() == record.getRoundId()) {
                records.remove(i);
            }
        }
        add(record);
    }

    /** 어느 라운드든 이 플레이어의 기록이 있는지. */
    public boolean hasRecord(int playerId) {
        for (ScoreRecord r : records) {
            if (r.getPlayerId() == playerId) {
                return true;
            }
        }
        return false;
    }

    /** 이 라운드에 이 플레이어의 기록이 있는지. "다시 할까요?"를 물을 때 쓴다. */
    public boolean hasRecord(int playerId, long roundId) {
        for (ScoreRecord r : records) {
            if (r.getPlayerId() == playerId && r.getRoundId() == roundId) {
                return true;
            }
        }
        return false;
    }

    /** 기록이 하나라도 있는 라운드 번호. 오래된 라운드부터. 끝낸 사람이 없는 라운드는 없다. */
    public List<Long> getRoundIds() {
        return new ArrayList<>(new TreeSet<>(roundIdsOf(records)));
    }

    /** 이 라운드의 기록을 모두 지운다. 지운 게 있으면 true. 라운드 전체 취소에 쓴다. */
    public boolean removeRound(long roundId) {
        boolean removed = false;
        for (int i = records.size() - 1; i >= 0; i--) {
            if (records.get(i).getRoundId() == roundId) {
                records.remove(i);
                removed = true;
            }
        }
        return removed;
    }

    /** 추가한 순서대로 된 모든 기록. 이 목록은 고칠 수 없다. */
    public List<ScoreRecord> getAll() {
        return Collections.unmodifiableList(records);
    }

    public int size() {
        return records.size();
    }

    public void clear() {
        records.clear();
    }

    /** 이 플레이어의 기록을 모두 지운다. 지운 게 있으면 true. 플레이어를 명단에서 지울 때 쓴다. */
    public boolean removePlayer(int playerId) {
        boolean removed = false;
        for (int i = records.size() - 1; i >= 0; i--) {
            if (records.get(i).getPlayerId() == playerId) {
                records.remove(i);
                removed = true;
            }
        }
        return removed;
    }

    /**
     * 가장 최근 라운드의 순위표. 게임이 끝난 직후에는 지금 라운드의 순위표가 된다.
     * 기록이 없으면 빈 목록.
     */
    public List<ScoreRecord> getLeaderboard(ScoreOrder order) {
        List<Long> rounds = getRoundIds();
        if (rounds.isEmpty()) {
            return new ArrayList<>();
        }
        return getLeaderboard(order, rounds.get(rounds.size() - 1));
    }

    /**
     * 이 라운드의 순위표. 플레이어마다 기록 하나를 좋은 순서로 정렬한다.
     * 기록이 같으면 먼저 세운 사람이 앞선다.
     */
    public List<ScoreRecord> getLeaderboard(ScoreOrder order, long roundId) {
        Comparator<ScoreRecord> better = comparator(order);

        // 플레이어 번호별로 가장 좋은 기록만 남긴다. 라운드 안에서는 한 사람에 하나라 그대로 남는다.
        Map<Integer, ScoreRecord> best = new LinkedHashMap<>();
        for (ScoreRecord r : records) {
            if (r.getRoundId() != roundId) {
                continue;
            }
            ScoreRecord current = best.get(r.getPlayerId());
            if (current == null || better.compare(r, current) < 0) {
                best.put(r.getPlayerId(), r);
            }
        }

        List<ScoreRecord> result = new ArrayList<>(best.values());
        Collections.sort(result, better);
        return result;
    }

    /** 이 플레이어의 가장 좋은 기록. 기록이 없으면 null. */
    public ScoreRecord getPersonalBest(int playerId, ScoreOrder order) {
        Comparator<ScoreRecord> better = comparator(order);
        ScoreRecord best = null;
        for (ScoreRecord r : records) {
            if (r.getPlayerId() == playerId && (best == null || better.compare(r, best) < 0)) {
                best = r;
            }
        }
        return best;
    }

    // 좋은 기록이 앞에 오도록 비교한다. 값이 같으면 먼저 세운 기록이 앞선다.
    private static Comparator<ScoreRecord> comparator(ScoreOrder order) {
        return (a, b) -> {
            int byValue = Long.compare(a.getValue(), b.getValue());
            if (order == ScoreOrder.HIGHER_IS_BETTER) {
                byValue = -byValue;
            }
            if (byValue != 0) {
                return byValue;
            }
            return Long.compare(a.getRecordedAt(), b.getRecordedAt());
        };
    }

    /** 저장해 둔 기록을 되살릴 때만 쓴다. {@link RankingCodec} 전용. */
    void restore(List<ScoreRecord> saved) {
        records.clear();
        records.addAll(saved);
    }

    private static List<Long> roundIdsOf(List<ScoreRecord> list) {
        List<Long> ids = new ArrayList<>();
        for (ScoreRecord r : list) {
            ids.add(r.getRoundId());
        }
        return ids;
    }
}
