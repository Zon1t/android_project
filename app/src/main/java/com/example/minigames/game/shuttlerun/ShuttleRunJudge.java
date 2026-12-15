package com.example.minigames.game.shuttlerun;

/**
 * 왕복 달리기 한 판의 판정. 태그를 찍을 때마다 맞는 기둥인지 보고 시간을 잰다.
 * 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 *
 * <p>규칙: 첫 번째로 찍은 태그가 출발 기둥이고, 그 순간 시간이 시작된다.
 * 그다음 처음 찍은 다른 태그가 반대 기둥이 된다. 두 기둥을 번갈아 찍어 총 {@link ShuttleRunConfig#TOTAL_TAPS}번
 * 찍으면 끝난다. 방금 찍은 기둥을 또 찍거나 두 기둥이 아닌 다른 태그를 찍으면 세지 않는다.
 */
final class ShuttleRunJudge {

    /** 태그 하나를 찍었을 때의 결과. 화면은 이 값을 보고 안내를 바꾼다. */
    enum TapResult {
        /** 첫 태그. 시간이 시작됐다. */
        STARTED,
        /** 맞는 기둥을 찍었다. 아직 남았다. */
        COUNTED,
        /** 마지막 태그. 기록이 끝났다. */
        FINISHED,
        /** 방금 찍은 기둥을 또 찍었다. 반대편으로 가야 한다. */
        SAME_POLE,
        /** 두 기둥이 아닌 다른 태그를 찍었다. */
        UNKNOWN_TAG,
        /** 이미 끝난 판이다. */
        ALREADY_FINISHED
    }

    private final int totalTaps;
    private String startPole;
    private String otherPole;
    private String lastPole;
    private int tapCount;
    private long startedAt;
    private long finishedAt;

    ShuttleRunJudge() {
        this(ShuttleRunConfig.TOTAL_TAPS);
    }

    ShuttleRunJudge(int totalTaps) {
        this.totalTaps = totalTaps;
    }

    /**
     * 태그를 찍었을 때 부른다.
     *
     * @param nowMs {@code SystemClock.elapsedRealtime()} 값
     */
    TapResult onTag(String tagId, long nowMs) {
        if (isFinished()) {
            return TapResult.ALREADY_FINISHED;
        }
        if (tapCount == 0) {
            startPole = tagId;
            lastPole = tagId;
            tapCount = 1;
            startedAt = nowMs;
            return TapResult.STARTED;
        }
        if (tagId.equals(lastPole)) {
            return TapResult.SAME_POLE;
        }
        if (otherPole == null) {
            otherPole = tagId; // 출발 기둥이 아닌 첫 태그가 반대 기둥이다.
        } else if (!tagId.equals(startPole) && !tagId.equals(otherPole)) {
            return TapResult.UNKNOWN_TAG;
        }
        lastPole = tagId;
        tapCount++;
        if (tapCount == totalTaps) {
            finishedAt = nowMs;
            return TapResult.FINISHED;
        }
        return TapResult.COUNTED;
    }

    boolean isStarted() {
        return tapCount > 0;
    }

    boolean isFinished() {
        return tapCount >= totalTaps;
    }

    /** 지금까지 찍은 횟수 (출발 태그 포함). */
    int getTapCount() {
        return tapCount;
    }

    int getTotalTaps() {
        return totalTaps;
    }

    /** 다음에 찍어야 할 곳이 출발 기둥이면 true, 반대 기둥이면 false. */
    boolean isNextStartPole() {
        return tapCount % 2 == 0;
    }

    /** 시작부터 지금까지 걸린 시간(ms). 끝났으면 기록, 시작 전이면 0. */
    long getElapsedMs(long nowMs) {
        if (!isStarted()) {
            return 0;
        }
        return (isFinished() ? finishedAt : nowMs) - startedAt;
    }
}
