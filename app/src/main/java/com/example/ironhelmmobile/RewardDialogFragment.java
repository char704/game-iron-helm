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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RewardDialogFragment - Hiển thị phần thưởng sau khi giết quái
 * Nhận 4 tham số: lootCount, potionCount, goldAmount, xpAmount
 * - Bốc loot/potion từ deck, add vào inventory, hiển thị ảnh
 * - Hiển thị gold/xp dưới dạng icon lặp lại
 * - Khi đóng: kiểm tra cân nặng, nếu quá tải thì mở InventoryFragment
 */
public class RewardDialogFragment extends BaseImmersiveDialogFragment {

    private static final String TAG = "REWARD_DIALOG";

    // Tham số phần thưởng
    private int lootCount;
    private int potionCount;
    private int goldAmount;
    private int xpAmount;

    // Danh sách card đã bốc được (để hiển thị)
    private List<GameDataModels.Card> drawnCards = new ArrayList<>();

    // Callback listener khi dialog đóng
    private Runnable onDismissCallback;

    // Nếu true (default), onDismiss sẽ gọi popWithDoorTransition để pop event fragment (CombatFragment).
    // Nếu false, event fragment đã tự pop trước khi show RewardDialog (Treasure, Clearing, etc.)
    private boolean shouldPopEventOnDismiss = true;

    // UI
    private TextView tvRewardTitle;
    private TextView tvLabelItems;
    private HorizontalScrollView scrollRewardItems;
    private LinearLayout layoutRewardItems;
    private LinearLayout containerItems;
    private TextView tvLabelGold;
    private HorizontalScrollView scrollRewardGold;
    private LinearLayout layoutRewardGold;
    private TextView tvLabelXp;
    private HorizontalScrollView scrollRewardXp;
    private LinearLayout layoutRewardXp;
    private LinearLayout containerStats;
    private Button btnClaimReward;

    /**
     * Constructor nhận 4 tham số phần thưởng
     *
     * @param lootCount   Số lá Loot cần bốc
     * @param potionCount Số lá Potion cần bốc
     * @param goldAmount  Số vàng nhận được
     * @param xpAmount    Số XP nhận được
     */
    public RewardDialogFragment(int lootCount, int potionCount, int goldAmount, int xpAmount) {
        this.lootCount = lootCount;
        this.potionCount = potionCount;
        this.goldAmount = goldAmount;
        this.xpAmount = xpAmount;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setCancelable(true);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        // Background and immersive flags are handled by BaseImmersiveDialogFragment
        setCancelable(true);
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);
            // Width = 45% screen, height = wrap content, centered
            int dialogWidth = (int) (metrics.widthPixels * 0.45);
            int maxDialogHeight = (int) (metrics.heightPixels * 0.85);
            dialog.getWindow().setLayout(dialogWidth, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            // Center the dialog on screen
            android.view.WindowManager.LayoutParams lp = dialog.getWindow().getAttributes();
            lp.gravity = android.view.Gravity.CENTER;
            dialog.getWindow().setAttributes(lp);
            // Clamp max height so it doesn't overflow on small screens
            dialog.getWindow().getDecorView().post(() -> {
                View decorView = dialog.getWindow().getDecorView();
                if (decorView.getHeight() > maxDialogHeight) {
                    dialog.getWindow().setLayout(dialogWidth, maxDialogHeight);
                }
            });
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_reward, container, false);

        // ===== Ánh xạ UI =====
        // Use resource lookup for tvRewardTitle to avoid static R.id issues in some build environments
        int tvRewardTitleId = 0;
        try {
            tvRewardTitleId = getResources().getIdentifier("tvRewardTitle", "id", requireContext().getPackageName());
        } catch (Exception ignored) {
        }
        if (tvRewardTitleId != 0) {
            tvRewardTitle = view.findViewById(tvRewardTitleId);
        } else {
            tvRewardTitle = null;
        }
        // New containers
        containerItems = view.findViewById(R.id.containerItems);
        containerStats = view.findViewById(R.id.containerStats);

