package com.example.minigames.core.ranking;

import com.example.minigames.core.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 종합 점수 계산. 게임마다 단위가 달라 기록을 그대로 더할 수 없으므로, 게임별 순위를 점수로 바꿔 더한다.
 * 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 *
 * <p>규칙 (docs/planning.md 3장 D):
 * <ul>
 *   <li>그 게임 참가자가 N명이면 1등 N점, 2등 N-1점, ..., N등 1점. 참가자는 지금 명단에서 그 게임 기록이 있는 사람이다.
 *       사람을 새로 등록해도 아직 안 한 게임의 점수는 바뀌지 않는다</li>
 *   <li>아직 안 한 게임은 0점</li>
 *   <li>라운드마다 위처럼 점수를 매겨 모두 더한다. 예: 컬링 1라운드 4점, 2라운드 2점이면 컬링은 6점</li>
 *   <li>게임마다 그 사람의 기록 하나만 쓴다. 다시 하면 새 기록으로 바뀐다</li>
 *   <li>기록이 같으면 같은 등수, 같은 점수. 그다음 등수는 건너뛴다. 예: 참가자 4명 중 공동 1등 2명이면 4, 4, 2, 1점</li>
 *   <li>지금 명단에 있는 플레이어만 센다. 지운 플레이어의 기록은 빠진다</li>
 * </ul>
 */
public final class OverallScore {

    /** 종합 순위표의 한 줄. */
    public static final class Row {
        private final Player player;
        private final int[] gamePoints;
        private final int total;
        private int rank;

        Row(Player player, int[] gamePoints) {
            this.player = player;
            this.gamePoints = gamePoints;
            int sum = 0;
            for (int p : gamePoints) {
                sum += p;
            }
            this.total = sum;
        }

        public Player getPlayer() {
            return player;
        }

        /** 게임별 점수. 순서는 calculate에 넘긴 게임 순서와 같다. */
        public int getGamePoints(int gameIndex) {
            return gamePoints[gameIndex];
        }

        public int getTotal() {
            return total;
        }

        /** 종합 등수. 합계가 같으면 같은 등수. */
        public int getRank() {
            return rank;
        }
    }

    private OverallScore() {
    }

    /**
     * 종합 순위표를 만든다.
     *
     * @param players      지금 명단 (등록 순서)
     * @param gameRounds   게임 순서대로, 그 게임의 라운드별 순위표 목록.
     *                     {@link RankingStore#getRoundLeaderboards}의 결과를 넣는다
     * @return 합계가 높은 순서. 합계가 같으면 등록 순서
     */
    public static List<Row> calculate(List<Player> players, List<List<List<ScoreRecord>>> gameRounds) {
        List<Map<Integer, Integer>> pointsByGame = new ArrayList<>();
        for (List<List<ScoreRecord>> rounds : gameRounds) {
            // 라운드마다 순위 점수를 매겨 더한다.
            Map<Integer, Integer> sum = new HashMap<>();
            for (List<ScoreRecord> board : rounds) {
                for (Map.Entry<Integer, Integer> e : gamePoints(players, board).entrySet()) {
                    Integer before = sum.get(e.getKey());
                    sum.put(e.getKey(), (before == null ? 0 : before) + e.getValue());
                }
            }
            pointsByGame.add(sum);
        }

        List<Row> rows = new ArrayList<>();
        for (Player player : players) {
            int[] points = new int[gameRounds.size()];
            for (int g = 0; g < points.length; g++) {
                Integer p = pointsByGame.get(g).get(player.getId());
                points[g] = p == null ? 0 : p;
            }
            rows.add(new Row(player, points));
        }

        // 합계가 높은 순서. 같으면 등록 순서를 유지한다 (Collections.sort는 같은 값의 순서를 바꾸지 않는다).
        Collections.sort(rows, (a, b) -> Integer.compare(b.total, a.total));
        for (int i = 0; i < rows.size(); i++) {
            boolean tiedWithPrev = i > 0 && rows.get(i).total == rows.get(i - 1).total;
            rows.get(i).rank = tiedWithPrev ? rows.get(i - 1).rank : i + 1;
        }
        return rows;
    }

    /**
     * 게임 하나의 점수. 플레이어 번호 → 점수. 기록이 없는 플레이어는 들어 있지 않다(0점).
     *
     * @param leaderboard 좋은 기록 순서로 정렬된, 플레이어마다 한 줄인 순위표
     */
    static Map<Integer, Integer> gamePoints(List<Player> players, List<ScoreRecord> leaderboard) {
        Map<Integer, Integer> result = new HashMap<>();
        // 점수의 기준은 등록 인원이 아니라 이 게임 참가자 수다.
        int participantCount = 0;
        for (ScoreRecord record : leaderboard) {
            if (isInRoster(players, record.getPlayerId())) {
                participantCount++;
            }
        }

        int position = 0; // 지금 명단에 있는 사람만 센 순서
        int rank = 0;
        long prevValue = 0;
        for (ScoreRecord record : leaderboard) {
            if (!isInRoster(players, record.getPlayerId())) {
                continue; // 지운 플레이어의 기록은 순위에서 뺀다
            }
            position++;
            if (position == 1 || record.getValue() != prevValue) {
                rank = position; // 기록이 달라지면 등수를 지금 순서로 맞춘다 (동점 다음 등수는 건너뜀)
            }
            prevValue = record.getValue();
            result.put(record.getPlayerId(), participantCount - rank + 1);
        }
        return result;
    }

    private static boolean isInRoster(List<Player> players, int playerId) {
        for (Player p : players) {
            if (p.getId() == playerId) {
                return true;
            }
        }
        return false;
    }
}
