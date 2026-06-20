package com.example.ironhelmmobile;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

/**
 * SkillSelectionDialog - Dialog chọn 1 kỹ năng mới để học (Level Up).
 * Rút tối đa 3 lá từ skillDrawDeck, hiển thị cho người chơi chọn.
 * Khi xác nhận:
 *   - Trừ 3 XP
 *   - Thêm skill vào inventory
 *   - Tăng 2 Max HP, hồi 2 HP, tăng 2 Energy
 *   - Đưa các skill không chọn vào skillDiscardDeck
 */
public class SkillSelectionDialog extends BaseImmersiveDialogFragment {

    private static final String TAG = "SKILL_SELECT";

    // ============ UI ============
    private TextView tvSkillDialogTitle;
    private TextView tvLevelUpInfo;
    private ImageView imgSkill1;
    private ImageView imgSkill2;
    private ImageView imgSkill3;
    private TextView tvSelectedSkillName;
    private TextView tvSelectedSkillDesc;
    private Button btnConfirmSkill;
    private Button btnCancelSkill;

    // ============ Data ============
    private Player player;
    private MainActivity mainActivity;

    /** Danh sách skill rút được (tối đa 3) */
    private List<GameDataModels.SkillData> drawnSkills = new ArrayList<>();

    /** Skill đang được chọn (null = chưa chọn) */
    private GameDataModels.SkillData selectedSkill = null;

    /** Index đang chọn: -1 = chưa chọn */
    private int selectedIndex = -1;

    /** Mảng ImageView để dễ duyệt */
    private ImageView[] skillViews;

    public SkillSelectionDialog() {
        // Constructor rỗng bắt buộc
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setCancelable(false);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        // Configure window: no title and slide-top animations (background handled by base)
        Window window = dialog.getWindow();
        if (window != null) {
            window.requestFeature(Window.FEATURE_NO_TITLE);
            // Apply window animation style defined in res/values/themes.xml
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.windowAnimations = R.style.DialogAnimation_SlideTop;
            window.setAttributes(params);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_skill_selection, container, false);

        // ============ 1. Ánh xạ UI ============
        tvSkillDialogTitle = view.findViewById(R.id.tvSkillDialogTitle);
        tvLevelUpInfo = view.findViewById(R.id.tvLevelUpInfo);
        imgSkill1 = view.findViewById(R.id.imgSkill1);
        imgSkill2 = view.findViewById(R.id.imgSkill2);
        imgSkill3 = view.findViewById(R.id.imgSkill3);
        tvSelectedSkillName = view.findViewById(R.id.tvSelectedSkillName);
        tvSelectedSkillDesc = view.findViewById(R.id.tvSelectedSkillDesc);
        btnConfirmSkill = view.findViewById(R.id.btnConfirmSkill);
        btnCancelSkill = view.findViewById(R.id.btnCancelSkill);

        skillViews = new ImageView[]{imgSkill1, imgSkill2, imgSkill3};

        // ============ 2. Lấy dữ liệu ============
        mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            player = mainActivity.currentPlayer;
            // Thêm hiệu ứng nút và SFX
            UIUtils.addGameButtonEffect(btnConfirmSkill);
            UIUtils.addGameButtonEffect(btnCancelSkill);
        } else {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            dismiss();
            return view;
        }

        // ============ 3. Rút tối đa 3 skill từ skillDrawDeck ============
        drawSkills();

        // ============ 4. Hiển thị ảnh các lá bài ============
        displaySkillCards();

        // ============ 5. Gắn sự kiện click cho các lá bài ============
        setupSkillClickListeners();

        // ============ 6. Gắn sự kiện nút Confirm & Cancel ============
        setupButtonListeners();

