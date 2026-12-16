package com.example.minigames.core.nfc;

import static org.junit.Assert.assertEquals;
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
}
