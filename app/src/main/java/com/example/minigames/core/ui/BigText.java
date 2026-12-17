package com.example.minigames.core.ui;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;

import androidx.annotation.ColorInt;

/** 크게 보여주는 숫자에서 단위처럼 덜 중요한 글자만 작게 만든다. */
public final class BigText {

    private static final float UNIT_SIZE = 0.29f;
    private static final float TOTAL_SIZE = 0.52f;

    private BigText() {
    }

    /** 마지막 한 글자(단위)를 작게 한다. 예: "8.42초"에서 "초" */
    public static CharSequence smallUnit(String text) {
        return smallUnit(text, UNIT_SIZE);
    }

    /** @param unitSize 숫자를 1로 볼 때 단위의 크기 */
    public static CharSequence smallUnit(String text, float unitSize) {
        SpannableString result = new SpannableString(text);
        result.setSpan(new RelativeSizeSpan(unitSize), text.length() - 1, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }

    /** "12 / 19"에서 빗금부터 뒤를 작게 하고 다른 색으로 칠한다. */
    public static CharSequence smallTotal(String text, @ColorInt int totalColor) {
        int slash = text.indexOf('/');
        SpannableString result = new SpannableString(text);
        result.setSpan(new RelativeSizeSpan(TOTAL_SIZE), slash, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        result.setSpan(new ForegroundColorSpan(totalColor), slash, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }
}
