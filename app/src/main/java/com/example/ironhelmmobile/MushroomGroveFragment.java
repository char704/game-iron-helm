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
 * MushroomGroveFragment - Sự kiện Rừng Nấm (Mushroom Grove)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 1 nút tung xúc xắc.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 *
 * Khi bấm "Forage", đổ xúc xắc 3D toàn cục (Global Dice):
 *   isRevealed == true  (Young mushrooms):
 *     Roll 1-2: +1 Poison | Roll 3-4: +1 Ration | Roll 5-6: +2 Rations
 *   isRevealed == false (Mature mushrooms):
 *     Roll 1-2: +1 Ration | Roll 3-4: +2 Rations | Roll 5-6: +3 Rations
 */
public class MushroomGroveFragment extends Fragment {

    private static final String TAG = "MUSHROOM_GROVE";
    private static final String ARG_IS_REVEALED = "arg_is_revealed";

    // ============ UI ============
    private ImageView imgMushroomArt;
    private TextView tvMushroomStory;
    private LinearLayout btnForage;

    // ============ Data ============
    private Player player;
    private boolean isRevealed;

    public MushroomGroveFragment() {}

    /**
     * Factory method tạo MushroomGroveFragment với tham số isRevealed.
     * Dùng Bundle/Arguments theo chuẩn Android (an toàn khi recreate).
     *
     * @param isRevealed true nếu cửa đã được lật trước khi vào (Young mushrooms),
     *                   false nếu vào trực tiếp (Mature mushrooms)
     * @return Instance mới của MushroomGroveFragment
     */
    public static MushroomGroveFragment newInstance(boolean isRevealed) {
        MushroomGroveFragment fragment = new MushroomGroveFragment();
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
        Log.d(TAG, "MushroomGroveFragment - isRevealed: " + isRevealed);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mushroom_grove, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "MushroomGroveFragment đã được khởi tạo");

        // ============ 1. Ánh xạ UI ============
        imgMushroomArt = view.findViewById(R.id.imgMushroomArt);
        tvMushroomStory = view.findViewById(R.id.tvMushroomStory);
        btnForage = view.findViewById(R.id.btnForage);

        UIUtils.addGameButtonEffect(btnForage);
        UIUtils.popInView(btnForage, 200);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ══════════ LOOT: Field Guide (loot_14) — +1 Ration on Mushroom Grove visit ══════════
        if (player.hasItem("loot_14")) {
            player.modifyRation(1);
            String msg = "📗 Field Guide: +1 Ration found!";
            Log.d(TAG, "📗 Field Guide: +1 Ration at the Mushroom Grove.");
            if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        }

        // ============ 3. Thiết lập UI ban đầu (dựa trên isRevealed) ============
        if (isRevealed) {
            // Cửa đã lật trước khi vào → Young mushrooms (rủi ro hơn)
            tvMushroomStory.setText("You have located a grove of young mushrooms.");
        } else {
            // Cửa chưa lật / vào trực tiếp → Mature mushrooms (an toàn hơn)
            tvMushroomStory.setText("You find yourself standing in a grove of mature mushrooms.");
        }

        // ============ 4. Gắn sự kiện click ============
        setupForageListener();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK NÚT FORAGE
    // =====================================================================

    private void setupForageListener() {
        btnForage.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            // Khóa nút ngay lập tức (tránh bấm double)
            btnForage.setEnabled(false);
            btnForage.setAlpha(0.4f);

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

        // ═══ Kiểm tra Environment ═══
        String envId = getCurrentEnvironmentId();
        boolean noRations = "environment_04".equals(envId) || "environment_06".equals(envId);
        int envRationBonus = "environment_08".equals(envId) ? 1 : 0;

        if (isRevealed) {
            // ═══ YOUNG MUSHROOMS (cửa đã lật trước — rủi ro hơn) ═══
            if (roll <= 2) {
                player.modifyPoison(1);
                String msg = "Young mushrooms: Roll " + roll + " → +1 Poison.";
                Log.d(TAG, "☠️ " + msg + " Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (roll <= 4) {
                int rations = noRations ? 0 : (1 + envRationBonus);
                player.modifyRation(rations);
                String msg = "Young mushrooms: Roll " + roll + " → +" + rations + " Ration(s).";
                Log.d(TAG, "🍖 " + msg + " Tổng: " + player.getRation());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else {
                int rations = noRations ? 0 : (2 + envRationBonus);
                player.modifyRation(rations);
                String msg = "Young mushrooms: Roll " + roll + " → +" + rations + " Ration(s).";
                Log.d(TAG, "🍖 " + msg + " Tổng: " + player.getRation());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }
        } else {
            // ═══ MATURE MUSHROOMS (cửa chưa lật — an toàn hơn) ═══
            if (roll <= 2) {
                int rations = noRations ? 0 : (1 + envRationBonus);
                player.modifyRation(rations);
                String msg = "Mature mushrooms: Roll " + roll + " → +" + rations + " Ration(s).";
                Log.d(TAG, "🍖 " + msg + " Tổng: " + player.getRation());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else if (roll <= 4) {
                int rations = noRations ? 0 : (2 + envRationBonus);
                player.modifyRation(rations);
                String msg = "Mature mushrooms: Roll " + roll + " → +" + rations + " Ration(s).";
                Log.d(TAG, "🍖 " + msg + " Tổng: " + player.getRation());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            } else {
                int rations = noRations ? 0 : (3 + envRationBonus);
                player.modifyRation(rations);
                String msg = "Mature mushrooms: Roll " + roll + " → +" + rations + " Ration(s).";
                Log.d(TAG, "🍖 " + msg + " Tổng: " + player.getRation());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }
        }

        if (noRations) {
            String msg = "Environment " + envId + ": Rations disabled here.";
            Log.d(TAG, "🌍 " + msg);
            if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        }
        if (envRationBonus > 0) {
            String msg = "Bogland bonus: +" + envRationBonus + " Ration(s).";
            Log.d(TAG, "🌍 " + msg);
            if (isAdded() && getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        }

        // Phát SFX khi nhận được ration (không phải poison)
        if (!(isRevealed && roll <= 2)) {
            playSFX("sfx_stat_up_ration");
        }
        else {
            playSFX("sfx_stat_up_poison");
        }

        updateHUD();

        if (player.isGameOver()) {
            handleGameOver();
        } else {
            getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
            GameMainFragment.popWithDoorTransition(this);
        }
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
    //  HELPER: LẤY ENVIRONMENT ID HIỆN TẠI
    // =====================================================================

    private String getCurrentEnvironmentId() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentEnvironment != null) {
            return mainActivity.currentEnvironment.id;
        }
        return null;
    }

    // =====================================================================
    //  GAME OVER
    // =====================================================================

    private void handleGameOver() {
        if (!isAdded()) return;
        Log.d(TAG, "💀 Player chết do nấm độc! Poison=" + player.getPoison()
                + " >= HP=" + player.getCurrentHp());
        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }
}
