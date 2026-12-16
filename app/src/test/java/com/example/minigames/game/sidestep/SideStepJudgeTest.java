package com.example.minigames.game.sidestep;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.minigames.core.nfc.ColorBlock;
import com.example.minigames.game.sidestep.SideStepJudge.TapResult;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class SideStepJudgeTest {

    private final SideStepJudge judge = new SideStepJudge(
            Arrays.asList(ColorBlock.RED, ColorBlock.BLUE, ColorBlock.RED), 1_000);

    @Test
    public void 순서대로_다_찍으면_걸린_시간이_기록된다() {
        assertEquals(TapResult.CORRECT, judge.onBlock(ColorBlock.RED, 2_000));
        assertEquals(TapResult.CORRECT, judge.onBlock(ColorBlock.BLUE, 3_000));
        assertFalse(judge.isFinished());
        assertEquals(TapResult.FINISHED, judge.onBlock(ColorBlock.RED, 4_500));
        assertTrue(judge.isFinished());
        assertEquals("끝난 뒤에는 시간이 더 흐르지 않는다", 3_500, judge.getElapsedMs(9_000));
    }

    @Test
    public void 틀리면_넘어가지_않고_시간은_계속_흐른다() {
        judge.onBlock(ColorBlock.RED, 2_000);
        assertEquals(TapResult.WRONG, judge.onBlock(ColorBlock.GREEN, 2_500));
        assertEquals(1, judge.getDoneCount());
        assertEquals(1, judge.getWrongCount());
        assertEquals(1_700, judge.getElapsedMs(2_700));
        assertEquals(TapResult.CORRECT, judge.onBlock(ColorBlock.BLUE, 3_000));
    }

    @Test
    public void 끝난_뒤에_찍으면_기록이_바뀌지_않는다() {
        judge.onBlock(ColorBlock.RED, 2_000);
        judge.onBlock(ColorBlock.BLUE, 3_000);
        judge.onBlock(ColorBlock.RED, 4_000);
        assertEquals(TapResult.ALREADY_FINISHED, judge.onBlock(ColorBlock.GREEN, 5_000));
        assertEquals(3_000, judge.getElapsedMs(6_000));
        assertEquals(0, judge.getWrongCount());
    }

    @Test
    public void 빈_문제로는_시작할_수_없다() {
        assertThrows(IllegalArgumentException.class,
                () -> new SideStepJudge(Collections.emptyList(), 0));
    }

    @Test
    public void 정해진_문제는_4개에서_8개이고_같은_색이_연달아_나오지_않는다() {
        int size = SideStepConfig.COURSE.size();
        assertTrue(size >= 4 && size <= 8);
        for (int i = 1; i < size; i++) {
            assertNotEquals(SideStepConfig.COURSE.get(i - 1), SideStepConfig.COURSE.get(i));
        }
    }
}
