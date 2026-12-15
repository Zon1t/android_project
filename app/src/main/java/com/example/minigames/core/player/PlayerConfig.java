package com.example.minigames.core.player;

/** 플레이어 등록 기준값. */
public final class PlayerConfig {

    /** 한 번에 등록할 수 있는 최대 인원. */
    public static final int MAX_PLAYERS = 8;

    /** 이름 최대 글자 수. 화면과 랭킹 표에 한 줄로 들어가도록 짧게 둔다. */
    public static final int MAX_NAME_LENGTH = 10;

    private PlayerConfig() {
    }
}
