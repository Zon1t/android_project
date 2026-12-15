package com.example.minigames.core.nfc;

/** 태그 ID 바이트 배열을 사람이 읽을 수 있는 문자열로 바꾼다. 안드로이드에 의존하지 않는다. */
public final class TagIds {

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private TagIds() {
    }

    /**
     * 바이트 배열을 대문자 16진수 문자열로 바꾼다. 예: {0x04, (byte) 0xA1} → "04A1".
     * null이나 빈 배열이면 빈 문자열을 돌려준다.
     */
    public static String toHex(byte[] id) {
        if (id == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(id.length * 2);
        for (byte b : id) {
            sb.append(HEX[(b >> 4) & 0x0F]);
            sb.append(HEX[b & 0x0F]);
        }
        return sb.toString();
    }
}
