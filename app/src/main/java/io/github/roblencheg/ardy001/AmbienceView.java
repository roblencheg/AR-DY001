package io.github.roblencheg.ardy001;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

final class AmbienceView extends View {
    private static final int[][] COLORS = {
            {0xff071525, 0x91249b88, 0xb324436e, 0x75458d70},
            {0xff171528, 0x92be6557, 0xac514169, 0x89443565},
            {0xff0a1a25, 0x8c88aaba, 0xa5295667, 0x7d235954}
    };

    private final Paint paint = new Paint();
    private final int[] colors;
    private final RadialGradient[] lights = new RadialGradient[3];
    private boolean running;
    private long startedAt;

    AmbienceView(Context context, int scene) {
        super(context);
        colors = COLORS[scene];
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setRunning(boolean running) {
        if (this.running != running) {
            this.running = running;
            startedAt = SystemClock.uptimeMillis();
            invalidate();
        }
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float radius = Math.max(1, width * .73f);
        for (int i = 0; i < lights.length; i++) {
            int color = colors[i + 1];
            lights[i] = new RadialGradient(0, 0, radius,
                    new int[]{color, (color & 0x00ffffff) | 0x45000000, color & 0x00ffffff},
                    new float[]{0f, .52f, 1f}, Shader.TileMode.CLAMP);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawColor(colors[0]);
        float width = getWidth();
        float height = getHeight();
        double time = running ? (SystemClock.uptimeMillis() - startedAt) / 14000.0 : 0;
        glow(canvas, lights[0], width * (.64f + .19f * (float) Math.sin(time)),
                height * (.15f + .16f * (float) Math.sin(time * .82 + 1)));
        glow(canvas, lights[1], width * (.08f + .11f * (float) Math.sin(time * .73)),
                height * .92f);
        glow(canvas, lights[2], width * (.88f + .12f * (float) Math.cos(time * .63)),
                height * .78f);
        if (running && isShown()) {
            postInvalidateDelayed(83);
        }
    }

    private void glow(Canvas canvas, RadialGradient light, float x, float y) {
        if (light == null) {
            return;
        }
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(1.0f, .74f);
        paint.setShader(light);
        canvas.drawPaint(paint);
        canvas.restore();
        paint.setShader(null);
    }
}
