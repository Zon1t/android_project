package com.example.minigames.core.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import com.example.minigames.R;

/** 파란 모눈종이 바탕. 메인 화면과 종합 순위의 윗부분에 쓴다. 안에 글자나 그림을 넣을 수 있다. */
public class GridPanel extends FrameLayout {

    private static final int CELL_DP = 26;

    private final Paint line = new Paint();
    private final float cell;

    public GridPanel(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        cell = CELL_DP * density;
        line.setColor(context.getColor(R.color.app_blue_grid));
        line.setStrokeWidth(density);
        setBackgroundColor(context.getColor(R.color.app_blue)); // 바탕이 있어야 onDraw가 불린다.
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (float x = 0; x <= getWidth(); x += cell) {
            canvas.drawLine(x, 0, x, getHeight(), line);
        }
        for (float y = 0; y <= getHeight(); y += cell) {
            canvas.drawLine(0, y, getWidth(), y, line);
        }
    }
}
