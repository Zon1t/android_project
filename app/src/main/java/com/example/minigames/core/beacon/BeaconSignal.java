package com.example.minigames.core.beacon;

/** 비콘 하나의 현재 신호 상태. 만들어진 뒤에는 값이 바뀌지 않는다. */
public final class BeaconSignal {

    private final String address;
    private final BeaconId id;
    private final int lastRssi;
    private final double averageRssi;
    private final Proximity proximity;

    BeaconSignal(String address, BeaconId id, int lastRssi, double averageRssi,
                 Proximity proximity) {
        this.address = address;
        this.id = id;
        this.lastRssi = lastRssi;
        this.averageRssi = averageRssi;
        this.proximity = proximity;
    }

    /** 비콘을 구분하는 MAC 주소. 예: "AA:BB:CC:DD:EE:FF" (대문자) */
    public String getAddress() {
        return address;
    }

    /** iBeacon 번호(UUID, major, minor). 화면 표시용이다. */
    public BeaconId getId() {
        return id;
    }

    /** 마지막으로 받은 원본 값. 값 하나로 판정하지 말고, 여러 개를 모아 평균을 낼 때만 쓴다. */
    public int getLastRssi() {
        return lastRssi;
    }

    /** 이동 평균 값. 클수록(0에 가까울수록) 가깝다. 신호가 끊기면 끊기기 직전 값이다. */
    public double getAverageRssi() {
        return averageRssi;
    }

    public Proximity getProximity() {
        return proximity;
    }

    public boolean hasSignal() {
        return proximity != Proximity.NO_SIGNAL;
    }
}
