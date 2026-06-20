package com.example.ironhelmmobile;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * ClawSlashView - Vẽ 3 vết cào móng vuốt của quái vật.
 * Tương tự SlashView nhưng có 3 đường song song (claw marks),
 * màu đỏ đậm + hào quang đỏ sáng.
 */
public class ClawSlashView extends View {

    private Paint corePaint;
    private Paint glowPaint;

    // 3 claw paths
    private final Path[] basePaths = new Path[3];
    private final Path[] renderPaths = new Path[3];
    private final PathMeasure[] pathMeasures = new PathMeasure[3];
    private final float[] pathLengths = new float[3];

    private float progress = 0f;

    public ClawSlashView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        // Lõi vết cào (đỏ đậm sáng)
        corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        corePaint.setStyle(Paint.Style.STROKE);
        corePaint.setStrokeWidth(18f);
        corePaint.setColor(Color.parseColor("#FF1A1A")); // Đỏ sáng
        corePaint.setStrokeCap(Paint.Cap.ROUND);

        // Hào quang đỏ đậm
        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(60f);
        glowPaint.setColor(Color.parseColor("#CC0000")); // Đỏ đậm
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setMaskFilter(new BlurMaskFilter(35f, BlurMaskFilter.Blur.NORMAL));

        for (int i = 0; i < 3; i++) {
            basePaths[i] = new Path();
            renderPaths[i] = new Path();
            pathMeasures[i] = new PathMeasure();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        // 3 vết cào song song, hơi lệch nhau tạo hiệu ứng móng vuốt
        // Vết giữa thẳng hơn, 2 vết bên cong ra ngoài
        float spacing = w * 0.15f; // Khoảng cách giữa các vết

        // Vết 1 (trái)
        basePaths[0].reset();
        basePaths[0].moveTo(w * 0.25f - spacing, h * 0.05f);
        basePaths[0].quadTo(w * 0.35f - spacing, h * 0.5f, w * 0.55f - spacing, h * 0.95f);

        // Vết 2 (giữa)
        basePaths[1].reset();
        basePaths[1].moveTo(w * 0.35f, h * 0.02f);
        basePaths[1].quadTo(w * 0.45f, h * 0.5f, w * 0.65f, h * 0.98f);

        // Vết 3 (phải)
        basePaths[2].reset();
        basePaths[2].moveTo(w * 0.45f + spacing, h * 0.05f);
        basePaths[2].quadTo(w * 0.55f + spacing, h * 0.5f, w * 0.75f + spacing, h * 0.95f);

        for (int i = 0; i < 3; i++) {
            pathMeasures[i].setPath(basePaths[i], false);
            pathLengths[i] = pathMeasures[i].getLength();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (progress <= 0 || progress >= 1f) return;

        for (int i = 0; i < 3; i++) {
            // Hiệu ứng sao chổi: đuôi tan dần
            float head = progress * pathLengths[i];
            float tail = (float) (Math.max(0, progress - 0.3) * (1.0 / 0.7) * pathLengths[i]);

            renderPaths[i].reset();
            pathMeasures[i].getSegment(tail, head, renderPaths[i], true);

            // Vẽ hào quang trước, lõi sau
            canvas.drawPath(renderPaths[i], glowPaint);
            canvas.drawPath(renderPaths[i], corePaint);
        }
    }

    /**
     * Phát animation 3 vết cào
     */
    public void playSlash() {
        setVisibility(VISIBLE);
        progress = 0f;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(350);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }
}

