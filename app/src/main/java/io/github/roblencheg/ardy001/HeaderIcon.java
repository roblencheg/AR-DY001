package io.github.roblencheg.ardy001;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class HeaderIcon extends View {
    enum Kind { WIFI, BLUETOOTH, SETTINGS, PLAY }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Kind kind;
    private boolean active;

    HeaderIcon(Context context, Kind kind) {
        super(context);
        this.kind = kind;
        this.active = kind == Kind.SETTINGS;
    }

    void setActive(boolean active, String description) {
        if (description != null && !description.contentEquals(
                getContentDescription() == null ? "" : getContentDescription())) {
            setContentDescription(description);
        }
        if (this.active != active) {
            this.active = active;
            invalidate();
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float desired = kind == Kind.PLAY ? 107 : 22;
        float size = Math.min(Math.min(getWidth(), getHeight()),
                desired * getResources().getDisplayMetrics().density);
        canvas.save();
        canvas.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
        canvas.scale(size / 24f, size / 24f);
        paint.setColor(active || isFocused() ? 0xffedf1f7 : 0xff687281);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.7f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        switch (kind) {
            case WIFI:
                wifi(canvas);
                break;
            case BLUETOOTH:
                bluetooth(canvas);
                break;
            case SETTINGS:
                settings(canvas);
                break;
            case PLAY:
                play(canvas);
                break;
        }
        canvas.restore();
    }

    private void wifi(Canvas canvas) {
        path.reset();
        path.moveTo(2.5f, 9.5f);
        path.quadTo(12, 1, 21.5f, 9.5f);
        path.moveTo(6, 13);
        path.quadTo(12, 7.5f, 18, 13);
        path.moveTo(9, 16.3f);
        path.quadTo(12, 13.4f, 15, 16.3f);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(12, 19.5f, 1.15f, paint);
    }

    private void bluetooth(Canvas canvas) {
        path.reset();
        path.moveTo(7, 7);
        path.lineTo(17, 16);
        path.lineTo(12, 21);
        path.lineTo(12, 3);
        path.lineTo(17, 8);
        path.lineTo(7, 17);
        canvas.drawPath(path, paint);
    }

    private void settings(Canvas canvas) {
        canvas.drawCircle(12, 12, 2.8f, paint);
        path.reset();
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * i / 16;
            int edge = i % 4;
            int radius = edge == 1 || edge == 2 ? 10 : 8;
            float x = 12 + (float) Math.cos(angle) * radius;
            float y = 12 + (float) Math.sin(angle) * radius;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        canvas.drawPath(path, paint);
    }

    private void play(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        path.reset();
        path.moveTo(7, 3.5f);
        path.lineTo(21, 12);
        path.lineTo(7, 20.5f);
        path.close();
        canvas.drawPath(path, paint);
    }
}
