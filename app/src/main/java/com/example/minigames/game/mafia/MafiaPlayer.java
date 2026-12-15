package com.example.minigames.game.mafia;

/** 게임에 참가한 한 사람. 번호는 1부터 시작하고 게임이 끝날 때까지 바뀌지 않는다. */
final class MafiaPlayer {

    private final int number;
    private final String name;
    private final Role role;
    private boolean alive = true;

    MafiaPlayer(int number, String name, Role role) {
        this.number = number;
        this.name = name;
        this.role = role;
    }

    int getNumber() {
        return number;
    }

    String getName() {
        return name;
    }

    Role getRole() {
        return role;
    }

    boolean isAlive() {
        return alive;
    }

    void die() {
        alive = false;
    }
}
