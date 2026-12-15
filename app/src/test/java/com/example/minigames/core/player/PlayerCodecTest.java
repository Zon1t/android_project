package com.example.minigames.core.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PlayerCodecTest {

    @Test
    public void encodeThenDecode_keepsPlayersAndNextId() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("예은");
        roster.add("지훈");
        roster.add("민수");
        roster.remove(2);

        PlayerRoster restored = PlayerCodec.decode(PlayerCodec.encode(roster));

        assertEquals(roster.getPlayers(), restored.getPlayers());
        // 지운 번호 2를 다시 쓰지 않고 4부터 이어서 준다.
        restored.add("수아");
        assertEquals(4, restored.findByName("수아").getId());
    }

    @Test
    public void decode_emptyOrNull_returnsEmptyRoster() {
        assertEquals(0, PlayerCodec.decode(null).size());
        assertEquals(0, PlayerCodec.decode("").size());
    }

    @Test
    public void decode_brokenText_returnsEmptyRoster() {
        assertEquals(0, PlayerCodec.decode("abc\n1\t예은").size());
        assertEquals(0, PlayerCodec.decode("3\n1 예은").size());
    }

    @Test
    public void decode_emptyRoster_keepsNextId() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("A");
        roster.remove(1);
        PlayerRoster restored = PlayerCodec.decode(PlayerCodec.encode(roster));
        restored.add("B");
        assertEquals(2, restored.findByName("B").getId());
    }
}
