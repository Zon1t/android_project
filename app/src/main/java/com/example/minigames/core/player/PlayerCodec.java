package com.example.minigames.core.player;

import java.util.ArrayList;
import java.util.List;

/**
 * 명단을 저장용 문자열로 바꾸고 되돌린다. 안드로이드에 의존하지 않는다.
 *
 * <p>형식: 첫 줄은 다음 번호, 그다음 줄부터 "번호[탭]이름".
 * <pre>
 * 4
 * 1	예은
 * 3	지훈
 * </pre>
 */
final class PlayerCodec {

    private PlayerCodec() {
    }

    static String encode(PlayerRoster roster) {
        StringBuilder sb = new StringBuilder();
        sb.append(roster.getNextId());
        for (Player p : roster.getPlayers()) {
            sb.append('\n').append(p.getId()).append('\t').append(p.getName());
        }
        return sb.toString();
    }

    /** 저장된 문자열로 명단을 만든다. 비어 있거나 형식이 깨졌으면 빈 명단을 돌려준다. */
    static PlayerRoster decode(String saved) {
        PlayerRoster roster = new PlayerRoster();
        if (saved == null || saved.isEmpty()) {
            return roster;
        }
        try {
            String[] lines = saved.split("\n");
            int nextId = Integer.parseInt(lines[0]);
            List<Player> players = new ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                String[] parts = lines[i].split("\t", 2);
                players.add(new Player(Integer.parseInt(parts[0]), parts[1]));
            }
            roster.restore(players, nextId);
        } catch (RuntimeException e) {
            // 숫자가 아니거나 탭이 없는 등 형식이 깨졌다. 앱이 죽지 않도록 빈 명단으로 시작한다.
            roster.clear();
        }
        return roster;
    }
}
