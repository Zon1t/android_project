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

    @Test
    public void 신호가_많으면_마지막_값들만_평균을_낸다() {
        ThrowMeasurement measurement = new ThrowMeasurement();
        // 측정 직후의 흔들린 값 4개는 평균에서 빠져야 한다.
        for (int i = 0; i < 4; i++) {
            measurement.add(-90);
        }
        for (int i = 0; i < CurlingConfig.AVERAGE_SAMPLES; i++) {
            measurement.add(-50);
        }
        assertEquals(-50, measurement.getAverage(), 0.001);
        assertEquals(CurlingConfig.AVERAGE_SAMPLES + 4, measurement.getCount());
    }
}
