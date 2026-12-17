package com.example.minigames.core.ui;

import android.graphics.Color;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;

/**
 * 상태 바와 내비게이션 바의 글자색을 화면 바탕에 맞춘다. setContentView보다 먼저 부른다.
 * 앱이 늘 밝은 화면이라, 휴대폰이 어두운 모드여도 바탕색에 맞는 글자색이 나오게 직접 정한다.
 */
public final class ScreenBars {

    // 안드로이드 8 미만은 내비게이션 바 버튼을 어둡게 바꿀 수 없어 뒤에 깔아 주는 색.
    private static final int OLD_PHONE_SCRIM = 0x80000000;

    private ScreenBars() {
    }

    /** 흰 화면. 시계와 배터리를 검은색으로 보여준다. */
    public static void onWhite(ComponentActivity activity) {
        SystemBarStyle white = SystemBarStyle.light(Color.TRANSPARENT, OLD_PHONE_SCRIM);
        EdgeToEdge.enable(activity, white, white);
    }

    /** 맨 위가 파란 화면. 시계와 배터리를 흰색으로 보여준다. */
    public static void onBlueTop(ComponentActivity activity) {
        EdgeToEdge.enable(activity, SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, OLD_PHONE_SCRIM));
    }
}
