package com.example.ironhelmmobile;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * ArchangelFragment - Sự kiện Tổng Lãnh Thiên Thần (Archangel)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 1 nút phán xét.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 *
 * Hiệu ứng phụ thuộc hoàn toàn vào chỉ số morality:
 *   morality >= 4   → HP +4
 *   morality 2..3   → HP +2
 *   morality 1      → HP +1
 *   morality 0      → Không thay đổi
 *   morality -1     → HP -1
 *   morality -2..-3 → HP -2
 *   morality <= -4  → HP -4
 */
public class ArchangelFragment extends Fragment {

    private static final String TAG = "ARCHANGEL";
    private static final long JUDGE_DELAY = 800; // Delay trước khi close fragment

    // ============ UI ============
    private ImageView imgArchangelArt;
    private LinearLayout btnAcceptJudgment;

    // ============ Data ============
    private Player player;
    private Handler handler;

    public ArchangelFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_archangel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "ArchangelFragment đã được khởi tạo");

        // ============ 0. Khởi tạo Handler ============
        handler = new Handler(Looper.getMainLooper());

        // ============ 1. Ánh xạ UI ============
        imgArchangelArt = view.findViewById(R.id.imgArchangelArt);
        btnAcceptJudgment = view.findViewById(R.id.btnAcceptJudgment);

        UIUtils.addGameButtonEffect(btnAcceptJudgment);
        UIUtils.popInView(btnAcceptJudgment, 200);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ============ 3. Gắn sự kiện click ============
        setupJudgmentListener();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK NÚT ACCEPT JUDGMENT
    // =====================================================================

    private void setupJudgmentListener() {
        btnAcceptJudgment.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            // Khóa nút ngay lập tức (tránh bấm double)
            btnAcceptJudgment.setEnabled(false);
            btnAcceptJudgment.setAlpha(0.4f);

            // Kiểm tra Player
            if (player == null) {
                Log.e(TAG, "Lỗi: Player null!");
                return;
            }

            // Đọc morality hiện tại
            int moral = player.getMorality();
            Log.d(TAG, "⚖️ Morality hiện tại: " + moral);

            // ═══════════════════════════════════════════════════
            // LOGIC PHÁN XÉT THEO MORALITY
            // ═══════════════════════════════════════════════════
            if (moral >= 4) {
                player.modifyHp(4);
                String msg = "Archangel: Morality " + moral + " → +4 HP.";
                Log.d(TAG, "✨ " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (moral >= 2) {
                player.modifyHp(2);
                String msg = "Archangel: Morality " + moral + " → +2 HP.";
                Log.d(TAG, "✨ " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (moral == 1) {
                player.modifyHp(1);
                String msg = "Archangel: Morality " + moral + " → +1 HP.";
                Log.d(TAG, "✨ " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (moral == 0) {
                String msg = "Archangel: Morality 0 → No change.";
                Log.d(TAG, "😐 " + msg);
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (moral == -1) {
                player.modifyHp(-1);
                String msg = "Archangel: Morality " + moral + " → -1 HP.";
                Log.d(TAG, "💔 " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (moral >= -3) {
                player.modifyHp(-2);
                String msg = "Archangel: Morality " + moral + " → -2 HP.";
                Log.d(TAG, "💔 " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else {
                player.modifyHp(-4);
                String msg = "Archangel: Morality " + moral + " → -4 HP.";
                Log.d(TAG, "💀 " + msg + " HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }

            // Cập nhật HUD và kiểm tra chết
            if (moral >= 1) {
                playSFX("sfx_stat_up_health");
            }
            updateHUD();

            if (player.getCurrentHp() <= 0) {
                handleGameOver();
            } else {
                // ── Delay trước khi close (tương tự CombatFragment) ──
                handler.postDelayed(() -> {
                    if (isAdded()) {
                        getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                        GameMainFragment.popWithDoorTransition(this);
                    }
                }, JUDGE_DELAY);
            }
        });
    }

    // =====================================================================
    //  CẬP NHẬT HUD
    // =====================================================================

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }


    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    // =====================================================================
    //  GAME OVER
    // =====================================================================

    private void handleGameOver() {
        if (!isAdded()) return;
        Log.d(TAG, "💀 Player chết do phán xét Archangel! HP = " + player.getCurrentHp());

        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }
}
