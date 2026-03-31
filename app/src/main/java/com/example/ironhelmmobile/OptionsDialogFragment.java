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
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

/**
 * OptionsDialogFragment - Dialog Tùy chọn trong game
 * Chức năng: Lưu & Thoát, hoặc Thoát không lưu
 * Thiết kế tối ưu cho màn hình ngang (landscape)
 */
public class OptionsDialogFragment extends DialogFragment {

    private static final String TAG = "OPTIONS_DIALOG";

    public OptionsDialogFragment() {
        // Constructor rỗng bắt buộc
    }

    @Override
    public void onStart() {
        super.onStart();
        // Đặt nền trong suốt và kích thước dialog theo phần trăm màn hình
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

            // Lấy kích thước màn hình
            DisplayMetrics metrics = new DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);

            // Landscape: dialog chiếm 40% chiều rộng, chiều cao tự co (wrap_content)
            int dialogWidth = (int) (metrics.widthPixels * 0.40);
            dialog.getWindow().setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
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
        Log.d(TAG, "OptionsDialogFragment đã được khởi tạo");

        // Ánh xạ UI
        TextView btnCloseOptions = view.findViewById(R.id.btnCloseOptions);
        Button btnSaveAndQuit = view.findViewById(R.id.btnSaveAndQuit);
        Button btnQuit = view.findViewById(R.id.btnQuit);

        // Nút đóng "X": Đóng dialog
        btnCloseOptions.setOnClickListener(v -> {
            Log.d(TAG, "Đóng dialog Tùy chọn");
            dismiss();
        });

        // Nút LƯU VÀ THOÁT: Lưu game, đóng dialog, quay về Menu
        btnSaveAndQuit.setOnClickListener(v -> {
            Log.d(TAG, "Lưu game và thoát về Menu");
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                mainActivity.saveGame();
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
            dismiss();
            // Replace màn hình hiện tại bằng MenuFragment
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MenuFragment())
                    .commit();
        });
    }
}
