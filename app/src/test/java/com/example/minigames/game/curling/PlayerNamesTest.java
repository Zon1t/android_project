package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class PlayerNamesTest {

    private final PlayerNames names = new PlayerNames();

    @Test
    public void 앞뒤_공백을_지우고_순서대로_등록한다() {
        names.add(" 나 ");
        assertFalse(names.canStart());
        names.add("가");
        assertTrue(names.canStart());
        assertEquals(Arrays.asList("나", "가"), names.asList());
    }

    @Test
    public void 빈_이름과_같은_이름은_등록하지_않는다() {
        names.add("가");
        assertEquals(PlayerNames.AddResult.EMPTY, names.add("  "));
        assertEquals(PlayerNames.AddResult.DUPLICATE, names.add("가 "));
        assertEquals(1, names.asList().size());
    }

    @Test
    public void 최대_인원을_넘길_수_없다() {
        for (int i = 0; i < CurlingConfig.MAX_PLAYERS; i++) {
            assertEquals(PlayerNames.AddResult.ADDED, names.add("선수" + i));
        }
        assertEquals(PlayerNames.AddResult.FULL, names.add("한 명 더"));
    }
}
