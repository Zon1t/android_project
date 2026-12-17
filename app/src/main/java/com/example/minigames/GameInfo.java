package com.example.minigames;

import android.app.Activity;

import androidx.annotation.StringRes;

import com.example.minigames.core.ranking.ScoreOrder;

/** 메인 화면에 보일 게임 하나의 정보. {@link GameCatalog}에 한 줄로 등록한다. */
public final class GameInfo {

    private final String id;
    private final int titleRes;
    private final int abilityRes;
    private final Class<? extends Activity> activity;
    private final ScoreOrder scoreOrder;

    /**
     * @param id         게임 패키지 이름 (curling, shuttlerun ...). 랭킹 저장에도 이 값을 쓴다.
     * @param titleRes   메인 화면에 보일 게임 이름 (strings_게임.xml에 둔다)
     * @param abilityRes 이 게임이 재는 능력 (예: 스피드). 메인 화면에서 게임 이름 오른쪽에 보인다
     * @param activity   게임 첫 화면
     * @param scoreOrder 기록이 작을수록 좋은지, 클수록 좋은지
     */
    public GameInfo(String id, @StringRes int titleRes, @StringRes int abilityRes,
                    Class<? extends Activity> activity, ScoreOrder scoreOrder) {
        this.id = id;
        this.titleRes = titleRes;
        this.abilityRes = abilityRes;
        this.activity = activity;
        this.scoreOrder = scoreOrder;
    }

    public String getId() {
        return id;
    }

    @StringRes
    public int getTitleRes() {
        return titleRes;
    }

    @StringRes
    public int getAbilityRes() {
        return abilityRes;
    }

    public Class<? extends Activity> getActivity() {
        return activity;
    }

    public ScoreOrder getScoreOrder() {
        return scoreOrder;
    }
}
