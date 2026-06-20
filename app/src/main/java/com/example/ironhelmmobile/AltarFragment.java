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
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Random;

/**
 * AltarFragment - Sự kiện Bàn thờ (Altar)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 4 nút lựa chọn.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 */
public class AltarFragment extends Fragment {

    private static final String TAG = "ALTAR";

    // ============ UI ============
    private ImageView imgAltarArt;
    private TextView tvAltarStory;
    private LinearLayout btnAltarBlessing;
    private LinearLayout btnAltarStrength;
    private LinearLayout btnAltarHealing;
    private LinearLayout btnAltarFavor;

    // ============ Data ============
    private Player player;
    private final Random random = new Random();

    public AltarFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_altar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "AltarFragment đã được khởi tạo");

        // ============ 1. Ánh xạ UI ============
        imgAltarArt = view.findViewById(R.id.imgAltarArt);
        tvAltarStory = view.findViewById(R.id.tvAltarStory);
        btnAltarBlessing = view.findViewById(R.id.btnAltarBlessing);
        btnAltarStrength = view.findViewById(R.id.btnAltarStrength);
        btnAltarHealing = view.findViewById(R.id.btnAltarHealing);
        btnAltarFavor = view.findViewById(R.id.btnAltarFavor);

        // Add game feel effect to altar buttons
        UIUtils.addGameButtonEffect(btnAltarBlessing);
        UIUtils.addGameButtonEffect(btnAltarStrength);
        UIUtils.addGameButtonEffect(btnAltarHealing);
        UIUtils.addGameButtonEffect(btnAltarFavor);

        // Staggered pop-in animation khi fragment xuất hiện
        UIUtils.popInView(btnAltarBlessing, 200);
        UIUtils.popInView(btnAltarStrength,  400);
        UIUtils.popInView(btnAltarHealing,   800);
        UIUtils.popInView(btnAltarFavor,     1000);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ══════════ LOOT: Faith Beads (loot_65) — +2 HP on Altar visit ══════════
        if (player.hasItem("loot_65")) {
            player.modifyHp(2);
            Log.d(TAG, "📿 Faith Beads heal you for 2 HP at the Altar.");
            android.widget.Toast.makeText(getContext(), "📿 Faith Beads heal you for 2 HP at the Altar.", android.widget.Toast.LENGTH_SHORT).show();
        }

        // ============ 3. Load nội dung từ DoorData ============
        loadAltarStory(mainActivity);

        // ============ 4. Kiểm tra Environment ============
        String envId = getCurrentEnvironmentId();

        if ("environment_03".equals(envId)) {
            // Deathgrotto: Vô hiệu hóa toàn bộ nút, hiện BigMessage, tự động thoát sau 3s
            lockAllButtons();
            Log.d(TAG, "🌍 Deathgrotto: Bàn thờ bị nguyền rủa!");

            GameMainFragment gameMain = getGameMainFragment();
            if (gameMain != null) {
                gameMain.showBigMessage("THE ALTAR IS CURSED!");
            }

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAdded()) {
                    updateHUD();
                    getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                    GameMainFragment.popWithDoorTransition(this);
                }
            }, 3000);
            return; // Không setup listener nữa
        }

        // ============ 5. Gắn sự kiện click cho 4 nút ============
        setupChoiceListeners();
    }

    // =====================================================================
    //  LOAD NỘI DUNG CÂU CHUYỆN
    // =====================================================================

    /**
     * Tìm lá bài "door_altar" trong masterData.doors để lấy nội dung eff1.
     */
    private void loadAltarStory(MainActivity mainActivity) {
        if (mainActivity.masterData != null && mainActivity.masterData.doors != null) {
            for (GameDataModels.DoorData door : mainActivity.masterData.doors) {
                if (door.imageName != null && door.imageName.contains("altar")) {
                    if (door.eff1 != null && !door.eff1.isEmpty()) {
                        tvAltarStory.setText(door.eff1);
                        Log.d(TAG, "Đã load nội dung Altar: " + door.eff1);
                    }
                    break;
                }
            }
        }
    }

    // =====================================================================
    //  SỰ KIỆN CLICK 4 LỰA CHỌN
    // =====================================================================

    private void setupChoiceListeners() {

        // ─── 1. A Blessing: +1 Blessing ───
        btnAltarBlessing.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            int blessingAmount = 1; // Base
                String envId = getCurrentEnvironmentId();
                if ("environment_06".equals(envId)) {
                    blessingAmount += 2;
                    Log.d(TAG, "✓ Parched bonus: +2 Blessing");
                }
                if (player.hasItem("loot_61")) {
                    blessingAmount += 1;
                    Log.d(TAG, "✓ Brooch of Penance: +1 Blessing");
                }
                if (player.hasSkill("skill_04")) {
                    blessingAmount += 1;
                    Log.d(TAG, "✓ Divinity: A Blessing → Blessing +2");
                }
                player.modifyBlessing(blessingAmount);
                Log.d(TAG, "✓ Chọn: A Blessing → Blessing +" + blessingAmount);
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Blessing +" + blessingAmount, Toast.LENGTH_SHORT).show();
                }

            applyEnvironmentRewardBonus();
            playSFX("sfx_stat_up_blessing");
            updateHUDAndExit();
        });

        // ─── 2. Strength: +2 Energy ───
        btnAltarStrength.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyEnergy(2);
            Log.d(TAG, "✓ Chọn: Strength → Energy +2");
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Energy +2", Toast.LENGTH_SHORT).show();
            }
            applyEnvironmentRewardBonus();
            playSFX("sfx_stat_up_all");
            updateHUDAndExit();
        });

        // ─── 3. Healing: Giảm Poison (roll D6 - D6, min 0) ───
        btnAltarHealing.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();

            int oldPoison = player.getPoison();
            if (oldPoison > 0) {
                player.modifyPoison(-oldPoison);
                Log.d(TAG, "✓ Chọn: Healing → Cured all " + oldPoison + " Poison");
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "All Poison cured! (" + oldPoison + ")", Toast.LENGTH_SHORT).show();
                }
            } else {
                Log.d(TAG, "✓ Chọn: Healing → No Poison to cure");
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "No Poison to cure", Toast.LENGTH_SHORT).show();
                }
            }


            applyEnvironmentRewardBonus();
            playSFX("sfx_stat_up_health");
            updateHUDAndExit();
        });

        // ─── 4. Divine Favor: +1 Morality ───
        btnAltarFavor.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            player.modifyMorality(1);
            Log.d(TAG, "✓ Chọn: Divine Favor → Morality +1");
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Morality +1", Toast.LENGTH_SHORT).show();
            }

            applyEnvironmentRewardBonus();
            playSFX("sfx_stat_up_all");
            updateHUDAndExit();
        });
    }

    // =====================================================================
    //  ENVIRONMENT BONUS KHI NHẬN THƯỞNG
    // =====================================================================

    /**
     * Áp dụng bonus từ Environment khi nhận bất kỳ phần thưởng nào từ Altar.
     */
    private void applyEnvironmentRewardBonus() {
        String envId = getCurrentEnvironmentId();
        if (envId == null) return;

        // env_01 (Sanctum): +3 HP
        if ("environment_01".equals(envId)) {
            player.modifyHp(3);
            Log.d(TAG, "🌍 Sanctum bonus: +3 HP");
        }

        // env_05 (Plateaus): +HP bằng Morality hiện tại
        if ("environment_05".equals(envId)) {
            int moralityBonus = player.getMorality();
            if (moralityBonus > 0) {
                player.modifyHp(moralityBonus);
                Log.d(TAG, "🌍 Plateaus bonus: +" + moralityBonus + " HP (Morality)");
            }
        }

        // env_07 (Abandoned): +1 Gold
        if ("environment_07".equals(envId)) {
            player.modifyGold(1);
            Log.d(TAG, "🌍 Abandoned bonus: +1 Gold");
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

    private GameMainFragment getGameMainFragment() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            return (GameMainFragment) parent;
        }
        return null;
    }
    // =====================================================================
    //  CẬP NHẬT HUD & THOÁT
    // =====================================================================

    /**
     * Cập nhật HUD và thoát fragment ngay lập tức (không hiện dialog).
     */
    private void updateHUDAndExit() {
        if (!isAdded()) return;

        updateHUD();

        // Gửi FragmentResult để GameMainFragment biết cửa đã được giải quyết
        getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());

        // Quay lại bàn chơi chính
        GameMainFragment.popWithDoorTransition(this);
    }

    /**
     * Gọi hàm updateHUD() của GameMainFragment cha (parent fragment).
     */
    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    // =====================================================================
    //  KHÓA NÚT (TRÁNH BẤM DOUBLE)
    // =====================================================================

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }

    /**
     * Disable cả 4 nút lựa chọn sau khi người chơi đã chọn.
     */
    private void lockAllButtons() {
        btnAltarBlessing.setEnabled(false);
        btnAltarStrength.setEnabled(false);
        btnAltarHealing.setEnabled(false);
        btnAltarFavor.setEnabled(false);

        // Làm mờ các nút đã khóa
        btnAltarBlessing.setAlpha(0.4f);
        btnAltarStrength.setAlpha(0.4f);
        btnAltarHealing.setAlpha(0.4f);
        btnAltarFavor.setAlpha(0.4f);
    }
}
