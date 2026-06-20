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
import androidx.fragment.app.FragmentManager;

/**
 * LabyrinthFragment - Sự kiện Mê Cung (Labyrinth)
 *
 *   isRevealed == true  (Mặt 1 — dễ hơn, thưởng Gold):
 *     Nút 1: Discard 1 ration → Gain 1 gold
 *     Nút 2: Lose 3 HP → Gain 1 gold
 *
 *   isRevealed == false (Mặt 2 — khó hơn, thưởng Potion):
 *     Nút 1: Discard up to 2 rations, lose 3 HP per missing → Gain 1 potion
 *     Nút 2: Lose 6 HP → Gain 1 potion
 */
public class LabyrinthFragment extends Fragment {

    private static final String TAG = "LABYRINTH";
    private static final String ARG_IS_REVEALED = "arg_is_revealed";

    private ImageView imgLabyrinthArt;
    private TextView tvLabyrinthStory;
    private TextView tvUseRationSubtitle;
    private TextView tvTakeDamageSubtitle;
    private LinearLayout btnUseRation;
    private LinearLayout btnTakeDamage;

    private Player player;
    private boolean isRevealed;

    public LabyrinthFragment() {}

    public static LabyrinthFragment newInstance(boolean isRevealed) {
        LabyrinthFragment fragment = new LabyrinthFragment();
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
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_labyrinth, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        imgLabyrinthArt = view.findViewById(R.id.imgLabyrinthArt);
        tvLabyrinthStory = view.findViewById(R.id.tvLabyrinthStory);
        tvUseRationSubtitle = view.findViewById(R.id.tvUseRationSubtitle);
        tvTakeDamageSubtitle = view.findViewById(R.id.tvTakeDamageSubtitle);
        btnUseRation = view.findViewById(R.id.btnUseRation);
        btnTakeDamage = view.findViewById(R.id.btnTakeDamage);

        UIUtils.addGameButtonEffect(btnUseRation);
        UIUtils.addGameButtonEffect(btnTakeDamage);
        UIUtils.popInView(btnUseRation,  200);
        UIUtils.popInView(btnTakeDamage, 400);

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) return;
        player = mainActivity.currentPlayer;

