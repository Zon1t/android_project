package com.example.minigames.core.ranking;

import java.util.List;

/** 라운드 순위표의 등수. 기록이 같으면 같은 등수이고 그다음 등수는 건너뛴다. 종합 점수와 같은 규칙이다. */
public final class RoundRank {

    private RoundRank() {
    }

    /**
     * @param board 좋은 기록 순서로 정렬된 순위표 ({@link GameRound#getLeaderboard})
     * @param index 순위표에서 몇 번째 줄인지. 0부터 시작한다
     * @return 등수. 1부터 시작한다. 예: 기록이 9, 9, 7이면 1등, 1등, 3등
     */
    public static int of(List<ScoreRecord> board, int index) {
        int first = index;
        while (first > 0 && board.get(first - 1).getValue() == board.get(index).getValue()) {
            first--; // 기록이 같은 사람들 중 맨 앞으로 간다.
        }
        return first + 1;
    }
}
