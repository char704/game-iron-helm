package com.example.ironhelmmobile;

import android.os.Bundle;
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
 * CampFragment - Sự kiện Cắm trại (Campsite)
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 3 nút lựa chọn.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 */
public class CampFragment extends Fragment {

    private static final String TAG = "CAMP";

    // ============ UI ============
    private ImageView imgCampArt;
    private LinearLayout btnCampCook;
    private LinearLayout btnCampSearch;
    private LinearLayout btnCampRest;

    // ============ Data ============
    private Player player;

    public CampFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_camp, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "CampFragment đã được khởi tạo");

        // ============ 1. Ánh xạ UI ============
        imgCampArt = view.findViewById(R.id.imgCampArt);
        btnCampCook = view.findViewById(R.id.btnCampCook);
        btnCampSearch = view.findViewById(R.id.btnCampSearch);
        btnCampRest = view.findViewById(R.id.btnCampRest);

        UIUtils.addGameButtonEffect(btnCampCook);
        UIUtils.addGameButtonEffect(btnCampSearch);
        UIUtils.addGameButtonEffect(btnCampRest);
        UIUtils.popInView(btnCampCook,   200);
        UIUtils.popInView(btnCampSearch, 400);
        UIUtils.popInView(btnCampRest,   600);

        // ============ 2. Lấy Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ============ 3. Kiểm tra Environment ============
        String envId = getCurrentEnvironmentId();

        // env_09 (Watch): Vừa bước vào Camp → +1 Curse ngay lập tức
        if ("environment_09".equals(envId)) {
            player.modifyCurse(1);
            Log.d(TAG, "🌍 Watch: Bước vào Camp → +1 Curse. Tổng Curse: " + player.getCurse());
            updateHUD();

            GameMainFragment gameMain = getGameMainFragment();
            if (gameMain != null) {
                gameMain.showBigMessage("CURSE +1!");
            }
        }

        // env_04 (Frostglen) HOẶC env_06 (Parched): Disable nút Search for Food
        if ("environment_04".equals(envId) || "environment_06".equals(envId)) {
            btnCampSearch.setEnabled(false);
            btnCampSearch.setAlpha(0.4f);
            Log.d(TAG, "🌍 " + envId + ": Không thể Search for Food (môi trường khắc nghiệt)");
        }

        // ============ LOOT: Flask (loot_68) — recharge when entering camp ============
        if (player.hasItem("loot_68") && player.usedItemsThisLevel.contains("loot_68")) {
            player.usedItemsThisLevel.remove("loot_68");
            Log.d(TAG, "🍶 Flask recharged at camp!");
        }

        // ============ 4. Gắn sự kiện click cho 3 nút ============
        setupChoiceListeners();
    }

    // =====================================================================
    //  SỰ KIỆN CLICK 3 LỰA CHỌN
    // =====================================================================

    private void setupChoiceListeners() {

        // ─── 1. Cook: Tiêu 1 Ration → +3 Energy ───
        btnCampCook.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            if (player.getRation() < 1) {
                Toast.makeText(getContext(), "Not enough rations!", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "✗ Cook thất bại: Ration = " + player.getRation());
                return;
            }
            lockAllButtons();
            int energyGain = 3;
            if (player.hasSkill("skill_11")) {
                energyGain += 2;
                Log.d(TAG, "🌿 Herbalism: +2 bonus Energy from cooking");
            }
            if (player.hasItem("loot_13")) {
                energyGain += 2;
                Log.d(TAG, "📖 Cookbook: +2 bonus Energy from cooking");
            }
            player.modifyRation(-1);
            player.modifyEnergy(energyGain);
            Log.d(TAG, "✓ Cook: Ration -1, Energy +" + energyGain);
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Cooked: Ration -1, Energy +" + energyGain, Toast.LENGTH_SHORT).show();
            }
            playSFX("sfx_stat_up_health");
            updateHUDAndExit();
        });

        // ─── 2. Search: +1 Ration, +1 Gold ───
        btnCampSearch.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();
            int rationGain = 1;
            int goldGain = 1;

            // env_08 (Bogland): Bonus +1 Ration khi Search for Food
            String envId = getCurrentEnvironmentId();
            if ("environment_08".equals(envId)) {
                rationGain += 1;
                Log.d(TAG, "🌍 Bogland bonus: +1 Ration bổ sung");
            }

            player.modifyRation(rationGain);
            player.modifyGold(goldGain);
            Log.d(TAG, "✓ Search: Ration +" + rationGain + ", Gold +" + goldGain);
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Found " + rationGain + " ration(s) and " + goldGain + " gold.", Toast.LENGTH_SHORT).show();
            }
            playSFX("sfx_stat_up_ration");
            updateHUDAndExit();
        });

        // ─── 3. Rest: Tiêu 1 Ration → +3 HP, -1 Poison ───
        btnCampRest.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            if (player.getRation() < 1) {
                Toast.makeText(getContext(), "Not enough rations!", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "✗ Rest thất bại: Ration = " + player.getRation());
                return;
            }
            lockAllButtons();
            int hpGain = 3;
            player.modifyRation(-1);
            if (player.hasItem("loot_72")) {
                hpGain += 1;
                Log.d(TAG, "🎒 Large Backpack: +1 bonus HP from resting");
            }
            player.modifyHp(hpGain);
            player.modifyPoison(-1);
            Log.d(TAG, "✓ Rest: Ration -1, HP +" + hpGain + ", Poison -1");
            if (isAdded() && getContext() != null) {
                Toast.makeText(getContext(), "Rested: HP +" + hpGain + ", Poison -1, Ration -1", Toast.LENGTH_SHORT).show();
            }
            playSFX("sfx_stat_up_health");
            updateHUDAndExit();
        });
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
    //  KHÓA NÚT (TRÁNH BẤM DOUBLE)
    // =====================================================================

    /**
     * Disable cả 3 nút lựa chọn sau khi người chơi đã chọn thành công.
     */
    private void lockAllButtons() {
        btnCampCook.setEnabled(false);
        btnCampSearch.setEnabled(false);
        btnCampRest.setEnabled(false);

        // Làm mờ các nút đã khóa
        btnCampCook.setAlpha(0.4f);
        btnCampSearch.setAlpha(0.4f);
        btnCampRest.setAlpha(0.4f);
    }
}
