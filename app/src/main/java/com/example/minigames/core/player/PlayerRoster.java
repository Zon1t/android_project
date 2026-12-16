package com.example.minigames.core.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 플레이어 명단. 등록, 삭제, 조회를 한다. 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 * 저장은 {@link PlayerStore}가 한다.
 */
public class PlayerRoster {

    /** 등록이나 이름 수정 결과. 실패하면 이유를 알려준다. 화면은 이 값을 보고 안내 문구를 고른다. */
    public enum AddResult {
        OK,
        EMPTY_NAME,
        NAME_TOO_LONG,
        INVALID_CHARACTER,
        DUPLICATE_NAME,
        FULL
    }

    private final List<Player> players = new ArrayList<>();
    private int nextId = 1;

    /** 이름 앞뒤 공백을 지우고 등록한다. */
    public AddResult add(String rawName) {
        if (players.size() >= PlayerConfig.MAX_PLAYERS) {
            return AddResult.FULL;
        }
        String name = rawName == null ? "" : rawName.trim();
        AddResult result = checkName(name, null);
        if (result == AddResult.OK) {
            players.add(new Player(nextId, name));
            nextId++;
        }
        return result;
    }

    /** 이름을 바꾼다. 번호는 그대로라서 게임 기록도 그대로 이어진다. 명단에 없는 번호면 아무 일도 하지 않는다. */
    public AddResult rename(int id, String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        Player player = findById(id);
        AddResult result = checkName(name, player);
        if (result == AddResult.OK && player != null) {
            players.set(players.indexOf(player), new Player(id, name));
        }
        return result;
    }

    /** 쓸 수 있는 이름인지 확인한다. self는 이름을 바꾸는 사람이고, 자기 이름과 같은 것은 중복이 아니다. */
    private AddResult checkName(String name, Player self) {
        if (name.isEmpty()) {
            return AddResult.EMPTY_NAME;
        }
        if (name.length() > PlayerConfig.MAX_NAME_LENGTH) {
            return AddResult.NAME_TOO_LONG;
        }
        if (hasControlCharacter(name)) {
            return AddResult.INVALID_CHARACTER;
        }
        Player same = findByName(name);
        if (same != null && same != self) {
            return AddResult.DUPLICATE_NAME;
        }
        return AddResult.OK;
    }

    /** 번호로 플레이어를 지운다. 지웠으면 true. 지운 번호는 다시 쓰지 않는다. */
    public boolean remove(int id) {
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).getId() == id) {
                players.remove(i);
                return true;
            }
        }
        return false;
    }

    /** 모두 지운다. 번호는 1부터 다시 시작한다. */
    public void clear() {
        players.clear();
        nextId = 1;
    }

    /** 등록 순서대로 된 명단. 이 목록은 고칠 수 없다. */
    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    public int size() {
        return players.size();
    }

    /** 번호로 찾는다. 없으면 null. */
    public Player findById(int id) {
        for (Player p : players) {
            if (p.getId() == id) {
                return p;
            }
        }
        return null;
    }

    /** 이름으로 찾는다. 대소문자는 구분하지 않는다. 없으면 null. */
    public Player findByName(String name) {
        for (Player p : players) {
            if (p.getName().equalsIgnoreCase(name.trim())) {
                return p;
            }
        }
        return null;
    }

    /** 저장해 둔 명단을 되살릴 때만 쓴다. {@link PlayerStore} 전용. */
    void restore(List<Player> saved, int savedNextId) {
        players.clear();
        players.addAll(saved);
        nextId = savedNextId;
    }

    int getNextId() {
        return nextId;
    }

    // 탭이나 줄바꿈이 들어가면 저장 형식이 깨지므로 막는다.
    private static boolean hasControlCharacter(String name) {
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