        setupInitialUI();
        setupChoiceListeners();
    }

    private void setupInitialUI() {
        // ═══ Kiểm tra Environment Plateaus: +1 ration cost ═══
        String envId = getCurrentEnvironmentId();
        boolean isPlateaus = "environment_05".equals(envId);

        if (isRevealed) {
            tvLabyrinthStory.setText("Surely your cunning will see you out of this wizard's maze!");
            if (isPlateaus) {
                tvUseRationSubtitle.setText("Discard 2 rations (Plateaus +1). Gain 1 gold.");
            } else {
                tvUseRationSubtitle.setText("Discard 1 ration. Gain 1 gold.");
            }
            tvTakeDamageSubtitle.setText("Lose 3 health. Gain 1 gold.");
        } else {
            tvLabyrinthStory.setText("Drat! You cannot seem to find your way out!");
            if (isPlateaus) {
                tvUseRationSubtitle.setText("Discard up to 3 rations (Plateaus +1). Lose 3 HP per missing ration. Gain 1 potion.");
            } else {
                tvUseRationSubtitle.setText("Discard up to 2 rations. Lose 3 HP per missing ration. Gain 1 potion.");
            }
            tvTakeDamageSubtitle.setText("Lose 6 health. Gain 1 potion.");
        }
    }

    // =====================================================================
    //  SỰ KIỆN CLICK
    // =====================================================================

    private void setupChoiceListeners() {
        // ═══ Kiểm tra Environment Plateaus: +1 ration cost ═══
        String envId = getCurrentEnvironmentId();
        int extraRationCost = "environment_05".equals(envId) ? 1 : 0;

        // ═══ Explorer's Map (loot_12): -1 ration cost ═══
        int mapDiscount = (player != null && player.hasItem("loot_12")) ? 1 : 0;

        if (isRevealed) {
            // ═══ MẶT 1: Thưởng Gold (chỉ cộng vàng → không cần dialog) ═══

            // Nút 1: Discard 1 (+extra) ration, Gain 1 gold
            btnUseRation.setOnClickListener(v -> {
                playSFX("sfx_btn_click");
                lockAllButtons();
                int rationNeeded = Math.max(0, 1 + extraRationCost - mapDiscount);
                if (player.getRation() >= rationNeeded) {
                    player.modifyRation(-rationNeeded);
                    player.modifyGold(1);
                    Log.d(TAG, "✓ Mặt 1 - Use Ration: Ration -" + rationNeeded + ", Gold +1");
                    if (extraRationCost > 0) Log.d(TAG, "🌍 Plateaus: +1 Ration chi phí thêm");
                    if (mapDiscount > 0) Log.d(TAG, "🗺️ Explorer's Map: -1 Ration cost");
                    playSFX("sfx_stat_up_gold");
                    updateHUD();
                    if (isAdded() && getContext() != null) {
                        Toast.makeText(getContext(), "Used " + rationNeeded + " ration(s). +1 Gold.", Toast.LENGTH_SHORT).show();
                    }
                    if (player.getCurrentHp() <= 0) { handleGameOver(); }
                    else { updateHUDAndExit(); }
                } else {
                    Toast.makeText(requireContext(), "Not enough rations! (Need " + rationNeeded + ")", Toast.LENGTH_SHORT).show();
                    unlockAllButtons();
                }
            });

            // Nút 2: Lose 3 HP, Gain 1 gold
            btnTakeDamage.setOnClickListener(v -> {
                playSFX("sfx_btn_click");
                lockAllButtons();
                player.modifyHp(-3);
                player.modifyGold(1);
                Log.d(TAG, "✓ Mặt 1 - Take Damage: HP -3, Gold +1. HP còn: " + player.getCurrentHp());
                updateHUD();
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Lost 3 HP. +1 Gold.", Toast.LENGTH_SHORT).show();
                }
                if (player.getCurrentHp() <= 0) { handleGameOver(); }
                else { updateHUDAndExit(); }
            });

        } else {
            // ═══ MẶT 2: Thưởng Potion → giữ RewardDialog ═══

            // Nút 1: Discard up to 2 (+extra) rations, 3 HP per missing, Gain 1 potion
            btnUseRation.setOnClickListener(v -> {
                playSFX("sfx_btn_click");
                lockAllButtons();
                int needed = Math.max(0, 2 + extraRationCost - mapDiscount);
                int available = player.getRation();
                int toDiscard = Math.min(needed, available);
                int missingRation = needed - toDiscard;
                int healthLost = missingRation * 3;

                if (toDiscard > 0) player.modifyRation(-toDiscard);
                if (healthLost > 0) player.modifyHp(-healthLost);

                Log.d(TAG, "✓ Mặt 2 - Use Ration: Ration -" + toDiscard
                        + ", HP -" + healthLost + ", HP còn: " + player.getCurrentHp());
                if (extraRationCost > 0) Log.d(TAG, "🌍 Plateaus: +1 Ration chi phí thêm (cần " + needed + ")");

                updateHUD();
                if (player.getCurrentHp() <= 0) {
                    handleGameOver();
                } else {
                    // Pop rồi mở RewardDialog để bốc 1 Potion
                    if (!isAdded()) return;
                    FragmentManager fm = getParentFragmentManager();
                    GameMainFragment.popWithDoorTransition(this);
                    if (isAdded() && getContext() != null) {
                        Toast.makeText(getContext(), "Used " + toDiscard + " ration(s), lost " + healthLost + " HP. You get 1 Potion.", Toast.LENGTH_SHORT).show();
                    }
                    RewardDialogFragment rewardDialog = new RewardDialogFragment(0, 1, 0, 0);
                    rewardDialog.setShouldPopEventOnDismiss(false);
                    rewardDialog.show(fm, "RewardDialog");
                }
            });

            // Nút 2: Lose 6 HP, Gain 1 potion
            btnTakeDamage.setOnClickListener(v -> {
                playSFX("sfx_btn_click");
                lockAllButtons();
                player.modifyHp(-6);
                Log.d(TAG, "✓ Mặt 2 - Take Damage: HP -6. HP còn: " + player.getCurrentHp());

                updateHUD();
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Lost 6 HP. You get 1 Potion.", Toast.LENGTH_SHORT).show();
                }
                if (player.getCurrentHp() <= 0) {
                    handleGameOver();
                } else {
                    if (!isAdded()) return;
                    FragmentManager fm = getParentFragmentManager();
                    GameMainFragment.popWithDoorTransition(this);
                    RewardDialogFragment rewardDialog = new RewardDialogFragment(0, 1, 0, 0);
                    rewardDialog.setShouldPopEventOnDismiss(false);
                    rewardDialog.show(fm, "RewardDialog");
                }
            });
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
        Log.d(TAG, "💀 Player chết trong Labyrinth! HP = " + player.getCurrentHp());
        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }

    // =====================================================================
    //  KHÓA / MỞ NÚT
    // =====================================================================

    private void lockAllButtons() {
        btnUseRation.setEnabled(false);
        btnTakeDamage.setEnabled(false);
        btnUseRation.setAlpha(0.4f);
        btnTakeDamage.setAlpha(0.4f);
    }

    private void unlockAllButtons() {
        btnUseRation.setEnabled(true);
        btnTakeDamage.setEnabled(true);
        btnUseRation.setAlpha(1.0f);
        btnTakeDamage.setAlpha(1.0f);
    }
}
