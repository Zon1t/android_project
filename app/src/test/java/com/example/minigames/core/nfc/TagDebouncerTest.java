package com.example.minigames.core.nfc;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TagDebouncerTest {

    private static final long IGNORE_MS = 1500L;

    @Test
    public void firstTag_isAccepted() {
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        assertTrue(debouncer.accept("04A1", 10_000L));
    }

    @Test
    public void sameTagWithinWindow_isIgnored() {
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        debouncer.accept("04A1", 10_000L);
        assertFalse(debouncer.accept("04A1", 10_000L + IGNORE_MS - 1));
    }

    @Test
    public void sameTagAfterWindow_isAccepted() {
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        debouncer.accept("04A1", 10_000L);
        assertTrue(debouncer.accept("04A1", 10_000L + IGNORE_MS));
    }

    @Test
    public void differentTag_isAcceptedImmediately() {
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        debouncer.accept("04A1", 10_000L);
        assertTrue(debouncer.accept("04B2", 10_001L));
    }

    @Test
    public void ignoredRead_doesNotExtendWindow() {
        // 무시된 인식은 기준 시간을 늘리지 않는다. 짧게 여러 번 다시 찍어도 첫 인식 후 1.5초가 지나면 다시 인식된다.
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        debouncer.accept("04A1", 10_000L);
        debouncer.accept("04A1", 11_000L);
        assertTrue(debouncer.accept("04A1", 11_500L));
    }

    @Test
    public void reset_allowsSameTagAgain() {
        TagDebouncer debouncer = new TagDebouncer(IGNORE_MS);
        debouncer.accept("04A1", 10_000L);
        debouncer.reset();
        assertTrue(debouncer.accept("04A1", 10_001L));
    }
}
