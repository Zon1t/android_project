package com.example.minigames.core.nfc;

import androidx.annotation.ColorInt;
import androidx.annotation.StringRes;

import com.example.minigames.R;

/**
 * 색깔 블록 8개. 색깔 맞추기, 카드 사이드 스텝, 색깔 순서 기억하기가 함께 쓴다.
 *
 * <p>블록마다 NFC 태그가 하나씩 붙어 있다. 어떤 태그가 어떤 색인지는 폰마다 한 번 등록해서 저장한다
 * (ColorBlockStore, 다음 PR).
 *
 * <p>색은 초안이다. 실제로 산 블록 색에 맞춰 color 값과 이름만 바꾼다.
 * 순서(ordinal)와 이름(name())은 저장에 쓰이므로, 한 번 등록을 시작한 뒤에는 상수 이름을 바꾸지 않는다.
 */
public enum ColorBlock {
    RED(0xFFE53935, R.string.nfc_color_red),
    ORANGE(0xFFFB8C00, R.string.nfc_color_orange),
    YELLOW(0xFFFDD835, R.string.nfc_color_yellow),
    GREEN(0xFF43A047, R.string.nfc_color_green),
    BLUE(0xFF1E88E5, R.string.nfc_color_blue),
    PURPLE(0xFF8E24AA, R.string.nfc_color_purple),
    PINK(0xFFEC407A, R.string.nfc_color_pink),
    BLACK(0xFF212121, R.string.nfc_color_black);

    private final int color;
    private final int nameRes;

    ColorBlock(@ColorInt int color, @StringRes int nameRes) {
        this.color = color;
        this.nameRes = nameRes;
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
}
