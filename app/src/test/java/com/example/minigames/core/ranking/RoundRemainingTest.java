package com.example.minigames.core.ranking;

import static org.junit.Assert.assertEquals;

import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerRoster;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RoundRemainingTest {

    private List<Player> players;

    @Before
    public void setUp() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("예은");
        roster.add("지훈");
        roster.add("민수");
        players = roster.getPlayers();
    }

    @Test
    public void 아직_안_한_사람을_등록한_순서대로_알려준다() {
        assertEquals(Arrays.asList("예은", "민수"), RoundRemaining.names(players, boardOf(1)));
        assertEquals(Collections.singletonList("민수"), RoundRemaining.names(players, boardOf(1, 0)));
    }

    @Test
    public void 모두_했으면_비어_있다() {
        assertEquals(Collections.emptyList(), RoundRemaining.names(players, boardOf(2, 0, 1)));
    }

    @Test
    public void 아무도_안_끝냈으면_시작하지_않은_라운드라_비어_있다() {
        assertEquals(Collections.emptyList(), RoundRemaining.names(players, boardOf()));
    }

    @Test
    public void 명단에서_지운_사람의_기록만_있으면_비어_있다() {
        List<ScoreRecord> board = new ArrayList<>();
        board.add(new ScoreRecord(999, "지운사람", 10, 0));
        assertEquals(Collections.emptyList(), RoundRemaining.names(players, board));
    }

    /** 명단에서 index번째 사람들이 끝낸 순위표. */
    private List<ScoreRecord> boardOf(int... indexes) {
        List<ScoreRecord> board = new ArrayList<>();
        for (int index : indexes) {
            Player player = players.get(index);
            board.add(new ScoreRecord(player.getId(), player.getName(), 10, 0));
        }
        return board;
    }
}
