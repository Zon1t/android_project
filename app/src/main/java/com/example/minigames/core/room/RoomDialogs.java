package com.example.minigames.core.room;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

/** 방에서 게임 화면의 창과 버튼을 여러 폰 방식에 맞게 고친다. */
public final class RoomDialogs {

    private RoomDialogs() {
    }

    /**
     * 도전할 사람을 고르지 못하게 한다. 방에서는 각자 자기 폰으로 하므로 목록에 자기 이름 하나만 있고 바꿀 수 없다.
     * 진행자 폰 하나로 하는 컬링은 부르지 않는다. 목록을 채운({@code setAdapter}) 다음에 부른다.
     */
    public static void lockPlayerChoice(Context context, Spinner playerSpinner) {
        if (RoomSession.isInRoom(context)) {
            playerSpinner.setEnabled(false);
            playerSpinner.setBackground(null); // 펼치는 화살표와 테두리를 빼서 고를 수 없다는 것이 보이게 한다.
        }
    }

    /**
     * 게임 도중 그만두기 창에서 "라운드 취소" 버튼을 숨긴다. 방에서는 진행자도 참가자도 라운드를 취소하지 않는다.
     * 여러 사람의 기록이 한 번에 사라지기 때문이다. 창을 띄운({@code show()}) 다음에 부른다.
     */
    public static void hideRoundCancel(Context context, AlertDialog quitDialog) {
        if (!RoomSession.isInRoom(context)) {
            return;
        }
        Button cancelRound = quitDialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        if (cancelRound != null) {
            cancelRound.setVisibility(View.GONE);
        }
    }
}
