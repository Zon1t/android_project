package com.example.minigames.core.ranking;

/**
 * 한 판의 기록. 만든 뒤에는 바뀌지 않는다.
 *
 * <p>플레이어는 번호(playerId)로 구분한다. 이름도 함께 저장해서,
 * 나중에 명단에서 지운 플레이어라도 랭킹에는 이름이 그대로 보이게 한다.
 */
public final class ScoreRecord {

    private final int playerId;
    private final String playerName;
    private final long value;
    private final long recordedAt;

    /**
     * @param value      기록 값. 시간이면 ms, 점수면 점수.
     * @param recordedAt 기록한 날짜와 시각. {@code System.currentTimeMillis()} 값을 넣는다.
     */
    public ScoreRecord(int playerId, String playerName, long value, long recordedAt) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.value = value;
        this.recordedAt = recordedAt;
    }

    public int getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public long getValue() {
        return value;
    }

    public long getRecordedAt() {
        return recordedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ScoreRecord)) {
            return false;
        }
        ScoreRecord other = (ScoreRecord) o;
        return playerId == other.playerId
                && value == other.value
                && recordedAt == other.recordedAt
                && playerName.equals(other.playerName);
    }

    @Override
    public int hashCode() {
        int h = playerId;
        h = 31 * h + playerName.hashCode();
        h = 31 * h + Long.hashCode(value);
        h = 31 * h + Long.hashCode(recordedAt);
        return h;
    }

    @Override
    public String toString() {
        return playerName + "(" + playerId + ")=" + value;
    }
}
