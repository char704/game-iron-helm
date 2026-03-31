package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * MenuFragment - Màn hình Menu chính của game Iron Helm
 * Chức năng: Hiển thị các lựa chọn (Tiếp tục, Bắt đầu mới, Cài đặt, Thoát)
 */
public class MenuFragment extends Fragment {

    private static final String TAG = "MENU";

    // Khai báo các UI Element
    private Button btnContinue;
    private Button btnStartNew;
    private Button btnHistory;
    private Button btnOptions;
    private Button btnExit;

    public MenuFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate layout của fragment này
        return inflater.inflate(R.layout.fragment_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ các UI Element từ XML
        btnContinue = view.findViewById(R.id.btnContinue);
        btnStartNew = view.findViewById(R.id.btnStartNew);
        btnHistory = view.findViewById(R.id.btnHistory);
        btnOptions = view.findViewById(R.id.btnOptions);
        btnExit = view.findViewById(R.id.btnExit);

        // Kiểm tra xem có file Save hay không để bật/tắt nút Tiếp tục
        checkSaveDataAvailable();

        // Thiết lập sự kiện click cho các nút
        setupEventListeners();
    }

    /**
     * Kiểm tra xem có dữ liệu Save hay không
     * Nếu có → hiện nút Tiếp tục (VISIBLE + enabled)
     * Nếu không → ẩn nút Tiếp tục (GONE + disabled)
     */
    private void checkSaveDataAvailable() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.hasSaveData()) {
            btnContinue.setVisibility(View.VISIBLE);
            btnContinue.setEnabled(true);
            Log.d(TAG, "✓ Tìm thấy file Save → Hiện nút Tiếp tục");
        } else {
            btnContinue.setVisibility(View.GONE);
            btnContinue.setEnabled(false);
            Log.d(TAG, "✗ Không có file Save → Ẩn nút Tiếp tục");
        }
    }

    /**
     * Thiết lập các sự kiện click cho các nút
     */
    private void setupEventListeners() {
        // Nút "Bắt đầu mới": Xóa save cũ, ẩn nút Tiếp tục, chuyển sang chọn nhân vật
        btnStartNew.setOnClickListener(v -> {
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                mainActivity.clearSaveGame();
            }
            btnContinue.setVisibility(View.GONE);
            btnContinue.setEnabled(false);

            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new CharacterSelectFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Nút "Lịch sử / Kỷ lục": Chuyển sang HistoryFragment
        btnHistory.setOnClickListener(v -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new HistoryFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Nút "Tiếp tục": Load game đã lưu và chuyển thẳng sang GameMainFragment
        btnContinue.setOnClickListener(v -> {
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                boolean loaded = mainActivity.loadGame();
                if (loaded) {
                    Log.d(TAG, "✓ Load game thành công → Chuyển sang GameMainFragment");
                    getParentFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, new GameMainFragment())
                            .addToBackStack(null)
                            .commit();
                } else {
                    Toast.makeText(requireContext(),
                            "Lỗi: Không thể tải game đã lưu!",
                            Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "✗ Load game thất bại");
                }
            }
        });

        // Nút "Cài đặt": Tạm thời để trống (sẽ implement sau)
        btnOptions.setOnClickListener(v -> {
            // TODO: Implement logic mở cài đặt
        });

        // Nút "Thoát": Thoát ứng dụng
        btnExit.setOnClickListener(v -> {
            requireActivity().finish();
        });
    }
}
