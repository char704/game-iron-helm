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
 * SlashView - View tự vẽ vệt chém chuẩn Fruit Ninja.
 */
public class SlashView extends View {
    private Paint corePaint;
    private Paint glowPaint;
    private Path basePath;
    private Path renderPath;
    private PathMeasure pathMeasure;

    private float progress = 0f;
    private float pathLength = 0f;

    public SlashView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        // Tắt tăng tốc phần cứng riêng cho View này để có thể vẽ hiệu ứng Glow (Phát sáng)
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        // 1. Lõi vết chém (Màu trắng, sắc lẹm ở giữa)
        corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        corePaint.setStyle(Paint.Style.STROKE);
        // ==========================================
        // THÔNG SỐ CHỈNH ĐỘ TO CỦA LÕI TRẮNG
        // Đã tăng từ 12f lên 24f (To gấp đôi)
        corePaint.setStrokeWidth(36f);
        // ==========================================
        corePaint.setColor(Color.WHITE);
        corePaint.setStrokeCap(Paint.Cap.ROUND);

        // 2. Hào quang vết chém (Màu xanh Ninja phát sáng xung quanh)
        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setStyle(Paint.Style.STROKE);
        // ==========================================
        // THÔNG SỐ CHỈNH ĐỘ TO CỦA HÀO QUANG MÀU XANH
        // Đã tăng từ 40f lên 100f (Rất to và uy lực)
        glowPaint.setStrokeWidth(120f);
        // ==========================================
        glowPaint.setColor(Color.parseColor("#00E5FF"));
        glowPaint.setStrokeCap(Paint.Cap.ROUND);

        // Cần tăng độ nhòe (Blur) để hào quang to hơn trông mềm mại
        // Đã tăng từ 20f lên 45f
        glowPaint.setMaskFilter(new BlurMaskFilter(45f, BlurMaskFilter.Blur.NORMAL));

        basePath = new Path();
        renderPath = new Path();
        pathMeasure = new PathMeasure();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Định tuyến một đường cong (Curve) cắt chéo màn hình
        basePath.reset();
        basePath.moveTo(w, 0); // Bắt đầu từ góc trên phải
        basePath.quadTo(w * 0.2f, h * 0.2f, 0, h); // Cong võng xuống góc dưới trái

        pathMeasure.setPath(basePath, false);
        pathLength = pathMeasure.getLength();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (progress <= 0 || progress >= 1f) return;

        // Thuật toán Sao chổi (Comet Effect): Phần đuôi sẽ chạy nhanh hơn để đuổi kịp phần đầu tạo cảm giác tan biến dần
        float head = progress * pathLength;
        float tail = (float) (Math.max(0, progress - 0.3) * (1.0 / 0.7) * pathLength);

        renderPath.reset();
        pathMeasure.getSegment(tail, head, renderPath, true);

        // Vẽ hào quang trước, vẽ lõi trắng đè lên sau
        canvas.drawPath(renderPath, glowPaint);
        canvas.drawPath(renderPath, corePaint);
    }

    /**
     * Hàm dùng để gọi từ CombatFragment
     */
    public void playSlash() {
        setVisibility(VISIBLE);
        progress = 0f;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(400); // Tốc độ chém 250 mili-giây (siêu nhanh)
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate(); // Gọi lại hàm onDraw để cập nhật hình ảnh
        });
        animator.start();
    }
}