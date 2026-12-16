package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.minigames.core.player.Player;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class CurlingGameTest {

    private final Player first = new Player(1, "가");
    private final Player second = new Player(2, "나");

    @Test
    public void 등록한_순서대로_한_번씩_던지면_끝난다() {
        CurlingGame game = new CurlingGame(Arrays.asList(first, second));
        assertEquals(first, game.getCurrentPlayer());
        game.register(-80);
        assertFalse(game.isFinished());
        assertEquals(second, game.getCurrentPlayer());
        assertEquals(2, game.getTurnNumber());
        game.register(-60);

        assertTrue(game.isFinished());
        assertEquals(second, game.getRanking().get(0).getPlayer());
        assertThrows(IllegalStateException.class, () -> game.register(-50));
    }

    @Test
    public void 혼자서는_시작할_수_없다() {
        assertThrows(IllegalArgumentException.class,
                () -> new CurlingGame(Collections.singletonList(first)));
    }

    @Test
    public void 건너뛴_사람은_기록_없이_다음_차례로_넘어간다() {
        Player third = new Player(3, "다");
        CurlingGame game = new CurlingGame(Arrays.asList(first, second, third));
        game.register(-80);
        game.skip(); // 나 건너뜀
        assertEquals(third, game.getCurrentPlayer());
        assertEquals(3, game.getTurnNumber());
        game.register(-60);

        assertTrue(game.isFinished());
        assertEquals(2, game.getRanking().size());
        assertEquals(third, game.getRanking().get(0).getPlayer());
        assertEquals(first, game.getRanking().get(1).getPlayer());
    }

    @Test
    public void 마지막_사람을_건너뛰면_끝나고_던진_사람만_남는다() {
        CurlingGame game = new CurlingGame(Arrays.asList(first, second));
        game.register(-70);
        game.skip();

        assertTrue(game.isFinished());
        assertEquals(1, game.getRanking().size());
        assertEquals(first, game.getRanking().get(0).getPlayer());
        assertThrows(IllegalStateException.class, game::skip);
    }

    @Test
    public void 모두_건너뛰면_기록이_없다() {
        CurlingGame game = new CurlingGame(Arrays.asList(first, second));
        game.skip();
        game.skip();
        assertTrue(game.isFinished());
        assertTrue(game.getRanking().isEmpty());
    }
}
