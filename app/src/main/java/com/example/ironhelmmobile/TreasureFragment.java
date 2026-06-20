package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

/**
 * TreasureFragment - Sự kiện Kho Báu (Treasure)
 *
 *   isRevealed == true  (Mặt 1 — Rương bị cướp, chỉ 1 nút):
 *     Nút 1: Take the coin → Gain 1 gold
 *
 *   isRevealed == false (Mặt 2 — Rương đầy ắp, 2 nút):
 *     Nút 1: Take Items → Draw 1 loot + 1 potion (via RewardDialog)
 *     Nút 2: Take Wealth → Đổ xúc xắc 3D d6 gold + 1 ration
 */
public class TreasureFragment extends Fragment {

    private static final String TAG = "TREASURE";
    private static final String ARG_IS_REVEALED = "arg_is_revealed";

    private ImageView imgTreasureArt;
    private TextView tvTreasureStory;
    private TextView tvOption1Title;
    private TextView tvOption1Subtitle;
    private TextView tvOption2Title;
    private TextView tvOption2Subtitle;
    private LinearLayout btnTreasureOption1;
    private LinearLayout btnTreasureOption2;

    private Player player;
    private boolean isRevealed;

    public TreasureFragment() {}

    public static TreasureFragment newInstance(boolean isRevealed) {
        TreasureFragment fragment = new TreasureFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_REVEALED, isRevealed);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            isRevealed = getArguments().getBoolean(ARG_IS_REVEALED, false);
        } else {
            isRevealed = false;
        }
        Log.d(TAG, "TreasureFragment - isRevealed: " + isRevealed);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_treasure, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "TreasureFragment đã được khởi tạo");

        imgTreasureArt = view.findViewById(R.id.imgTreasureArt);
        tvTreasureStory = view.findViewById(R.id.tvTreasureStory);
        tvOption1Title = view.findViewById(R.id.tvOption1Title);
        tvOption1Subtitle = view.findViewById(R.id.tvOption1Subtitle);
        tvOption2Title = view.findViewById(R.id.tvOption2Title);
        tvOption2Subtitle = view.findViewById(R.id.tvOption2Subtitle);
        btnTreasureOption1 = view.findViewById(R.id.btnTreasureOption1);
        btnTreasureOption2 = view.findViewById(R.id.btnTreasureOption2);

        // Add game button effect & click SFX helper
        UIUtils.addGameButtonEffect(btnTreasureOption1);
        UIUtils.addGameButtonEffect(btnTreasureOption2);
        UIUtils.popInView(btnTreasureOption1, 200);
        UIUtils.popInView(btnTreasureOption2, 400);

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        setupInitialUI();
        setupChoiceListeners();
    }

    // =====================================================================
    //  THIẾT LẬP UI BAN ĐẦU
    // =====================================================================

    private void setupInitialUI() {
        if (isRevealed) {
            tvTreasureStory.setText("You find an open chest that has been recently looted. A single coin remains.");
            tvOption1Title.setText("Take the coin");
            tvOption1Subtitle.setText("Gain 1 gold.");
            btnTreasureOption2.setVisibility(View.GONE);
        } else {
            tvTreasureStory.setText("This chest must have been forgotten to time, as it is brimming with loot.");
            tvOption1Title.setText("Take Items");
            tvOption1Subtitle.setText("Draw 1 loot card, & 1 potion card.");
            tvOption2Title.setText("Take Wealth");
            tvOption2Subtitle.setText("Gain d6 gold & 1 ration.");
            btnTreasureOption2.setVisibility(View.VISIBLE);
        }
    }

    // =====================================================================
    //  SỰ KIỆN CLICK CÁC LỰA CHỌN
    // =====================================================================

    private void setupChoiceListeners() {

        // ─── Nút 1 ───
        btnTreasureOption1.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();

            if (isRevealed) {
                // ═══ Mặt 1: Take the coin → Gain 1 gold → chỉ updateHUD + exit ═══
                player.modifyGold(1);
                Log.d(TAG, "✓ Mặt 1 - Take the coin: Gold +1. Tổng Gold: " + player.getGold());

                // ===== ENVIRONMENT PASSIVE: Thưởng thêm khi giải quyết Treasure =====
                applyEnvironmentTreasureBonus();

                playSFX("sfx_stat_up_gold");
                updateHUDAndExit();

            } else {
                // ═══ Mặt 2: Take Items → Draw 1 loot + 1 potion (via RewardDialog) ═══
                Log.d(TAG, "✓ Mặt 2 - Take Items: 1 Loot + 1 Potion qua RewardDialog");

                // ===== ENVIRONMENT PASSIVE: Tính thêm potion/gold cho RewardDialog =====
                int envBonusPotion = 0;
                int envBonusGold = 0;
                MainActivity mainActivity = (MainActivity) getActivity();
                if (mainActivity != null && mainActivity.currentEnvironment != null) {
                    String envId = mainActivity.currentEnvironment.id;
                    if ("environment_01".equals(envId) || "environment_04".equals(envId)) {
                        envBonusPotion += 1;
                        Log.d(TAG, "🌍 Environment: +1 Potion (Treasure bonus)");
                    }
                    if ("environment_02".equals(envId)) {
                        envBonusGold += 2;
                        Log.d(TAG, "🌍 The Shadow: +2 Gold (Treasure bonus)");
                    }
                    if ("environment_07".equals(envId)) {
                        envBonusGold += 1;
                        Log.d(TAG, "🌍 The Abandoned: +1 Gold (Treasure bonus)");
                    }
                    if ("environment_09".equals(envId)) {
                        player.modifyBlessing(1);
                        Log.d(TAG, "🌍 The Watch: +1 Blessing (Treasure bonus)");
                    }
                }

                FragmentManager fm = getParentFragmentManager();
                GameMainFragment.popWithDoorTransition(this);

                ChestRevealDialogFragment chest = ChestRevealDialogFragment.newInstance(
                        1, 1 + envBonusPotion, envBonusGold, 0);
                chest.setShouldPopEventOnDismiss(false);
                chest.show(fm, "ChestReveal");
            }
        });

        // ─── Nút 2 (chỉ hiện khi isRevealed == false) ───
        btnTreasureOption2.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();

            // ═══ Mặt 2: Take Wealth → Đổ 1 viên xúc xắc 3D d6 gold + 1 ration ═══
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                mainActivity.triggerGlobalDiceRoll(1, results -> {
                    mainActivity.hideGlobalDice();
                    int rolledGold = results[0];

                    player.modifyGold(rolledGold);
                    player.modifyRation(1);
                    Log.d(TAG, "✓ Mặt 2 - Take Wealth: Rolled " + rolledGold
                            + " Gold, +1 Ration. Tổng Gold: " + player.getGold()
                            + ", Tổng Ration: " + player.getRation());

                    // ===== ENVIRONMENT PASSIVE: Thưởng thêm khi giải quyết Treasure =====
                    applyEnvironmentTreasureBonus();

                    playSFX("sfx_stat_up_gold");
                    updateHUDAndExit();
                }, false);
            }
        });
    }

    // =====================================================================
    //  ENVIRONMENT PASSIVE: Thưởng thêm khi giải quyết Treasure
    // =====================================================================

    /**
     * Áp dụng hiệu ứng Environment khi giải quyết cửa Treasure.
     * Dùng cho các nhánh KHÔNG đi qua RewardDialog (Mặt 1 + Mặt 2 Take Wealth).
     *
     * env_01 (Sanctum) / env_04 (Frostglen) → +1 Potion (add trực tiếp vào inventory)
     * env_02 (Shadow) → +2 Gold
     * env_07 (Abandoned) → +1 Gold
     * env_09 (Watch) → +1 Blessing
     */
    private void applyEnvironmentTreasureBonus() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentEnvironment == null) return;

        String envId = mainActivity.currentEnvironment.id;

        if ("environment_01".equals(envId) || "environment_04".equals(envId)) {
            // +1 Potion: bốc 1 potion từ deck và thêm vào inventory
            if (!mainActivity.potionDrawDeck.isEmpty()) {
                GameDataModels.PotionData potion = mainActivity.potionDrawDeck.remove(0);
                player.addItemToInventory(potion);
                triggerItemPickupAnimation(potion);
                Log.d(TAG, "🌍 Environment: +1 Potion → " + potion.name);
            } else {
                Log.w(TAG, "🌍 Environment: Hết Potion trong deck!");
            }
        }
        if ("environment_02".equals(envId)) {
            player.modifyGold(2);
            Log.d(TAG, "🌍 The Shadow: +2 Gold (Treasure bonus)");
        }
        if ("environment_07".equals(envId)) {
            player.modifyGold(1);
            Log.d(TAG, "🌍 The Abandoned: +1 Gold (Treasure bonus)");
        }
        if ("environment_09".equals(envId)) {
            player.modifyBlessing(1);
            Log.d(TAG, "🌍 The Watch: +1 Blessing (Treasure bonus)");
        }
    }

    // =====================================================================
    //  CẬP NHẬT HUD & THOÁT
    // =====================================================================

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }

    private void updateHUDAndExit() {
        if (!isAdded()) return;
        updateHUD();
        getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
        GameMainFragment.popWithDoorTransition(this);
    }

    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    /** Phát animation item bay vào btnInventory (null-safe). */
    private void triggerItemPickupAnimation(GameDataModels.Card item) {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).animateItemPickup(item);
        }
    }

    // =====================================================================
    //  KHÓA NÚT (TRÁNH BẤM DOUBLE)
    // =====================================================================

    private void lockAllButtons() {
        btnTreasureOption1.setEnabled(false);
        btnTreasureOption2.setEnabled(false);
        btnTreasureOption1.setAlpha(0.4f);
        btnTreasureOption2.setAlpha(0.4f);
    }
}
