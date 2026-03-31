package com.example.ironhelmmobile;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class DeathCrossView extends View {
    private Paint paint;
    private float progress1 = 0f; // Tiến độ gạch nét 1 (Trái trên xuống phải dưới)
    private float progress2 = 0f; // Tiến độ gạch nét 2 (Phải trên xuống trái dưới)

    public DeathCrossView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#CC0000")); // Màu đỏ máu xỉn
        paint.setStrokeWidth(30f); // Độ dày của nét gạch
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND); // Bo tròn hai đầu nét gạch
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();

        // Vẽ nét 1 (Từ góc trên trái xuống góc dưới phải)
        if (progress1 > 0) {
            float endX1 = w * progress1;
            float endY1 = h * progress1;
            canvas.drawLine(0, 0, endX1, endY1, paint);
        }

        // Vẽ nét 2 (Từ góc trên phải xuống góc dưới trái)
        if (progress2 > 0) {
            float endX2 = w - (w * progress2);
            float endY2 = h * progress2;
            canvas.drawLine(w, 0, endX2, endY2, paint);
        }
    }

    // Gọi hàm này khi nhân vật / quái vật chết
    public void playDeathAnimation() {
        setVisibility(VISIBLE);
        progress1 = 0f;
        progress2 = 0f;

        // Animation nét gạch đầu tiên
        ValueAnimator anim1 = ValueAnimator.ofFloat(0f, 1f);
        anim1.setDuration(200); // Gạch cực nhanh trong 0.2s
        anim1.addUpdateListener(a -> {
            progress1 = (float) a.getAnimatedValue();
            invalidate();
        });

        // Animation nét gạch thứ hai (Chạy ngay sau khi nét 1 vẽ xong)
        ValueAnimator anim2 = ValueAnimator.ofFloat(0f, 1f);
        anim2.setDuration(200);
        anim2.setStartDelay(200); // Chờ nét 1 vẽ xong mới vẽ nét 2
        anim2.addUpdateListener(a -> {
            progress2 = (float) a.getAnimatedValue();
            invalidate();
        });

        anim1.start();
        anim2.start();
    }
}