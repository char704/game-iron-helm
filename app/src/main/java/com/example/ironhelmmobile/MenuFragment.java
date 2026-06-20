package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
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
    private Button btnCardLibrary;
    private ImageButton btnAccountIcon;
    private ImageButton btnTutorial;
    private Button btnExit;
    private TextView tvAuthStatus;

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
        btnHistory  = view.findViewById(R.id.btnHistory);
        btnCardLibrary = view.findViewById(R.id.btnCardLibrary);
        btnAccountIcon = view.findViewById(R.id.btnAccountIcon);
        btnTutorial = view.findViewById(R.id.btnTutorial);
        btnExit     = view.findViewById(R.id.btnExit);
        tvAuthStatus = view.findViewById(R.id.tvAuthStatus);

        // ── Phát nhạc Menu chính ──
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.soundManager != null) {
            mainActivity.soundManager.playRandomBGM(MainActivity.BGM_MAIN_THEME);
        }

        // Kiểm tra xem có file Save hay không để bật/tắt nút Tiếp tục
        checkSaveDataAvailable();

        // Thiết lập sự kiện click cho các nút
        setupEventListeners();

        // ── Cập nhật trạng thái auth hiện tại ──
        updateAuthStatusUI();

        // ── Áp dụng hiệu ứng Game Feel cho tất cả các nút ──
        UIUtils.addGameButtonEffect(btnContinue);
        UIUtils.addGameButtonEffect(btnStartNew);
        UIUtils.addGameButtonEffect(btnHistory);
        UIUtils.addGameButtonEffect(btnCardLibrary);
        UIUtils.addGameButtonEffect(btnAccountIcon);
        UIUtils.addGameButtonEffect(btnTutorial);
        UIUtils.addGameButtonEffect(btnExit);

        // ── Pop-in animation: mỗi nút cách nhau 200ms ──
        // btnContinue chỉ popIn khi đang hiển thị (có save data)
        if (btnContinue.getVisibility() == View.VISIBLE) {
            UIUtils.popInView(btnContinue, 0);
        }
        UIUtils.popInView(btnStartNew,    200);
        UIUtils.popInView(btnHistory,     400);
        UIUtils.popInView(btnCardLibrary, 600);
        UIUtils.popInView(btnExit,        800);
        UIUtils.popInView(btnAccountIcon, 1000);
        UIUtils.popInView(btnTutorial,    1200);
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
        // Helper lambda để phát sfx click
        MainActivity mainActivity = (MainActivity) getActivity();

        // Nút "Bắt đầu mới"
        btnStartNew.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            if (mainActivity != null) mainActivity.clearSaveGame();
            btnContinue.setVisibility(View.GONE);
            btnContinue.setEnabled(false);
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new CharacterSelectFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Nút "Lịch sử / Kỷ lục"
        btnHistory.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new HistoryFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Nút "Tiếp tục"
        btnContinue.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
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

        // Nút "Thư viện Thẻ"
        btnCardLibrary.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new CardLibraryFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Nút "Thoát"
        btnExit.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            requireActivity().finish();
        });

        // Nút "Đăng nhập / Tài khoản"
        btnAccountIcon.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            showLoginDialog();
        });

        // Nút "Tutorial / Help"
        btnTutorial.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            TutorialDialogFragment dialog = new TutorialDialogFragment();
            dialog.show(getParentFragmentManager(), "tutorial_dialog");
        });
    }

    /**
     * Hiển thị Dialog đăng nhập Firebase.
     * Khi trạng thái auth thay đổi → callback cập nhật lại UI menu.
     */
    private void showLoginDialog() {
        LoginDialogFragment dialog = new LoginDialogFragment();
        dialog.setOnAuthChangedListener(this::updateAuthStatusUI);
        dialog.show(getParentFragmentManager(), "login_dialog");
    }

    /**
     * Cập nhật hiển thị trạng thái đăng nhập trên menu.
     * - Đã login email → hiện email + đổi nút thành "Account"
     * - Đã login guest → hiện "Guest" + đổi nút thành "Account"
     * - Chưa login → hiện "Not signed in" + nút "Sign In"
     */
    private void updateAuthStatusUI() {
        FirebaseManager fm = FirebaseManager.getInstance();
        if (fm.isLoggedIn()) {
            if (fm.isAnonymous()) {
                tvAuthStatus.setText("🟡 Guest Mode");
            } else {
                tvAuthStatus.setText("🟢 " + fm.getCurrentDisplayInfo());
            }
        } else {
            tvAuthStatus.setText("⚫ Not signed in");
        }
    }
}
