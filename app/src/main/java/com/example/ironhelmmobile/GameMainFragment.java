package com.example.ironhelmmobile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.graphics.Path;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import androidx.appcompat.widget.TooltipCompat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * GameMainFragment - Màn hình chơi game chính
 * Chức năng: 
 * - Xử lý logic lật bài (Door) với Animation 3D
 * - Quản lý HUD (HP, Energy, Gold, Ration)
 * - Mở Fragment sự kiện tương ứng khi bước vào cửa (Combat, Merchant, Camp, Plot)
 * - Lắng nghe khi cửa được giải quyết để bốc bài mới
 */
public class GameMainFragment extends Fragment {

    private static final String TAG = "GAME_MAIN";

    // ============ Khai báo UI Element ============
    // HUD
    private TextView tvDungeonLevel;
    private TextView tvDungeonRemaining;
    private TextView tvHp;
    private TextView tvEnergy;
    private TextView tvGold;
    private TextView tvRation;
    private TextView tvPoison;
    private TextView tvBlessing;
    private TextView tvCurse;
    private TextView tvMorality;
    private TextView tvXp;
    // Icons for HUD (to show tooltip)
    private ImageView ivHpIcon;
    private ImageView ivEnergyIcon;
    private ImageView ivPoisonIcon;
    private ImageView ivGoldIcon;
    private ImageView ivRationIcon;
    private ImageView ivBlessingIcon;
    private ImageView ivMoralityIcon;
    private ImageView ivXpIcon;
    private ImageView ivDungeonLevelIcon;
    private ImageView ivCurseIcon;

    // Bàn chơi
    private ImageView imgDoor1;
    private ImageView imgDoor2;

    // Nút Tùy chọn
    private ImageButton btnOptions;
    // Nút Túi đồ
    private ImageButton btnInventory;
    // Nút Học Skill
    private ImageButton btnLearnSkill;

    // Bộ đếm bài Cửa
    private ImageView imgDiscardPile;



    // Thông báo lớn mờ dần (Big Message Overlay)
    private TextView tvBigMessage;

    // Khu vực chơi chính (để đổi nền Environment)
    private View playAreaLayout;

    // Door Transition (View-based)
    private FrameLayout eventFragmentContainer;
    private View doorTransitionOverlay;
    private View doorPanelLeft;
    private View doorPanelRight;
    private View doorSeam;
    private boolean isTransitionRunning = false;
    private static final long DOOR_CLOSE_DURATION = 400; // ms
    private static final long DOOR_OPEN_DURATION = 500;  // ms

    // Ảnh mặt sau thẻ Môi trường (góc phải dưới)
    private ImageView imgEnvironmentBack;

    // Icon Tooltip Môi trường (góc trái trên)
    // imgEnvironmentTooltip removed

    // ============ Khai báo Biến trạng thái ============
    private boolean hasFlipped = false;    // Đã lật 1 cửa nào chưa?
    private int flippedDoorIndex = 0;      // 0: chưa lật, 1: đã lật cửa 1, 2: đã lật cửa 2

    // Thông báo lớn chờ hiển thị (chỉ hiện SAU KHI event fragment đóng)
    private String pendingBigMessage = null;

    // ============ Khai báo Biến cho Lá bài Cửa hiện tại ============
    private GameDataModels.DoorData currentDoor1;  // Lá bài cửa 1 hiện tại
    private GameDataModels.DoorData currentDoor2;  // Lá bài cửa 2 hiện tại

    // ============ HUD Stat Change Animation Tracking ============
    private int prevHp = -1, prevMaxHp = -1;
    private int prevEnergy = -1, prevPoison = -1, prevGold = -1;
    private int prevRation = -1, prevBlessing = -1, prevCurse = -1;
    private int prevMorality = Integer.MIN_VALUE, prevXp = -1;

    // ============ Door Ringing Animation ============
    private Handler doorRingingHandler;
    private Runnable doorRingingRunnable;
    private boolean isDoor1Ringing = false;
    private boolean isDoor2Ringing = false;

    // ============ Intro Sequence ============
    private ImageView ivTorch;
    private SpotlightOverlayView introMaskView;
    /** Animator đuốc đang chạy — dùng để cancel khi bốc bài mới trước khi cũ xong. */
    private ObjectAnimator activeTorchAnimator;
    /**
     * Transparent View phủ toàn màn hình, elevation cao nhất.
     * Chặn mọi touch trong suốt animation chia bài + đuốc.
     * Được remove ngay trước khi startDoorRingingAnimation() được gọi.
     */
    private View introTouchBlocker;

    // Delay trước khi chia bài (ms)
    private static final long DEAL_START_DELAY_MS = 1000;
    // Thời lượng animation chia bài (ms)
    private static final long DEAL_DURATION_MS    = 600;
    // Thời lượng di chuyển đuốc toàn bộ (ms) — giảm để tăng tốc
    private static final long TORCH_TOTAL_MS      = 3200;
    // Bán kính vùng sáng spotlight (dp)
    private static final float SPOTLIGHT_RADIUS_DP = 120f;