        // Child views inside containers
        tvLabelItems = view.findViewById(R.id.tvLabelItems);
        scrollRewardItems = view.findViewById(R.id.scrollRewardItems);
        layoutRewardItems = view.findViewById(R.id.layoutRewardItems);
        tvLabelGold = view.findViewById(R.id.tvLabelGold);
        scrollRewardGold = view.findViewById(R.id.scrollRewardGold);
        layoutRewardGold = view.findViewById(R.id.layoutRewardGold);
        tvLabelXp = view.findViewById(R.id.tvLabelXp);
        scrollRewardXp = view.findViewById(R.id.scrollRewardXp);
        layoutRewardXp = view.findViewById(R.id.layoutRewardXp);
        btnClaimReward = view.findViewById(R.id.btnClaimReward);

        // Add button effect and sfx for claim button
        if (btnClaimReward != null) {
            UIUtils.addGameButtonEffect(btnClaimReward);
        }

        // Ensure containers default to GONE (XML also sets gone)
        if (containerItems != null) containerItems.setVisibility(View.GONE);
        if (containerStats != null) containerStats.setVisibility(View.GONE);

        // ===== Lấy tham chiếu Player và MainActivity =====
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc Player null!");
            dismiss();
            return view;
        }
        Player player = mainActivity.currentPlayer;

        // ── SFX: Reward dialog xuất hiện ──
        if (mainActivity.soundManager != null) {
            mainActivity.soundManager.playSFX("sfx_reward_dialog");
        }

        // ==========================================
        // 1. XỬ LÝ ITEMS (Loot + Potion)
        // ==========================================
        boolean hasItems = (lootCount > 0 || potionCount > 0);
        if (hasItems) {
            // show whole items container
            if (containerItems != null) containerItems.setVisibility(View.VISIBLE);

            // --- Bốc Loot ---
            if (lootCount > 10) {
                // ══════════ SPECIAL: lootCount > 10 → Bốc 1 loot có price >= 8 ══════════
                Log.d(TAG, "🎁 Special loot draw: lootCount=" + lootCount + " → drawing 1 premium loot (price >= 8)");
                
                // Xáo lại nếu cần
                if (mainActivity.lootDrawDeck.isEmpty() && !mainActivity.lootDiscardDeck.isEmpty()) {
                    mainActivity.lootDrawDeck.addAll(mainActivity.lootDiscardDeck);
                    mainActivity.lootDiscardDeck.clear();
                    Collections.shuffle(mainActivity.lootDrawDeck);
                }
                
                // Tìm loot có price >= 8
                GameDataModels.LootData premiumLoot = null;
                List<GameDataModels.LootData> skippedLoots = new ArrayList<>();
                while (!mainActivity.lootDrawDeck.isEmpty()) {
                    GameDataModels.LootData candidate = mainActivity.lootDrawDeck.remove(0);
                    if (candidate.price >= 8 && premiumLoot == null) {
                        premiumLoot = candidate;
                    } else {
                        skippedLoots.add(candidate);
                    }
                    if (premiumLoot != null) break; // Tìm thấy rồi, dừng
                }
                // Trả lại các lá đã bỏ qua vào draw deck
                mainActivity.lootDrawDeck.addAll(0, skippedLoots);
                
                if (premiumLoot != null) {
                    player.addItemToInventory(premiumLoot);
                    drawnCards.add(premiumLoot);
                    Log.d(TAG, "✓ Bốc Premium Loot: " + premiumLoot.name + " (price=" + premiumLoot.price + ")");
                    addCardImageView(layoutRewardItems, premiumLoot);
                    // Achievement: Valuable Find
                    AchievementManager.getInstance().checkValuableItem(mainActivity, premiumLoot.price);
                } else {
                    Log.w(TAG, "⚠ Không tìm thấy loot có price >= 8!");
                }
                
            } else {
                // ══════════ NORMAL: Bốc loot có price <= 4, discard nếu price > 4 ══════════
                for (int i = 0; i < lootCount; i++) {
                    // Kiểm tra và xáo lại nếu hết bài
                    if (mainActivity.lootDrawDeck.isEmpty()) {
                        if (!mainActivity.lootDiscardDeck.isEmpty()) {
                            mainActivity.lootDrawDeck.addAll(mainActivity.lootDiscardDeck);
                            mainActivity.lootDiscardDeck.clear();
                            Collections.shuffle(mainActivity.lootDrawDeck);
                            Log.d(TAG, "Xáo lại Loot Deck: " + mainActivity.lootDrawDeck.size() + " lá");
                        }
                    }

                    if (!mainActivity.lootDrawDeck.isEmpty()) {
                        GameDataModels.LootData loot = mainActivity.lootDrawDeck.remove(0);
                        
                        if (loot.price <= 4) {
                            // Price <= 4 → giữ lại cho player
                            player.addItemToInventory(loot);
                            drawnCards.add(loot);
                            Log.d(TAG, "✓ Bốc Loot: " + loot.name + " (price=" + loot.price + ")");
                            addCardImageView(layoutRewardItems, loot);
                            // Achievement: Valuable Find
                            AchievementManager.getInstance().checkValuableItem(mainActivity, loot.price);
                        } else {
                            // Price > 4 → discard và bốc lá tiếp theo
                            mainActivity.lootDiscardDeck.add(loot);
                            Log.d(TAG, "✗ Loot quá giá trị, discard: " + loot.name + " (price=" + loot.price + ")");
                            i--; // Thử lại để bốc lá khác
                            
                            // Tránh vòng lặp vô hạn nếu không còn loot price <= 4
                            if (mainActivity.lootDrawDeck.isEmpty() && mainActivity.lootDiscardDeck.stream().allMatch(l -> l.price > 4)) {
                                Log.w(TAG, "⚠ Không còn loot nào có price <= 4!");
                                break;
                            }
                        }
                    } else {
                        Log.w(TAG, "⚠ Hết Loot để bốc!");
                        break;
                    }
                }
            }

            // --- Bốc Potion ---
            for (int i = 0; i < potionCount; i++) {
                // Kiểm tra và xáo lại nếu hết bài
                if (mainActivity.potionDrawDeck.isEmpty()) {
                    if (!mainActivity.potionDiscardDeck.isEmpty()) {
                        mainActivity.potionDrawDeck.addAll(mainActivity.potionDiscardDeck);
                        mainActivity.potionDiscardDeck.clear();
                        Collections.shuffle(mainActivity.potionDrawDeck);
                        Log.d(TAG, "Xáo lại Potion Deck: " + mainActivity.potionDrawDeck.size() + " lá");
                    }
                }

                if (!mainActivity.potionDrawDeck.isEmpty()) {
                    GameDataModels.PotionData potion = mainActivity.potionDrawDeck.remove(0);
                    player.addItemToInventory(potion);
                    drawnCards.add(potion);
                    Log.d(TAG, "✓ Bốc Potion: " + potion.name);

                    // Tạo ImageView hiển thị
                    addCardImageView(layoutRewardItems, potion);
                } else {
                    Log.w(TAG, "⚠ Hết Potion để bốc!");
                }
            }
        } else {
            if (containerItems != null) containerItems.setVisibility(View.GONE);
        }

        // ==========================================
        // 2. XỬ LÝ STATS (Gold + XP)
        // ==========================================
        boolean hasGold = goldAmount > 0;
        boolean hasXp = xpAmount > 0;

        if (hasGold || hasXp) {
            if (containerStats != null) containerStats.setVisibility(View.VISIBLE);
        } else {
            if (containerStats != null) containerStats.setVisibility(View.GONE);
        }

        // Gold handling
        if (hasGold) {
            // ensure label/scroll visible
            if (tvLabelGold != null) tvLabelGold.setVisibility(View.VISIBLE);
            if (scrollRewardGold != null) scrollRewardGold.setVisibility(View.VISIBLE);

            // Cộng vàng vào player
            player.modifyGold(goldAmount);
            Log.d(TAG, "✓ Cộng " + goldAmount + " Gold → Tổng: " + player.getGold());

            // Tạo icon Gold lặp lại
            for (int i = 0; i < goldAmount; i++) {
                addIconImageView(layoutRewardGold, R.drawable.icon_gold);
            }
        } else {
            if (tvLabelGold != null) tvLabelGold.setVisibility(View.GONE);
            if (scrollRewardGold != null) scrollRewardGold.setVisibility(View.GONE);
        }

        // XP handling
        if (hasXp) {
            if (tvLabelXp != null) tvLabelXp.setVisibility(View.VISIBLE);
            if (scrollRewardXp != null) scrollRewardXp.setVisibility(View.VISIBLE);

            // Cộng XP vào player
            player.addXp(xpAmount);
            Log.d(TAG, "✓ Cộng " + xpAmount + " XP → Tổng: " + player.getXp());

            // Tạo icon XP lặp lại
            for (int i = 0; i < xpAmount; i++) {
                addIconImageView(layoutRewardXp, R.drawable.icon_xp);
            }
        } else {
            if (tvLabelXp != null) tvLabelXp.setVisibility(View.GONE);
            if (scrollRewardXp != null) scrollRewardXp.setVisibility(View.GONE);
        }

        // ==========================================
        // 4. NÚT NHẬN VÀ ĐÓNG
        // ==========================================
        btnClaimReward.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            if (getActivity() instanceof MainActivity && ((MainActivity) getActivity()).soundManager != null) {
                ((MainActivity) getActivity()).soundManager.playSFX("sfx_stat_up_all");
            }
            // Trigger item pickup animations only when player actually claims the reward
            for (GameDataModels.Card card : drawnCards) {
                triggerItemPickupAnimation(card);
            }
            dismiss();
        });

        return view;
    }

    @Override
    public void onDismiss(@NonNull android.content.DialogInterface dialog) {
        super.onDismiss(dialog);

        if (!isAdded()) return;
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) return;
        Player player = mainActivity.currentPlayer;

        // ===== KIỂM TRA CÂN NẶNG =====
        int currentWeight = player.getCurrentWeight();
        int maxWeight = player.getMaxWeight();
        Log.d(TAG, "Kiểm tra cân nặng: " + currentWeight + "/" + maxWeight);

        if (currentWeight > maxWeight) {
            // QUÁ TẢI → Mở InventoryFragment buộc người chơi vứt đồ
            Log.d(TAG, "⚠ Quá tải! Mở Inventory để vứt đồ.");
            if (getParentFragmentManager() != null) {
                // Gửi FragmentResult để GameMainFragment biết cửa đã resolved
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());

                // Pop CombatFragment khỏi back stack trước (chỉ khi event fragment chưa tự pop)
                if (shouldPopEventOnDismiss) {
                    GameMainFragment.popWithDoorTransition(this);
                }

                // Mở InventoryFragment trong eventFragmentContainer (nested)
                InventoryFragment inventoryFragment = new InventoryFragment();
                getParentFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(R.anim.book_open_enter, R.anim.book_open_exit, R.anim.book_open_enter, R.anim.book_open_exit)
                        .replace(R.id.eventFragmentContainer, inventoryFragment, "InventoryFragment")
                        .addToBackStack(null)
                        .commit();
            }
        } else {
            // KHÔNG quá tải → Chỉ quay lại GameMainFragment
            Log.d(TAG, "✓ Cân nặng OK. Quay lại bàn chơi.");
            if (getParentFragmentManager() != null) {
                // Gửi FragmentResult để GameMainFragment biết cửa đã resolved
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());

                // Pop CombatFragment khỏi back stack (chỉ khi event fragment chưa tự pop)
                if (shouldPopEventOnDismiss) {
                    GameMainFragment.popWithDoorTransition(this);
                }
            }
        }
        
        // Call custom dismiss callback if set
        if (onDismissCallback != null) {
            onDismissCallback.run();
        }
    }

    /**
     * Set custom callback to run when dialog is dismissed (in addition to default behavior)
     */
    public void setOnDismissListener(Runnable callback) {
        this.onDismissCallback = callback;
    }

    /**
     * Set false khi event fragment đã tự pop trước khi show RewardDialog.
     * Mặc định true (CombatFragment cần pop khi dismiss).
     */
    public void setShouldPopEventOnDismiss(boolean shouldPop) {
        this.shouldPopEventOnDismiss = shouldPop;
    }


    // =====================================================================
    //  HELPER: Tạo ImageView cho Card (Loot/Potion)
    // =====================================================================

    /**
     * Tạo ImageView hiển thị ảnh một lá bài (Loot/Potion) và add vào layout
     *
     * @param parent Layout cha để addView
     * @param card   Lá bài cần hiển thị
     */
    private void addCardImageView(LinearLayout parent, GameDataModels.Card card) {
        if (getContext() == null || card == null) return;

        ImageView imgCard = new ImageView(getContext());

        // Smaller size to reduce surrounding whitespace: 56dp x 78dp
        int widthPx = dpToPx(70);
        int heightPx = dpToPx(95);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(widthPx, heightPx);
        params.setMargins(dpToPx(2), 0, dpToPx(2), 0);
        imgCard.setLayoutParams(params);
        // Let the drawable scale nicely inside the view without forcing extra padding
        imgCard.setAdjustViewBounds(true);
        imgCard.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

        // Set ảnh từ drawable (ưu tiên br_ tách nền, fallback sang gốc)
        int finalResId = 0;
        int originalResId = 0;
        if (card.imageName != null && !card.imageName.isEmpty()) {
            String brImageName = "br_" + card.imageName.toLowerCase();
            int brResId = getResources().getIdentifier(
                    brImageName, "drawable", requireContext().getPackageName());
            originalResId = getResources().getIdentifier(
                    card.imageName, "drawable", requireContext().getPackageName());
            finalResId = brResId != 0 ? brResId : originalResId;
            if (finalResId != 0) {
                imgCard.setImageResource(finalResId);
            } else {
                imgCard.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            imgCard.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        // Click phóng to ảnh (dùng ảnh GỐC cho preview)
        final int previewResId = originalResId != 0 ? originalResId : finalResId;
        if (previewResId != 0) {
            imgCard.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showImagePreviewDialog(previewResId);
                }
            });
        }

        parent.addView(imgCard);
    }

    // =====================================================================
    //  HELPER: Tạo ImageView cho Icon (Gold/XP)
    // =====================================================================

    /**
     * Tạo ImageView icon nhỏ (32dp x 32dp, margin 4dp) và add vào layout
     *
     * @param parent     Layout cha để addView
     * @param drawableId Resource ID của icon (R.drawable.icon_gold hoặc icon_xp)
     */
    private void addIconImageView(LinearLayout parent, int drawableId) {
        if (getContext() == null) return;

        ImageView imgIcon = new ImageView(getContext());

        int sizePx = dpToPx(32);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
        params.setMargins(dpToPx(2), 0, dpToPx(2), 0);
        imgIcon.setLayoutParams(params);
        imgIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imgIcon.setImageResource(drawableId);

        parent.addView(imgIcon);
    }

    // =====================================================================
    //  HELPER: Chuyển dp sang pixel
    // =====================================================================

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }

    /**
     * Phát animation item bay vào btnInventory trên GameMainFragment cha.
     * RewardDialogFragment được show qua childFragmentManager của GameMainFragment,
     * nên getParentFragment() trả về GameMainFragment.
     */
    private void triggerItemPickupAnimation(GameDataModels.Card item) {
        androidx.fragment.app.Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).animateItemPickup(item);
        }
    }
}

