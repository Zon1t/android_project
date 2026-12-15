package com.example.minigames.core.beacon;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** iBeacon 광고에 담긴 번호. 비콘끼리 같을 수 있으므로 구분에는 MAC 주소를 쓴다. */
public final class BeaconId {

    private final UUID uuid;
    private final int major;
    private final int minor;

    public BeaconId(UUID uuid, int major, int minor) {
        this.uuid = Objects.requireNonNull(uuid);
        this.major = major;
        this.minor = minor;
    }

    public UUID getUuid() {
        return uuid;
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BeaconId)) {
            return false;
        }
        BeaconId other = (BeaconId) o;
        return major == other.major && minor == other.minor && uuid.equals(other.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uuid, major, minor);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s/%d/%d", uuid, major, minor);
    }
}
