package com.example.minigames.game.mafia;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 인원에 맞게 역할을 정하고 섞는다. */
final class RoleDealer {

    private RoleDealer() {
    }

    /** 의사와 경찰은 1명씩, 마피아는 인원에 따라 1~2명, 나머지는 시민이다. */
    static List<Role> deal(int playerCount, Random random) {
        if (playerCount < MafiaConfig.MIN_PLAYERS) {
            throw new IllegalArgumentException("참가자가 부족하다: " + playerCount);
        }
        List<Role> roles = new ArrayList<>();
        roles.add(Role.MAFIA);
        if (playerCount >= MafiaConfig.TWO_MAFIA_PLAYERS) {
            roles.add(Role.MAFIA);
        }
        roles.add(Role.DOCTOR);
        roles.add(Role.POLICE);
        while (roles.size() < playerCount) {
            roles.add(Role.CITIZEN);
        }
        Collections.shuffle(roles, random);
        return roles;
    }
}