        return view;
    }

    // =====================================================================
    //  RÚT SKILL TỪ DECK
    // =====================================================================

    /**
     * Rút tối đa 3 lá skill từ skillDrawDeck.
     * Nếu deck rỗng thì reshuffle từ discard.
     */
    private void drawSkills() {
        drawnSkills.clear();

        for (int i = 0; i < 3; i++) {
            // Reshuffle nếu hết bài
            if (mainActivity.skillDrawDeck.isEmpty() && !mainActivity.skillDiscardDeck.isEmpty()) {
                mainActivity.skillDrawDeck.addAll(mainActivity.skillDiscardDeck);
                mainActivity.skillDiscardDeck.clear();
                java.util.Collections.shuffle(mainActivity.skillDrawDeck);
                Log.d(TAG, "✓ Đã xáo lại skill deck. Số lượng: " + mainActivity.skillDrawDeck.size());
            }

            if (!mainActivity.skillDrawDeck.isEmpty()) {
                GameDataModels.SkillData skill = mainActivity.skillDrawDeck.remove(0);
                drawnSkills.add(skill);
                Log.d(TAG, "Rút skill " + (i + 1) + ": " + skill.name);
            }
        }

        Log.d(TAG, "Đã rút " + drawnSkills.size() + " skill");
    }

    // =====================================================================
    //  HIỂN THỊ LÁ BÀI SKILL
    // =====================================================================

    /**
     * Hiển thị ảnh skill lên 3 ImageView. Ẩn ImageView thừa nếu rút < 3.
     */
    private void displaySkillCards() {
        for (int i = 0; i < 3; i++) {
            if (i < drawnSkills.size()) {
                GameDataModels.SkillData skill = drawnSkills.get(i);
                skillViews[i].setVisibility(View.VISIBLE);

                // Set ảnh (dùng br_ prefix)
                if (skill.imageName != null && !skill.imageName.isEmpty()) {
                    int resId = getResources().getIdentifier(
                            "br_" + skill.imageName, "drawable", requireContext().getPackageName());
                    if (resId != 0) {
                        skillViews[i].setImageResource(resId);
                    } else {
                        skillViews[i].setImageResource(android.R.drawable.ic_menu_gallery);
                    }
                } else {
                    skillViews[i].setImageResource(android.R.drawable.ic_menu_gallery);
                }
            } else {
                // Ẩn ImageView thừa
                skillViews[i].setVisibility(View.GONE);
            }
        }
    }

    // =====================================================================
    //  CLICK CHỌN SKILL
    // =====================================================================

    private void setupSkillClickListeners() {
        for (int i = 0; i < 3; i++) {
            final int index = i;
            skillViews[i].setOnClickListener(v -> {
                if (index >= drawnSkills.size()) return;

                selectedIndex = index;
                selectedSkill = drawnSkills.get(index);

                // Cập nhật viền: viền vàng cho item chọn, viền mặc định cho còn lại
                for (int j = 0; j < 3; j++) {
                    if (j < drawnSkills.size()) {
                        if (j == index) {
                            skillViews[j].setBackgroundResource(R.drawable.bg_item_selected);
                        } else {
                            skillViews[j].setBackgroundResource(R.drawable.bg_item_unselected);
                        }
                    }
                }

                // Hiển thị tên + mô tả
                tvSelectedSkillName.setText(selectedSkill.name);
                tvSelectedSkillDesc.setText(selectedSkill.eff1 != null ? selectedSkill.eff1 : "No description.");

                // Bật nút Confirm
                btnConfirmSkill.setEnabled(true);
                btnConfirmSkill.setAlpha(1.0f);

                Log.d(TAG, "Chọn skill: " + selectedSkill.name);
            });
        }
    }

    // =====================================================================
    //  NÚT BẤM
    // =====================================================================

    private void setupButtonListeners() {

        // ─── Nút XÁC NHẬN ───
        btnConfirmSkill.setOnClickListener(v -> {
            // SFX nút
            if (mainActivity != null && mainActivity.soundManager != null) {
                mainActivity.soundManager.playSFX("sfx_btn_click");
            }
                if (selectedSkill == null || player == null) {
                Toast.makeText(getContext(), "Please choose a skill!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Trừ 3 XP
            player.xp = Math.max(0, player.xp - 3);

            // Thêm skill vào inventory
            player.addItemToInventory(selectedSkill);
            triggerItemPickupAnimation(selectedSkill);

            // Tăng 2 Max HP + hồi 2 HP
            player.modifyMaxHp(2);
            player.modifyHp(2);

            // Tăng 2 Energy
            player.modifyEnergy(2);

            Log.d(TAG, "✓ Đã học skill: " + selectedSkill.name
                    + " | XP còn: " + player.xp
                    + " | HP: " + player.getCurrentHp() + "/" + player.getMaxHp()
                    + " | Energy: " + player.getEnergy());

            // Đưa các skill KHÔNG được chọn vào discardDeck
            for (int i = 0; i < drawnSkills.size(); i++) {
                if (i != selectedIndex) {
                    mainActivity.skillDiscardDeck.add(drawnSkills.get(i));
                    Log.d(TAG, "→ Discard skill: " + drawnSkills.get(i).name);
                }
            }

            // Toast thông báo
            Toast.makeText(getContext(),
                    "Learned: " + selectedSkill.name + " | HP +" + 2 + " | Energy +" + 2,
                    Toast.LENGTH_SHORT).show();

            // Cập nhật HUD
            updateHUD();

            // Đóng dialog
            dismiss();
        });

        // ─── Nút HỦY ───
        btnCancelSkill.setOnClickListener(v -> {
            // SFX nút
            if (mainActivity != null && mainActivity.soundManager != null) {
                mainActivity.soundManager.playSFX("sfx_btn_click");
            }
            // Trừ 1 XP khi hủy (không âm)
            if (player != null) {
                player.xp = Math.max(0, player.xp - 1);
                Log.d(TAG, "Hủy chọn skill → -1 XP. XP còn: " + player.xp);
            }

            // Trả lại TẤT CẢ skill đã rút vào discardDeck
            for (GameDataModels.SkillData skill : drawnSkills) {
                mainActivity.skillDiscardDeck.add(skill);
                Log.d(TAG, "Hủy → Discard skill: " + skill.name);
            }
            drawnSkills.clear();

            // Cập nhật HUD để hiển thị XP mới
            updateHUD();

            // Thông báo
            Toast.makeText(getContext(), "Cancelled: -1 XP", Toast.LENGTH_SHORT).show();

            dismiss();
        });
    }

    // =====================================================================
    //  HELPER
    // =====================================================================

    /**
     * Cập nhật HUD trên GameMainFragment.
     */
    private void updateHUD() {
        if (getActivity() == null) return;
        Fragment gameMainFragment = getActivity().getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);
        if (gameMainFragment instanceof GameMainFragment) {
            ((GameMainFragment) gameMainFragment).updateHUD();
        }
    }

    /** Phát animation item bay vào btnInventory (null-safe). */
    private void triggerItemPickupAnimation(GameDataModels.Card item) {
        if (getActivity() == null) return;
        Fragment gmf = getActivity().getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);
        if (gmf instanceof GameMainFragment) {
            ((GameMainFragment) gmf).animateItemPickup(item);
        }
    }
}

