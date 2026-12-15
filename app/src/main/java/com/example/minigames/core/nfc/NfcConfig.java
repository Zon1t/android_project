package com.example.minigames.core.nfc;

/** NFC 관련 임계값. 현장에서 자주 조정한다. */
public final class NfcConfig {

    /** 같은 태그를 이 시간(ms) 안에 다시 찍으면 무시한다. */
    public static final long DUPLICATE_IGNORE_MS = 1500L;

    private NfcConfig() {
    }
}
