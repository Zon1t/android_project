package com.example.minigames.core.nfc;

/** 이 폰의 NFC 상태. */
public enum NfcStatus {
    /** NFC 칩이 없는 폰 */
    NOT_SUPPORTED,
    /** NFC가 설정에서 꺼져 있음 */
    DISABLED,
    /** 바로 읽을 수 있음 */
    READY
}
