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

/**
 * FalseIdolFragment - Sự kiện Thần Tượng Giả (False Idol)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 4 nút lựa chọn.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 */
public class FalseIdolFragment extends Fragment {

    private static final String TAG = "FALSE_IDOL";
    private static final long EXIT_DELAY = 800;

    // ============ UI ============
    private ImageView imgFalseIdolArt;
    private LinearLayout btnIdolPower;
    private LinearLayout btnIdolWealth;
    private LinearLayout btnIdolLife;
    private LinearLayout btnIdolIgnore;

    // ============ Data ============
    private Player player;
    private Handler handler;

    public FalseIdolFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_false_idol, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "FalseIdolFragment đã được khởi tạo");

        handler = new Handler(Looper.getMainLooper());

        // ============ 1. Ánh xạ UI ============
        imgFalseIdolArt = view.findViewById(R.id.imgFalseIdolArt);
        btnIdolPower = view.findViewById(R.id.btnIdolPower);
        btnIdolWealth = view.findViewById(R.id.btnIdolWealth);
        btnIdolLife = view.findViewById(R.id.btnIdolLife);
        btnIdolIgnore = view.findViewById(R.id.btnIdolIgnore);

        UIUtils.addGameButtonEffect(btnIdolPower);
        UIUtils.addGameButtonEffect(btnIdolWealth);
        UIUtils.addGameButtonEffect(btnIdolLife);
        UIUtils.addGameButtonEffect(btnIdolIgnore);
        UIUtils.popInView(btnIdolPower,  200);
        UIUtils.popInView(btnIdolWealth, 400);
        UIUtils.popInView(btnIdolLife,   800);
        UIUtils.popInView(btnIdolIgnore, 1000);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ============ 3. Gắn sự kiện click cho 4 nút ============
        setupChoiceListeners();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK 4 LỰA CHỌN
    // =====================================================================

    private void setupChoiceListeners() {

        // ─── 1. Beg for Power: Morality -1, Energy +2, bốc 1 Loot ───
        btnIdolPower.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyMorality(-1);
            player.modifyEnergy(2);
            Log.d(TAG, "✓ Beg for Power: Morality -1, Energy +2, +1 Loot card");

            // Lưu FM reference trước khi pop (fragment sắp bị detach)
            FragmentManager fm = getParentFragmentManager();

            // Show toast and then pop/show RewardDialog
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Energy +2, Morality -1. You get 1 Loot card.", Toast.LENGTH_SHORT).show();
            }
            // Pop FalseIdolFragment before showing reward dialog
            GameMainFragment.popWithDoorTransition(this);
            RewardDialogFragment rewardDialog = new RewardDialogFragment(1, 0, 0, 0);
            rewardDialog.setShouldPopEventOnDismiss(false);
            rewardDialog.show(fm, "RewardDialog");
        });

        // ─── 2. Beg for Wealth: Morality -1, 2 Gold + 1 Potion (qua RewardDialog) ───
        btnIdolWealth.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyMorality(-1);
            Log.d(TAG, "✓ Beg for Wealth: Morality -1, +2 Gold, +1 Potion card");

            FragmentManager fm = getParentFragmentManager();

            // Pop FalseIdolFragment trước
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Morality -1. +2 Gold and +1 Potion.", Toast.LENGTH_SHORT).show();
            }
            GameMainFragment.popWithDoorTransition(this);
            RewardDialogFragment rewardDialog = new RewardDialogFragment(0, 1, 2, 0);
            rewardDialog.setShouldPopEventOnDismiss(false);
            rewardDialog.show(fm, "RewardDialog");
        });

        // ─── 3. Beg for Your Life: Morality -1, HP +2, Ration +1 ───
        btnIdolLife.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyMorality(-1);
            player.modifyHp(2);
            player.modifyRation(1);
            Log.d(TAG, "✓ Beg for Your Life: Morality -1, HP +2, Ration +1");
            playSFX("sfx_stat_up_ration");
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "HP +2, Ration +1. Morality -1.", Toast.LENGTH_SHORT).show();
            }
            updateHUDAndExit();
        });

        // ─── 4. Ignore: Morality +1, HP -1 (có thể chết) ───
        btnIdolIgnore.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyMorality(1);
            player.modifyHp(-1);
            Log.d(TAG, "✓ Ignore: Morality +1, HP -1. HP còn: " + player.getCurrentHp());

            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Morality +1, Lost 1 HP.", Toast.LENGTH_SHORT).show();
            }
            updateHUD();
            if (player.getCurrentHp() <= 0) {
                handleGameOver();
            } else {
                handler.postDelayed(() -> {
                    if (isAdded()) {
                        getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                        GameMainFragment.popWithDoorTransition(this);
                    }
                }, EXIT_DELAY);
            }
        });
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

        // ── Delay trước khi close ──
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

    /**
     * Xử lý khi Player chết (HP <= 0) do Ignore the False Idol.
     * Dùng Activity-level FM vì FalseIdolFragment là nested fragment.
     */
    private void handleGameOver() {
        if (!isAdded()) return;

        Toast.makeText(requireContext(), "💀 Game Over!", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "💀 Player chết do False Idol! HP = " + player.getCurrentHp());

        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }

    // =====================================================================
    //  KHÓA NÚT (TRÁNH BẤM DOUBLE)
    // =====================================================================

    /**
     * Disable cả 4 nút lựa chọn sau khi người chơi đã chọn.
     */
    private void lockAllButtons() {
        btnIdolPower.setEnabled(false);
        btnIdolWealth.setEnabled(false);
        btnIdolLife.setEnabled(false);
        btnIdolIgnore.setEnabled(false);

        btnIdolPower.setAlpha(0.4f);
        btnIdolWealth.setAlpha(0.4f);
        btnIdolLife.setAlpha(0.4f);
        btnIdolIgnore.setAlpha(0.4f);
    }
}
