package com.example.minigames.core.room;

import com.example.minigames.core.ranking.ScoreRecord;

/**
 * 방에 저장하는 기록 하나. 누가(uid) 어느 게임의 어느 라운드에서 세운 기록인지 가진다.
 *
 * <p>Firestore 문서 이름은 "라운드번호_uid"다. 같은 라운드에서 다시 하면 같은 문서를 덮어쓰므로
 * 폰 한 대로 할 때의 "같은 라운드는 덮어쓰기" 규칙이 그대로 지켜진다.
 */
public final class RoomRecord {

    private final String uid;
    private final String gameId;
    private final ScoreRecord record;

    public RoomRecord(String uid, String gameId, ScoreRecord record) {
        this.uid = uid;
        this.gameId = gameId;
        this.record = record;
    }

    /** 이 기록의 Firestore 문서 이름. */
    public static String docId(long roundId, String uid) {
        return roundId + "_" + uid;
    }

    public String getDocId() {
        return docId(record.getRoundId(), uid);
    }

    public String getUid() {
        return uid;
    }

    public String getGameId() {
        return gameId;
    }

    /** 게임 화면과 순위 계산이 쓰는 형태. 플레이어 번호는 uid에서 정해진다. */
    public ScoreRecord getRecord() {
        return record;
    }
}
