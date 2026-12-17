package com.example.minigames.core.ranking;

/**
 * 한 판의 기록. 만든 뒤에는 바뀌지 않는다.
 *
 * <p>플레이어는 번호(playerId)로 구분한다. 이름은 기록할 때의 이름이고,
 * 순위표에는 명단의 지금 이름이 나온다({@link RankingStore#getLeaderboard}).
 *
 * <p>기록마다 어느 라운드에서 세웠는지(roundId)를 가진다. 라운드 구조 이전에 저장된 기록은
 * {@link #LEGACY_ROUND} 라운드 하나로 본다.
 */
public final class ScoreRecord {

    private final int playerId;
    private final String playerName;
    private final long value;
    private final long recordedAt;
    private final long roundId;

    /** 라운드 구조 이전에 저장된 기록의 라운드 번호. */
    public static final long LEGACY_ROUND = 0L;

    /**
     * @param value      기록 값. 시간이면 ms, 점수면 점수.
     * @param recordedAt 기록한 날짜와 시각. {@code System.currentTimeMillis()} 값을 넣는다.
     * @param roundId    이 기록을 세운 라운드. {@link GameRound#getRoundId()}
     */
    public ScoreRecord(int playerId, String playerName, long value, long recordedAt, long roundId) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.value = value;
        this.recordedAt = recordedAt;
        this.roundId = roundId;
    }

    /** 라운드를 따지지 않는 곳(테스트 등)에서 쓴다. {@link #LEGACY_ROUND} 라운드의 기록이 된다. */
    public ScoreRecord(int playerId, String playerName, long value, long recordedAt) {
        this(playerId, playerName, value, recordedAt, LEGACY_ROUND);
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

    public long getRoundId() {
        return roundId;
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
                && roundId == other.roundId
                && playerName.equals(other.playerName);
    }

    @Override
    public int hashCode() {
        int h = playerId;
        h = 31 * h + playerName.hashCode();
        h = 31 * h + Long.hashCode(value);
        h = 31 * h + Long.hashCode(recordedAt);
        h = 31 * h + Long.hashCode(roundId);
        return h;
    }

    @Override
    public String toString() {
        return playerName + "(" + playerId + ")=" + value;
    }
}
