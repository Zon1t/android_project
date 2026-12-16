package com.example.minigames.core.nfc;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 색 블록 등록 내용을 폰에 저장하고 불러온다. 폰마다 한 번 등록하면 앱을 껐다 켜도 남는다.
 *
 * <p>게임에서 쓰는 법:
 * <pre>
 * ColorBlockStore blocks = new ColorBlockStore(this);
 * // 게임 시작 전 (onResume에서 확인하면 등록 화면에서 돌아왔을 때도 다시 확인된다)
 * if (!blocks.isComplete()) {
 *     startActivity(new Intent(this, ColorBlockSetupActivity.class));
 *     return;
 * }
 * // 태그를 찍었을 때
 * ColorBlock block = blocks.find(tagId); // 등록 안 된 태그면 null
 * </pre>
 *
 * <p>find와 isComplete는 부를 때마다 저장된 값을 읽으므로, 등록 화면에서 바꾼 내용이 바로 반영된다.
 */
public class ColorBlockStore {

    private static final String PREFS_NAME = "color_blocks";
    private static final String KEY_MAP = "map";

    private final SharedPreferences prefs;

    public ColorBlockStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 찍은 태그가 어떤 색인지. 등록되지 않은 태그면 null. */
    public ColorBlock find(String tagId) {
        return load().find(tagId);
    }

    /** 8개가 모두 등록됐는지. 아니면 게임 시작 전에 등록 화면을 연다. */
    public boolean isComplete() {
        return load().isComplete();
    }

    /** 등록 표 전체를 불러온다. 등록 화면에서 쓴다. */
    public ColorBlockMap load() {
        return ColorBlockCodec.decode(prefs.getString(KEY_MAP, null));
    }

    /** 등록 표를 저장한다. 등록 화면에서 쓴다. */
    public void save(ColorBlockMap map) {
        prefs.edit().putString(KEY_MAP, ColorBlockCodec.encode(map)).apply();
    }
}
