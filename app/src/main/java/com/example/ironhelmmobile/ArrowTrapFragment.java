package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * ArrowTrapFragment - Sự kiện Bẫy Tên (Arrow Trap)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 1 nút tung xúc xắc.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 *
 * Khi bấm "Dodge", đổ xúc xắc 3D toàn cục (Global Dice):
 *   isRevealed == true  (nhẹ hơn):
 *     Roll 1-2: +2 Poison | Roll 3-4: +1 Poison | Roll 5-6: +0 Poison
 *   isRevealed == false (nặng hơn):
 *     Roll 1-2: +3 Poison | Roll 3-4: +2 Poison | Roll 5-6: +1 Poison
 */
public class ArrowTrapFragment extends Fragment {

    private static final String TAG = "ARROW_TRAP";
    private static final String ARG_IS_REVEALED = "arg_is_revealed";

    // ============ UI ============
    private ImageView imgArrowTrapArt;
    private TextView tvArrowTrapStory;
    private LinearLayout btnDodge;

    // ============ Data ============
    private Player player;
    private boolean isRevealed;

    public ArrowTrapFragment() {}

    /**
     * Factory method tạo ArrowTrapFragment với tham số isRevealed.
     * Dùng Bundle/Arguments theo chuẩn Android (an toàn khi recreate).
     *
     * @param isRevealed true nếu cửa đã được lật trước khi vào (nhẹ hơn),
     *                   false nếu vào trực tiếp (nặng hơn)
     * @return Instance mới của ArrowTrapFragment
     */
    public static ArrowTrapFragment newInstance(boolean isRevealed) {
        ArrowTrapFragment fragment = new ArrowTrapFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_REVEALED, isRevealed);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Lấy tham số từ Bundle
        if (getArguments() != null) {
            isRevealed = getArguments().getBoolean(ARG_IS_REVEALED, false);
        } else {
            isRevealed = false;
        }
        Log.d(TAG, "ArrowTrapFragment - isRevealed: " + isRevealed);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_arrow_trap, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "ArrowTrapFragment đã được khởi tạo");

        // ============ 1. Ánh xạ UI ============
        imgArrowTrapArt = view.findViewById(R.id.imgArrowTrapArt);
        tvArrowTrapStory = view.findViewById(R.id.tvArrowTrapStory);
        btnDodge = view.findViewById(R.id.btnDodge);

        UIUtils.addGameButtonEffect(btnDodge);
        UIUtils.popInView(btnDodge, 200);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ============ 3. Thiết lập UI ban đầu (dựa trên isRevealed) ============
        if (isRevealed) {
            // Cửa đã lật trước khi vào → biết trước bẫy, chuẩn bị tốt hơn
            tvArrowTrapStory.setText("Your curiosity with the ruby-eyed statue comes at a cost.");
        } else {
            // Cửa chưa lật / vào trực tiếp → bất ngờ, bị nặng hơn
            tvArrowTrapStory.setText("Your greed has you walking blindly into a storm of arrows.");
        }

        // ============ 4. Gắn sự kiện click ============
        setupDodgeListener();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK NÚT DODGE
    // =====================================================================

    private void setupDodgeListener() {
        btnDodge.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            // Khóa nút ngay lập tức (tránh bấm double)
            btnDodge.setEnabled(false);
            btnDodge.setAlpha(0.4f);

            // Đổ 1 viên xúc xắc 3D toàn cục
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                mainActivity.triggerGlobalDiceRoll(1, results -> {
                    mainActivity.hideGlobalDice();
                    handleDiceResult(results[0]);
                }, false);
            }
        });
    }

    /**
     * Xử lý kết quả xúc xắc từ Global Dice.
     */
    private void handleDiceResult(int roll) {
        Log.d(TAG, "🎲 Tung d6 → Kết quả: " + roll + " (isRevealed=" + isRevealed + ")");

        if (player == null) {
            Log.e(TAG, "Lỗi: Player null!");
            return;
        }

        // ══════════ SKILL: Dodge (skill_06) — reduce Poison by 1 on Arrow Trap ══════════
        int dodgeReduction = (player.hasSkill("skill_06")) ? 2 : 0;

        if (isRevealed) {
            // ═══ TÒ MÒ LẬT BÀI XEM TRƯỚC (nhẹ hơn) ═══
            if (roll <= 2) {
                int poisonAmount = Math.max(0, 2 - dodgeReduction);
                player.modifyPoison(poisonAmount);
                // play poison up SFX
                playSFX("sfx_stat_up_poison");
                String msg = "Revealed: Roll " + roll + " → +" + poisonAmount + " Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (roll <= 4) {
                int poisonAmount = Math.max(0, 1 - dodgeReduction);
                player.modifyPoison(poisonAmount);
                // play poison up SFX
                playSFX("sfx_stat_up_poison");
                String msg = "Revealed: Roll " + roll + " → +" + poisonAmount + " Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else {
                String msg = "Revealed: Roll " + roll + " → Dodge! 0 Poison.";
                Log.d(TAG, "✅ " + msg);
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }
        } else {
            // ═══ THAM LAM ĐI MÙ (nặng hơn) ═══
            if (roll <= 2) {
                int poisonAmount = Math.max(0, 3 - dodgeReduction);
                player.modifyPoison(poisonAmount);
                // play poison up SFX
                playSFX("sfx_stat_up_poison");
                String msg = "Blind: Roll " + roll + " → +" + poisonAmount + " Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (roll <= 4) {
                int poisonAmount = Math.max(0, 2 - dodgeReduction);
                player.modifyPoison(poisonAmount);
                // play poison up SFX
                playSFX("sfx_stat_up_poison");
                String msg = "Blind: Roll " + roll + " → +" + poisonAmount + " Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else {
                int poisonAmount = Math.max(0, 1 - dodgeReduction);
                player.modifyPoison(poisonAmount);
                // play poison up SFX
                playSFX("sfx_stat_up_poison");
                String msg = "Blind: Roll " + roll + " → +" + poisonAmount + " Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }
        }

        // ═══ Environment: Abandoned (env_07) → luôn bị -2 Health + 1 Poison ═══
        String envId = getCurrentEnvironmentId();
        if ("environment_07".equals(envId)) {
            player.modifyHp(-2);
            player.modifyPoison(1);
            String msg = "Abandoned: Trap deals -2 HP and +1 Poison.";
            Log.d(TAG, "🌍 " + msg + " HP now: " + player.getCurrentHp());
            if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        }

        updateHUD();
        if (player.isGameOver()) {
            handleGameOver();
        } else {
            getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
            GameMainFragment.popWithDoorTransition(this);
        }
    }

    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }



    // =====================================================================
    //  HELPER: LẤY ENVIRONMENT ID HIỆN TẠI
    // =====================================================================

    private String getCurrentEnvironmentId() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentEnvironment != null) {
            return mainActivity.currentEnvironment.id;
        }
        return null;
    }

    private void handleGameOver() {
        if (!isAdded()) return;
        Log.d(TAG, "💀 Player chết do bẫy tên! Poison=" + player.getPoison() + " >= HP=" + player.getCurrentHp());
        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }
}
