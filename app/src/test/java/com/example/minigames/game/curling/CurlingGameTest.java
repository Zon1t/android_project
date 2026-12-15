package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class CurlingGameTest {

    @Test
    public void 등록한_순서대로_한_번씩_던지면_끝난다() {
        CurlingGame game = new CurlingGame(Arrays.asList("가", "나"));
        assertEquals("가", game.getCurrentPlayer());
        game.register(-80);
        assertFalse(game.isFinished());
        assertEquals("나", game.getCurrentPlayer());
        assertEquals(2, game.getTurnNumber());
        game.register(-60);

        assertTrue(game.isFinished());
        assertEquals("나", game.getRanking().get(0).getPlayerName());
        assertThrows(IllegalStateException.class, () -> game.register(-50));
    }

    @Test
    public void 혼자서는_시작할_수_없다() {
        assertThrows(IllegalArgumentException.class,
                () -> new CurlingGame(Collections.singletonList("가")));
    }
}
