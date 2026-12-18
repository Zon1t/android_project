package com.example.minigames.core.room;

/** 방(여러 폰으로 하기) 기준값 모음. */
public final class RoomConfig {

    /** 방 번호 자리 수. 입력하기 쉽게 숫자만 쓴다. */
    public static final int CODE_LENGTH = 4;

    /** 방 번호가 이미 쓰이고 있을 때 새 번호로 다시 시도하는 횟수. */
    public static final int CREATE_ATTEMPTS = 5;

    /** QR에 담는 글자 앞에 붙이는 표시. 다른 앱의 QR을 방 번호로 잘못 읽지 않게 한다. */
    public static final String QR_PREFIX = "minigames-room:";

    /** QR 그림의 한 변 픽셀 수. */
    public static final int QR_SIZE_PX = 640;

    /** Firebase와의 연결이 끊겼을 때(권한 거부, 네트워크) 다시 잇기까지 기다리는 시간(ms) */
    public static final long SYNC_RETRY_MS = 5_000L;

    /**
     * 진행자 폰 하나로 하는 게임. 방 알림에서 "했는지와 상관없이 진행 중"으로 보여준다.
     * core는 game을 참조하지 않으므로 CurlingConfig.GAME_ID와 같은 값을 여기에 적어 둔다.
     */
    public static final String HOST_ONLY_GAME_ID = "curling";

    private RoomConfig() {
    }
}
