package com.example.minigames.core.room;

import java.util.Locale;
import java.util.Random;

/** 방 번호를 만들고, QR에 담을 글자와 서로 바꾼다. 안드로이드에 의존하지 않아 단위 테스트로 확인한다. */
public final class RoomCode {

    private RoomCode() {
    }

    /** 무작위 방 번호. 예: "0427" (앞자리 0도 쓴다) */
    public static String random(Random random) {
        int bound = (int) Math.pow(10, RoomConfig.CODE_LENGTH);
        return String.format(Locale.ROOT, "%0" + RoomConfig.CODE_LENGTH + "d", random.nextInt(bound));
    }

    /** 방 번호 형식(숫자 네 자리)이 맞는지. */
    public static boolean isValid(String code) {
        return code != null && code.matches("\\d{" + RoomConfig.CODE_LENGTH + "}");
    }

    /** QR에 담을 글자. 예: "minigames-room:0427" */
    public static String toQrText(String code) {
        return RoomConfig.QR_PREFIX + code;
    }

    /** QR에서 읽은 글자에서 방 번호를 꺼낸다. 우리 앱의 QR이 아니면 null. */
    public static String fromQrText(String text) {
        if (text == null || !text.startsWith(RoomConfig.QR_PREFIX)) {
            return null;
        }
        String code = text.substring(RoomConfig.QR_PREFIX.length()).trim();
        return isValid(code) ? code : null;
    }
}
