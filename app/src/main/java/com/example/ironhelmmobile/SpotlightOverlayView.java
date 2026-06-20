package com.example.ironhelmmobile;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.util.AttributeSet;
import android.view.View;

/**
 * Custom View vẽ lớp bóng tối 90% đen phủ toàn màn hình,
 * và "khoét" một vùng sáng hình tròn (spotlight) tại vị trí ngọn đuốc.
 *
 * ⚠ QUAN TRỌNG: setLayerType(LAYER_TYPE_SOFTWARE, null) BẮT BUỘC
 *    để PorterDuff.Mode.CLEAR hoạt động đúng trên tất cả thiết bị Android.
 *    Hardware-accelerated canvas KHÔNG hỗ trợ PorterDuff.CLEAR trực tiếp.
 *
 * Cách dùng:
 *   1. Thêm view này đè lên layout (MATCH_PARENT)
 *   2. Gọi setSpotlight(x, y, radius) để cập nhật vị trí vầng sáng theo đuốc
 */
public class SpotlightOverlayView extends View {

    // Lớp phủ đen 90%
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Paint để "khoét" vùng sáng bằng CLEAR mode
    private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Tọa độ và bán kính vòng tròn sáng (spotlight)
    private float spotX = 0f;
    private float spotY = 0f;
    private float spotRadius = 0f;

    // ── Constructors ──────────────────────────────────────────────────────────

    public SpotlightOverlayView(Context context) {
        super(context);
        init();
    }

    public SpotlightOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SpotlightOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    // ── Khởi tạo ─────────────────────────────────────────────────────────────

    private void init() {
        // BẮT BUỘC: software layer để PorterDuff.Mode.CLEAR hoạt động
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        // Lớp phủ đen 90%  (#E6000000)
        darkPaint.setColor(0xE6000000);
        darkPaint.setStyle(Paint.Style.FILL);

        // Paint trong suốt dùng để "khoét" lỗ sáng
        clearPaint.setStyle(Paint.Style.FILL);
        clearPaint.setAntiAlias(true);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Cập nhật vị trí và bán kính vòng tròn sáng. Tự gọi invalidate() để redraw.
     *
     * @param x      Tâm X của vùng sáng (toạ độ trong View — trùng với toạ độ root Fragment)
     * @param y      Tâm Y của vùng sáng
     * @param radius Bán kính (pixels). Truyền 0 để tắt spotlight.
     */
    public void setSpotlight(float x, float y, float radius) {
        this.spotX = x;
        this.spotY = y;
        this.spotRadius = radius;
        invalidate();
    }

    // ── Drawing ───────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        // saveLayer tạo offline compositing buffer để CLEAR hoạt động đúng:
        // nếu không có saveLayer, CLEAR sẽ xóa TOÀN BỘ canvas thay vì chỉ lớp này.
        int saveCount = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);

        // 1. Phủ toàn bộ bằng màu đen 90%
        canvas.drawRect(0, 0, getWidth(), getHeight(), darkPaint);

        // 2. Khoét vòng tròn sáng tại vị trí ngọn lửa đuốc
        if (spotRadius > 0) {
            canvas.drawCircle(spotX, spotY, spotRadius, clearPaint);
        }

        // Restore về trạng thái canvas trước saveLayer
        canvas.restoreToCount(saveCount);
    }
}

