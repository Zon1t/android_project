package com.example.minigames.game.sidestep;

import com.example.minigames.core.nfc.ColorBlock;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 카드 사이드 스텝 기준값 모음. 현장에서 자주 조정한다. */
public final class SideStepConfig {

    /** 게임 목록과 랭킹 저장에 쓰는 이름. */
    public static final String GAME_ID = "sidestep";

    /**
     * 찍어야 할 색의 순서. 공정하도록 모두가 항상 같은 문제를 푼다.
     * 개수(4~8개)나 순서를 바꾸면 이전 기록과 시간을 비교할 수 없으므로 랭킹도 지워야 한다.
     * 같은 색을 연달아 넣지 않는다. 같은 태그를 바로 다시 찍으면 무시되기 때문이다.
     */
    public static final List<ColorBlock> COURSE = Collections.unmodifiableList(Arrays.asList(
            ColorBlock.BLUE, ColorBlock.RED, ColorBlock.PINK,
            ColorBlock.YELLOW, ColorBlock.BLACK, ColorBlock.GREEN));

    /** 블록을 놓는 자리. 왼쪽부터 한 줄로 놓는다. 기록을 비교하려면 항상 같게 놓아야 한다. */
    public static final List<ColorBlock> BLOCK_LAYOUT =
            Collections.unmodifiableList(Arrays.asList(ColorBlock.values()));

    /** 시작을 누른 뒤 출발 자리에 설 때까지 세는 시간(초). */
    public static final int COUNTDOWN_SECONDS = 3;

    /** 시간 표시를 고치는 간격(ms). */
    public static final long TIMER_TICK_MS = 50;

    /** 결과 화면에 보여줄 랭킹 인원. */
    public static final int LEADERBOARD_SIZE = 5;

    private SideStepConfig() {
    }
}
