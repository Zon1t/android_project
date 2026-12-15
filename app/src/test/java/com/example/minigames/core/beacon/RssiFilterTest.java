package com.example.minigames.core.beacon;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RssiFilterTest {

    @Test
    public void 최근_값만_평균에_쓴다() {
        RssiFilter filter = new RssiFilter(3);
        assertEquals(-60, filter.add(-60), 0.001);
        assertEquals(-65, filter.add(-70), 0.001);
        assertEquals(-70, filter.add(-80), 0.001);
        // -60이 빠지고 -70, -80, -90의 평균이 된다.
        assertEquals(-80, filter.add(-90), 0.001);
    }

    @Test
    public void 비우면_처음부터_다시_계산한다() {
        RssiFilter filter = new RssiFilter(3);
        filter.add(-90);
        filter.clear();
        assertEquals(-50, filter.add(-50), 0.001);
    }
}
