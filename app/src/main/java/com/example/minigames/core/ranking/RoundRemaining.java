package com.example.minigames.core.ranking;

import com.example.minigames.core.player.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 이번 라운드에서 아직 안 한 사람을 찾는다. 안드로이드에 의존하지 않아 단위 테스트로 확인한다. */
public final class RoundRemaining {

    private RoundRemaining() {
    }

    /**
     * 아직 안 한 사람의 이름. 등록한 순서대로 준다.
     * 지금 명단에서 끝낸 사람이 한 명도 없으면 라운드가 시작되지 않은 것으로 보고 빈 목록을 준다.
     *
     * @param players 지금 명단
     * @param board   이번 라운드의 순위표 ({@link GameRound#getLeaderboard})
     */
    public static List<String> names(List<Player> players, List<ScoreRecord> board) {
        Set<Integer> doneIds = new HashSet<>();
        for (ScoreRecord record : board) {
            doneIds.add(record.getPlayerId());
        }
        List<String> remaining = new ArrayList<>();
        for (Player player : players) {
            if (!doneIds.contains(player.getId())) {
                remaining.add(player.getName());
            }
        }
        boolean nobodyDone = remaining.size() == players.size();
        return nobodyDone ? new ArrayList<>() : remaining;
    }
}
