package com.example.minigames.core.beacon;

import java.nio.ByteBuffer;
import java.util.UUID;

/**
 * BLE 광고의 제조사 데이터에서 iBeacon 식별값을 꺼낸다.
 *
 * <pre>
 * 위치   0     1     2~17   18~19   20~21   22
 * 내용   0x02  0x15  UUID   major   minor   txPower
 * </pre>
 */
final class IBeaconParser {

    /** iBeacon 광고에 쓰이는 Apple 회사 번호. */
    static final int APPLE_COMPANY_ID = 0x004C;

    static final byte TYPE = 0x02;
    static final byte LENGTH = 0x15;

    private static final int DATA_SIZE = 23;

    private IBeaconParser() {
    }

    /** iBeacon 형식이 아니면 null을 돌려준다. */
    static BeaconId parse(byte[] data) {
        if (data == null || data.length < DATA_SIZE || data[0] != TYPE || data[1] != LENGTH) {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.wrap(data, 2, DATA_SIZE - 2);
        UUID uuid = new UUID(buffer.getLong(), buffer.getLong());
        int major = buffer.getShort() & 0xFFFF;
        int minor = buffer.getShort() & 0xFFFF;
        return new BeaconId(uuid, major, minor);
    }
}
