package com.example.minigames.game.curling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 게임 전에 등록하는 참가자 이름 목록. 등록한 순서가 던지는 순서다. */
final class PlayerNames {

    enum AddResult { ADDED, EMPTY, DUPLICATE, FULL }

    private final List<String> names = new ArrayList<>();

    AddResult add(String input) {
        String name = input.trim();
        if (name.isEmpty()) {
            return AddResult.EMPTY;
        }
        if (names.contains(name)) {
            return AddResult.DUPLICATE;
        }
        if (names.size() >= CurlingConfig.MAX_PLAYERS) {
            return AddResult.FULL;
        }
        names.add(name);
        return AddResult.ADDED;
    }

    void remove(String name) {
        names.remove(name);
    }

    boolean canStart() {
        return names.size() >= CurlingConfig.MIN_PLAYERS;
    }

    List<String> asList() {
        return Collections.unmodifiableList(names);
    }
}