    public GameMainFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopDoorRingingAnimation();
        cancelIntroSequence(); // cũng gọi hideTouchBlocker() bên trong
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate layout của fragment này
        return inflater.inflate(R.layout.fragment_game_main, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ tất cả UI Element từ XML
        initializeUIElements(view);

        // Cập nhật HUD từ thông tin Player hiện tại
        updateHUD();

        // Cập nhật giao diện môi trường cho tầng hiện tại
        updateEnvironmentUI();

        // Bốc 2 lá bài cửa mới
        drawNewDoors();

        // Thiết lập sự kiện click cho các ImageView (lá bài cửa)
        setupEventListeners();


        // ============ PHẦN 4: Cài đặt FragmentResultListener ============
        // Lắng nghe sự kiện "door_resolved_key" từ các Fragment sự kiện (Nested)
        // Dùng getChildFragmentManager() vì các event fragment được nhúng bên trong GameMainFragment
        getChildFragmentManager().setFragmentResultListener("door_resolved_key",
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    Log.d(TAG, "✓ Cửa đã được giải quyết — defer sang frame tiếp theo");

                    // ★ FIX CRITICAL BUG: Phải defer toàn bộ xử lý sang frame tiếp theo.
                    //
                    // Nguyên nhân: Event fragments gọi setFragmentResult() TRƯỚC popBackStack().
                    //   - setFragmentResult() trigger listener này NGAY LẬP TỨC (sync).
                    //   - Nếu xử lý ngay: handleEndOfDungeon() → commit() ClearingFragment (async).
                    //   - Sau đó popBackStack() từ event fragment cũng chạy (async).
                    //   - FragmentManager xử lý theo thứ tự: commit ClearingFragment trước, pop sau.
                    //   - KẾT QUẢ: popBackStack() pop NHẦM ClearingFragment → event cũ bị khôi phục!
                    //
                    // Fix: requireView().post() đẩy code sang message tiếp theo trong Looper.
                    // Lúc đó popBackStack() đã được đăng ký, FM sẽ chạy pop TRƯỚC commit.
                    requireView().post(() -> {
                        // ============ VỨT BÀI VÀO DISCARD DECK (null-safe) ============
                        MainActivity mainActivity = (MainActivity) getActivity();
                        if (mainActivity != null) {
                            if (currentDoor1 != null) {
                                mainActivity.doorDiscardDeck.add(currentDoor1);
                                Log.d(TAG, "  - Vứt " + currentDoor1.name + " vào Discard");
                            }
                            if (currentDoor2 != null) {
                                mainActivity.doorDiscardDeck.add(currentDoor2);
                                Log.d(TAG, "  - Vứt " + currentDoor2.name + " vào Discard");
                            }
                        }

                        // Reset door references
                        currentDoor1 = null;
                        currentDoor2 = null;

                        // Bốc 2 lá bài cửa mới (hoặc chuyển tầng nếu hết bài)
                        drawNewDoors();

                        // Cập nhật lại HUD
                        updateHUD();

                        // (Env BGM tự động resume khi combat kết thúc,
                        //  không cần gọi playEnvironmentBGM lại)

                        // Hiển thị thông báo lớn chờ (nếu có)
                        if (pendingBigMessage != null) {
                            showBigMessage(pendingBigMessage);
                            pendingBigMessage = null;
                        }
                    });
                });
    }

    /**
     * Bốc 2 lá bài cửa mới từ doorDrawDeck.
     * Nếu hết bài (< 2 lá), gọi handleEndOfDungeon() trên MainActivity
     * để xử lý chuyển tầng hoặc Boss Fight.
     */
    public void drawNewDoors() {
        // Reset trạng thái lật bài
        hasFlipped = false;
        flippedDoorIndex = 0;

        // Set ảnh của cả 2 cửa về mặt sau (door_back)
        imgDoor1.setImageResource(R.drawable.door_back);
        imgDoor2.setImageResource(R.drawable.door_back);

        // Reset rotation về 0 (phòng trường hợp animation bị dở dang)
        imgDoor1.setRotationY(0f);
        imgDoor2.setRotationY(0f);

        // Lấy MainActivity để truy cập bộ bài
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null) {
            Log.e(TAG, "Lỗi: MainActivity NULL");
            return;
        }

        // ============ KIỂM TRA HẾT BÀI → CHUYỂN TẦNG / BOSS FIGHT ============
        if (mainActivity.doorDrawDeck.size() < 2) {
            Log.d(TAG, "⚠ Bộ bài cửa không đủ 2 lá (còn "
                    + mainActivity.doorDrawDeck.size() + ") → Chuyển tầng!");
            mainActivity.handleEndOfDungeon();
            return; // Dừng lại, không bốc bài nữa
        }

        // ============ RÚT 2 LÁ BÀI TỪ DRAW DECK ============
        // Lưu kích thước deck TRƯỚC KHI rút để kiểm tra có phải đầu tầng không
        int deckSizeBeforeDraw = mainActivity.doorDrawDeck.size();
        int totalDoors = (mainActivity.masterData != null && mainActivity.masterData.doors != null)
                ? mainActivity.masterData.doors.size() : 18;
        // Đầu tầng mới: deck vừa được nạp lại đầy → size == tổng số lá
        boolean isFirstDrawOfLevel = (deckSizeBeforeDraw == totalDoors);

        currentDoor1 = mainActivity.doorDrawDeck.remove(0);
        currentDoor2 = mainActivity.doorDrawDeck.remove(0);

        Log.d(TAG, "✓ Bốc 2 cửa mới: " + currentDoor1.name + " & " + currentDoor2.name);
        Log.d(TAG, "  - Xấp rút còn: " + mainActivity.doorDrawDeck.size() + " lá"
                + (isFirstDrawOfLevel ? " [ĐẦU TẦNG → phát đuốc]" : ""));
        // Update remaining/total UI
        int remaining = mainActivity.doorDrawDeck.size();
        if (tvDungeonRemaining != null) tvDungeonRemaining.setText(remaining + "/" + totalDoors);

        // Bắt đầu chuỗi animation:
        //   Đầu tầng  → chia bài + đuốc + rung cửa
        //   Các lần khác → chia bài + rung cửa (bỏ qua đuốc)
        imgDoor1.setAlpha(0f);
        imgDoor2.setAlpha(0f);
        cancelIntroSequence();
        playIntroSequence(isFirstDrawOfLevel);
    }

    /**
     * Ánh xạ tất cả UI Element từ layout XML
     *
     * @param view View gốc của fragment
     */
    private void initializeUIElements(View view) {
        // HUD - Hiển thị thông tin nhân vật (bên trong include layout_top_hud)
        tvDungeonLevel = view.findViewById(R.id.tvDungeonLevel);
        tvDungeonRemaining = view.findViewById(R.id.tvDungeonRemaining);
        tvHp = view.findViewById(R.id.tvHp);
        tvEnergy = view.findViewById(R.id.tvEnergy);
        tvGold = view.findViewById(R.id.tvGold);
        tvRation = view.findViewById(R.id.tvRation);
        tvPoison = view.findViewById(R.id.tvPoison);
        tvBlessing = view.findViewById(R.id.tvBlessing);
        tvCurse = view.findViewById(R.id.tvCurse);
        tvMorality = view.findViewById(R.id.tvMorality);
        tvXp = view.findViewById(R.id.tvXp);

        // Map the HUD icons
        ivHpIcon = view.findViewById(R.id.ivHpIcon);
        ivEnergyIcon = view.findViewById(R.id.ivEnergyIcon);
        ivPoisonIcon = view.findViewById(R.id.ivPoisonIcon);
        ivGoldIcon = view.findViewById(R.id.ivGoldIcon);
        ivRationIcon = view.findViewById(R.id.ivRationIcon);
        ivBlessingIcon = view.findViewById(R.id.ivBlessingIcon);
        ivMoralityIcon = view.findViewById(R.id.ivMoralityIcon);
        ivXpIcon = view.findViewById(R.id.ivXpIcon);
        ivDungeonLevelIcon = view.findViewById(R.id.ivDungeonLevel);
        ivCurseIcon = view.findViewById(R.id.ivCurseIcon);

        // Bàn chơi
        imgDoor1 = view.findViewById(R.id.imgDoor1);
        imgDoor2 = view.findViewById(R.id.imgDoor2);

        // Nút Tùy chọn & Túi đồ (ImageButton trong top HUD)
        btnOptions = view.findViewById(R.id.btnOptions);
        btnInventory = view.findViewById(R.id.btnInventory);
        btnLearnSkill = view.findViewById(R.id.btnLearnSkill);

        // Bộ đếm bài Cửa
        imgDiscardPile = view.findViewById(R.id.imgDiscardPile);


        // Thông báo lớn mờ dần (Big Message Overlay)
        tvBigMessage = view.findViewById(R.id.tvBigMessage);

        // Khu vực chơi chính (để đổi nền Environment)
        playAreaLayout = view.findViewById(R.id.playAreaLayout);
        eventFragmentContainer = view.findViewById(R.id.eventFragmentContainer);
        doorTransitionOverlay = view.findViewById(R.id.doorTransitionOverlay);
        doorPanelLeft = view.findViewById(R.id.doorPanelLeft);
        doorPanelRight = view.findViewById(R.id.doorPanelRight);
        doorSeam = view.findViewById(R.id.doorSeam);

        // Ảnh mặt sau thẻ Môi trường (góc phải dưới bottom bar)
        imgEnvironmentBack = view.findViewById(R.id.imgEnvironmentBack);

        // Cây đuốc cho Intro Sequence
        ivTorch = view.findViewById(R.id.ivTorch);

        // Icon Tooltip Môi trường (góc trái trên playArea)
        // imgEnvironmentTooltip removed from layout

        // ── Gắn Tooltip cho các chỉ số trên Top HUD ──
        setupHudTooltips();

        // Also set icon tooltips to mirror the adjacent text values
        setupIconTooltips();
    }

    /**
     * Set the tooltip text for each HUD icon to match its TextView value.
     * Called once during initialization and also from updateHUD() to keep values in sync.
     */
    private void setupIconTooltips() {
        setIconTooltip(ivHpIcon, tvHp);
        setIconTooltip(ivEnergyIcon, tvEnergy);
        setIconTooltip(ivPoisonIcon, tvPoison);
        setIconTooltip(ivGoldIcon, tvGold);
        setIconTooltip(ivRationIcon, tvRation);
        setIconTooltip(ivBlessingIcon, tvBlessing);
        setIconTooltip(ivMoralityIcon, tvMorality);
        setIconTooltip(ivXpIcon, tvXp);
        setIconTooltip(ivDungeonLevelIcon, tvDungeonLevel);
        setIconTooltip(ivCurseIcon, tvCurse);
    }

    private void setIconTooltip(ImageView icon, TextView sourceText) {
        if (icon == null || sourceText == null) return;
        // Set tooltip to the current text value of the TextView.
        // Called from initializeUIElements() and updateHUD() to keep in sync.
        TooltipCompat.setTooltipText(icon, sourceText.getText());
        // Make the icon behave like clicking the text: forward clicks to the TextView
        try {
            icon.setClickable(true);
            icon.setOnClickListener(v -> {
                // Delegate to the TextView's click handler so the same TooltipHelper is used
                sourceText.performClick();
            });
        } catch (Exception ignored) {}
    }

    /**
     * Gắn sự kiện click hiển thị Tooltip cho tất cả chỉ số trên thanh Top HUD.
     * Tooltip sẽ tự đóng khi người chơi chạm ra ngoài.
     */
    private void setupHudTooltips() {
        // Tooltip: show remaining doors info when clicking either the remaining count or the dungeon icon/text
        View.OnClickListener dungeonTooltipClick = v -> TooltipHelper.showTooltip(v.getContext(), v,
                "Dungeon Progress",
                "Remaining doors in the current dungeon level. When this reaches 0, you proceeds to the next floor.");
        if (tvDungeonLevel != null) tvDungeonLevel.setOnClickListener(dungeonTooltipClick);
        if (tvDungeonRemaining != null) tvDungeonRemaining.setOnClickListener(dungeonTooltipClick);

        tvHp.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "❤ Health (HP)",
                "Your life force. The game is over if this reaches 0."));
        if (ivHpIcon != null) ivHpIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "❤ Health (HP)",
                "Your life force. The game is over if this reaches 0."));

        tvEnergy.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⚡ Energy",
                "Used to unleash powerful attacks in combat. Spend to reroll dice in combat when roll 2 dice."));
        if (ivEnergyIcon != null) ivEnergyIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⚡ Energy",
                "Used to unleash powerful attacks in combat. Spend to reroll dice in combat when roll 2 dice."));

        tvPoison.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "☠ Poison",
                "If you poison equals or exceeds your HP, you die immediately. Can be cured by certain events or blessings."));
        if (ivPoisonIcon != null) ivPoisonIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "☠ Poison",
                "If you poison equals or exceeds your HP, you die immediately. Can be cured by certain events or blessings."));

        tvGold.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "💰 Gold",
                "Currency used to purchase items from the Merchant."));
        if (ivGoldIcon != null) ivGoldIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "💰 Gold",
                "Currency used to purchase items from the Merchant."));

        tvRation.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "🍖 Ration",
                "Consume 1 Ration when Camping to restore HP and Energy. Also required to escape the Labyrinth."));
        if (ivRationIcon != null) ivRationIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "🍖 Ration",
                "Consume 1 Ration when Camping to restore HP and Energy. Also required to escape the Labyrinth."));

        tvBlessing.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "✨ Blessing",
                "Automatically activates before a Boss fight, granting random beneficial stats (HP, Energy, Poison cure)."));
        if (ivBlessingIcon != null) ivBlessingIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "✨ Blessing",
                "Automatically activates before a Boss fight, granting random beneficial stats (2 HP, 2 Energy, 2 Poison cure)."));

        tvCurse.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "🔮 Curse",
                "When Curse reaches 10, the Boss is summoned."));
        if (ivCurseIcon != null) ivCurseIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "🔮 Curse",
                "When Curse reaches 10, the Boss is summoned."));

        tvMorality.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⚖ Morality",
                "Reflects your choices. Affects rewards and end-game score. Can be positive or negative."));
        if (ivMoralityIcon != null) ivMoralityIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⚖ Morality",
                "Reflects your choices. Affects rewards and end-game score. Can be positive or negative."));

        tvXp.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⭐ Experience (XP)",
                "Earned by defeating monsters. Spend 3xp to learn new skill and gain max hp."));
        if (ivXpIcon != null) ivXpIcon.setOnClickListener(v -> TooltipHelper.showTooltip(v.getContext(), v,
                "⭐ Experience (XP)",
                "Earned by defeating monsters. Spend 3xp to learn new skill and gain max hp. ."));
    }

    /**
     * Thiết lập sự kiện click cho các lá bài cửa
     */
    private void setupEventListeners() {
        // Sự kiện click cho lá bài cửa 1
        imgDoor1.setOnClickListener(v -> handleDoor1Click());

        // Sự kiện click cho lá bài cửa 2
        imgDoor2.setOnClickListener(v -> handleDoor2Click());

        // Sự kiện click nút Tùy chọn: Mở OptionsDialogFragment
        btnOptions.setOnClickListener(v -> {
            playClickSFX();
            OptionsDialogFragment optionsDialog = new OptionsDialogFragment();
            optionsDialog.show(getParentFragmentManager(), "OptionsDialog");
        });

        // Sự kiện click ảnh xấp bài bỏ: Mở DiscardDialogFragment
        imgDiscardPile.setOnClickListener(v -> {
            playClickSFX();
            DiscardDialogFragment discardDialog = new DiscardDialogFragment();
            discardDialog.show(getParentFragmentManager(), "DiscardDialog");
        });

        // Sự kiện click nút Túi đồ: Toggle mở/đóng InventoryFragment
        btnInventory.setOnClickListener(v -> {
            Fragment existing = getChildFragmentManager().findFragmentByTag("InventoryFragment");
            if (existing instanceof InventoryFragment) {
                // Inventory đang mở → kiểm tra quá tải trước khi đóng
                InventoryFragment inv = (InventoryFragment) existing;
                if (inv.isOverweightLocked) {
                    showBigMessage("⚠ QUÁ TẢI! Hãy vứt bớt đồ");
                    return;
                }
                playInventorySFX(); // SFX đóng
                getChildFragmentManager().popBackStack();
            } else {
                // Inventory chưa mở → mở lên
                playInventorySFX(); // SFX mở

                // Kiểm tra xem có đang trong combat không
                boolean combatActive = false;
                Fragment currentEvent = getChildFragmentManager().findFragmentById(R.id.eventFragmentContainer);
                if (currentEvent instanceof CombatFragment) {
                    combatActive = true;
                }

                InventoryFragment invFragment = new InventoryFragment();
                invFragment.setInCombat(combatActive);

                getChildFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(R.anim.book_open_enter, R.anim.book_open_exit, R.anim.book_open_enter, R.anim.book_open_exit)
                        .add(R.id.eventFragmentContainer, invFragment, "InventoryFragment")
                        .addToBackStack(null)
                        .commit();
            }
        });

        // Sự kiện click nút Học Skill (Level Up)
        btnLearnSkill.setOnClickListener(v -> {
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity == null || mainActivity.currentPlayer == null) return;

            Player player = mainActivity.currentPlayer;

            // Kiểm tra đang trong giao tranh (CombatFragment đang hiển thị) không
            boolean isInCombat = false;
            Fragment currentEvent = getChildFragmentManager().findFragmentById(R.id.eventFragmentContainer);
            if (currentEvent instanceof CombatFragment) {
                isInCombat = true;
            }

            if (player.xp >= 3 && !isInCombat) {
                // Đủ điều kiện: mở SkillSelectionDialog
                SkillSelectionDialog dialog = new SkillSelectionDialog();
                dialog.show(getParentFragmentManager(), "SkillSelection");
            } else if (isInCombat) {
                Toast.makeText(requireContext(), "Cannot learn skills while in combat!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Need 3 XP to learn a skill! (Current: " + player.xp + " XP)", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Xử lý sự kiện click trên lá bài cửa 1 (bên trái)
     * - Nếu chưa lật cửa nào: Lật cửa 1, hỏi VÀO hay BỎ QUA
     * - Nếu đã lật cửa 1 rồi: Bước vào cửa 1 (đã thấy mặt)
     * - Nếu đã lật cửa 2: Lật cửa 1 và bước vào luôn (bỏ qua cửa 2)
     */
    private void handleDoor1Click() {
        stopDoor1Ringing();
        if (!hasFlipped) {
            // Chưa lật cửa nào -> Lật cửa 1
            flipCard(imgDoor1, currentDoor1.imageName, () -> {
                // ═══ Environment: The Shadow (env_02) ═══
                // Nếu lá đầu tiên lật ra là Ambush → bắt buộc vào, trạng thái "đã lật" (revealed)
                if (isTheShadowAmbush(currentDoor1)) {
                    Log.d(TAG, "🌍 The Shadow: First card is Ambush → forced entry!");
                    showBigMessage("AMBUSH!");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (isAdded()) openDoorEvent(currentDoor1);
                    }, 1500);
                }
            });
            hasFlipped = true;
            flippedDoorIndex = 1;

            // Nếu là Shadow Ambush thì không cho chọn nữa
            if (isTheShadowAmbush(currentDoor1)) {
                imgDoor1.setOnClickListener(null);
                imgDoor2.setOnClickListener(null);
                return;
            }

            Log.d(TAG, "Đã lật lá bài cửa 1: " + currentDoor1.name);
        } else if (flippedDoorIndex == 1) {
            // Đã lật cửa 1 -> Click lại = Bước vào cửa 1
            Log.d(TAG, "Bước vào cửa 1 (đã lật): " + currentDoor1.name);
            openDoorEvent(currentDoor1);
        } else if (flippedDoorIndex == 2) {
            // Đã lật cửa 2 -> Bỏ qua cửa 2, lật cửa 1 và bước vào luôn
            Log.d(TAG, "Bỏ qua cửa 2, lật cửa 1 và bước vào: " + currentDoor1.name);
            flipCard(imgDoor1, currentDoor1.imageName, () -> openDoorEvent(currentDoor1));
        }
    }

    /**
     * Xử lý sự kiện click trên lá bài cửa 2 (bên phải)
     * - Nếu chưa lật cửa nào: Lật cửa 2, hỏi VÀO hay BỎ QUA
     * - Nếu đã lật cửa 2 rồi: Bước vào cửa 2 (đã thấy mặt)
     * - Nếu đã lật cửa 1: Lật cửa 2 và bước vào luôn (bỏ qua cửa 1)
     */
    private void handleDoor2Click() {
        stopDoor2Ringing();
        if (!hasFlipped) {
            // Chưa lật cửa nào -> Lật cửa 2
            flipCard(imgDoor2, currentDoor2.imageName, () -> {
                // ═══ Environment: The Shadow (env_02) ═══
                if (isTheShadowAmbush(currentDoor2)) {
                    Log.d(TAG, "🌍 The Shadow: First card is Ambush → forced entry!");
                    showBigMessage("AMBUSH!");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (isAdded()) openDoorEvent(currentDoor2);
                    }, 1500);
                }
            });
            hasFlipped = true;
            flippedDoorIndex = 2;

            // Nếu là Shadow Ambush thì không cho chọn nữa
            if (isTheShadowAmbush(currentDoor2)) {
                imgDoor1.setOnClickListener(null);
                imgDoor2.setOnClickListener(null);
                return;
            }

            Log.d(TAG, "Đã lật lá bài cửa 2: " + currentDoor2.name);
        } else if (flippedDoorIndex == 2) {
            // Đã lật cửa 2 -> Click lại = Bước vào cửa 2
            Log.d(TAG, "Bước vào cửa 2 (đã lật): " + currentDoor2.name);
            openDoorEvent(currentDoor2);
        } else if (flippedDoorIndex == 1) {
            // Đã lật cửa 1 -> Bỏ qua cửa 1, lật cửa 2 và bước vào luôn
            Log.d(TAG, "Bỏ qua cửa 1, lật cửa 2 và bước vào: " + currentDoor2.name);
            flipCard(imgDoor2, currentDoor2.imageName, () -> openDoorEvent(currentDoor2));
        }
    }

    /**
     * Helper: Kiểm tra xem đang ở env The Shadow (02) VÀ lá bài door là Ambush không.
     * Dùng cho luật bắt buộc vào Ambush khi lật lá đầu tiên.
     */
    private boolean isTheShadowAmbush(GameDataModels.DoorData door) {
        if (door == null || door.imageName == null) return false;
        MainActivity mainAct = (MainActivity) getActivity();
        if (mainAct == null || mainAct.currentEnvironment == null) return false;
        return "environment_02".equals(mainAct.currentEnvironment.id)
                && door.imageName.toLowerCase().contains("ambush");
    }

    /**
     * PHẦN 1: Hàm hiệu ứng lật bài 3D
     * Sử dụng ViewPropertyAnimator để tạo animation rotationY
     * 
     * @param cardView       ImageView của lá bài cần lật
     * @param imageName      Tên file ảnh từ drawable
     * @param onFlipComplete Callback được gọi khi animation lật bài hoàn tất (có thể null)
     */
    private void flipCard(ImageView cardView, String imageName, Runnable onFlipComplete) {
        // ⚠ setStartDelay(0) BẮT BUỘC: reset delay còn sót từ intro deal animation.
        // ViewPropertyAnimator là shared instance — setStartDelay() từ lần trước vẫn tồn tại
        // nếu không reset thì flip sẽ bị delay tương ứng (1000ms hoặc 1150ms).

        // Bước 1: Quay đến 90° (lá bài quay ngang, mất mặt sau)
        cardView.animate()
                .rotationY(90f)
                .setDuration(150)
                .setStartDelay(0)   // ← reset mọi delay còn sót từ intro sequence
                .withEndAction(() -> {
                    // Bước 2: Đổi ảnh sang mặt trước
                    int resId = getResources().getIdentifier(imageName, "drawable",
                            getContext().getPackageName());
                    if (resId != 0) {
                        cardView.setImageResource(resId);
                        Log.d(TAG, "Đã đổi ảnh lá bài: " + imageName);
                    } else {
                        Log.e(TAG, "Không tìm thấy file ảnh: " + imageName);
                        cardView.setImageResource(android.R.drawable.ic_menu_help);
                    }

                    // Bước 3: Đặt lại -90° để chuẩn bị quay ngược
                    cardView.setRotationY(-90f);

                    // Bước 4: Quay từ -90° → 0° (hiện mặt trước)
                    cardView.animate()
                            .rotationY(0f)
                            .setDuration(150)
                            .setStartDelay(0)   // ← reset lần 2 cho phase này
                            .withEndAction(() -> {
                                if (onFlipComplete != null) onFlipComplete.run();
                            })
                            .start();
                })
                .start();
    }

    /**
     * PHẦN 3: Hàm mở Fragment sự kiện tương ứng với loại cửa
     * Phân loại dựa trên imageName để chọn đúng Fragment
     * Dùng ADD (không dùng REPLACE) để đè toàn màn hình lên GameMainFragment
     * 
     * @param door Dữ liệu cửa được bước vào
     */
    private void openDoorEvent(GameDataModels.DoorData door) {
        Log.d(TAG, "Mở Fragment sự kiện cho cửa: " + door.name + " (image: " + door.imageName + ")");

        // ── Phát SFX âm thanh tương ứng với loại cửa ──
        MainActivity mainAct = (MainActivity) getActivity();
        if (mainAct != null && mainAct.soundManager != null) {
            mainAct.soundManager.playDoorSFX(door.imageName.toLowerCase());
        }

        // Phân loại cửa dựa trên imageName
        String imageNameLower = door.imageName.toLowerCase();
        Fragment fragment;

        // ===== Xác định isRevealed =====
        boolean doorRevealed;
        if (door == currentDoor1) {
            doorRevealed = (flippedDoorIndex == 1); // Cửa 1 đã lật trước
        } else {
            doorRevealed = (flippedDoorIndex == 2); // Cửa 2 đã lật trước
        }

        if (imageNameLower.contains("skirmish") || imageNameLower.contains("ambush")) {
            // Cửa chiến đấu (Skirmish / Ambush)
            // Xác định doorType từ imageName
            String combatDoorType = imageNameLower.contains("ambush") ? "ambush" : "skirmish";
            fragment = CombatFragment.newInstance(combatDoorType, doorRevealed);
            Log.d(TAG, "  -> Loại: COMBAT (" + combatDoorType + ", revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("merchant")) {
            // Cửa thương nhân
            // ═══ Environment: Abandoned (env_07) → Phục kích thay vì mở shop ═══
            String envId = null;
            if (mainAct != null && mainAct.currentEnvironment != null) {
                envId = mainAct.currentEnvironment.id;
            }
            if ("environment_07".equals(envId)) {
                fragment = CombatFragment.newInstance("ambush", true);
                Log.d(TAG, "  -> 🌍 Abandoned: MERCHANT bị thay bằng AMBUSH (revealed)!");
            } else {
                fragment = new MerchantFragment();
                Log.d(TAG, "  -> Loại: MERCHANT");
            }
        } else if (imageNameLower.contains("camp")) {
            // Cửa cắm trại (Campsite)
            fragment = new CampFragment();
            Log.d(TAG, "  -> Loại: CAMP");
        } else if (imageNameLower.contains("altar")) {
            // Cửa bàn thờ (Altar)
            fragment = new AltarFragment();
            Log.d(TAG, "  -> Loại: ALTAR");
        } else if (imageNameLower.contains("arrowtrap")) {
            // Cửa bẫy tên (Arrow Trap) — truyền isRevealed để xác định độ khó
            fragment = ArrowTrapFragment.newInstance(doorRevealed);
            Log.d(TAG, "  -> Loại: ARROW TRAP (revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("labyrinth")) {
            // Cửa mê cung (Labyrinth) — truyền isRevealed để xác định Mặt 1/Mặt 2
            fragment = LabyrinthFragment.newInstance(doorRevealed);
            Log.d(TAG, "  -> Loại: LABYRINTH (revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("clearing")) {
            // Cửa bãi trống (Clearing)
            fragment = new ClearingFragment();
            Log.d(TAG, "  -> Loại: CLEARING");
        } else if (imageNameLower.contains("musbroomgrove") || imageNameLower.contains("mushroomgrove")) {
            // Cửa rừng nấm (Mushroom Grove) — truyền isRevealed để xác định Young/Mature
            fragment = MushroomGroveFragment.newInstance(doorRevealed);
            Log.d(TAG, "  -> Loại: MUSHROOM GROVE (revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("treasure")) {
            // Cửa kho báu (Treasure) — truyền isRevealed để xác định Rương cướp/Rương đầy
            fragment = TreasureFragment.newInstance(doorRevealed);
            Log.d(TAG, "  -> Loại: TREASURE (revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("falseidol")) {
            // Cửa Thần Tượng Giả (False Idol)
            fragment = new FalseIdolFragment();
            Log.d(TAG, "  -> Loại: FALSE IDOL");
        } else if (imageNameLower.contains("mysticalfountain")) {
            // Cửa Suối Thần Bí (Mystical Fountain)
            fragment = new MysticalFountainFragment();
            Log.d(TAG, "  -> Loại: MYSTICAL FOUNTAIN");
        } else if (imageNameLower.contains("archangel")) {
            // Cửa Tổng Lãnh Thiên Thần (Archangel)
            fragment = new ArchangelFragment();
            Log.d(TAG, "  -> Loại: ARCHANGEL");
        } else {
            // Mặc định: Các loại cửa chưa xác định -> dùng CombatFragment tạm
            fragment = CombatFragment.newInstance("skirmish", doorRevealed);
            Log.d(TAG, "  -> Loại: UNKNOWN (default COMBAT, revealed=" + doorRevealed + ")");
        }

        // Dùng hệ thống chuyển cảnh Lottie door transition
        navigateEvent(fragment);
    }

    // ============ BLACKLIST: Các Fragment KHÔNG dùng transition ============
    private static final java.util.Set<Class<?>> TRANSITION_BLACKLIST = new java.util.HashSet<>(java.util.Arrays.asList(
            MenuFragment.class, CardLibraryFragment.class, CharacterSelectFragment.class,
            InventoryFragment.class, HistoryFragment.class, GameMainFragment.class, GameOverFragment.class
    ));

    /**
     * Hệ thống chuyển cảnh (Transition) bằng ViewPropertyAnimator.
     * Hai cánh cửa trượt đóng từ trái/phải → replace Fragment → mở cửa + zoom container.
     * - Nếu Fragment nằm trong blacklist → replace trực tiếp, không animation.
     */
    public void navigateEvent(Fragment newFragment) {
        if (!isAdded()) return;

        // Blacklist check → replace trực tiếp
        if (TRANSITION_BLACKLIST.contains(newFragment.getClass())) {
            getChildFragmentManager()
                    .beginTransaction()
                    .replace(R.id.eventFragmentContainer, newFragment)
                    .addToBackStack(null)
                    .commit();
            return;
        }

        // Prevent double-tap during transition
        if (isTransitionRunning) return;
        isTransitionRunning = true;

        // Bước 1: Phát SFX
        MainActivity mainAct = (MainActivity) getActivity();
        if (mainAct != null && mainAct.soundManager != null) {
            mainAct.soundManager.playSFX("sfx_door_generic");
        }

        // Bước 2: ĐÓNG CỬA — hai panel trượt vào giữa
        if (doorTransitionOverlay != null && doorPanelLeft != null && doorPanelRight != null) {
            doorTransitionOverlay.setVisibility(View.VISIBLE);
            // Khởi tạo: cửa trái dịch sang trái hết, cửa phải dịch sang phải hết
            doorPanelLeft.setTranslationX(-doorTransitionOverlay.getWidth());
            doorPanelRight.setTranslationX(doorTransitionOverlay.getWidth());
            if (doorSeam != null) doorSeam.setAlpha(0f);

            // Post để đảm bảo layout đã measure
            doorTransitionOverlay.post(() -> {
                if (!isAdded()) { isTransitionRunning = false; return; }

                float halfWidth = doorTransitionOverlay.getWidth() / 2f;

                // Cửa trái: dịch từ -width → -halfWidth (che nửa trái)
                doorPanelLeft.setTranslationX(-doorTransitionOverlay.getWidth());
                doorPanelRight.setTranslationX(doorTransitionOverlay.getWidth());

                // Animate ĐÓNG
                doorPanelLeft.animate()
                        .translationX(-halfWidth)
                        .setDuration(DOOR_CLOSE_DURATION)
                        .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                        .start();

                doorPanelRight.animate()
                        .translationX(halfWidth)
                        .setDuration(DOOR_CLOSE_DURATION)
                        .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                        .withEndAction(() -> {
                            if (!isAdded()) { isTransitionRunning = false; return; }

                            // Hiện khe cửa sáng
                            if (doorSeam != null) doorSeam.setAlpha(1f);

                            // Bước 3: Cửa đã khít → Replace Fragment
                            getChildFragmentManager()
                                    .beginTransaction()
                                    .replace(R.id.eventFragmentContainer, newFragment)
                                    .addToBackStack(null)
                                    .commit();
                            getChildFragmentManager().executePendingTransactions();

                            // Set container trạng thái zoom-in nhỏ
                            if (eventFragmentContainer != null) {
                                eventFragmentContainer.setScaleX(0.85f);
                                eventFragmentContainer.setScaleY(0.85f);
                                eventFragmentContainer.setAlpha(0f);
                            }

                            // Bước 4: Delay nhỏ rồi MỞ CỬA
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                if (!isAdded()) { isTransitionRunning = false; return; }

                                if (doorSeam != null) {
                                    doorSeam.animate().alpha(0f).setDuration(150).start();
                                }

                                // Cửa trượt ra
                                doorPanelLeft.animate()
                                        .translationX(-doorTransitionOverlay.getWidth())
                                        .setDuration(DOOR_OPEN_DURATION)
                                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                        .start();

                                doorPanelRight.animate()
                                        .translationX(doorTransitionOverlay.getWidth())
                                        .setDuration(DOOR_OPEN_DURATION)
                                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                        .withEndAction(() -> {
                                            doorTransitionOverlay.setVisibility(View.GONE);
                                            isTransitionRunning = false;
                                        })
                                        .start();

                                // Đồng thời animate container scale + alpha
                                if (eventFragmentContainer != null) {
                                    eventFragmentContainer.animate()
                                            .scaleX(1.0f)
                                            .scaleY(1.0f)
                                            .alpha(1.0f)
                                            .setDuration(DOOR_OPEN_DURATION)
                                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                            .start();
                                }
                            }, 150); // Giữ cửa đóng 150ms
                        })
                        .start();
            });
        } else {
            // Fallback: replace trực tiếp
            getChildFragmentManager()
                    .beginTransaction()
                    .replace(R.id.eventFragmentContainer, newFragment)
                    .addToBackStack(null)
                    .commit();
            isTransitionRunning = false;
        }
    }

    /**
     * Đóng event fragment hiện tại với animation cửa đóng/mở.
     * Event fragment gọi method này thay vì popBackStack() trực tiếp.
     */
    public void popEventWithTransition() {
        if (!isAdded()) return;
        if (isTransitionRunning) return;
        isTransitionRunning = true;

        // ★ Pop ngay lập tức để tránh race condition:
        // Nếu defer pop vào withEndAction, các fragment mới (VD: BossIntroFragment)
        // có thể bị commit vào backstack trước khi pop chạy → pop nhầm fragment mới.
        getChildFragmentManager().popBackStack();
        getChildFragmentManager().executePendingTransactions();

        // Phát SFX
        MainActivity mainAct = (MainActivity) getActivity();
        if (mainAct != null && mainAct.soundManager != null) {
            mainAct.soundManager.playSFX("sfx_door_generic");
        }

        if (doorTransitionOverlay != null && doorPanelLeft != null && doorPanelRight != null) {
            doorTransitionOverlay.setVisibility(View.VISIBLE);

            doorTransitionOverlay.post(() -> {
                if (!isAdded()) { isTransitionRunning = false; return; }

                float halfWidth = doorTransitionOverlay.getWidth() / 2f;

                doorPanelLeft.setTranslationX(-doorTransitionOverlay.getWidth());
                doorPanelRight.setTranslationX(doorTransitionOverlay.getWidth());
                if (doorSeam != null) doorSeam.setAlpha(0f);

                // ĐÓNG CỬA
                doorPanelLeft.animate()
                        .translationX(-halfWidth)
                        .setDuration(DOOR_CLOSE_DURATION)
                        .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                        .start();

                doorPanelRight.animate()
                        .translationX(halfWidth)
                        .setDuration(DOOR_CLOSE_DURATION)
                        .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                        .withEndAction(() -> {
                            if (!isAdded()) { isTransitionRunning = false; return; }

                            if (doorSeam != null) doorSeam.setAlpha(1f);

                            // Fragment đã pop ở trên rồi — chỉ cần mở cửa

                            // Delay nhỏ rồi MỞ CỬA
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                if (!isAdded()) { isTransitionRunning = false; return; }

                                if (doorSeam != null) {
                                    doorSeam.animate().alpha(0f).setDuration(150).start();
                                }

                                doorPanelLeft.animate()
                                        .translationX(-doorTransitionOverlay.getWidth())
                                        .setDuration(DOOR_OPEN_DURATION)
                                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                        .start();

                                doorPanelRight.animate()
                                        .translationX(doorTransitionOverlay.getWidth())
                                        .setDuration(DOOR_OPEN_DURATION)
                                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                        .withEndAction(() -> {
                                            doorTransitionOverlay.setVisibility(View.GONE);
                                            isTransitionRunning = false;
                                        })
                                        .start();
                            }, 150);
                        })
                        .start();
            });
        } else {
            // Fallback
            isTransitionRunning = false;
        }
    }

    /**
     * Helper tĩnh cho event fragment: pop với animation cửa.
     * Gọi từ event fragment: GameMainFragment.popWithDoorTransition(this);
     * Nếu parent không phải GameMainFragment → fallback popBackStack() thường.
     */
    public static void popWithDoorTransition(Fragment eventFragment) {
        if (eventFragment == null || !eventFragment.isAdded()) return;
        Fragment parent = eventFragment.getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).popEventWithTransition();
        } else {
            eventFragment.getParentFragmentManager().popBackStack();
        }
    }

    /**
     * Đặt thông báo lớn chờ hiển thị.
     * Thông báo sẽ chỉ được hiện SAU KHI event fragment hiện tại đóng
     * (khi door_resolved_key listener fire).
     *
     * @param message Nội dung thông báo (null = không có thông báo chờ)
     */
    public void setPendingBigMessage(String message) {
        this.pendingBigMessage = message;
    }

    /**
     * Hiển thị thông báo lớn ở giữa màn hình với hiệu ứng mờ dần.
     * Tái sử dụng cho bất kỳ sự kiện nào (chuyển tầng, boss xuất hiện, v.v.)
     *
     * Chuỗi animation: Fade In (300ms) → Hold (1s) → Fade Out (1000ms) → Gone
     *
     * @param text Nội dung thông báo cần hiển thị
     */
    public void showBigMessage(String text) {
        if (tvBigMessage == null) return;

        // Hủy mọi animation đang chạy trước đó (tránh xung đột nếu gọi liên tiếp)
        tvBigMessage.animate().cancel();

        // Gán nội dung và hiển thị View
        tvBigMessage.setText(text);
        tvBigMessage.setAlpha(0f);
        tvBigMessage.setVisibility(View.VISIBLE);

        // Bước 1: Fade In — hiện lên nhanh trong 300ms
        tvBigMessage.animate()
                .alpha(1f)
                .setDuration(300)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        // Bước 2: Hold — giữ hiển thị 1 giây
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            if (tvBigMessage == null) return;

                            // Bước 3: Fade Out — mờ dần trong 1 giây
                            tvBigMessage.animate()
                                    .alpha(0f)
                                    .setDuration(1000)
                                    .setListener(new AnimatorListenerAdapter() {
                                        @Override
                                        public void onAnimationEnd(Animator animation) {
                                            // Bước 4: Ẩn hoàn toàn
                                            if (tvBigMessage != null) {
                                                tvBigMessage.setVisibility(View.GONE);
                                            }
                                        }
                                    })
                                    .start();
                        }, 1000);
                    }
                })
                .start();

        Log.d(TAG, "📢 Big Message: \"" + text + "\"");
    }

    // =====================================================================
    //  ITEM PICKUP ANIMATION (bay từ giữa màn hình → btnInventory)
    // =====================================================================

    /**
     * Phát animation "nhặt vật phẩm": ảnh br_imagename của item to bay từ
     * giữa màn hình đến nút btnInventory trên top HUD.
     *
     * <p>Gọi từ bất kỳ fragment con / dialog nào ngay SAU khi gọi
     * {@code player.addItemToInventory(item)}.
     *
     * @param item Vật phẩm vừa được thêm vào inventory (Card / LootData / PotionData / SkillData)
     */
    public void animateItemPickup(GameDataModels.Card item) {
        if (!isAdded() || getView() == null || item == null) return;
        if (btnInventory == null) return;

        // ── Resolve drawable: ưu tiên br_imagename rồi imageName gốc ──
        int drawableRes = 0;
        if (item.imageName != null && !item.imageName.isEmpty()) {
            String brName = "br_" + item.imageName.toLowerCase();
            drawableRes = requireContext().getResources().getIdentifier(
                    brName, "drawable", requireContext().getPackageName());
            if (drawableRes == 0) {
                drawableRes = requireContext().getResources().getIdentifier(
                        item.imageName, "drawable", requireContext().getPackageName());
            }
        }
        if (drawableRes == 0) return; // ảnh không tồn tại → bỏ qua

        // ── Root ViewGroup (ConstraintLayout root của fragment) ──
        ViewGroup rootLayout = (ViewGroup) getView();

        // ── Tâm màn hình tương đối với rootLayout ──
        android.graphics.Point center = new android.graphics.Point(
                rootLayout.getWidth() / 2,
                rootLayout.getHeight() / 2);

        final int finalRes = drawableRes;
        // Dùng post() đảm bảo layout đã sẵn sàng (btnInventory có width/height)
        rootLayout.post(() -> {
            if (!isAdded()) return;
            FloatingStatIconAnimator.animateItemToInventory(
                    requireContext(),
                    rootLayout,
                    center,
                    finalRes,
                    btnInventory,
                    null);
        });
    }

    /**
     * Cập nhật HUD (HP, Energy, Gold, Ration, Poison) từ thông tin Player hiện tại
     * Hàm này cập nhật tất cả các chỉ số hiển thị trên UI từ dữ liệu Player object
     */
    public void updateHUD() {
        // Lấy thông tin Player từ MainActivity
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            Player player = mainActivity.currentPlayer;

            // Lấy giá trị hiện tại
            int curHp = player.getCurrentHp();
            int curMaxHp = player.getMaxHp();
            int curEnergy = player.getEnergy();
            int curPoison = player.getPoison();
            int curGold = player.getGold();
            int curRation = player.getRation();
            int curBlessing = player.getBlessing();
            int curCurse = player.getCurse();
            int curMorality = player.getMorality();
            int curXp = player.getXp();

            // Cập nhật Dungeon Level (compact: "Lv.X")
            tvDungeonLevel.setText("Lv." + player.dungeonLevel);
            // Cập nhật remaining doors count (e.g. "4/18") based on MainActivity decks
            if (mainActivity != null) {
                int remaining = mainActivity.doorDrawDeck != null ? mainActivity.doorDrawDeck.size() : 0;
                int total = (mainActivity.masterData != null && mainActivity.masterData.doors != null)
                        ? mainActivity.masterData.doors.size() : remaining;
                if (tvDungeonRemaining != null) tvDungeonRemaining.setText(remaining + "/" + total);
            }

            // Cập nhật text các chỉ số
            tvHp.setText(curHp + "/" + curMaxHp);
            tvEnergy.setText(String.valueOf(curEnergy));
            tvGold.setText(String.valueOf(curGold));
            tvRation.setText(String.valueOf(curRation));
            tvPoison.setText(String.valueOf(curPoison));
            tvBlessing.setText(String.valueOf(curBlessing));
            tvCurse.setText(String.valueOf(curCurse));
            tvMorality.setText(String.valueOf(curMorality));
            if (curMorality < 0) {
                tvMorality.setTextColor(android.graphics.Color.parseColor("#FF6347"));
            } else {
                tvMorality.setTextColor(android.graphics.Color.parseColor("#87CEEB"));
            }
            tvXp.setText(String.valueOf(curXp));

            // ── Animation: Pulse chỉ số đã thay đổi ──
            // Chỉ animate nếu đã có giá trị cũ (prevHp != -1 = đã init lần đầu)
            if (prevHp != -1) {
                if (curHp != prevHp || curMaxHp != prevMaxHp) animateStatChange(tvHp, curHp < prevHp, ivHpIcon, R.drawable.icon_hp, Math.abs(curHp - prevHp));
                if (curEnergy != prevEnergy)   animateStatChange(tvEnergy, curEnergy < prevEnergy, ivEnergyIcon, R.drawable.icon_energy, Math.abs(curEnergy - prevEnergy));
                if (curPoison != prevPoison)   animateStatChange(tvPoison, curPoison < prevPoison, ivPoisonIcon, R.drawable.icon_poison, Math.abs(curPoison - prevPoison));
                if (curGold != prevGold)       animateStatChange(tvGold, curGold < prevGold, ivGoldIcon, R.drawable.icon_gold, Math.abs(curGold - prevGold));
                if (curRation != prevRation)   animateStatChange(tvRation, curRation < prevRation, ivRationIcon, R.drawable.icon_ration, Math.abs(curRation - prevRation));
                if (curBlessing != prevBlessing) animateStatChange(tvBlessing, curBlessing < prevBlessing, ivBlessingIcon, R.drawable.icon_blessing, Math.abs(curBlessing - prevBlessing));
                if (curCurse != prevCurse)     animateStatChange(tvCurse, curCurse < prevCurse, ivCurseIcon, R.drawable.icon_curse, Math.abs(curCurse - prevCurse));
                if (curMorality != prevMorality) animateStatChange(tvMorality, curMorality < prevMorality, ivMoralityIcon, R.drawable.icon_morality, Math.abs(curMorality - prevMorality));
                if (curXp != prevXp)           animateStatChange(tvXp, curXp < prevXp, ivXpIcon, R.drawable.icon_xp, Math.abs(curXp - prevXp));
            }

            // Lưu giá trị hiện tại làm previous cho lần update sau
            prevHp = curHp; prevMaxHp = curMaxHp;
            prevEnergy = curEnergy; prevPoison = curPoison;
            prevGold = curGold; prevRation = curRation;
            prevBlessing = curBlessing; prevCurse = curCurse;
            prevMorality = curMorality; prevXp = curXp;

            // Refresh icon tooltips so they match the updated text values
            setupIconTooltips();

            // ── Achievement: check stat-based achievements ──
            AchievementManager.getInstance().checkStatAchievements(
                    mainActivity != null ? mainActivity : getActivity(), player);
        }
    }

    /**
     * Animation khi stat thay đổi: 
     * - TextView pulse (scale + color flash)
     * - Icon animation: 
     *   + Nếu tăng: bay từ giữa fragment lên top HUD
     *   + Nếu giảm: rơi xuống từ top HUD
     * - Nếu delta > 1: spawn bấy nhiêu icons với delay 100ms
     *
     * @param tv TextView của chỉ số (để pulse)
     * @param isNegative true = flash đỏ (giảm), false = flash xanh lá (tăng)
     * @param targetIcon ImageView icon tương ứng trên top HUD
     * @param iconDrawableRes Resource ID của icon drawable
     * @param delta Mức thay đổi (khác biệt giữa cur vs prev)
     */
    private void animateStatChange(TextView tv, boolean isNegative, ImageView targetIcon, int iconDrawableRes, int delta) {
        if (tv == null || !isAdded()) return;

        int flashColor = isNegative
                ? android.graphics.Color.parseColor("#FF4444")  // đỏ
                : android.graphics.Color.parseColor("#00FF7F"); // xanh lá
        int originalColor = tv.getCurrentTextColor();

        tv.setTextColor(flashColor);

        tv.animate().cancel();
        tv.setScaleX(1.0f);
        tv.setScaleY(1.0f);

        // ── Pulse animation cho text ──
        tv.animate()
                .scaleX(1.5f)
                .scaleY(1.5f)
                .setDuration(150)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2f))
                .withEndAction(() -> {
                    tv.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(200)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .withEndAction(() -> tv.setTextColor(originalColor))
                            .start();
                })
                .start();

        // ── Floating icon animation ──
        playFloatingStatIcon(targetIcon, iconDrawableRes, isNegative, delta);
    }

    /**
     * Phát floating icon animation.
     * - Nếu isNegative = true (chỉ số giảm): rơi xuống từ top HUD
     * - Nếu isNegative = false (chỉ số tăng): bay lên từ giữa fragment
     *
     * Nếu delta > 1, sẽ spawn bấy nhiêu icons với delay để tránh overlap.
     * Ví dụ: tăng 3 HP → 3 icon HP bay từ giữa lên HUD (delay 100ms mỗi cái)
     *
     * @param targetIcon Target icon trên HUD
     * @param iconDrawableRes Resource ID của icon
     * @param isNegative true = giảm (rơi), false = tăng (bay lên)
     * @param delta Mức thay đổi (>0 = tăng, <0 = giảm, |delta| = số icons)
     */
    private void playFloatingStatIcon(ImageView targetIcon, int iconDrawableRes, boolean isNegative, int delta) {
        if (getView() == null) return;

        ViewGroup rootLayout = (ViewGroup) getView();
        
        // Tính số icons cần spawn
        int iconCount = Math.abs(delta);
        if (iconCount <= 0) iconCount = 1;

        if (isNegative) {
            // ── GIẢM: Rơi xuống từ top HUD ──
            int screenHeight = rootLayout.getHeight();

            // Nếu chỉ 1 icon, phát ngay
            if (iconCount == 1) {
                FloatingStatIconAnimator.StatIcon statIcon =
                        new FloatingStatIconAnimator.StatIcon(iconDrawableRes, targetIcon);

                FloatingStatIconAnimator.animateStatIconDecrease(
                        requireContext(),
                        rootLayout,
                        statIcon,
                        screenHeight,
                        null);
            } else {
                // Nếu > 1 icons, spawn với delay
                for (int i = 0; i < iconCount; i++) {
                    final int delay = i * 200; // Delay 100ms giữa các icons

                    rootLayout.postDelayed(() -> {
                        if (!isAdded()) return;

                        FloatingStatIconAnimator.StatIcon statIcon =
                                new FloatingStatIconAnimator.StatIcon(iconDrawableRes, targetIcon);

                        FloatingStatIconAnimator.animateStatIconDecrease(
                                requireContext(),
                                rootLayout,
                                statIcon,
                                screenHeight,
                                null);
                    }, delay);
                }
            }
        } else {
            // ── TĂNG: Bay lên từ giữa fragment ──
            int screenWidth = rootLayout.getWidth();
            int screenHeight = rootLayout.getHeight();
            android.graphics.Point fragmentCenter = new android.graphics.Point(
                    screenWidth / 2, 
                    screenHeight / 2);
            
            // Nếu chỉ 1 icon, phát ngay
            if (iconCount == 1) {
                FloatingStatIconAnimator.StatIcon statIcon =
                        new FloatingStatIconAnimator.StatIcon(iconDrawableRes, targetIcon);

                FloatingStatIconAnimator.animateStatIconIncrease(
                        requireContext(),
                        rootLayout,
                        fragmentCenter,
                        statIcon,
                        null);
            } else {
                // Nếu > 1 icons, spawn với delay
                for (int i = 0; i < iconCount; i++) {
                    final int delay = i * 200; // Delay 100ms giữa các icons

                    rootLayout.postDelayed(() -> {
                        if (!isAdded()) return;

                        FloatingStatIconAnimator.StatIcon statIcon =
                                new FloatingStatIconAnimator.StatIcon(iconDrawableRes, targetIcon);

                        FloatingStatIconAnimator.animateStatIconIncrease(
                                requireContext(),
                                rootLayout,
                                fragmentCenter,
                                statIcon,
                                null);
                    }, delay);
                }
            }
        }
    }

    // =====================================================================
    //  INTRO SEQUENCE — Chia bài → Rọi đuốc trong bóng tối → Rung cửa
    // =====================================================================

    /**
     * Hiện lớp chặn touch trong suốt (transparent) phủ toàn màn hình.
     * Elevation 150dp → cao hơn MỌI view khác → nuốt toàn bộ sự kiện chạm.
     * Gọi ở đầu playIntroSequence(), remove bằng hideTouchBlocker() khi animation xong.
     */
    private void showTouchBlocker(ViewGroup root, int sw, int sh, float density) {
        hideTouchBlocker(); // dọn cái cũ nếu còn sót
        introTouchBlocker = new View(requireContext());
        introTouchBlocker.setClickable(true);
        introTouchBlocker.setFocusable(true);
        // Nuốt toàn bộ touch event — người dùng không tương tác được
        introTouchBlocker.setOnTouchListener((v, e) -> true);
        introTouchBlocker.setElevation(150f * density); // trên tất cả kể cả tvBigMessage(100dp)
        root.addView(introTouchBlocker, new ViewGroup.LayoutParams(sw, sh));
        introTouchBlocker.setX(0f);
        introTouchBlocker.setY(0f);
    }

    /**
     * Xoá lớp chặn touch khỏi layout — trả lại tương tác cho người dùng.
     * An toàn để gọi nhiều lần.
     */
    private void hideTouchBlocker() {
        if (introTouchBlocker != null) {
            ViewGroup parent = (ViewGroup) introTouchBlocker.getParent();
            if (parent != null) parent.removeView(introTouchBlocker);
            introTouchBlocker = null;
        }
    }

    /**
     * Huỷ ngay chuỗi intro đang chạy dở (nếu có).
     * Gọi trước khi phát intro mới để tránh hai chuỗi chồng nhau.
     */
    private void cancelIntroSequence() {
        // Trả lại tương tác ngay khi huỷ
        hideTouchBlocker();
        // Dừng torch animator
        if (activeTorchAnimator != null) {
            activeTorchAnimator.cancel();
            activeTorchAnimator = null;
        }
        // Huỷ mọi animation đang chạy trên torch và doors
        if (ivTorch != null) {
            ivTorch.animate().cancel();
            ivTorch.setVisibility(View.GONE);
        }
        // cancel + reset startDelay để flipCard sau này không bị delay sót
        if (imgDoor1 != null) {
            imgDoor1.animate().cancel();
            imgDoor1.animate().setStartDelay(0);
        }
        if (imgDoor2 != null) {
            imgDoor2.animate().cancel();
            imgDoor2.animate().setStartDelay(0);
        }
        // Xoá SpotlightOverlayView còn sót lại
        if (introMaskView != null) {
            introMaskView.animate().cancel();
            ViewGroup parent = (ViewGroup) introMaskView.getParent();
            if (parent != null) parent.removeView(introMaskView);
            introMaskView = null;
        }
    }

    /**
     * Phát chuỗi animation mỗi lần bốc bài mới:
     *   GĐ1 → Chia bài (2 lá bay từ trên xuống vị trí gốc) — luôn phát
     *   GĐ2 → Đuốc rọi trong bóng tối — CHỈ phát khi {@code withTorch = true} (đầu tầng mới)
     *   GĐ3 → Rung cửa — luôn phát
     *
     * @param withTorch true = đầu tầng mới (deck vừa đầy) → phát thêm đuốc spotlight
     */
    private void playIntroSequence(boolean withTorch) {
        requireView().post(() -> {
            if (!isAdded()) return;

            final ViewGroup root = (ViewGroup) requireView();
            final int sw = root.getWidth();
            final int sh = root.getHeight();
            final float density = getResources().getDisplayMetrics().density;

            // ── Chặn mọi touch ngay từ đầu animation ──
            showTouchBlocker(root, sw, sh, density);

            // ── Tính tọa độ tâm 2 cửa tương đối với root Fragment ──
            final float[] d1 = getViewCenterRelativeToRoot(root, imgDoor1);
            final float[] d2 = getViewCenterRelativeToRoot(root, imgDoor2);

            // ─────────────────────────────────────────────────────────
            //  GĐ 1 : CHIA BÀI — luôn phát mỗi lần bốc bài
            // ─────────────────────────────────────────────────────────
            final float topHudPx = 40f * density;
            final float startX   = sw / 2f;
            final float startY   = topHudPx;

            imgDoor1.setScaleX(0.2f);
            imgDoor1.setScaleY(0.2f);
            imgDoor1.setTranslationX(startX - d1[0]);
            imgDoor1.setTranslationY(startY - d1[1]);

            imgDoor2.setScaleX(0.2f);
            imgDoor2.setScaleY(0.2f);
            imgDoor2.setTranslationX(startX - d2[0]);
            imgDoor2.setTranslationY(startY - d2[1]);

            android.view.animation.Interpolator dealInterp =
                    new android.view.animation.DecelerateInterpolator(1.8f);

            // Door 1 hạ cánh (delay 1s trước khi bắt đầu)
            imgDoor1.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f)
                    .translationX(0f).translationY(0f)
                    .setDuration(DEAL_DURATION_MS)
                    .setStartDelay(DEAL_START_DELAY_MS)
                    .setInterpolator(dealInterp)
                    .start();

            // Door 2 hạ cánh (trễ thêm 150ms so với door 1) → khi xong bắt đầu GĐ2 hoặc GĐ3
            imgDoor2.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f)
                    .translationX(0f).translationY(0f)
                    .setDuration(DEAL_DURATION_MS)
                    .setStartDelay(DEAL_START_DELAY_MS + 150)
                    .setInterpolator(dealInterp)
                    .withEndAction(() -> {
                        if (!isAdded()) return;
                        // Reset startDelay về 0 để các animate() sau (flipCard) không bị delay sót
                        imgDoor1.animate().setStartDelay(0);
                        imgDoor2.animate().setStartDelay(0);

                        if (withTorch) {
                            // ─────────────────────────────────────────
                            //  GĐ 2 : ĐUỐC (chỉ ở đầu tầng mới)
                            //  hideTouchBlocker() sẽ được gọi khi đuốc xong (trong startTorchMovement)
                            // ─────────────────────────────────────────
                            playTorchPhase(root, sw, sh, density, d1, d2);
                        } else {
                            // ─────────────────────────────────────────
                            //  GĐ 3 : RUNG CỬA (bỏ qua đuốc)
                            //  Trả lại tương tác TRƯỚC KHI rung cửa
                            // ─────────────────────────────────────────
                            hideTouchBlocker();
                            startDoorRingingAnimation(imgDoor1, imgDoor2);
                        }
                    })
                    .start();
        });
    }

    /**
     * Lấy tọa độ TÂM của một View tính tương đối với root Fragment View.
     * Dùng getLocationOnScreen() để tính chính xác dù có nested layouts sâu.
     *
     * @return float[]{centerX, centerY} tương đối với root
     */
    private float[] getViewCenterRelativeToRoot(View root, View target) {
        int[] rootLoc   = new int[2];
        int[] targetLoc = new int[2];
        root.getLocationOnScreen(rootLoc);
        target.getLocationOnScreen(targetLoc);
        return new float[]{
                (targetLoc[0] - rootLoc[0]) + target.getWidth()  / 2f,
                (targetLoc[1] - rootLoc[1]) + target.getHeight() / 2f
        };
    }

    /**
     * GĐ 2 — Bước 1: Thêm SpotlightOverlayView và fade in bóng tối.
     * Sau khi overlay hiện xong → gọi startTorchMovement().
     */
    private void playTorchPhase(ViewGroup root, int sw, int sh, float density,
                                float[] door1Center, float[] door2Center) {
        // ── Tạo và thêm SpotlightOverlayView ──
        introMaskView = new SpotlightOverlayView(requireContext());
        // elevation 40dp: nổi trên nội dung game nhưng dưới ivTorch(50dp) và tvBigMessage(100dp)
        introMaskView.setElevation(40f * density);
        introMaskView.setAlpha(0f);
        // Spotlight ban đầu tắt (radius = 0)
        introMaskView.setSpotlight(sw / 2f, sh / 2f, 0f);

        // Thêm vào root với kích thước chính xác bằng root (MATCH_PARENT equivalent)
        ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(sw, sh);
        root.addView(introMaskView, lp);
        // Đảm bảo nằm ở góc (0,0) của root
        introMaskView.setX(0f);
        introMaskView.setY(0f);

        // ── Fade in bóng tối (500ms) → rồi di chuyển đuốc ──
        introMaskView.animate()
                .alpha(1f)
                .setDuration(500)
                .withEndAction(() -> {
                    if (!isAdded()) return;
                    startTorchMovement(root, sw, sh, density, door1Center, door2Center);
                })
                .start();
    }

    /**
     * GĐ 2 — Bước 2: Hiện torch, build Path, chạy ObjectAnimator theo Path.
     * AnimatorUpdateListener cập nhật spotlight theo ngọn lửa đuốc realtime.
     * Khi xong → fade out overlay → ẩn torch → GĐ3 rung cửa.
     */
    private void startTorchMovement(ViewGroup root, int sw, int sh, float density,
                                    float[] door1Center, float[] door2Center) {
        if (ivTorch == null || introMaskView == null) return;

        // Kích thước torch (fallback nếu chưa measure)
        final int tw = ivTorch.getWidth()  > 0 ? ivTorch.getWidth()  : (int)(48f * density);
        final int th = ivTorch.getHeight() > 0 ? ivTorch.getHeight() : (int)(96f * density);

        // Bán kính spotlight
        final float spotR = SPOTLIGHT_RADIUS_DP * density;

        // ── Đặt torch ra ngoài màn hình (phía dưới), căn giữa ngang ──
        ivTorch.setX(sw / 2f - tw / 2f);
        ivTorch.setY(sh + th);
        ivTorch.setVisibility(View.VISIBLE);

        // ─────────────────────────────────────────────────────────────
        //  Xây dựng Path cho cây đuốc
        //
        //  Quy ước: ObjectAnimator.ofFloat(view, View.X, View.Y, path)
        //  → set top-left (X, Y) của ivTorch.
        //
        //  Flame (ngọn lửa) nằm ở top-center của torch image:
        //    flameX = ivTorch.getX() + tw/2
        //    flameY = ivTorch.getY()  (+ offset nhỏ)
        //
        //  Để flame đến tọa độ (fx, fy):
        //    torchX = fx - tw/2
        //    torchY = fy
        // ─────────────────────────────────────────────────────────────

        // Tọa độ torchX, torchY tương ứng với mỗi waypoint flame:
        final float midX   = sw / 2f - tw / 2f;     // giữa màn hình
        final float midY   = sh * 0.38f;             // khoảng 40% chiều cao
        final float d1TorX = door1Center[0] - tw / 2f; // over cửa 1
        final float d1TorY = door1Center[1];
        final float d2TorX = door2Center[0] - tw / 2f; // over cửa 2
        final float d2TorY = door2Center[1];
        final float botX   = sw / 2f - tw / 2f;
        final float botY   = sh + th;               // dưới màn hình

        Path torchPath = new Path();

        // 1. Start: dưới màn hình
        torchPath.moveTo(botX, botY);

        // 2. Bay vào giữa màn hình (cubic bezier - smooth entry)
        torchPath.cubicTo(
                botX, sh * 0.65f,
                midX, sh * 0.50f,
                midX, midY);

        // 3. Swing sang trái → tâm cửa 1
        torchPath.cubicTo(
                midX, midY - sh * 0.04f,
                d1TorX + tw * 0.5f, d1TorY + sh * 0.03f,
                d1TorX, d1TorY);

        // 4. Swing sang phải → tâm cửa 2
        torchPath.cubicTo(
                d1TorX, d1TorY - sh * 0.02f,
                d2TorX, d2TorY - sh * 0.02f,
                d2TorX, d2TorY);

        // 5. Trở về giữa
        torchPath.cubicTo(
                d2TorX, d2TorY - sh * 0.04f,
                midX, midY - sh * 0.04f,
                midX, midY);

        // 6. Rớt xuống đáy màn hình
        torchPath.lineTo(botX, botY + th);

        // ── ObjectAnimator chạy theo Path ──
        ObjectAnimator torchAnim = ObjectAnimator.ofFloat(ivTorch, View.X, View.Y, torchPath);
        torchAnim.setDuration(TORCH_TOTAL_MS);
        torchAnim.setInterpolator(new android.view.animation.LinearInterpolator());
        activeTorchAnimator = torchAnim; // lưu lại để có thể cancel khi cần

        // ── AnimatorUpdateListener: cập nhật spotlight theo ngọn lửa ──
        // (đây là yêu cầu QUAN TRỌNG: lắng nghe tọa độ realtime của ivTorch)
        torchAnim.addUpdateListener(anim -> {
            if (ivTorch == null || introMaskView == null) return;

            // Tọa độ ngọn lửa = top-center của torch + offset nhỏ xuống dưới
            float flameX = ivTorch.getX() + tw / 2f;
            float flameY = ivTorch.getY() + density * 6f; // 6dp offset từ top → trung tâm ngọn lửa

            // Chỉ hiện spotlight khi torch đang trong màn hình (tránh spotlight lạc)
            boolean torchOnScreen = ivTorch.getY() < sh && (ivTorch.getY() + th) > 0;
            introMaskView.setSpotlight(flameX, flameY, torchOnScreen ? spotR : 0f);
        });

        // ── Khi đuốc kết thúc hành trình → GĐ3 ──
        torchAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                activeTorchAnimator = null;
                if (!isAdded()) return;

                // Tắt spotlight ngay khi torch rời màn hình
                if (introMaskView != null) introMaskView.setSpotlight(sw / 2f, sh / 2f, 0f);

                // Fade out lớp bóng tối (400ms)
                if (introMaskView != null) {
                    introMaskView.animate()
                            .alpha(0f)
                            .setDuration(400)
                            .withEndAction(() -> {
                                if (!isAdded()) return;
                                // Xóa SpotlightOverlayView khỏi root
                                if (introMaskView != null) {
                                    root.removeView(introMaskView);
                                    introMaskView = null;
                                }
                                // Ẩn torch
                                if (ivTorch != null) ivTorch.setVisibility(View.GONE);

                                // ───────────────────────────────────
                                //  GĐ 3 : RUNG CỬA
                                //  Trả lại tương tác TRƯỚC KHI rung cửa
                                // ───────────────────────────────────
                                hideTouchBlocker();
                                startDoorRingingAnimation(imgDoor1, imgDoor2);
                            })
                            .start();
                } else {
                    if (ivTorch != null) ivTorch.setVisibility(View.GONE);
                    hideTouchBlocker();
                    startDoorRingingAnimation(imgDoor1, imgDoor2);
                }
            }
        });

        torchAnim.start();
    }

    // =====================================================================
    //  DOOR RINGING ANIMATION — Lắc nhẹ 2 cửa chờ người chơi chọn
    // =====================================================================

    /**
     * Bắt đầu hiệu ứng rung cửa: 2 cửa lắc nhẹ qua lại mỗi 1 giây.
     * Mỗi cửa rung độc lập — dừng riêng khi người chơi nhấn vào.
     */
    private void startDoorRingingAnimation(ImageView door1, ImageView door2) {
        stopDoorRingingAnimation();

        isDoor1Ringing = true;
        isDoor2Ringing = true;
        doorRingingHandler = new Handler(Looper.getMainLooper());
        doorRingingRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAdded()) return;
                if (!isDoor1Ringing && !isDoor2Ringing) return; // cả hai đã dừng
                if (isDoor1Ringing && door1 != null) ringDoor(door1);
                if (isDoor2Ringing && door2 != null) ringDoor(door2);
                doorRingingHandler.postDelayed(this, 1000);
            }
        };
        doorRingingHandler.postDelayed(doorRingingRunnable, 500);
    }

    /**
     * Thực hiện 1 lần rung cho 1 ImageView.
     */
    private void ringDoor(ImageView door) {
        ObjectAnimator shake = ObjectAnimator.ofFloat(door, "rotation",
                0f, -5f, 5f, -5f, 5f, 0f);
        shake.setDuration(300);
        shake.setInterpolator(new android.view.animation.LinearInterpolator());
        shake.start();
    }

    /**
     * Dừng rung cửa 1 (cửa 2 vẫn tiếp tục nếu chưa nhấn).
     */
    private void stopDoor1Ringing() {
        isDoor1Ringing = false;
        if (imgDoor1 != null) imgDoor1.setRotation(0f);
    }

    /**
     * Dừng rung cửa 2 (cửa 1 vẫn tiếp tục nếu chưa nhấn).
     */
    private void stopDoor2Ringing() {
        isDoor2Ringing = false;
        if (imgDoor2 != null) imgDoor2.setRotation(0f);
    }

    /**
     * Dừng toàn bộ hiệu ứng rung cửa (cleanup).
     */
    private void stopDoorRingingAnimation() {
        isDoor1Ringing = false;
        isDoor2Ringing = false;
        if (doorRingingHandler != null && doorRingingRunnable != null) {
            doorRingingHandler.removeCallbacks(doorRingingRunnable);
        }
        if (imgDoor1 != null) imgDoor1.setRotation(0f);
        if (imgDoor2 != null) imgDoor2.setRotation(0f);
    }

    // =====================================================================
    //  ENVIRONMENT UI — Đổi nền + Click phóng to thẻ Môi trường
    // =====================================================================

    /**
     * Cập nhật giao diện môi trường:
     * - Đổi background của playAreaLayout thành ảnh "br_" + image_name
     * - Set click cho imgEnvironmentBack để phóng to ảnh gốc environment
     */
    public void updateEnvironmentUI() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null) return;

        // ── Nếu hệ thống Environment bị tắt → ẩn mọi UI liên quan, không đổi nền ──
        if (!mainActivity.useEnvironmentSystem) {
            // imgEnvironmentTooltip removed
            imgEnvironmentBack.setVisibility(View.GONE);
            // Không đổi nền — giữ nguyên background mặc định
            Log.d("GAME_MAIN", "🌍 Environment System OFF — ẩn UI môi trường");
            return;
        }

        GameDataModels.EnvironmentData env = mainActivity.currentEnvironment;
        if (env == null || env.imageName == null) {
            playAreaLayout.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            imgEnvironmentBack.setOnClickListener(null);
            // imgEnvironmentTooltip removed
            return;
        }

        // ── Phát BGM tương ứng với môi trường mới ──
        if (mainActivity.soundManager != null) {
            mainActivity.soundManager.playEnvironmentBGM(env.id);
        }

        // Đảm bảo hiện lại UI môi trường
        imgEnvironmentBack.setVisibility(View.VISIBLE);

        // 1. Ghép tên ảnh nền: "br_" + image_name
        String bgImageName = "br_" + env.imageName;
        int bgResId = getResources().getIdentifier(bgImageName, "drawable",
                requireContext().getPackageName());

        if (bgResId == 0) {
            bgResId = getResources().getIdentifier(env.imageName, "drawable",
                    requireContext().getPackageName());
            Log.w("GAME_MAIN", "⚠ Không tìm thấy \"" + bgImageName
                    + "\", fallback → \"" + env.imageName + "\"");
        }

        if (bgResId != 0) {
            playAreaLayout.setBackgroundResource(bgResId);
            Log.d("GAME_MAIN", "🌍 Đổi nền → " + bgImageName);
        } else {
            playAreaLayout.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            Log.w("GAME_MAIN", "⚠ Không tìm thấy ảnh environment nào!");
        }

        int cardResId = getResources().getIdentifier(env.imageName, "drawable",
                requireContext().getPackageName());
        final int previewResId = cardResId != 0 ? cardResId : bgResId;
        imgEnvironmentBack.setOnClickListener(v -> {
            if (previewResId != 0) {
                mainActivity.showImagePreviewDialog(previewResId);
            }
        });


    }

    // =====================================================================
    //  SOUND HELPERS
    // =====================================================================

    /** Phát SFX click nút — dùng nhanh từ mọi listener trong Fragment này */
    private void playClickSFX() {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX("sfx_btn_click");
    }

    /** Phát SFX mở/đóng Inventory */
    private void playInventorySFX() {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null)
            ma.soundManager.playSFX("sfx_open_and_close_inventory");
    }

    /**
     * Trả 2 lá cửa đang hiển thị trên bàn chơi về đầu doorDrawDeck.
     * Gọi trước khi lưu game để tránh mất bài.
     */
    public void returnCurrentDoorsToDeck() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null) return;

        if (currentDoor2 != null) {
            mainActivity.doorDrawDeck.add(0, currentDoor2);
            Log.d(TAG, "↩ Trả cửa 2 về drawDeck: " + currentDoor2.name);
            currentDoor2 = null;
        }
        if (currentDoor1 != null) {
            mainActivity.doorDrawDeck.add(0, currentDoor1);
            Log.d(TAG, "↩ Trả cửa 1 về drawDeck: " + currentDoor1.name);
            currentDoor1 = null;
        }
    }
}
