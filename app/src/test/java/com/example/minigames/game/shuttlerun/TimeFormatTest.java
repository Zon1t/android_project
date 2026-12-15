package com.example.minigames.game.shuttlerun;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeFormatTest {

    @Test
    public void seconds_truncatesToHundredths() {
        assertEquals("12.34", TimeFormat.seconds(12_349));
        assertEquals("9.05", TimeFormat.seconds(9_050));
        assertEquals("0.00", TimeFormat.seconds(0));
        assertEquals("65.10", TimeFormat.seconds(65_100));
    }

    @Test
    public void seconds_negative_isZero() {
        assertEquals("0.00", TimeFormat.seconds(-5));
    }
}
