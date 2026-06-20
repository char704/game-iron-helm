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
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * DiscardDialogFragment - Dialog xem xấp bài Cửa đã lật
 * Hiển thị toàn bộ bài đã đi qua trong RecyclerView dạng lưới 4 cột
 * Thiết kế tối ưu cho màn hình ngang (landscape)
 */
public class DiscardDialogFragment extends BaseImmersiveDialogFragment {

    private static final String TAG = "DISCARD_DIALOG";

    public DiscardDialogFragment() {
        // Constructor rỗng bắt buộc
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        // Đặt animation cửa sổ ngay khi tạo dialog để enter animation hoạt động
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setWindowAnimations(R.style.DialogAnimation_SlideLeft);
        }
        return dialog;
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

            // Landscape: dialog chiếm 55% chiều rộng, 85% chiều cao
            int dialogWidth = (int) (metrics.widthPixels * 0.55);
            int dialogHeight = (int) (metrics.heightPixels * 0.85);
            dialog.getWindow().setLayout(dialogWidth, dialogHeight);
            // windowAnimations đã được đặt trong onCreateDialog() để đảm bảo enter animation hoạt động
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_discard_pile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "DiscardDialogFragment đã được khởi tạo");

        // Ánh xạ UI

        RecyclerView rvDiscardDoors = view.findViewById(R.id.rvDiscardDoors);

        // Setup RecyclerView với GridLayoutManager 4 cột (phù hợp landscape rộng)
        rvDiscardDoors.setLayoutManager(new GridLayoutManager(getContext(), 4));

        // Lấy dữ liệu bài đã lật từ MainActivity
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null) {
            List<GameDataModels.DoorData> discarded = mainActivity.doorDiscardDeck;
            Log.d(TAG, "Số bài đã lật: " + discarded.size());

            // Tạo adapter và gán cho RecyclerView
            DoorDiscardAdapter adapter = new DoorDiscardAdapter(discarded);
            rvDiscardDoors.setAdapter(adapter);
        }
    }
}
