package com.example.minigames.core.beacon;

/**
 * 평균 RSSI를 근접 단계로 바꾼다.
 * 들어가는 기준과 벗어나는 기준을 다르게 두어, 경계에서 단계가 계속 바뀌는 것을 막는다.
 */
final class ProximityClassifier {

    private Proximity current = Proximity.NO_SIGNAL;

    Proximity update(double averageRssi) {
        // 이미 그 단계(또는 더 가까운 단계)에 있으면 느슨한 이탈 기준을 쓴다.
        int veryNearLimit = current == Proximity.VERY_NEAR
                ? BeaconConfig.VERY_NEAR_EXIT_RSSI : BeaconConfig.VERY_NEAR_ENTER_RSSI;
        int nearLimit = current == Proximity.VERY_NEAR || current == Proximity.NEAR
                ? BeaconConfig.NEAR_EXIT_RSSI : BeaconConfig.NEAR_ENTER_RSSI;

        if (averageRssi >= veryNearLimit) {
            current = Proximity.VERY_NEAR;
        } else if (averageRssi >= nearLimit) {
            current = Proximity.NEAR;
        } else {
            current = Proximity.FAR;
        }
        return current;
    }

    void reset() {
        current = Proximity.NO_SIGNAL;
    }
}
