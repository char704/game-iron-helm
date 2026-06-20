package com.example.ironhelmmobile;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI

/**
 * OptionsDialogFragment - Dialog Tùy chọn trong game
 * Chức năng: Lưu & Thoát, hoặc Thoát không lưu
 * Thiết kế tối ưu cho màn hình ngang (landscape)
 */
public class OptionsDialogFragment extends BaseImmersiveDialogFragment {

    private static final String TAG = "OPTIONS_DIALOG";
    // Music enabled state is now persisted in SoundManager (SharedPreferences)
    // Dùng để chặn nhấp liên tiếp nhanh (debounce)
    private long lastToggleClickTime = 0L;
    private static final long TOGGLE_DEBOUNCE_MS = 400L; // 400ms

    public OptionsDialogFragment() {
        // Constructor rỗng bắt buộc
    }

    @Override
    public void onStart() {
        super.onStart();
        // Đặt nền trong suốt và kích thước dialog theo phần trăm màn hình
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            // background handled by BaseImmersiveDialogFragment

            // Lấy kích thước màn hình
            DisplayMetrics metrics = new DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);

            // Landscape: dialog chiếm 40% chiều rộng, chiều cao tự co (wrap_content)
            int dialogWidth = (int) (metrics.widthPixels * 0.40);
            dialog.getWindow().setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            // Áp dụng animation slide từ trên xuống khi mở / slide lên khi đóng
            try {
                // Retrieve window once and guard against nulls to avoid NPE
                android.view.Window window = dialog.getWindow();
                if (window != null) {
                    WindowManager.LayoutParams attrs = window.getAttributes();
                    if (attrs != null) {
                        attrs.windowAnimations = R.style.DialogAnimation_SlideTop;
                        window.setAttributes(attrs);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Không thể áp dụng animation cho dialog: " + e.getMessage());
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_options, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "OptionsDialogFragment initialized");

        // Ánh xạ UI
        Button btnToggleMusic = view.findViewById(R.id.btnToggleMusic);
        Button btnSaveAndQuit = view.findViewById(R.id.btnSaveAndQuit);
        Button btnQuit = view.findViewById(R.id.btnQuit);

        // Thêm hiệu ứng nút (game feel)
        UIUtils.addGameButtonEffect(btnToggleMusic);
        UIUtils.addGameButtonEffect(btnSaveAndQuit);
        UIUtils.addGameButtonEffect(btnQuit);

        // Init label from SoundManager persisted state (fallback to ON)
        MainActivity mainActivity = (MainActivity) getActivity();
        boolean initialMusicOn = true;
        if (mainActivity != null && mainActivity.soundManager != null) {
            initialMusicOn = mainActivity.soundManager.isMusicEnabled();
        }
        btnToggleMusic.setText(initialMusicOn ? "MUTE MUSIC" : "UNMUTE MUSIC");

        // Nút bật/tắt nhạc: chỉ điều khiển BGM qua SoundManager (toggle + persist)
        // Giữ debounce để tránh nhấn hai lần liên tiếp gây lỗi
        btnToggleMusic.setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (now - lastToggleClickTime < TOGGLE_DEBOUNCE_MS) {
                Log.d(TAG, "Toggle music ignored due to debounce");
                return;
            }
            lastToggleClickTime = now;

            Log.d(TAG, "Toggle music clicked.");
            if (mainActivity != null && mainActivity.soundManager != null) {
                // Feedback SFX (SFX should still play regardless of BGM state)
                mainActivity.soundManager.playSFX("sfx_btn_click");

                // Toggle persistent music state in SoundManager
                mainActivity.soundManager.toggleMusic();

                // Update label according to new state
                boolean nowOn = mainActivity.soundManager.isMusicEnabled();
                btnToggleMusic.setText(nowOn ? "MUTE MUSIC" : "UNMUTE MUSIC");
            } else {
                Log.w(TAG, "MainActivity hoặc SoundManager null - không thể toggle music");
            }
        });

        // Nút LƯU VÀ THOÁT: Lưu game, đóng dialog, quay về Menu
        btnSaveAndQuit.setOnClickListener(v -> {
            Log.d(TAG, "Lưu game và thoát về Menu");
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                // Play click SFX
                ma.soundManager.playSFX("sfx_btn_click");
                ma.saveGame();
            } else if (ma != null) {
                ma.saveGame();
            }
            dismiss();
            // Replace màn hình hiện tại bằng MenuFragment
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MenuFragment())
                    .commit();
        });

        // Nút THOÁT (KHÔNG LƯU): Đóng dialog, quay về Menu mà không lưu
        btnQuit.setOnClickListener(v -> {
            Log.d(TAG, "Thoát về Menu (không lưu)");
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                // Play click SFX
                ma.soundManager.playSFX("sfx_btn_click");
            }
            dismiss();
            // Replace màn hình hiện tại bằng MenuFragment
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MenuFragment())
                    .commit();
        });
    }
}
