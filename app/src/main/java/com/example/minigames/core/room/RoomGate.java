package com.example.minigames.core.room;

/**
 * 방에서 이 게임에 들어가도 되는지 정한다. 안드로이드에 의존하지 않는다.
 *
 * <p>규칙:
 * <ul>
 *   <li>진행자는 아무 게임이나 연다. 진행자가 게임 화면에 들어가면 그 게임의 라운드가 열린다</li>
 *   <li>참가자는 진행자가 지금 연 게임에만 들어간다. 그래야 모두 같은 라운드에 기록된다</li>
 *   <li>진행자 폰 하나로 하는 게임(컬링)은 참가자 폰에서 하지 않는다. 폰마다 신호 세기가 달라서다</li>
 * </ul>
 */
public final class RoomGate {

    public enum Result {
        /** 들어간다. */
        PLAY,
        /** 진행자가 이 게임을 열지 않았다. */
        NOT_OPEN,
        /** 진행자 폰으로만 하는 게임이다. */
        HOST_ONLY
    }

    private RoomGate() {
    }

    /**
     * @param host         이 폰이 진행자인지
     * @param openGameId   진행자가 지금 연 게임. 없으면 null
     * @param gameId       들어가려는 게임
     * @param hostOnlyGame 진행자 폰으로만 하는 게임인지
     */
    public static Result check(boolean host, String openGameId, String gameId, boolean hostOnlyGame) {
        if (host) {
            return Result.PLAY;
        }
        if (hostOnlyGame) {
            return Result.HOST_ONLY;
        }
        return gameId.equals(openGameId) ? Result.PLAY : Result.NOT_OPEN;
    }
}
