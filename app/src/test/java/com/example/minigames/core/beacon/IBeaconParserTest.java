package com.example.minigames.core.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.UUID;

public class IBeaconParserTest {

    private static final UUID ID = UUID.fromString("e2c56db5-dffb-48d2-b060-d0f5a71096e0");

    private static byte[] data(int major, int minor) {
        return ByteBuffer.allocate(23)
                .put((byte) 0x02).put((byte) 0x15)
                .putLong(ID.getMostSignificantBits()).putLong(ID.getLeastSignificantBits())
                .putShort((short) major).putShort((short) minor)
                .put((byte) -59)
                .array();
    }

    @Test
    public void UUID와_major_minor를_읽는다() {
        assertEquals(new BeaconId(ID, 1, 258), IBeaconParser.parse(data(1, 258)));
    }

    @Test
    public void 큰_번호도_음수가_되지_않는다() {
        BeaconId id = IBeaconParser.parse(data(65535, 40000));
        assertEquals(65535, id.getMajor());
        assertEquals(40000, id.getMinor());
    }

    @Test
    public void iBeacon이_아니면_null이다() {
        byte[] otherType = data(1, 1);
        otherType[0] = 0x10;
        assertNull(IBeaconParser.parse(otherType));
        assertNull(IBeaconParser.parse(Arrays.copyOf(data(1, 1), 22)));
        assertNull(IBeaconParser.parse(null));
    }
}
