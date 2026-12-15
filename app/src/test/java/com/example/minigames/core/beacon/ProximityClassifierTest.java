package com.example.minigames.core.beacon;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ProximityClassifierTest {

    private final ProximityClassifier classifier = new ProximityClassifier();

    @Test
    public void 기준값에_따라_단계를_나눈다() {
        assertEquals(Proximity.FAR, classifier.update(BeaconConfig.NEAR_ENTER_RSSI - 1));
        assertEquals(Proximity.NEAR, classifier.update(BeaconConfig.NEAR_ENTER_RSSI));
        assertEquals(Proximity.VERY_NEAR, classifier.update(BeaconConfig.VERY_NEAR_ENTER_RSSI));
    }

    @Test
    public void 이탈_기준까지는_단계를_유지한다() {
        classifier.update(BeaconConfig.VERY_NEAR_ENTER_RSSI);
        assertEquals(Proximity.VERY_NEAR, classifier.update(BeaconConfig.VERY_NEAR_EXIT_RSSI));
        assertEquals(Proximity.NEAR, classifier.update(BeaconConfig.VERY_NEAR_EXIT_RSSI - 1));
        assertEquals(Proximity.NEAR, classifier.update(BeaconConfig.NEAR_EXIT_RSSI));
        assertEquals(Proximity.FAR, classifier.update(BeaconConfig.NEAR_EXIT_RSSI - 1));
    }

    @Test
    public void 벗어난_뒤에는_진입_기준을_넘어야_돌아온다() {
        classifier.update(BeaconConfig.NEAR_EXIT_RSSI - 1);
        assertEquals(Proximity.FAR, classifier.update(BeaconConfig.NEAR_ENTER_RSSI - 1));
        assertEquals(Proximity.NEAR, classifier.update(BeaconConfig.NEAR_ENTER_RSSI));
    }
}
