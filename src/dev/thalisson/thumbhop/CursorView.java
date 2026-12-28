package dev.thalisson.thumbhop;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

class CursorView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private float x, y;
    private boolean pressed;

    CursorView(Context context) {
        super(context);
        float unit = getResources().getDisplayMetrics().density * 1.2f;
        float[][] points = {{0, 0}, {0, 20}, {5, 15.5f}, {8.5f, 23}, {12, 21.5f}, {8.5f, 14}, {15, 14}};
        arrow.moveTo(0, 0);
        for (float[] point : points) arrow.lineTo(point[0] * unit, point[1] * unit);
        arrow.close();
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(unit * 1.5f);
        outline.setStrokeJoin(Paint.Join.ROUND);
        outline.setColor(Color.BLACK);
    }

    void show(float newX, float newY, boolean newPressed) {
        if (x == newX && y == newY && pressed == newPressed) return;
        x = newX;
        y = newY;
        pressed = newPressed;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.translate(x, y);
        fill.setColor(pressed ? 0xFF4FC9BF : Color.WHITE);
        canvas.drawPath(arrow, fill);
        canvas.drawPath(arrow, outline);
    }
}
