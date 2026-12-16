package com.example.minigames.core.ranking;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;

/** 이미 기록이 있는 사람이 또 하려고 할 때 띄우는 확인 창. 다시 하면 기록이 바뀌기 때문이다. */
public final class ReplayConfirm {

    private ReplayConfirm() {
    }

    /**
     * @param names     이미 기록이 있는 사람 이름. 여러 명이면 쉼표로 잇는다
     * @param onConfirm "다시 하기"를 눌렀을 때 할 일
     */
    public static AlertDialog show(Activity activity, String names, Runnable onConfirm) {
        return new AlertDialog.Builder(activity)
                .setTitle(R.string.ranking_replay_title)
                .setMessage(activity.getString(R.string.ranking_replay_message, names))
                .setPositiveButton(R.string.ranking_replay_ok, (dialog, which) -> onConfirm.run())
                .setNegativeButton(R.string.ranking_replay_cancel, null)
                .show();
    }
}
