package com.example.minigames.core.nfc;

import java.util.EnumMap;
import java.util.Map;

/**
 * 어떤 태그가 어떤 색 블록인지 기억하는 표. 안드로이드에 의존하지 않아 단위 테스트로 확인한다.
 * 저장은 {@link ColorBlockStore}가 한다.
 */
public class ColorBlockMap {

    /** 등록 결과. */
    public enum AssignResult {
        /** 등록했다. 이 색에 다른 태그가 있었으면 새 태그로 바꿨다. */
        OK,
        /** 이미 이 색으로 등록된 태그다. 바뀐 것 없음. */
        ALREADY_THIS_BLOCK,
        /** 다른 색으로 이미 등록된 태그다. 등록하지 않았다. */
        USED_BY_OTHER
    }

    private final Map<ColorBlock, String> tags = new EnumMap<>(ColorBlock.class);

    /** 이 색에 태그를 등록한다. 한 태그는 한 색에만 쓸 수 있다. */
    public AssignResult assign(ColorBlock block, String tagId) {
        ColorBlock owner = find(tagId);
        if (owner == block) {
            return AssignResult.ALREADY_THIS_BLOCK;
        }
        if (owner != null) {
            return AssignResult.USED_BY_OTHER;
        }
        tags.put(block, tagId);
        return AssignResult.OK;
    }

    /** 이 태그가 어떤 색인지. 등록되지 않은 태그면 null. */
    public ColorBlock find(String tagId) {
        for (Map.Entry<ColorBlock, String> e : tags.entrySet()) {
            if (e.getValue().equals(tagId)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** 이 색에 등록된 태그 ID. 없으면 null. */
    public String getTagId(ColorBlock block) {
        return tags.get(block);
    }

    public boolean isRegistered(ColorBlock block) {
        return tags.containsKey(block);
    }

    public int registeredCount() {
        return tags.size();
    }

    /** 8개가 모두 등록됐는지. */
    public boolean isComplete() {
        return tags.size() == ColorBlock.values().length;
    }

    /** 아직 등록하지 않은 첫 번째 색. 모두 등록했으면 null. */
    public ColorBlock firstMissing() {
        for (ColorBlock block : ColorBlock.values()) {
            if (!tags.containsKey(block)) {
                return block;
            }
        }
        return null;
    }

    public void clear() {
        tags.clear();
    }

    /** 저장된 내용을 되살릴 때만 쓴다. {@link ColorBlockCodec} 전용. 검사 없이 넣는다. */
    void put(ColorBlock block, String tagId) {
        tags.put(block, tagId);
    }
}
