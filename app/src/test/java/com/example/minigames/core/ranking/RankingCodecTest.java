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
}
