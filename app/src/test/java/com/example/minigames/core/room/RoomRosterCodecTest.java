package com.example.minigames.core.room;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class RoomRosterCodecTest {

    @Test
    public void 저장했다가_되돌리면_순서와_이름이_같다() {
        List<RoomMember> members = Arrays.asList(
                new RoomMember("uidA", "예은"), new RoomMember("uidB", "지훈 2"));

        List<RoomMember> restored = RoomRosterCodec.decode(RoomRosterCodec.encode(members));

        assertEquals(2, restored.size());
        assertEquals("uidA", restored.get(0).getUid());
        assertEquals("예은", restored.get(0).getName());
        assertEquals("uidB", restored.get(1).getUid());
        assertEquals("지훈 2", restored.get(1).getName());
    }

    @Test
    public void 비었거나_깨진_값은_빈_목록이나_건너뛰기() {
        assertTrue(RoomRosterCodec.decode(null).isEmpty());
        assertTrue(RoomRosterCodec.decode("").isEmpty());
        List<RoomMember> restored = RoomRosterCodec.decode("탭없음\nuidA\t예은");
        assertEquals(1, restored.size());
        assertEquals("uidA", restored.get(0).getUid());
    }
}
