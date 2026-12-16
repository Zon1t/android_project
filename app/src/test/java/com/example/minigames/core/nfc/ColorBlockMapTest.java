package com.example.minigames.core.nfc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ColorBlockMapTest {

    @Test
    public void assign_thenFind() {
        ColorBlockMap map = new ColorBlockMap();
        assertEquals(ColorBlockMap.AssignResult.OK, map.assign(ColorBlock.RED, "04AA"));
        assertEquals(ColorBlock.RED, map.find("04AA"));
        assertNull(map.find("04BB"));
    }

    @Test
    public void sameTagForAnotherColor_isRejected() {
        ColorBlockMap map = new ColorBlockMap();
        map.assign(ColorBlock.RED, "04AA");
        assertEquals(ColorBlockMap.AssignResult.USED_BY_OTHER, map.assign(ColorBlock.BLUE, "04AA"));
        assertFalse(map.isRegistered(ColorBlock.BLUE));
    }

    @Test
    public void sameTagSameColor_isAlready() {
        ColorBlockMap map = new ColorBlockMap();
        map.assign(ColorBlock.RED, "04AA");
        assertEquals(ColorBlockMap.AssignResult.ALREADY_THIS_BLOCK, map.assign(ColorBlock.RED, "04AA"));
    }

    @Test
    public void reassign_replacesOldTag() {
        ColorBlockMap map = new ColorBlockMap();
        map.assign(ColorBlock.RED, "04AA");
        assertEquals(ColorBlockMap.AssignResult.OK, map.assign(ColorBlock.RED, "04CC"));
        assertNull(map.find("04AA"));
        assertEquals(ColorBlock.RED, map.find("04CC"));
        assertEquals(1, map.registeredCount());
    }

    @Test
    public void complete_afterAllEight() {
        ColorBlockMap map = new ColorBlockMap();
        int i = 0;
        for (ColorBlock block : ColorBlock.values()) {
            assertFalse(map.isComplete());
            assertEquals(block, map.firstMissing());
            map.assign(block, "TAG" + i++);
        }
        assertTrue(map.isComplete());
        assertNull(map.firstMissing());
    }

    @Test
    public void clear_removesAll() {
        ColorBlockMap map = new ColorBlockMap();
        map.assign(ColorBlock.RED, "04AA");
        map.clear();
        assertEquals(0, map.registeredCount());
        assertNull(map.find("04AA"));
    }
}
