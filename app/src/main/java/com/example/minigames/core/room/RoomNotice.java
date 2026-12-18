package com.example.minigames.core.room;

/**
 * 방에서 앱을 벗어났을 때 띄울 알림의 종류를 정한다. 안드로이드에 의존하지 않는다.
 *
 * <p>규칙:
 * <ul>
 *   <li>아직 안 했으면 "아직 게임을 하지 않았습니다"</li>
 *   <li>했으면 "라운드가 진행 중입니다"</li>
 *   <li>컬링(진행자 폰 하나로 하는 게임)은 한 사람이 다 하는 게 아니므로 했는지와 상관없이 "진행 중"</li>
 *   <li>진행자는 위와 같고, 모든 참가자가 끝냈으면 "모든 플레이어가 완료했습니다"를 먼저 띄운다</li>
 * </ul>
 */
public final class RoomNotice {

    public enum Kind {
        /** 라운드가 진행 중이다. */
        IN_PROGRESS,
        /** 나는 아직 이 게임을 하지 않았다. */
        NOT_PLAYED,
        /** (진행자) 모든 참가자가 끝냈다. */
        ALL_DONE
    }

    private RoomNotice() {
    }

    /**
     * @param host         이 폰이 진행자인지
     * @param hostOnlyGame 진행자 폰 하나로 하는 게임(컬링)인지
     * @param meDone       이 폰의 사람이 이번 라운드를 끝냈는지
     * @param doneCount    이번 라운드를 끝낸 참가자 수
     * @param memberCount  방 참가자 수
     */
    public static Kind decide(boolean host, boolean hostOnlyGame, boolean meDone,
                              int doneCount, int memberCount) {
        if (host && memberCount > 0 && doneCount >= memberCount) {
            return Kind.ALL_DONE;
        }
        if (hostOnlyGame || meDone) {
            return Kind.IN_PROGRESS;
        }
        return Kind.NOT_PLAYED;
    }
}
