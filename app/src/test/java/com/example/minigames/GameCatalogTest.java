package com.example.minigames;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** 게임을 등록할 때 실수를 잡는다. */
public class GameCatalogTest {

    @Test
    public void gameIds_areUnique() {
        Set<String> ids = new HashSet<>();
        for (GameInfo game : GameCatalog.GAMES) {
            assertTrue("id 중복: " + game.getId(), ids.add(game.getId()));
        }
    }

    @Test
    public void gameIds_areLowercasePackageNames() {
        // 랭킹 저장 키로도 쓰므로 패키지 이름처럼 소문자와 숫자만 쓴다.
        for (GameInfo game : GameCatalog.GAMES) {
            assertTrue("id 형식: " + game.getId(), game.getId().matches("[a-z][a-z0-9]*"));
        }
    }

    @Test
    public void find_unknownId_returnsNull() {
        assertNull(GameCatalog.find("no_such_game"));
    }
}
