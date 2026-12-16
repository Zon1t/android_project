package com.example.minigames.debug;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.core.nfc.ColorBlock;
import com.google.android.material.button.MaterialButton;

/** 게임 화면 아래에 색깔 블록을 대신할 버튼 8개를 붙인다. debug 빌드에만 들어간다. */
public final class ColorButtons {

    public interface Listener {
        void onBlock(ColorBlock block);
    }

    private ColorButtons() {
    }

    /** setContentView가 끝난 뒤(super.onCreate 다음)에 부른다. */
    public static void attach(Activity activity, Listener listener) {
        GridLayout buttons = new GridLayout(activity);
        buttons.setColumnCount(4);
        for (ColorBlock block : ColorBlock.values()) {
            MaterialButton button = new MaterialButton(activity);
            button.setText(block.getNameRes());
            button.setBackgroundTintList(ColorStateList.valueOf(block.getColor()));
            button.setTextColor(ColorUtils.calculateLuminance(block.getColor()) > 0.4
                    ? Color.BLACK : Color.WHITE);
            button.setOnClickListener(view -> listener.onBlock(block));
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.setMargins(4, 0, 4, 0);
            buttons.addView(button, params);
        }
        ViewCompat.setOnApplyWindowInsetsListener(buttons, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        // 원래 게임 화면을 위에, 버튼을 아래에 놓는다.
        ViewGroup content = activity.findViewById(android.R.id.content);
        View game = content.getChildAt(0);
        content.removeView(game);
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.addView(game, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        column.addView(buttons, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        content.addView(column);
    }
}
