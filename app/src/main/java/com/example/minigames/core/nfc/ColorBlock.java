package com.example.minigames.core.nfc;

import androidx.annotation.ColorInt;
import androidx.annotation.StringRes;

import com.example.minigames.R;

/**
 * 색깔 블록 8개. 색깔 맞추기, 카드 사이드 스텝, 색깔 순서 기억하기가 함께 쓴다.
 *
 * <p>블록마다 NFC 태그가 하나씩 붙어 있고, 태그 ID를 여기에 고정해 둔다. 태그 ID는 스티커마다 정해진 번호라
 * 어느 폰으로 찍어도 같으므로 폰마다 등록할 필요가 없다.
 *
 * <p>태그를 새로 붙이면 NFC 테스트 화면(debug)에서 ID를 읽어 그 색의 tagId만 바꾼다.
 * 색 값과 이름은 실제 블록 색에 맞춰 바꿀 수 있다.
 */
public enum ColorBlock {
    RED(0xFFE53935, R.string.nfc_color_red, "048BA1A26F5E80"),
    ORANGE(0xFFFB8C00, R.string.nfc_color_orange, "0418727AAC5E80"),
    YELLOW(0xFFFDD835, R.string.nfc_color_yellow, "04C9D5A26F5E80"),
    GREEN(0xFF43A047, R.string.nfc_color_green, "04855D7AAC5E80"),
    BLUE(0xFF1E88E5, R.string.nfc_color_blue, "043D8B7AAC5E81"),
    PURPLE(0xFF8E24AA, R.string.nfc_color_purple, "04A1627AAC5E80"),
    PINK(0xFFEC407A, R.string.nfc_color_pink, "04EA627AAC5E80"),
    BLACK(0xFF212121, R.string.nfc_color_black, "044899EA2F4D81");

    private final int color;
    private final int nameRes;
    private final String tagId;

    ColorBlock(@ColorInt int color, @StringRes int nameRes, String tagId) {
        this.color = color;
        this.nameRes = nameRes;
        this.tagId = tagId;
    }

    /**
     * 찍은 태그가 어떤 색 블록인지 알려준다. 색깔 블록이 아닌 태그면 null.
     *
     * @param tagId NfcReader가 넘겨준 태그 ID (예: "048BA1A26F5E80")
     */
    public static ColorBlock fromTagId(String tagId) {
        for (ColorBlock block : values()) {
            if (block.tagId.equals(tagId)) {
                return block;
            }
        }
        return null;
    }

    /** 화면에 칠할 색. 예: {@code textView.setTextColor(block.getColor())} */
    @ColorInt
    public int getColor() {
        return color;
    }

    /** 화면에 보일 이름. 예: {@code getString(block.getNameRes())} → "빨강" */
    @StringRes
    public int getNameRes() {
        return nameRes;
    }

    /** 이 블록에 붙은 태그 ID. */
    public String getTagId() {
        return tagId;
    }
}
