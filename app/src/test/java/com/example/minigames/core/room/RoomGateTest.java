package com.example.minigames.core.room;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RoomGateTest {

    @Test
    public void 진행자는_어느_게임이든_들어간다() {
        assertEquals(RoomGate.Result.PLAY, RoomGate.check(true, null, "shuttlerun", false));
        assertEquals(RoomGate.Result.PLAY, RoomGate.check(true, "colormatch", "curling", true));
    }

    @Test
    public void 참가자는_진행자가_연_게임에만_들어간다() {
        assertEquals(RoomGate.Result.PLAY, RoomGate.check(false, "shuttlerun", "shuttlerun", false));
        assertEquals(RoomGate.Result.NOT_OPEN, RoomGate.check(false, "colormatch", "shuttlerun", false));
        assertEquals(RoomGate.Result.NOT_OPEN, RoomGate.check(false, null, "shuttlerun", false));
    }

    @Test
    public void 진행자_폰으로만_하는_게임은_열려_있어도_참가자는_못_한다() {
        assertEquals(RoomGate.Result.HOST_ONLY, RoomGate.check(false, "curling", "curling", true));
    }

    @Test
    public void 같은_라운드에서_다시_하면_같은_문서를_덮어쓴다() {
        assertEquals(RoomRecord.docId(1700L, "uidA"), RoomRecord.docId(1700L, "uidA"));
        assertEquals("1700_uidA", RoomRecord.docId(1700L, "uidA"));
    }
}
