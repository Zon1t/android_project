package com.example.minigames.core.nfc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ColorBlockCodecTest {

    @Test
    public void encodeThenDecode_keepsAll() {
        ColorBlockMap map = new ColorBlockMap();
        int i = 0;
        for (ColorBlock block : ColorBlock.values()) {
            map.assign(block, "04A" + i++);
        }
        ColorBlockMap restored = ColorBlockCodec.decode(ColorBlockCodec.encode(map));
        assertTrue(restored.isComplete());
        for (ColorBlock block : ColorBlock.values()) {
            assertEquals(map.getTagId(block), restored.getTagId(block));
        }
    }

    @Test
    public void decode_emptyOrNull_isEmpty() {
        assertEquals(0, ColorBlockCodec.decode(null).registeredCount());
        assertEquals(0, ColorBlockCodec.decode("").registeredCount());
    }

    @Test
    public void decode_skipsBrokenAndUnknownLines_keepsRest() {
        String saved = "RED\t04AA\nGOLD\t04BB\nbroken\nBLUE\t04CC";
        ColorBlockMap map = ColorBlockCodec.decode(saved);
        assertEquals(2, map.registeredCount());
        assertEquals(ColorBlock.RED, map.find("04AA"));
        assertEquals(ColorBlock.BLUE, map.find("04CC"));
        assertNull(map.find("04BB"));
    }

    @Test
    public void decode_duplicateTag_keepsFirstOnly() {
        ColorBlockMap map = ColorBlockCodec.decode("RED\t04AA\nBLUE\t04AA");
        assertEquals(ColorBlock.RED, map.find("04AA"));
        assertEquals(1, map.registeredCount());
    }
}
