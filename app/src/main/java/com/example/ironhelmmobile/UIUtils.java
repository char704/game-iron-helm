package com.example.ironhelmmobile;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;

/**
 * UIUtils - Class tiện ích dùng chung cho hiệu ứng "Game Feel".
 * Cung cấp hiệu ứng lún + tối khi nhấn giữ (Touch) và lún nhẹ khi hover (Hover).
 */
public class UIUtils {

    private UIUtils() {
        // Không cho phép khởi tạo instance
    }

    /**
     * Pop-in animation: đặt View ở scale=0 (vô hình), sau [delayMs] ms
     * animate scale 0→1 với OvershootInterpolator (hiệu ứng bounce "đóng dấu").
     * Tự động set VISIBLE trước khi animate.
     *
     * @param view     View cần animate (Button, LinearLayout, ...)
     * @param delayMs  Độ trễ trước khi bắt đầu animate (ms). 0 = ngay lập tức.
     */
    public static void popInView(View view, long delayMs) {
        if (view == null) return;
        view.setVisibility(View.VISIBLE);
        view.setScaleX(0f);
        view.setScaleY(0f);
        Runnable startAnim = () -> {
            if (view.getVisibility() != View.VISIBLE) return;
            view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(new OvershootInterpolator(2.5f))
                    .start();
        };
        if (delayMs <= 0) {
            startAnim.run();
        } else {
            new Handler(Looper.getMainLooper()).postDelayed(startAnim, delayMs);
        }
    }

    /**
     * Thêm hiệu ứng Game Feel cho một View (Button, ImageView, v.v.).
     * - Touch (nhấn giữ): scale về 0.9f + tối đi (nếu là ImageView).
     * - Hover (di chuột): scale về 0.95f.
     *
     * @param view View cần áp dụng hiệu ứng
     */
    public static void addGameButtonEffect(View view) {
        // ── Xử lý Touch (OnTouchListener) ──
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    // Lún xuống 10%
                    animateScale(v, 0.9f, 100);
                    // Tối đi
                    applyDarkenFilter(v);
                    break;

                case MotionEvent.ACTION_UP:
                    // Trả về kích thước gốc
                    animateScale(v, 1.0f, 100);
                    // Xóa bộ lọc màu
                    clearDarkenFilter(v);
                    // Thực hiện click bằng tay và CHẶN sự kiện tiếp tục
                    // để tránh OnClickListener bị gọi hai lần (performClick + hệ thống)
                    v.performClick();
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    // Trả về kích thước gốc
                    animateScale(v, 1.0f, 100);
                    // Xóa bộ lọc màu
                    clearDarkenFilter(v);
                    return true;
            }
            // Trả true để tiêu thụ các event touch mà chúng ta đã xử lý
            return true;
        });

        // ── Xử lý Hover (OnHoverListener) ──
        view.setOnHoverListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_HOVER_ENTER:
                    // Lún nhẹ 5%
                    animateScale(v, 0.95f, 100);
                    break;

                case MotionEvent.ACTION_HOVER_EXIT:
                    // Trả về kích thước gốc
                    animateScale(v, 1.0f, 100);
                    break;
            }
            return false;
        });
    }

    /**
     * Helper: Áp dụng bộ lọc tối lên View.
     * - ImageView: dùng setColorFilter trực tiếp lên ảnh.
     * - Button / View khác: dùng getBackground().setColorFilter() lên background drawable.
     */
    private static void applyDarkenFilter(View view) {
        int darkColor = Color.parseColor("#4D000000");
        if (view instanceof ImageView) {
            ((ImageView) view).setColorFilter(darkColor, PorterDuff.Mode.SRC_ATOP);
        }
        if (view.getBackground() != null) {
            view.getBackground().setColorFilter(
                    new BlendModeColorFilter(darkColor, BlendMode.SRC_ATOP));
        }
    }

    /**
     * Helper: Xóa bộ lọc tối khỏi View.
     */
    private static void clearDarkenFilter(View view) {
        if (view instanceof ImageView) {
            ((ImageView) view).clearColorFilter();
        }
        if (view.getBackground() != null) {
            view.getBackground().clearColorFilter();
        }
    }

    /**
     * Helper: Animate scale X và Y đồng thời.
     *
     * @param view     View cần animate
     * @param scale    Giá trị scale đích (VD: 0.9f, 1.0f)
     * @param duration Thời gian animate (ms)
     */
    private static void animateScale(View view, float scale, int duration) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", scale);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", scale);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(duration);
        set.start();
    }
}


