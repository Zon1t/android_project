package com.example.minigames.core.room;

import android.content.Context;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;

/** 방에서 게임 화면의 창을 참가자에 맞게 고친다. */
public final class RoomDialogs {

    private RoomDialogs() {
    }

    /** 이 폰이 방의 참가자인지. 참가자는 라운드를 끝내거나 취소하지 않는다(진행자가 한다). */
    public static boolean isMember(Context context) {
        return RoomSession.isInRoom(context) && !RoomSession.isHost(context);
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
