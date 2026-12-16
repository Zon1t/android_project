package com.example.minigames.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PlayerRosterTest {

    @Test
    public void add_trimsNameAndGivesIncreasingIds() {
        PlayerRoster roster = new PlayerRoster();
        assertEquals(PlayerRoster.AddResult.OK, roster.add("  예은 "));
        assertEquals(PlayerRoster.AddResult.OK, roster.add("지훈"));
        assertEquals("예은", roster.getPlayers().get(0).getName());
        assertEquals(1, roster.getPlayers().get(0).getId());
        assertEquals(2, roster.getPlayers().get(1).getId());
    }

    @Test
    public void 이름을_바꿔도_번호와_순서는_그대로다() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("예은");
        roster.add("지훈");
        assertEquals(PlayerRoster.AddResult.OK, roster.rename(1, " 예은이 "));
        assertEquals("예은이", roster.getPlayers().get(0).getName());
        assertEquals(1, roster.getPlayers().get(0).getId());
    }

    @Test
    public void 다른_사람과_같은_이름이나_빈_이름으로는_바꿀_수_없다() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("Amy");
        roster.add("지훈");
        assertEquals(PlayerRoster.AddResult.DUPLICATE_NAME, roster.rename(1, "지훈"));
        assertEquals(PlayerRoster.AddResult.EMPTY_NAME, roster.rename(1, " "));
        assertEquals("Amy", roster.findById(1).getName());
        // 자기 이름의 대소문자만 바꾸는 것은 된다.
        assertEquals(PlayerRoster.AddResult.OK, roster.rename(1, "AMY"));
    }

    @Test
    public void 명단이_가득_차도_이름은_바꿀_수_있다() {
        PlayerRoster roster = new PlayerRoster();
        for (int i = 1; i <= PlayerConfig.MAX_PLAYERS; i++) {
            roster.add("p" + i);
        }
        assertEquals(PlayerRoster.AddResult.OK, roster.rename(1, "새 이름"));
    }

    @Test
    public void add_rejectsEmptyName() {
        PlayerRoster roster = new PlayerRoster();
        assertEquals(PlayerRoster.AddResult.EMPTY_NAME, roster.add("   "));
        assertEquals(PlayerRoster.AddResult.EMPTY_NAME, roster.add(null));
        assertEquals(0, roster.size());
    }

    @Test
    public void add_rejectsTooLongName() {
        PlayerRoster roster = new PlayerRoster();
        String longName = "가나다라마바사아자차카"; // 11글자
        assertEquals(PlayerRoster.AddResult.NAME_TOO_LONG, roster.add(longName));
    }

    @Test
    public void add_rejectsTabOrNewline() {
        PlayerRoster roster = new PlayerRoster();
        assertEquals(PlayerRoster.AddResult.INVALID_CHARACTER, roster.add("예\t은"));
        assertEquals(PlayerRoster.AddResult.INVALID_CHARACTER, roster.add("예\n은"));
    }

    @Test
    public void add_rejectsDuplicateIgnoringCase() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("Amy");
        assertEquals(PlayerRoster.AddResult.DUPLICATE_NAME, roster.add(" amy "));
    }

    @Test
    public void add_rejectsWhenFull() {
        PlayerRoster roster = new PlayerRoster();
        for (int i = 0; i < PlayerConfig.MAX_PLAYERS; i++) {
            assertEquals(PlayerRoster.AddResult.OK, roster.add("p" + i));
        }
        assertEquals(PlayerRoster.AddResult.FULL, roster.add("extra"));
        assertEquals(PlayerConfig.MAX_PLAYERS, roster.size());
    }

    @Test
    public void remove_doesNotReuseId() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("A");
        roster.add("B");
        assertTrue(roster.remove(2));
        roster.add("C");
        assertEquals(3, roster.findByName("C").getId());
        assertNull(roster.findById(2));
    }

    @Test
    public void remove_unknownId_returnsFalse() {
        PlayerRoster roster = new PlayerRoster();
        assertFalse(roster.remove(99));
    }

    @Test
    public void clear_restartsIdsFromOne() {
        PlayerRoster roster = new PlayerRoster();
        roster.add("A");
        roster.add("B");
        roster.clear();
        roster.add("C");
        assertEquals(1, roster.findByName("C").getId());
    }
}
