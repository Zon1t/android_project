package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThrowMeasurementTest {

    @Test
    public void 신호가_충분해야_기록으로_인정한다() {
        ThrowMeasurement measurement = new ThrowMeasurement();
        for (int i = 1; i < CurlingConfig.MIN_SAMPLES; i++) {
            measurement.add(-60);
        }
        assertFalse(measurement.isValid());
        measurement.add(-60);
        assertTrue(measurement.isValid());
    }

    @Test
    public void 받은_신호_전체의_평균을_낸다() {
        ThrowMeasurement measurement = new ThrowMeasurement();
        measurement.add(-60);
        measurement.add(-70);
        measurement.add(-71);
        assertEquals(-67, measurement.getAverage(), 0.001);
    }
}
