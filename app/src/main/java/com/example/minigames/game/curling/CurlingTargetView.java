package com.example.minigames.game.curling;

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
 * 위에서 내려다본 컬링 과녁과 스톤 그림. 점수가 높을수록 스톤을 과녁 한가운데에 가깝게 그린다.
 *
 * <p>점수를 알아보기 쉽게 나타낸 그림일 뿐이다. 비콘 신호로는 방향과 실제 거리를 알 수 없어서
 * 스톤은 늘 오른쪽 아래에 그린다.
 */
public class CurlingTargetView extends View {

    // 높이가 400인 종이에 그린 뒤 화면 크기에 맞춰 늘리거나 줄인다.
    private static final float PAPER_HEIGHT = 400;
    private static final float CENTER_Y = 188;
    private static final float RING_RADIUS = 172;
    /** 0점일 때 한가운데에서 떨어진 거리. 과녁 바로 바깥이다. */
    private static final float ZERO_POINT_DISTANCE = 215;
    // 스톤을 그리는 방향 (오른쪽 아래)
    private static final float DIRECTION_X = 0.65f;
    private static final float DIRECTION_Y = 0.76f;

    private static final int ICE = 0xFFE6F0FA;
    private static final int STONE_EDGE = 0xFF59636E;
    private static final int STONE_TOP = 0xFFA7B1BB;
    private static final int STONE_HANDLE = 0xFFFFC91F;
    private static final int SHADOW = 0x4014161C;
    private static final int CROSS = 0x8C14161C;
    private static final int TRAIL = 0x80FFFFFF;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trail = new Path();
    private final DashPathEffect dots = new DashPathEffect(new float[]{2, 12}, 0);
    private final int blue;
    private final int red;
    private final int ink;
    private double points = 100;

    public CurlingTargetView(Context context, AttributeSet attrs) {
        super(context, attrs);
        blue = context.getColor(R.color.app_blue);
        red = context.getColor(R.color.app_red);
        ink = context.getColor(R.color.app_ink);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
    }

    /** @param points 0~100점 */
    public void setPoints(double points) {
        this.points = points;
        invalidate(); // 다시 그리게 한다.
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // 바깥 레이아웃이 넘친 그림을 잘라 주지 않아서(clipChildren=false) 직접 자른다.
        canvas.clipRect(0, 0, getWidth(), getHeight());
        canvas.drawColor(ICE);
        float scale = getHeight() / PAPER_HEIGHT;
        canvas.scale(scale, scale);
        float width = getWidth() / scale;
        float centerX = width / 2;

        drawCircle(canvas, centerX, CENTER_Y, RING_RADIUS, blue);
        drawCircle(canvas, centerX, CENTER_Y, 116, Color.WHITE);
        drawCircle(canvas, centerX, CENTER_Y, 60, red);
        drawCircle(canvas, centerX, CENTER_Y, 20, Color.WHITE);
        useStroke(CROSS, 2);
        canvas.drawLine(centerX, 0, centerX, PAPER_HEIGHT, stroke);
        canvas.drawLine(0, CENTER_Y, width, CENTER_Y, stroke);
        canvas.drawLine(0, CENTER_Y - RING_RADIUS, width, CENTER_Y - RING_RADIUS, stroke);

        float distance = (float) ((100 - points) / 100) * ZERO_POINT_DISTANCE;
        drawStone(canvas, centerX + distance * DIRECTION_X, CENTER_Y + distance * DIRECTION_Y);
    }

    private void drawStone(Canvas canvas, float x, float y) {
        // 아래쪽에서 휘어 들어온 길
        float down = PAPER_HEIGHT + 16 - y;
        trail.reset();
        trail.moveTo(x + 80, y + down);
        trail.cubicTo(x + 84, y + down * 0.67f, x + 54, y + down * 0.35f, x + 12, y + 10);
        useStroke(TRAIL, 46);
        canvas.drawPath(trail, stroke);
        useStroke(ink, 4);
        stroke.setPathEffect(dots);
        canvas.drawPath(trail, stroke);
        stroke.setPathEffect(null);

        drawCircle(canvas, x + 7, y + 10, 44, SHADOW);
        drawCircle(canvas, x, y, 43, STONE_EDGE);
        drawCircle(canvas, x, y, 36, STONE_TOP);
        drawCircle(canvas, x, y, 27, STONE_HANDLE);
        useStroke(ink, 13);
        canvas.drawLine(x, y + 6, x - 16, y - 28, stroke);
        drawCircle(canvas, x, y + 6, 10, ink);
    }

    private void drawCircle(Canvas canvas, float x, float y, float radius, int color) {
        fill.setColor(color);
        canvas.drawCircle(x, y, radius, fill);
    }

    private void useStroke(int color, float width) {
        stroke.setColor(color);
        stroke.setStrokeWidth(width);
    }
}
