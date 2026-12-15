package com.example.minigames.core.beacon;

/** 스캔을 할 수 없는 이유. */
public enum BeaconError {
    /** BLE를 지원하지 않는 기기. */
    UNSUPPORTED,
    PERMISSION_DENIED,
    BLUETOOTH_OFF,
    LOCATION_OFF,
    /** 안드로이드가 스캔 시작을 거부함. */
    SCAN_FAILED
}
