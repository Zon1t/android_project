package com.example.minigames.game.shuttlerun;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import com.example.minigames.R;

/**
 * 두 기둥 사이를 오간 길을 꺾은선으로 보여주는 그림. 아래 줄이 출발 기둥, 위 줄이 반대 기둥이다.
 * 찍은 곳은 파란 점, 남은 곳은 빈 점이다. 달리는 위치는 알 수 없어서 다음 구간은 중간까지만 이어 그린다.
 */
public class ShuttleGraphView extends View {

    private static final int GRID_COLOR = 0xFFD9E0FB;
    private static final int CELL_DP = 25;
    /** 기둥 줄과 그림 끝 사이의 간격. 기둥 이름이 들어간다. */
    private static final int POLE_MARGIN_DP = 50;
    private static final int SIDE_DP = 20;
    private static final int DOT_DP = 12;
    /** 다음 기둥으로 가는 구간에서 실선으로 그리는 비율. */
    private static final float RUNNING_PART = 0.57f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float dp;
    private final DashPathEffect dots;
    private final int blue;
    private final int ink;
    private int done = 1;
    private int total = ShuttleRunConfig.TOTAL_TAPS;

    public ShuttleGraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        dots = new DashPathEffect(new float[]{3 * dp, 12 * dp}, 0);
        blue = context.getColor(R.color.app_blue);
        ink = context.getColor(R.color.app_ink);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    /**
     * @param done  지금까지 찍은 횟수 (출발 포함)
     * @param total 찍어야 하는 전체 횟수
     */
    public void setProgress(int done, int total) {
        this.done = done;
        this.total = total;
        invalidate(); // 다시 그리게 한다.
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawGrid(canvas);
        useStroke(ink, 3);
        canvas.drawLine(0, topY(), getWidth(), topY(), paint);
        canvas.drawLine(0, bottomY(), getWidth(), bottomY(), paint);
        drawPath(canvas);
        drawDots(canvas);
        drawNames(canvas);
    }

    private void drawGrid(Canvas canvas) {
        useStroke(GRID_COLOR, 1);
        for (float x = 0; x <= getWidth(); x += CELL_DP * dp) {
            canvas.drawLine(x, 0, x, getHeight(), paint);
        }
        for (float y = 0; y <= getHeight(); y += CELL_DP * dp) {
            canvas.drawLine(0, y, getWidth(), y, paint);
        }
    }

    private void drawPath(Canvas canvas) {
        // 지나온 길과 지금 달리는 구간의 앞부분은 실선
        float nowX = dotX(done - 1);
        float nowY = dotY(done - 1);
        path.reset();
        path.moveTo(dotX(0), dotY(0));
        for (int i = 1; i < done; i++) {
            path.lineTo(dotX(i), dotY(i));
        }
        if (done < total) {
            nowX += (dotX(done) - nowX) * RUNNING_PART;
            nowY += (dotY(done) - nowY) * RUNNING_PART;
            path.lineTo(nowX, nowY);
        }
        useStroke(blue, 9);
        canvas.drawPath(path, paint);

        // 남은 길은 점선
        path.reset();
        path.moveTo(nowX, nowY);
        for (int i = done; i < total; i++) {
            path.lineTo(dotX(i), dotY(i));
        }
        useStroke(blue, 4);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setPathEffect(dots);
        canvas.drawPath(path, paint);
        paint.setPathEffect(null);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawDots(Canvas canvas) {
        for (int i = 0; i < total; i++) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i < done ? blue : Color.WHITE);
            canvas.drawCircle(dotX(i), dotY(i), DOT_DP * dp, paint);
            useStroke(blue, 5);
            canvas.drawCircle(dotX(i), dotY(i), DOT_DP * dp, paint);
        }
    }

    private void drawNames(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setFakeBoldText(true);
        paint.setTextSize(16 * dp);
        paint.setColor(ink);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(getContext().getString(R.string.shuttlerun_pole_other),
                getWidth() - 4 * dp, topY() - 22 * dp, paint);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(getContext().getString(R.string.shuttlerun_pole_start),
                4 * dp, bottomY() + 36 * dp, paint);
    }

    private float topY() {
        return POLE_MARGIN_DP * dp;
    }

    private float bottomY() {
        return getHeight() - POLE_MARGIN_DP * dp;
    }

    private float dotX(int index) {
        float side = SIDE_DP * dp;
        return side + (getWidth() - side * 2) * index / (total - 1);
    }

    // 출발 기둥(아래)과 반대 기둥(위)을 번갈아 찍는다.
    private float dotY(int index) {
        return index % 2 == 0 ? bottomY() : topY();
    }

    private void useStroke(int color, float widthDp) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(widthDp * dp);
    }
}
