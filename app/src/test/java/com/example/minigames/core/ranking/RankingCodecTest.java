package com.example.minigames.core.ranking;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RankingCodecTest {

    @Test
    public void encodeThenDecode_keepsAllRecords() {
        Ranking ranking = new Ranking();
        ranking.add(new ScoreRecord(1, "예은", 9_800, 1_765_000_000_000L));
        ranking.add(new ScoreRecord(2, "Amy Lee", 10_500, 1_765_000_001_000L));

        Ranking restored = RankingCodec.decode(RankingCodec.encode(ranking));

        assertEquals(ranking.getAll(), restored.getAll());
    }

    @Test
    public void decode_emptyOrNull_returnsEmpty() {
        assertEquals(0, RankingCodec.decode(null).size());
        assertEquals(0, RankingCodec.decode("").size());
    }

    @Test
    public void decode_brokenText_returnsEmpty() {
        assertEquals(0, RankingCodec.decode("1\tabc\t1\t예은").size());
        assertEquals(0, RankingCodec.decode("1\t100\t1").size());
    }

    @Test
    public void encode_empty_isEmptyString() {
        assertEquals("", RankingCodec.encode(new Ranking()));
    }

    @Test
    public void roundId_isSavedAndRestored() {
        Ranking ranking = new Ranking();
        ranking.add(new ScoreRecord(1, "예은", 9_800, 1_000L, 1_765_000_000_000L));
        Ranking restored = RankingCodec.decode(RankingCodec.encode(ranking));
        assertEquals(1_765_000_000_000L, restored.getAll().get(0).getRoundId());
    }

    @Test
    public void oldFormatWithoutRound_isReadAsLegacyRound() {
        Ranking restored = RankingCodec.decode("1\t9800\t1000\t예은\n2\t10500\t2000\tAmy Lee");
        assertEquals(2, restored.size());
        assertEquals(ScoreRecord.LEGACY_ROUND, restored.getAll().get(0).getRoundId());
        assertEquals("Amy Lee", restored.getAll().get(1).getPlayerName());
    }
}
