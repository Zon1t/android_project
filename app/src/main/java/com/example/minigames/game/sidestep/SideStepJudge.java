package com.example.minigames.game.sidestep;

import com.example.minigames.core.nfc.ColorBlock;

import java.util.List;

/**
 * 카드 사이드 스텝 한 판의 판정. 정해진 색을 순서대로 다 찍을 때까지 걸린 시간을 잰다.
 *
 * <p>틀린 블록을 찍으면 넘어가지 않는다. 시간은 계속 흐르므로 맞는 블록을 다시 찍어야 한다.
 */
final class SideStepJudge {

    /** 블록 하나를 찍었을 때의 결과. */
    enum TapResult {
        /** 맞는 블록. 아직 남았다. */
        CORRECT,
        /** 틀린 블록. 같은 색을 다시 찾아야 한다. */
        WRONG,
        /** 마지막 블록까지 다 찍었다. */
        FINISHED,
        /** 이미 끝난 판이다. */
        ALREADY_FINISHED
    }

    private final List<ColorBlock> course;
    private final long startedAt;
    private long finishedAt;
    /** 지금까지 맞게 찍은 개수. 다음에 찍을 색의 위치이기도 하다. */
    private int doneCount;
    private int wrongCount;

    /**
     * 색을 화면에 보여주는 순간 만든다. 이때부터 시간을 잰다.
     *
     * @param nowMs {@code SystemClock.elapsedRealtime()} 값
     */
    SideStepJudge(List<ColorBlock> course, long nowMs) {
        if (course.isEmpty()) {
            throw new IllegalArgumentException("찍을 색이 없다");
        }
        this.course = course;
        this.startedAt = nowMs;
    }

    TapResult onBlock(ColorBlock block, long nowMs) {
        if (isFinished()) {
            return TapResult.ALREADY_FINISHED;
        }
        if (block != course.get(doneCount)) {
            wrongCount++;
            return TapResult.WRONG;
        }
        doneCount++;
        if (isFinished()) {
            finishedAt = nowMs;
            return TapResult.FINISHED;
        }
        return TapResult.CORRECT;
    }

    boolean isFinished() {
        return doneCount == course.size();
    }

    int getDoneCount() {
        return doneCount;
    }

    int getWrongCount() {
        return wrongCount;
    }

    /** 시작부터 지금까지 걸린 시간(ms). 끝났으면 기록. */
    long getElapsedMs(long nowMs) {
        return (isFinished() ? finishedAt : nowMs) - startedAt;
    }
}
