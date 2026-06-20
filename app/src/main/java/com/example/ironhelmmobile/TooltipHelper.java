package com.example.ironhelmmobile;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

/**
 * TooltipHelper - Hiển thị popup gợi ý thông tin (Tooltip) cho các chỉ số trên HUD.
 * Tooltip tự động đóng khi người chơi chạm ra ngoài.
 */
public class TooltipHelper {

    /**
     * Hiển thị Tooltip dạng PopupWindow ngay bên dưới view được chỉ định.
     *
     * @param context     Context hiện tại
     * @param anchorView  View mà tooltip sẽ neo vào (hiện bên dưới)
     * @param title       Tiêu đề tooltip (màu vàng, in đậm)
     * @param description Mô tả chi tiết (màu xám sáng)
     */
    public static void showTooltip(Context context, View anchorView,
                                   String title, String description) {
        ViewGroup parent = null;
        try {
            if (context instanceof android.app.Activity) {
                parent = ((android.app.Activity) context).findViewById(android.R.id.content);
            }
        } catch (Exception ignored) {
        }

        View tooltipView = LayoutInflater.from(context)
                .inflate(R.layout.layout_tooltip, parent, false);

        TextView tvTitle = tooltipView.findViewById(R.id.tvTooltipTitle);
        TextView tvDesc = tooltipView.findViewById(R.id.tvTooltipDesc);
        tvTitle.setText(title);
        tvDesc.setText(description);

        PopupWindow popupWindow = new PopupWindow(
                tooltipView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );

        // Nền trong suốt để bo góc hiển thị đúng
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // Tự đóng khi chạm ra ngoài
        // IMPORTANT: Keep the PopupWindow non-focusable so it doesn't steal window focus
        // and cause the system navigation/status bars to re-appear (breaks immersive mode).
        // A non-focusable popup can still be touchable and dismissed by outside touches
        // as long as a background drawable is set (we already set a transparent one above).
        popupWindow.setOutsideTouchable(true);
        popupWindow.setTouchable(true);
        popupWindow.setFocusable(false);

        // Hiện ngay bên dưới anchor view, dịch xuống 8px
        popupWindow.showAsDropDown(anchorView, 0, 8);

        // Do not force re-applying immersive flags here — doing so on some
        // devices caused the PopupWindow to not render. Keep the PopupWindow
        // non-focusable (so it won't steal focus) and let the Activity manage
        // system UI. If necessary, callers can re-apply immersive mode.
    }
}

