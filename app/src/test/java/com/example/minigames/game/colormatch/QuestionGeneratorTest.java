package com.example.minigames.game.colormatch;

import static org.junit.Assert.assertNotEquals;

import com.example.minigames.core.nfc.ColorBlock;

import org.junit.Test;

import java.util.Random;

public class QuestionGeneratorTest {

    private static final int ROUNDS = 2_000;

    @Test
    public void wordAndInkAreAlwaysDifferent() {
        QuestionGenerator generator = new QuestionGenerator(new Random(1));
        for (int i = 0; i < ROUNDS; i++) {
            ColorQuestion q = generator.next(null, null);
            assertNotEquals(q.word, q.ink);
        }
    }

    @Test
    public void inkAvoidsPreviousInkAndLastTap() {
        QuestionGenerator generator = new QuestionGenerator(new Random(2));
        ColorBlock prevInk = null;
        ColorBlock lastTap = null;
        Random taps = new Random(3);
        for (int i = 0; i < ROUNDS; i++) {
            ColorQuestion q = generator.next(prevInk, lastTap);
            assertNotEquals(prevInk, q.ink);
            assertNotEquals(lastTap, q.ink);
            prevInk = q.ink;
            lastTap = ColorBlock.values()[taps.nextInt(ColorBlock.values().length)];
        }
    }
}
