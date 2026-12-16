package com.example.minigames.core.nfc;

/**
 * 색 블록 표를 저장용 문자열로 바꾸고 되돌린다. 안드로이드에 의존하지 않는다.
 *
 * <p>형식: 한 줄에 하나, "색이름[탭]태그ID". 예: "RED	04A1B2C3"
 */
final class ColorBlockCodec {

    private ColorBlockCodec() {
    }

    static String encode(ColorBlockMap map) {
        StringBuilder sb = new StringBuilder();
        for (ColorBlock block : ColorBlock.values()) {
            String tagId = map.getTagId(block);
            if (tagId == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(block.name()).append('\t').append(tagId);
        }
        return sb.toString();
    }

    /**
     * 저장된 문자열로 표를 만든다. 알 수 없는 색 이름이나 깨진 줄, 다른 색과 겹치는 태그는 건너뛴다.
     * 그 색만 다시 등록하면 되도록 나머지는 살린다.
     */
    static ColorBlockMap decode(String saved) {
        ColorBlockMap map = new ColorBlockMap();
        if (saved == null || saved.isEmpty()) {
            return map;
        }
        for (String line : saved.split("\n")) {
            String[] parts = line.split("\t", 2);
            if (parts.length != 2 || parts[1].isEmpty()) {
                continue;
            }
            ColorBlock block;
            try {
                block = ColorBlock.valueOf(parts[0]);
            } catch (IllegalArgumentException e) {
                continue; // 색 이름이 바뀌었다. 그 색만 다시 등록하면 된다.
            }
            if (map.find(parts[1]) == null) {
                map.put(block, parts[1]);
            }
        }
        return map;
    }
}
