package com.example.minigames.game.mafia;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class MafiaGameTest {

    /** 1번 마피아, 2번 의사, 3번 경찰, 4번과 5번 시민. */
    private final MafiaGame game = new MafiaGame(
            Arrays.asList("가", "나", "다", "라", "마"),
            Arrays.asList(Role.MAFIA, Role.DOCTOR, Role.POLICE, Role.CITIZEN, Role.CITIZEN));

    private MafiaPlayer player(int number) {
        return game.getPlayers().get(number - 1);
    }

    private void night(int mafia, int doctor, int police) {
        game.choose(player(mafia));
        game.choose(doctor == 0 ? null : player(doctor));
        game.choose(police == 0 ? null : player(police));
    }

    @Test
    public void 마피아가_고른_사람이_아침에_죽는다() {
        night(4, 2, 1);
        assertEquals(MafiaGame.Phase.MORNING, game.getPhase());
        assertEquals(player(4), game.getLastDeath());
        assertFalse(player(4).isAlive());
    }

    @Test
    public void 의사가_같은_사람을_고르면_아무도_죽지_않는다() {
        night(4, 4, 1);
        assertNull(game.getLastDeath());
        assertTrue(player(4).isAlive());
    }

    @Test
    public void 마피아를_처형하면_시민이_이긴다() {
        night(4, 2, 1);
        game.next();
        assertEquals(MafiaGame.Phase.VOTE, game.getPhase());
        game.choose(player(1));
        game.next();
        assertEquals(MafiaGame.Phase.FINISHED, game.getPhase());
        assertEquals(MafiaGame.Winner.CITIZENS, game.getWinner());
    }

    @Test
    public void 마피아와_나머지_수가_같아지면_마피아가_이긴다() {
        night(4, 2, 1);
        game.next();
        game.choose(player(5));
        game.next();
        assertEquals(2, game.getDay());
        assertEquals(MafiaGame.Phase.MAFIA, game.getPhase());
        night(2, 3, 1);
        game.next();
        assertEquals(MafiaGame.Winner.MAFIA, game.getWinner());
        assertEquals(MafiaGame.Phase.FINISHED, game.getPhase());
    }

    @Test
    public void 처형_없이_다음_밤으로_넘어갈_수_있다() {
        night(4, 4, 1);
        game.next();
        game.choose(null);
        assertNull(game.getLastDeath());
        game.next();
        assertEquals(MafiaGame.Phase.MAFIA, game.getPhase());
    }

    @Test
    public void 죽은_의사의_차례에는_행동할_사람이_없다() {
        assertTrue(game.hasLivingActor());
        night(2, 3, 1);
        game.next();
        game.choose(null);
        game.next();
        game.choose(player(4));
        assertEquals(MafiaGame.Phase.DOCTOR, game.getPhase());
        assertFalse(game.hasLivingActor());
        game.choose(null);
        assertTrue(game.hasLivingActor());
    }

    @Test
    public void 고를_수_없는_사람은_대상에서_빠진다() {
        assertFalse(game.getTargets().contains(player(1)));
        assertThrows(IllegalArgumentException.class, () -> game.choose(player(1)));
        game.choose(player(4));
        assertTrue("의사는 자신도 살릴 수 있다", game.getTargets().contains(player(2)));
        game.choose(player(2));
        assertFalse("경찰은 자신을 조사하지 않는다", game.getTargets().contains(player(3)));
    }
}
