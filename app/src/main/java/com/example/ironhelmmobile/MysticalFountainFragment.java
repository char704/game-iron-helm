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
import androidx.fragment.app.FragmentManager;

import java.util.Collections;

/**
 * MysticalFountainFragment - Sự kiện Suối Thần Bí (Mystical Fountain)
 *
 * Khi bấm "Drink from the Fountain", đổ xúc xắc 3D toàn cục:
 *   1 → Draw enemy (+ dungeonLevel HP) → mở CombatFragment
 *   2 → Gain 1 poison
 *   3 → Gain 1 gold
 *   4 → Gain 3 health
 *   5 → Gain 1 potion (via RewardDialog)
 *   6 → Gain blessing = dungeonLevel
 */
public class MysticalFountainFragment extends Fragment {

    private static final String TAG = "MYSTICAL_FOUNTAIN";
    private static final long EXIT_DELAY = 800; // Delay trước khi close

    private ImageView imgFountainArt;
    private LinearLayout btnDrinkFountain;
    private Player player;
    private Handler handler;

    public MysticalFountainFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mystical_fountain, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "MysticalFountainFragment đã được khởi tạo");

        handler = new Handler(Looper.getMainLooper());

        imgFountainArt = view.findViewById(R.id.imgFountainArt);
        btnDrinkFountain = view.findViewById(R.id.btnDrinkFountain);

        UIUtils.addGameButtonEffect(btnDrinkFountain);
        UIUtils.popInView(btnDrinkFountain, 200);

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        setupDrinkListener();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK NÚT DRINK
    // =====================================================================

    private void setupDrinkListener() {
        btnDrinkFountain.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            btnDrinkFountain.setEnabled(false);
            btnDrinkFountain.setAlpha(0.4f);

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

    private void handleDiceResult(int roll) {
        Log.d(TAG, "🎲 Tung d6 → Kết quả: " + roll);

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || player == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc Player null!");
            return;
        }
        int dungeonLevel = player.dungeonLevel;

        switch (roll) {

            // ─── Case 1: Enemy → mở CombatFragment (không hiện dialog) ───
            case 1: {
                Log.d(TAG, "⚔️ Case 1 (Enemy): Bốc quái vật + cộng dungeonLevel vào HP");

                if (mainActivity.monsterDrawDeck.isEmpty()) {
                    mainActivity.monsterDrawDeck.addAll(mainActivity.monsterDiscardDeck);
                    mainActivity.monsterDiscardDeck.clear();
                    Collections.shuffle(mainActivity.monsterDrawDeck);
                }

                if (mainActivity.monsterDrawDeck.isEmpty()) {
                    Log.e(TAG, "❌ No monsters left!");
                    Toast.makeText(requireContext(), "No monsters left!", Toast.LENGTH_SHORT).show();
                    updateHUDAndExit();
                    return;
                }

                GameDataModels.MonsterData monster = mainActivity.monsterDrawDeck.remove(0);
                monster.hp += dungeonLevel;
                Log.d(TAG, "✓ Bốc quái: " + monster.name + " | HP: " + monster.hp);
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Mystical Fountain: Encountered " + monster.name + " (HP: " + monster.hp + ")", Toast.LENGTH_SHORT).show();
                }

                // Pop MysticalFountainFragment, trả quái lại đầu deck, mở CombatFragment
                if (!isAdded()) return;
                FragmentManager fm = getParentFragmentManager();
                GameMainFragment.popWithDoorTransition(this);
                mainActivity.monsterDrawDeck.add(0, monster);
                CombatFragment combatFragment = CombatFragment.newInstance("skirmish", false);
                fm.beginTransaction()
                        .replace(R.id.eventFragmentContainer, combatFragment)
                        .addToBackStack(null)
                        .commit();
                break;
            }

            // ─── Case 2: Poison ───
            case 2: {
                player.modifyPoison(1);
                Log.d(TAG, "☠️ Case 2 (Poison): +1 Poison. Tổng: " + player.getPoison());
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Mystical Fountain: +1 Poison", Toast.LENGTH_SHORT).show();
                updateHUD();
                if (player.isGameOver()) {
                    handleGameOver();
                } else {
                    updateHUDAndExit();
                }
                break;
            }

            // ─── Case 3: Gold (chỉ cộng vàng → không cần dialog) ───
            case 3: {
                player.modifyGold(1);
                Log.d(TAG, "💰 Case 3 (Gold): +1 Gold. Tổng: " + player.getGold());
                playSFX("sfx_stat_up_gold");
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Mystical Fountain: +1 Gold", Toast.LENGTH_SHORT).show();
                updateHUDAndExit();
                break;
            }

            // ─── Case 4: Health ───
            case 4: {
                player.modifyHp(3);
                Log.d(TAG, "❤ Case 4 (Health): +3 HP. HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
                playSFX("sfx_stat_up_health");
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Mystical Fountain: +3 HP", Toast.LENGTH_SHORT).show();
                updateHUDAndExit();
                break;
            }

            // ─── Case 5: Potion → giữ RewardDialog vì nhận potion card ───
            case 5: {
                Log.d(TAG, "🧪 Case 5 (Potion): Bốc 1 Potion qua RewardDialog");
                if (!isAdded()) return;
                FragmentManager fm5 = getParentFragmentManager();
                GameMainFragment.popWithDoorTransition(this);
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Mystical Fountain: You received a Potion", Toast.LENGTH_SHORT).show();
                RewardDialogFragment rewardDialog = new RewardDialogFragment(0, 1, 0, 0);
                rewardDialog.setShouldPopEventOnDismiss(false);
                rewardDialog.show(fm5, "RewardDialog");
                break;
            }

            // ─── Case 6: Blessing ───
            case 6: {
                player.modifyBlessing(dungeonLevel);
                Log.d(TAG, "✨ Case 6 (Blessing): +" + dungeonLevel + " Blessing. Tổng: " + player.getBlessing());
                playSFX("sfx_stat_up_blessing");
                if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Mystical Fountain: +" + dungeonLevel + " Blessing", Toast.LENGTH_SHORT).show();
                updateHUDAndExit();
                break;
            }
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

        // ── Delay trước khi close (tương tự CombatFragment) ──
        handler.postDelayed(() -> {
            if (isAdded()) {
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                GameMainFragment.popWithDoorTransition(this);
            }
        }, EXIT_DELAY);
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
        Log.d(TAG, "💀 Player chết do Suối Thần Bí! Poison=" + player.getPoison()
                + " >= HP=" + player.getCurrentHp());
        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }
}
