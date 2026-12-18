package com.example.minigames.core.room;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RoomNoticeTest {

    @Test
    public void 아직_안_했으면_안_했다는_알림() {
        assertEquals(RoomNotice.Kind.NOT_PLAYED, RoomNotice.decide(false, false, false, 1, 3));
        assertEquals(RoomNotice.Kind.NOT_PLAYED, RoomNotice.decide(true, false, false, 1, 3));
    }

    @Test
    public void 했으면_진행_중_알림() {
        assertEquals(RoomNotice.Kind.IN_PROGRESS, RoomNotice.decide(false, false, true, 1, 3));
        assertEquals(RoomNotice.Kind.IN_PROGRESS, RoomNotice.decide(true, false, true, 2, 3));
    }

    @Test
    public void 컬링은_했는지와_상관없이_진행_중() {
        assertEquals(RoomNotice.Kind.IN_PROGRESS, RoomNotice.decide(false, true, false, 0, 3));
        assertEquals(RoomNotice.Kind.IN_PROGRESS, RoomNotice.decide(true, true, false, 1, 3));
    }

    @Test
    public void 진행자는_모두_끝났으면_완료_알림() {
        assertEquals(RoomNotice.Kind.ALL_DONE, RoomNotice.decide(true, false, true, 3, 3));
        assertEquals(RoomNotice.Kind.ALL_DONE, RoomNotice.decide(true, true, true, 3, 3));
        // 참가자에게는 완료 알림을 띄우지 않는다.
        assertEquals(RoomNotice.Kind.IN_PROGRESS, RoomNotice.decide(false, false, true, 3, 3));
    }
}
