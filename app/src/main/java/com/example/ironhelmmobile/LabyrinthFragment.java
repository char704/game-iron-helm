package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * LabyrinthFragment - Màn hình mê cung (Labyrinth)
 * Hiển thị đè toàn màn hình lên GameMainFragment
 */
public class LabyrinthFragment extends Fragment {

    private static final String TAG = "LABYRINTH";

    private Button btnComplete;

    public LabyrinthFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_labyrinth, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "LabyrinthFragment đã được khởi tạo");

        // Ánh xạ nút HOÀN THÀNH
        btnComplete = view.findViewById(R.id.btnComplete);

        // Bắt sự kiện click nút HOÀN THÀNH
        btnComplete.setOnClickListener(v -> {
            // Gửi FragmentResult để GameMainFragment biết cửa đã được giải quyết
            getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());

            // Quay lại bàn chơi chính
            getParentFragmentManager().popBackStack();
        });
    }
}

