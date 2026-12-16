package com.example.minigames.core.nfc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** 색을 바꿀 때 실수를 잡는다. */
public class ColorBlockTest {

    @Test
    public void thereAreEightBlocks() {
        assertEquals(8, ColorBlock.values().length);
    }

    @Test
    public void colorsAreAllDifferent() {
        Set<Integer> colors = new HashSet<>();
        for (ColorBlock block : ColorBlock.values()) {
            assertTrue("같은 색이 두 번 있음: " + block, colors.add(block.getColor()));
        }
    }

    @Test
    public void namesAreAllDifferent() {
        Set<Integer> names = new HashSet<>();
        for (ColorBlock block : ColorBlock.values()) {
            assertTrue("같은 이름이 두 번 있음: " + block, names.add(block.getNameRes()));
        }
    }

    @Test
    public void tagIdsAreAllDifferentAndLookLikeTagIds() {
        Set<String> ids = new HashSet<>();
        for (ColorBlock block : ColorBlock.values()) {
            String id = block.getTagId();
            assertTrue("태그 ID 형식이 이상함: " + block + " " + id, id.matches("[0-9A-F]{8,20}"));
            assertTrue("같은 태그가 두 번 있음: " + block, ids.add(id));
        }
    }

    @Test
    public void fromTagId_findsEachBlock() {
        for (ColorBlock block : ColorBlock.values()) {
            assertEquals(block, ColorBlock.fromTagId(block.getTagId()));
        }
    }

    @Test
    public void fromTagId_unknownTag_isNull() {
        assertNull(ColorBlock.fromTagId("04FFFFFFFFFFFF"));
        assertNull(ColorBlock.fromTagId(""));
    }
}
