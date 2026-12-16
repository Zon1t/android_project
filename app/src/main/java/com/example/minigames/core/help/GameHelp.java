package com.example.minigames.core.help;

import android.app.Activity;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;

/** 게임 준비 화면의 ? 버튼을 눌렀을 때 뜨는 "게임 방법" 창. 모든 게임이 같은 모양으로 쓴다. */
public final class GameHelp {

    private GameHelp() {
    }

    /**
     * @param titleRes 게임 이름
     * @param message  진행 방식 설명. 횟수나 시간은 게임의 Config 값을 넣어 만든다
     * @return 띄운 창. 창이 떠 있는지 확인할 필요가 없으면 무시해도 된다
     */
    public static AlertDialog show(Activity activity, @StringRes int titleRes, String message) {
        return new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.help_title, activity.getString(titleRes)))
                .setMessage(message)
                .setPositiveButton(R.string.help_close, null)
                .show();
    }
}
