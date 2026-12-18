package com.example.minigames.core.room;

import java.util.ArrayList;
import java.util.List;

/**
 * 방 참가자 목록을 폰에 저장할 문자열로 바꾸고 되돌린다. 안드로이드에 의존하지 않는다.
 *
 * <p>형식: 한 줄에 한 명, "uid[탭]이름". 이름에는 탭과 줄바꿈이 들어가지 않는다(이름 입력에서 막는다).
 * <pre>
 * Xy12ab	예은
 * Qw34cd	지훈
 * </pre>
 */
final class RoomRosterCodec {

    private RoomRosterCodec() {
    }

    static String encode(List<RoomMember> members) {
        StringBuilder sb = new StringBuilder();
        for (RoomMember m : members) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(m.getUid()).append('\t').append(m.getName());
        }
        return sb.toString();
    }

    /** 비어 있거나 형식이 깨진 줄은 건너뛴다. */
    static List<RoomMember> decode(String saved) {
        List<RoomMember> members = new ArrayList<>();
        if (saved == null || saved.isEmpty()) {
            return members;
        }
        for (String line : saved.split("\n")) {
            String[] parts = line.split("\t", 2);
            if (parts.length == 2 && !parts[0].isEmpty()) {
                members.add(new RoomMember(parts[0], parts[1]));
            }
        }
        return members;
    }
}
