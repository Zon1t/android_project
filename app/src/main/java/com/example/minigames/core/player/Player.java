package com.example.minigames.core.player;

/** 등록된 플레이어 한 명. 만든 뒤에는 바뀌지 않는다. */
public final class Player {

    private final int id;
    private final String name;

    public Player(int id, String name) {
        this.id = id;
        this.name = name;
    }

    /** 플레이어를 구분하는 번호. 이름이 같아 보여도 번호로 구분한다. 랭킹 기록도 이 번호로 저장한다. */
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Player)) {
            return false;
        }
        Player other = (Player) o;
        return id == other.id && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return 31 * id + name.hashCode();
    }

    @Override
    public String toString() {
        return id + ":" + name;
    }
}
