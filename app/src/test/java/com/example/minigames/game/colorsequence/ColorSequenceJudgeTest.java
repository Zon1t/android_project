package com.example.minigames.game.colorsequence;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.minigames.core.nfc.ColorBlock;
import com.example.minigames.game.colorsequence.ColorSequenceJudge.TapResult;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ColorSequenceJudgeTest {

    private final ColorSequenceJudge judge = new ColorSequenceJudge(new Random(1));

    /** 지금 순서를 끝까지 맞게 찍고, 마지막 결과를 돌려준다. */
    private TapResult clearRound() {
        TapResult result = null;
        for (ColorBlock block : new ArrayList<>(judge.getSequence())) {
            result = judge.onBlock(block);
        }
        return result;
    }

    private static ColorBlock otherThan(ColorBlock block) {
        return block == ColorBlock.RED ? ColorBlock.BLUE : ColorBlock.RED;
    }

    @Test
    public void 한_개로_시작해_맞힐_때마다_뒤에_하나씩_늘어난다() {
        assertEquals(1, judge.getSequence().size());
        for (int length = 1; length <= 5; length++) {
            List<ColorBlock> before = new ArrayList<>(judge.getSequence());
            assertEquals(TapResult.ROUND_CLEARED, clearRound());
            assertEquals(length, judge.getScore());
            assertEquals(length + 1, judge.getSequence().size());
            assertEquals("앞의 순서는 그대로다", before, judge.getSequence().subList(0, length));
        }
    }

    @Test
    public void 순서_중간에는_맞았다고만_알려준다() {
        clearRound();
        assertEquals(TapResult.CORRECT, judge.onBlock(judge.getSequence().get(0)));
        assertEquals(1, judge.getPosition());
    }

    @Test
    public void 틀리면_바로_끝나고_끝까지_맞힌_길이가_기록이_된다() {
        clearRound();
        clearRound();
        judge.onBlock(judge.getSequence().get(0));
        assertEquals(TapResult.FAILED, judge.onBlock(otherThan(judge.getSequence().get(1))));
        assertTrue(judge.isFinished());
        assertEquals(2, judge.getScore());
        assertEquals(TapResult.ALREADY_FINISHED, judge.onBlock(judge.getSequence().get(0)));
        assertEquals(2, judge.getScore());
    }

    @Test
    public void 첫_문제에서_틀리면_기록은_0이다() {
        assertFalse(judge.isFinished());
        judge.onBlock(otherThan(judge.getSequence().get(0)));
        assertEquals(0, judge.getScore());
    }

    @Test
    public void 같은_색이_연달아_나오지_않는다() {
        for (int i = 0; i < 200; i++) {
            clearRound();
        }
        List<ColorBlock> sequence = judge.getSequence();
        for (int i = 1; i < sequence.size(); i++) {
            assertNotEquals(sequence.get(i - 1), sequence.get(i));
        }
    }

    @Test
    public void 다시_찍기는_같은_순서를_처음부터_찍게_한다() {
        clearRound();
        List<ColorBlock> before = new ArrayList<>(judge.getSequence());
        judge.onBlock(judge.getSequence().get(0));
        judge.restartInput();
        assertEquals(0, judge.getPosition());
        assertEquals("순서는 그대로다", before, judge.getSequence());
        assertEquals(1, judge.getScore());
        assertEquals(TapResult.CORRECT, judge.onBlock(judge.getSequence().get(0)));
        assertEquals(TapResult.ROUND_CLEARED, judge.onBlock(judge.getSequence().get(1)));
    }

    @Test
    public void 끝난_판은_다시_찍기를_해도_끝난_채로다() {
        judge.onBlock(otherThan(judge.getSequence().get(0)));
        judge.restartInput();
        assertTrue(judge.isFinished());
        assertEquals(TapResult.ALREADY_FINISHED, judge.onBlock(judge.getSequence().get(0)));
    }
}
