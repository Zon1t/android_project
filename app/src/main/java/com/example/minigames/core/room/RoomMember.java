package com.example.minigames.core.room;

import com.example.minigames.core.player.Player;

/** 방에 들어온 사람 한 명. 폰마다 Firebase가 준 고유 ID(uid)로 구분한다. */
public final class RoomMember {

    private final String uid;
    private final String name;

    public RoomMember(String uid, String name) {
        this.uid = uid;
        this.name = name;
    }

    public String getUid() {
        return uid;
    }

    public String getName() {
        return name;
    }

    /** 게임 화면과 순위 계산에서 쓰는 플레이어. 번호는 uid에서 정해지므로 폰을 바꿔 들어오지 않는 한 같다. */
    public Player toPlayer() {
        return new Player(playerId(uid), name);
    }

    /**
     * uid를 플레이어 번호로 바꾼다. 기존 게임 코드가 번호(int)로 사람을 구분하기 때문이다.
     * 서로 다른 uid가 같은 번호가 될 확률은 매우 낮다(30명이면 약 500만분의 1).
     */
    public static int playerId(String uid) {
        return uid.hashCode() & Integer.MAX_VALUE; // 음수가 나오지 않게 부호를 지운다.
    }
}
