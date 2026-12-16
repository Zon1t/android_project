package com.example.minigames.game.colormatch;

import com.example.minigames.core.nfc.ColorBlock;

/**
 * 색깔 맞추기 한 판. 시간, 점수, 지금 문제를 관리한다. 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 *
 * <p>정해진 시간 동안 글자 색과 같은 블록을 찍는다. 맞으면 +1점, 틀리면 -1점이고 어느 쪽이든 다음 문제로 넘어간다.
 * 아무 블록이나 마구 찍는 것을 막기 위해 감점한다. 점수는 0 아래로도 내려갈 수 있다.
 */
final class ColorMatchGame {

    enum AnswerResult {
        CORRECT,
        WRONG,
        /** 시작 전이거나 시간이 끝났다. 무시한다. */
        NOT_RUNNING
    }

    private final QuestionGenerator generator;
    private final long durationMs;
    private long startedAt = -1;
    private ColorQuestion current;
    private int correctCount;
    private int wrongCount;

    ColorMatchGame(QuestionGenerator generator, long durationMs) {
        this.generator = generator;
        this.durationMs = durationMs;
    }

    /** 시간을 시작하고 첫 문제를 낸다. {@code SystemClock.elapsedRealtime()} 값을 넣는다. */
    void start(long nowMs) {
        startedAt = nowMs;
        correctCount = 0;
        wrongCount = 0;
        current = generator.next(null, null);
    }

    /** 블록을 찍었을 때. 맞든 틀리든 다음 문제로 넘어간다. */
    AnswerResult answer(ColorBlock tapped, long nowMs) {
        if (!isRunning(nowMs)) {
            return AnswerResult.NOT_RUNNING;
        }
        boolean correct = tapped == current.ink;
        if (correct) {
            correctCount++;
        } else {
            wrongCount++;
        }
        current = generator.next(current.ink, tapped);
        return correct ? AnswerResult.CORRECT : AnswerResult.WRONG;
    }

    boolean isRunning(long nowMs) {
        return startedAt >= 0 && nowMs - startedAt < durationMs;
    }

    boolean isOver(long nowMs) {
        return startedAt >= 0 && nowMs - startedAt >= durationMs;
    }

    /** 남은 시간(ms). 시작 전이면 전체 시간, 끝났으면 0. */
    long getRemainingMs(long nowMs) {
        if (startedAt < 0) {
            return durationMs;
        }
        return Math.max(0, durationMs - (nowMs - startedAt));
    }

    ColorQuestion getCurrent() {
        return current;
    }

    /** 점수 = 맞힌 수 - 틀린 수. 랭킹에는 이 값을 저장한다. */
    int getScore() {
        return correctCount - wrongCount;
    }

    int getCorrectCount() {
        return correctCount;
    }

    int getWrongCount() {
        return wrongCount;
    }
}
