package com.example.minigames.game.colormatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.minigames.core.nfc.ColorBlock;
import com.example.minigames.game.colormatch.ColorMatchGame.AnswerResult;

import org.junit.Test;

import java.util.Random;

public class ColorMatchGameTest {

    private static final long DURATION = 30_000;

    private static ColorMatchGame newGame() {
        return new ColorMatchGame(new QuestionGenerator(new Random(7)), DURATION);
    }

    /** 지금 문제의 정답이 아닌 아무 색. */
    private static ColorBlock wrongFor(ColorQuestion q) {
        return q.ink == ColorBlock.RED ? ColorBlock.BLUE : ColorBlock.RED;
    }

    @Test
    public void correctAnswer_scoresOne() {
        ColorMatchGame game = newGame();
        game.start(1_000);
        assertEquals(AnswerResult.CORRECT, game.answer(game.getCurrent().ink, 2_000));
        assertEquals(1, game.getScore());
        assertEquals(1, game.getCorrectCount());
        assertEquals(0, game.getWrongCount());
    }

    @Test
    public void wrongAnswer_minusOne_movesToNextQuestion() {
        ColorMatchGame game = newGame();
        game.start(1_000);
        ColorQuestion before = game.getCurrent();
        assertEquals(AnswerResult.WRONG, game.answer(wrongFor(before), 2_000));
        assertEquals(-1, game.getScore());
        assertEquals(1, game.getWrongCount());
        assertTrue(before != game.getCurrent());
    }

    @Test
    public void nextInk_isNeverTheBlockJustTapped() {
        ColorMatchGame game = newGame();
        game.start(0);
        for (int i = 0; i < 500; i++) {
            ColorBlock tapped = wrongFor(game.getCurrent());
            game.answer(tapped, 1);
            assertNotEquals(tapped, game.getCurrent().ink);
        }
    }

    @Test
    public void answersAfterTimeUp_areIgnored() {
        ColorMatchGame game = newGame();
        game.start(0);
        game.answer(game.getCurrent().ink, 29_999);
        assertEquals(AnswerResult.NOT_RUNNING, game.answer(game.getCurrent().ink, 30_000));
        assertEquals(1, game.getScore());
        assertTrue(game.isOver(30_000));
        assertFalse(game.isRunning(30_000));
    }

    @Test
    public void beforeStart_notRunning() {
        ColorMatchGame game = newGame();
        assertFalse(game.isRunning(0));
        assertFalse(game.isOver(0));
        assertEquals(DURATION, game.getRemainingMs(0));
        assertEquals(AnswerResult.NOT_RUNNING, game.answer(ColorBlock.RED, 0));
    }

    @Test
    public void remaining_countsDownToZero() {
        ColorMatchGame game = newGame();
        game.start(1_000);
        assertEquals(20_000, game.getRemainingMs(11_000));
        assertEquals(0, game.getRemainingMs(99_000));
    }

    @Test
    public void score_isCorrectMinusWrong() {
        ColorMatchGame game = newGame();
        game.start(0);
        game.answer(game.getCurrent().ink, 100);
        game.answer(game.getCurrent().ink, 200);
        game.answer(game.getCurrent().ink, 300);
        game.answer(wrongFor(game.getCurrent()), 400);
        assertEquals(3, game.getCorrectCount());
        assertEquals(1, game.getWrongCount());
        assertEquals(2, game.getScore());
    }
}
