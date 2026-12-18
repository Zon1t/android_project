package com.example.minigames.core.room;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public class RoomCodeTest {

    @Test
    public void 무작위_번호는_항상_네_자리_숫자다() {
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertTrue(RoomCode.isValid(RoomCode.random(random)));
        }
    }

    @Test
    public void 앞자리_0도_네_자리로_만든다() {
        Random alwaysSeven = new Random() {
            @Override
            public int nextInt(int bound) {
                return 7;
            }
        };
        assertEquals("0007", RoomCode.random(alwaysSeven));
    }

    @Test
    public void 형식이_다르면_방_번호가_아니다() {
        assertFalse(RoomCode.isValid(null));
        assertFalse(RoomCode.isValid("123"));
        assertFalse(RoomCode.isValid("12345"));
        assertFalse(RoomCode.isValid("12a4"));
        assertTrue(RoomCode.isValid("0427"));
    }

    @Test
    public void QR_글자로_바꿨다가_되돌린다() {
        assertEquals("0427", RoomCode.fromQrText(RoomCode.toQrText("0427")));
    }

    @Test
    public void 다른_앱의_QR은_읽지_않는다() {
        assertNull(RoomCode.fromQrText("https://example.com/0427"));
        assertNull(RoomCode.fromQrText("0427"));
        assertNull(RoomCode.fromQrText(RoomConfig.QR_PREFIX + "abcd"));
        assertNull(RoomCode.fromQrText(null));
    }

    @Test
    public void 같은_uid는_늘_같은_플레이어_번호다() {
        int id = RoomMember.playerId("uid-abc");
        assertEquals(id, RoomMember.playerId("uid-abc"));
        assertTrue(id >= 0);
        assertEquals(id, new RoomMember("uid-abc", "예은").toPlayer().getId());
    }
}
