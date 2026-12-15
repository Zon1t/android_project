package com.example.minigames.core.nfc;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TagIdsTest {

    @Test
    public void toHex_formatsUpperCaseWithLeadingZero() {
        byte[] id = {0x04, (byte) 0xA1, 0x0F, (byte) 0xFF};
        assertEquals("04A10FFF", TagIds.toHex(id));
    }

    @Test
    public void toHex_nullOrEmpty_returnsEmpty() {
        assertEquals("", TagIds.toHex(null));
        assertEquals("", TagIds.toHex(new byte[0]));
    }
}
