package com.example.minigames.game.sidestep;

import android.os.Bundle;

import com.example.minigames.debug.ColorButtons;

/** 태그 없이 버튼으로 해 보는 카드 사이드 스텝. 화면과 판정은 실제 게임과 같다. debug 빌드에만 들어간다. */
public class SideStepButtonActivity extends SideStepActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ColorButtons.attach(this, this::onBlock);
    }

    @Override
    boolean needsNfc() {
        return false;
    }

    @Override
    String rankingId() {
        return super.rankingId() + "test";
    }
}
