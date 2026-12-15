package com.example.minigames.game.shuttlerun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.minigames.game.shuttlerun.ShuttleRunJudge.TapResult;

import org.junit.Test;

public class ShuttleRunJudgeTest {

    private static final String A = "04AAAA";
    private static final String B = "04BBBB";

    @Test
    public void fullRun_fiveTaps_finishesAtStartPole() {
        ShuttleRunJudge judge = new ShuttleRunJudge(5);
        assertEquals(TapResult.STARTED, judge.onTag(A, 1_000));
        assertEquals(TapResult.COUNTED, judge.onTag(B, 3_000));
        assertEquals(TapResult.COUNTED, judge.onTag(A, 5_000));
        assertEquals(TapResult.COUNTED, judge.onTag(B, 7_000));
        assertEquals(TapResult.FINISHED, judge.onTag(A, 9_500));
        assertTrue(judge.isFinished());
        assertEquals(8_500, judge.getElapsedMs(20_000));
    }

    @Test
    public void samePoleTwice_isNotCounted() {
        ShuttleRunJudge judge = new ShuttleRunJudge(5);
        judge.onTag(A, 1_000);
        assertEquals(TapResult.SAME_POLE, judge.onTag(A, 2_000));
        assertEquals(1, judge.getTapCount());
        assertEquals(TapResult.COUNTED, judge.onTag(B, 3_000));
        assertEquals(TapResult.SAME_POLE, judge.onTag(B, 3_500));
        assertEquals(2, judge.getTapCount());
    }

    @Test
    public void thirdTag_isUnknown() {
        ShuttleRunJudge judge = new ShuttleRunJudge(5);
        judge.onTag(A, 1_000);
        judge.onTag(B, 2_000);
        assertEquals(TapResult.UNKNOWN_TAG, judge.onTag("04CCCC", 3_000));
        assertEquals(2, judge.getTapCount());
    }

    @Test
    public void afterFinish_tagsAreIgnoredAndTimeStops() {
        ShuttleRunJudge judge = new ShuttleRunJudge(3);
        judge.onTag(A, 0);
        judge.onTag(B, 1_000);
        judge.onTag(A, 2_000);
        assertEquals(TapResult.ALREADY_FINISHED, judge.onTag(B, 3_000));
        assertEquals(2_000, judge.getElapsedMs(99_000));
    }

    @Test
    public void elapsed_beforeStart_isZero_andRunsWhileRunning() {
        ShuttleRunJudge judge = new ShuttleRunJudge(5);
        assertEquals(0, judge.getElapsedMs(5_000));
        judge.onTag(A, 5_000);
        assertEquals(1_234, judge.getElapsedMs(6_234));
    }

    @Test
    public void nextPole_alternates() {
        ShuttleRunJudge judge = new ShuttleRunJudge(5);
        judge.onTag(A, 0);
        assertFalse(judge.isNextStartPole()); // 다음은 반대 기둥
        judge.onTag(B, 1_000);
        assertTrue(judge.isNextStartPole()); // 다음은 출발 기둥
    }
}
