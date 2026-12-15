package com.example.minigames.game.mafia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class RoleDealerTest {

    private static void assertRoles(int players, int mafia, int citizens) {
        List<Role> roles = RoleDealer.deal(players, new Random(1));
        assertEquals(players, roles.size());
        assertEquals(mafia, Collections.frequency(roles, Role.MAFIA));
        assertEquals(1, Collections.frequency(roles, Role.DOCTOR));
        assertEquals(1, Collections.frequency(roles, Role.POLICE));
        assertEquals(citizens, Collections.frequency(roles, Role.CITIZEN));
    }

    @Test
    public void 인원에_맞게_역할을_나눈다() {
        assertRoles(4, 1, 1);
        assertRoles(5, 1, 2);
        assertRoles(6, 2, 2);
        assertRoles(8, 2, 4);
    }

    @Test
    public void 세_명으로는_시작할_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> RoleDealer.deal(3, new Random()));
    }
}
