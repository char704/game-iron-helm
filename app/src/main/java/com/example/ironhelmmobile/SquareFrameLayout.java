package com.example.ironhelmmobile;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/**
 * FrameLayout tùy chỉnh luôn giữ tỷ lệ 1:1 (vuông).
 * Height luôn bằng Width sau khi đo.
 * Dùng cho grid item trong RecyclerView (Inventory, Merchant...).
 */
public class SquareFrameLayout extends FrameLayout {

    public SquareFrameLayout(Context context) {
        super(context);
    }

    public SquareFrameLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public SquareFrameLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Đo width trước, rồi ép height = width → ô luôn vuông
        super.onMeasure(widthMeasureSpec, widthMeasureSpec);
    }
}

