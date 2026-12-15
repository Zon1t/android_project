package com.example.minigames.core.nfc;

/**
 * 같은 태그가 짧은 시간 안에 여러 번 인식되는 것을 걸러낸다. 안드로이드에 의존하지 않는다.
 *
 * <p>태그를 갖다 댈 때 살짝 떨어졌다 붙으면 한 번 찍어도 여러 번 인식될 수 있다.
 * (태그를 계속 대고 있는 동안에는 안드로이드가 한 번만 알려준다.)
 * 마지막으로 받아들인 태그와 시간을 기억해 두고, 같은 태그가 정해진 시간 안에 다시 오면 무시한다.
 * 다른 태그는 바로 받아들인다.
 */
public class TagDebouncer {

    private final long ignoreMs;
    private String lastTagId;
    private long lastAcceptedAt;

    public TagDebouncer(long ignoreMs) {
        this.ignoreMs = ignoreMs;
    }

    /**
     * 이 태그를 처리해야 하면 true, 중복이라 무시해야 하면 false.
     *
     * @param tagId 태그 ID
     * @param nowMs 현재 시간. {@code SystemClock.elapsedRealtime()} 값을 넣는다.
     */
    public boolean accept(String tagId, long nowMs) {
        boolean sameTag = tagId.equals(lastTagId);
        if (sameTag && nowMs - lastAcceptedAt < ignoreMs) {
            return false;
        }
        lastTagId = tagId;
        lastAcceptedAt = nowMs;
        return true;
    }

    /** 기억한 태그를 지운다. 새 라운드를 시작할 때 부른다. */
    public void reset() {
        lastTagId = null;
        lastAcceptedAt = 0L;
    }
}
