package com.example.ironhelmmobile;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.Toast;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * CombatFragment - Màn hình chiến đấu (Skirmish / Ambush / Boss Fight)
 *
 * Luồng hoạt động:
 * 1. Nhận doorType ("skirmish"/"ambush") và isRevealed (cửa đã lật hay chưa)
 *    HOẶC nhận isBoss=true + bossId để chuyển sang chế độ Boss Fight
 * 2. Bốc 1 quái vật từ monsterDrawDeck (hoặc tìm Boss từ bossDrawDeck)
 * 3. Tính bonus HP/Damage dựa trên doorType, isRevealed, dungeonLevel
 * 4. Lượt đi xen kẽ: Player chọn Energy -> Roll Dice -> Attack -> Monster Turn -> ...
 * 5. Kết thúc khi quái chết (thắng) hoặc player chết (game over)
 *
 * ═══ CÁCH GỌI TỪ CÁC FRAGMENT KHÁC ═══
 *
 * // Chiến đấu quái thường (Skirmish / Ambush):
 * CombatFragment combat = CombatFragment.newInstance("skirmish", true);
 *
 * // Chiến đấu Boss (từ ClearingFragment khi curse >= 10):
 * CombatFragment bossFight = CombatFragment.newBossInstance("boss_01");
 * getParentFragmentManager().beginTransaction()
 *     .replace(R.id.eventFragmentContainer, bossFight)
 *     .addToBackStack(null)
 *     .commit();
 */
public class CombatFragment extends Fragment {

    static final String TAG = "COMBAT";

    // ============ HELPER CLASSES ============
    CombatSetupHelper setupHelper;
    CombatAvoidHelper avoidHelper;
    CombatPlayerTurnHelper playerTurnHelper;
    CombatMonsterTurnHelper monsterTurnHelper;

    // ============ KEYS cho Bundle Arguments ============
 static final String ARG_DOOR_TYPE = "arg_door_type";
 static final String ARG_IS_REVEALED = "arg_is_revealed";
 static final String ARG_IS_BOSS = "arg_is_boss";       // Boss Fight flag
 static final String ARG_BOSS_ID = "arg_boss_id";       // ID Boss trong JSON

    // ============ Delay cho showBigMessage (ms) ============
    static final long TURN_ANNOUNCE_DELAY = 600; // Đợi thông báo lượt fade xong

    // ============ Biến lưu trạng thái Xúc xắc ============
    Runnable currentOnCompleteCallback;
    int[] currentResultArray;

    // ============ Biến trạng thái Combat ============
    Player player;                              // Tham chiếu tới Player hiện tại
    GameDataModels.MonsterData currentMonster;  // Quái vật đang đánh (cả Boss cũng dùng biến này)
    int monsterMaxHp;                           // HP tối đa quái (đã cộng bonus)
    int monsterCurrentHp;                       // HP hiện tại quái
    String doorType;                            // "skirmish" hoặc "ambush"
    boolean isRevealed;                         // Cửa đã bị lật (nhìn thấy) hay chưa

    // ============ Biến Boss Fight ============
    boolean isBossFight = false;                // true = đang đánh Boss
    String bossId;                              // ID Boss (VD: "boss_01")
    GameDataModels.BossData currentBossData;    // Lưu reference gốc BossData để vứt vào Discard

    // ============ Biến Mini-Boss Fight ============
    boolean isMiniBossFight = false;            // true = đang đánh Mini-Boss (treated as Boss with monster rewards)

    Random random = new Random();
    Handler handler = new Handler(Looper.getMainLooper()); // Handler cho delay
    boolean isCombatEnded = false;              // Cờ đánh dấu trận đấu kết thúc

    // ============ Flags Initial / Counter Strike ============
    boolean hasPlayerAttacked = false;          // Player đã ra đòn chưa
    boolean hasEnemyAttacked = false;            // Quái đã ra đòn chưa
    boolean ignorePlayerDefense = false;         // true = bỏ qua giảm sát thương Player (Undead Archer)
    boolean spiderWebDebuff = false;             // true = bị tơ nhện, đòn sau tốn thêm 1 Energy
    boolean firstPlayerDamageDealt = false;      // Lần đầu tiên player deal damage (cho bonus nếu ambush + isRevealed)

    // ============ Tracking for On-Kill effects ============
    int monsterHpBeforeLastHit = 0;              // Track monster HP before killing blow (Trophy check)

    // ============ UI Elements - Player ============
    ImageView imgPlayer;
    ProgressBar pbPlayerHp;
    TextView tvPlayerName;
    TextView tvPlayerHp;
    SlashView slashPlayer;
    ClawSlashView clawSlashPlayer;
    DeathCrossView deathCrossPlayer;

    // ============ UI Elements - Monster ============
    ImageView imgMonster;
    ProgressBar pbMonsterHp;
    TextView tvMonsterName;
    TextView tvMonsterHp;
    SlashView slashMonster;
    DeathCrossView deathCrossMonster;
    ImageView ivWeakness;

    // ============ UI Elements - Center ============
    TextView tvCombatTitle;
    ImageView ivMonsterEffectTooltip;
    TextView tvDiceResultLabel;
    LinearLayout layoutDiceResultValues;
    TextView tvDiceValue1;
    TextView tvDiceValue2;

    // ============ Interaction blocking during dice animation ============
    View interactionBlocker;
    int[] lastDiceResults; // Store raw dice results for display

    // ============ UI Elements - Action Buttons ============
    Button btnEnergy0;
    Button btnEnergy1;
    Button btnPotion;
    Button btnBerserk;
    Button btnLifeDrain;
    Button btnGreedy;
    Button btnPoisonDart;
    Button btnHolyGrenade;
    Button btnAxeThrow;
    Button btnSpetum;
    Button btnUndeathPotion;
    Button btnMagicAcorn;

    // ============ UI Elements - Inline Dice Buttons ============
    LinearLayout layoutDiceButtons;
    Button btnAcceptDice;
    Button btnRerollDice;
    boolean isPlayerRolling = false; // true = lượt player, hiện nút Accept/Reroll
    boolean canRerollCurrentTurn = false; // whether current player turn allows reroll
    int currentDiceCount = 2; // current dice count for the active roll

    // ============ Greedy Strike flag ============
    boolean isGreedyActive = false;

    public CombatFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize helper classes
        setupHelper = new CombatSetupHelper(this);
        avoidHelper = new CombatAvoidHelper(this);
        playerTurnHelper = new CombatPlayerTurnHelper(this);
        monsterTurnHelper = new CombatMonsterTurnHelper(this);
        
        // Lấy tham số từ Bundle
        if (getArguments() != null) {
            doorType = getArguments().getString(ARG_DOOR_TYPE, "skirmish");
            isRevealed = getArguments().getBoolean(ARG_IS_REVEALED, false);
            isBossFight = getArguments().getBoolean(ARG_IS_BOSS, false);
            bossId = getArguments().getString(ARG_BOSS_ID, null);
        } else {
            doorType = "skirmish";
            isRevealed = false;
            isBossFight = false;
            bossId = null;
        }
        Log.d(TAG, "CombatFragment - doorType: " + doorType
                + ", isRevealed: " + isRevealed
                + ", isBossFight: " + isBossFight
                + ", bossId: " + bossId);
    }

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: showCombatPotionDialog & useCombatPotion
    // ════════════════════════════════════════════════════
    void showCombatPotionDialog() {
        playerTurnHelper.showCombatPotionDialog();
    }

    void useCombatPotion(GameDataModels.PotionData potion) {
        playerTurnHelper.useCombatPotion(potion);
    }

    /**
     * Factory method tạo CombatFragment cho QUÁI THƯỜNG (Skirmish / Ambush)
     * @param doorType   Loại cửa: "skirmish" hoặc "ambush"
     * @param isRevealed true nếu cửa đã được lật trước khi vào
     * @return Instance mới của CombatFragment (chế độ quái thường)
     */
    public static CombatFragment newInstance(String doorType, boolean isRevealed) {
        CombatFragment fragment = new CombatFragment();
        Bundle args = new Bundle();
        args.putString(ARG_DOOR_TYPE, doorType);
        args.putBoolean(ARG_IS_REVEALED, isRevealed);
        args.putBoolean(ARG_IS_BOSS, false); // Đánh dấu rõ: KHÔNG phải Boss
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Factory method tạo CombatFragment cho BOSS FIGHT
     *
     * @param bossId ID của Boss trong game_data.json (VD: "boss_01", "boss_02", "boss_03")
     * @return Instance mới của CombatFragment (chế độ Boss Fight)
     */
    public static CombatFragment newBossInstance(String bossId) {
        CombatFragment fragment = new CombatFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_BOSS, true);   // Đánh dấu: ĐÂY LÀ BOSS
        args.putString(ARG_BOSS_ID, bossId);
        args.putString(ARG_DOOR_TYPE, "boss"); // doorType = "boss" để phân biệt trong log
        args.putBoolean(ARG_IS_REVEALED, false);
        fragment.setArguments(args);
        return fragment;
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_combat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ===== Bước 1: Ánh xạ UI =====
        initializeUI(view);

        // ===== Bước 1B: Thay đổi giao diện nếu là Boss Fight =====
        try {
            // Root layout trong fragment_combat.xml là ConstraintLayout
            ConstraintLayout rootLayout = (ConstraintLayout) view;

            // Random 1..5 (sử dụng field random đã khai báo trong class)
            int rnd = random.nextInt(7) + 1; // 1..5

            // Chọn prefix theo isBossFight
            String prefix = isBossFight ? "background_boss_" : "background_combat_";
            String imageName = prefix + rnd; // ví dụ: "background_combat_3" hoặc "background_boss_2"

            // Lấy resource ID động theo tên
            int drawableId = getResources().getIdentifier(imageName, "drawable", requireContext().getPackageName());

            if (drawableId != 0) {
                // Gán background an toàn
                rootLayout.setBackgroundResource(drawableId);
                Log.d(TAG, "Set combat background: " + imageName + " (resId=" + drawableId + ")");
            } else {
                // Nếu file drawable bị thiếu thì không crash, chỉ log
                Log.w(TAG, "Drawable not found for name: " + imageName + ". Falling back to existing background.");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error while setting random combat background", e);
        }

        // ===== Bước 2: Lấy Player từ MainActivity =====
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Error: MainActivity or Player is null!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ===== Bước 3: Bốc quái vật hoặc tìm Boss/Mini-Boss (CHỈ KHI CHƯA CÓ) =====
        if (currentMonster == null) {
            if (isBossFight) {
                // Phân biệt Boss thường và Mini-Boss bằng bossId
                if ("MINIBOSS".equals(bossId) || (bossId != null && bossId.startsWith("miniboss_"))) {
                    // ── MINI-BOSS FIGHT: Bốc từ minibossDrawDeck ──
                    setupHelper.drawMiniBossFromDeck(mainActivity);
                } else {
                    // ── BOSS FIGHT: Tìm boss từ bossDrawDeck theo bossId ──
                    setupHelper.drawBossFromDeck(mainActivity);
                }
            } else {
                // ── QUÁI THƯỜNG: Bốc từ monsterDrawDeck ──
                setupHelper.drawMonsterFromDeck(mainActivity);
            }
        } else {
            Log.d(TAG, "♻ Keeping already drawn monster: " + currentMonster.name
                    + " | HP: " + monsterCurrentHp + "/" + monsterMaxHp);
        }

        if (currentMonster == null) {
            Log.e(TAG, "Error: Unable to draw monster/boss!");
            appendLog("❌ Error: No opponent to fight!");
            return;
        }

        // ===== Bước 4: Hiển thị thông tin Player và Monster =====
        setupHelper.displayPlayerInfo(mainActivity);
        setupHelper.displayMonsterInfo();

        // ===== Bước 5: Tính toán bonus và bắt đầu trận đấu (CHỈ LẦN ĐẦU) =====
        avoidHelper.checkAvoidConflict(() -> {
            if (monsterMaxHp == 0) {
                if (isBossFight) {
                    // Boss Fight: không có bonus doorType, Player luôn đi trước
                    setupHelper.initBossCombatStats();
                } else {
                    // Quái thường: tính bonus theo doorType + isRevealed
                    setupHelper.initCombatStats();
                }
            } else {
                // View bị tạo lại (config change) → chỉ cập nhật lại UI, không restart turn
                Log.d(TAG, "♻ Restoring combat UI (stats not recalculated)");
                updateMonsterUI();
                updatePlayerUI();
            }
        });
    }
    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Avoid Conflict
    // ════════════════════════════════════════════════════
    void checkAvoidConflict(Runnable onProceedToCombat) {
        avoidHelper.checkAvoidConflict(onProceedToCombat);
    }

    /**
     * Ánh xạ tất cả UI elements từ layout
     */
 void initializeUI(View view) {
        // Player
        tvPlayerName = view.findViewById(R.id.tvPlayerName);
        imgPlayer = view.findViewById(R.id.imgPlayer);
        pbPlayerHp = view.findViewById(R.id.pbPlayerHp);
        tvPlayerHp = view.findViewById(R.id.tvPlayerHp);
        slashPlayer = view.findViewById(R.id.slashPlayer);
        clawSlashPlayer = view.findViewById(R.id.clawSlashPlayer);
        deathCrossPlayer = view.findViewById(R.id.deathCrossPlayer);

        // Monster
        tvMonsterName = view.findViewById(R.id.tvMonsterName);
        imgMonster = view.findViewById(R.id.imgMonster);
        pbMonsterHp = view.findViewById(R.id.pbMonsterHp);
        tvMonsterHp = view.findViewById(R.id.tvMonsterHp);
        slashMonster = view.findViewById(R.id.slashMonster);
        deathCrossMonster = view.findViewById(R.id.deathCrossMonster);
        ivWeakness = view.findViewById(R.id.ivWeakness);

        // Center
        tvCombatTitle = view.findViewById(R.id.tvCombatTitle);
        ivMonsterEffectTooltip = view.findViewById(R.id.ivMonsterEffectTooltip);
        tvDiceResultLabel = view.findViewById(R.id.tvDiceResultLabel);
        layoutDiceResultValues = view.findViewById(R.id.layoutDiceResultValues);
        tvDiceValue1 = view.findViewById(R.id.tvDiceValue1);
        tvDiceValue2 = view.findViewById(R.id.tvDiceValue2);

        // Interaction blocker view (invisible by default)
        interactionBlocker = view.findViewById(R.id.interactionBlocker);
        interactionBlocker.setVisibility(View.GONE);

        // Actions
        btnEnergy0 = view.findViewById(R.id.btnEnergy0);
        btnEnergy1 = view.findViewById(R.id.btnEnergy1);
        btnPotion = view.findViewById(R.id.btnPotion);
        btnBerserk = view.findViewById(R.id.btnBerserk);
        btnLifeDrain = view.findViewById(R.id.btnLifeDrain);
        btnGreedy = view.findViewById(R.id.btnGreedy);
        btnPoisonDart = view.findViewById(R.id.btnPoisonDart);
        btnHolyGrenade = view.findViewById(R.id.btnHolyGrenade);
        btnAxeThrow = view.findViewById(R.id.btnAxeThrow);
        btnSpetum = view.findViewById(R.id.btnSpetum);
        btnUndeathPotion = view.findViewById(R.id.btnUndeathPotion);
        btnMagicAcorn = view.findViewById(R.id.btnMagicAcorn);

        // Inline Dice Buttons (Accept / Reroll)
        layoutDiceButtons = view.findViewById(R.id.layoutDiceButtons);
        btnAcceptDice = view.findViewById(R.id.btnAcceptDice);
        btnRerollDice = view.findViewById(R.id.btnRerollDice);

        // ── Image Preview: click opens preview dialog. Prefer showing original image (without "br_" prefix) if available.
        imgPlayer.setOnClickListener(v -> {
            ImageView iv = (ImageView) v;
            Object tag = iv.getTag();
            if (tag instanceof Integer && (int) tag != 0) {
                int resId = (int) tag;
                int previewResId = resId;
                try {
                    String entryName = getResources().getResourceEntryName(resId);
                    String originalName = entryName.startsWith("br_") ? entryName.substring(3) : entryName;
                    int origResId = getResources().getIdentifier(originalName, "drawable", requireContext().getPackageName());
                    if (origResId != 0) previewResId = origResId;
                } catch (Exception ignored) {
                }
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showImagePreviewDialog(previewResId);
                }
            }
        });

        imgMonster.setOnClickListener(v -> {
            ImageView iv = (ImageView) v;
            Object tag = iv.getTag();
            if (tag instanceof Integer && (int) tag != 0) {
                int resId = (int) tag;
                int previewResId = resId;
                try {
                    String entryName = getResources().getResourceEntryName(resId);
                    String originalName = entryName.startsWith("br_") ? entryName.substring(3) : entryName;
                    int origResId = getResources().getIdentifier(originalName, "drawable", requireContext().getPackageName());
                    if (origResId != 0) previewResId = origResId;
                } catch (Exception ignored) {
                }
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showImagePreviewDialog(previewResId);
                }
            }
        });
        // Potion button click default (will be configured in startPlayerTurn)
        if (btnPotion != null) {
            btnPotion.setOnClickListener(v -> showCombatPotionDialog());
        }
    }

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Drawing Monsters/Bosses
    // ════════════════════════════════════════════════════
    // These methods are now in CombatSetupHelper

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Display Info
    // ════════════════════════════════════════════════════
    void displayPlayerInfo(MainActivity mainActivity) {
        setupHelper.displayPlayerInfo(mainActivity);
    }

    void displayMonsterInfo() {
        setupHelper.displayMonsterInfo();
    }

    /**
     * Cập nhật UI chỉ số Player (HP bar, text HP, Energy, Poison)
     */
    void updatePlayerUI() {
        int newHp = player.getCurrentHp();
        int maxHp = player.getMaxHp();

        pbPlayerHp.setMax(maxHp);
        animateHpBar(pbPlayerHp, newHp);
        tintHpBar(pbPlayerHp, newHp, maxHp);
        tvPlayerHp.setText("HP: " + newHp + "/" + maxHp);

        // Đồng bộ HUD trên GameMainFragment (Energy, Poison, Gold... hiển thị trên HUD)
        GameMainFragment gameMain = getGameMain();
        if (gameMain != null) gameMain.updateHUD();
    }

    /**
     * Cập nhật UI chỉ số Monster (HP bar, text HP)
     */
    void updateMonsterUI() {
        int curHp = Math.max(0, monsterCurrentHp);

        pbMonsterHp.setMax(monsterMaxHp);
        animateHpBar(pbMonsterHp, curHp);
        tintHpBar(pbMonsterHp, curHp, monsterMaxHp);
        tvMonsterHp.setText("HP: " + curHp + "/" + monsterMaxHp);

        // Monster effect tooltip icon
        if (ivMonsterEffectTooltip != null) {
            if (currentMonster != null && currentMonster.eff1 != null && !currentMonster.eff1.trim().isEmpty()) {
                ivMonsterEffectTooltip.setVisibility(View.VISIBLE);
                ivMonsterEffectTooltip.setOnClickListener(v ->
                        TooltipHelper.showTooltip(requireContext(), v,
                                currentMonster.name, currentMonster.eff1));
            } else {
                ivMonsterEffectTooltip.setVisibility(View.GONE);
                ivMonsterEffectTooltip.setOnClickListener(null);
            }
        }
    }

    // ====================================================================
    // PHẦN 3: KHỞI TẠO TRẬN ĐÁNH (Tính Bonus và Lượt đi)
    // ====================================================================

    /**
     * Helper: Lấy GameMainFragment (parent) để gọi showBigMessage
     */
    GameMainFragment getGameMain() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            return (GameMainFragment) parent;
        }
        return null;
    }

    /**
     * Hiển thị thông báo lượt đánh qua showBigMessage của GameMainFragment
     */
    void showTurnAnnouncement(String message) {
        GameMainFragment gameMain = getGameMain();
        if (gameMain != null) {
            gameMain.showBigMessage(message);
        }
    }

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Init Combat Stats
    // ════════════════════════════════════════════════════
    void initBossCombatStats() {
        setupHelper.initBossCombatStats();
    }

    void initCombatStats() {
        setupHelper.initCombatStats();
    }

    // ====================================================================

    /**
     * Check if player has a Dagger equipped as primary weapon.
     */
    /**
     * Check if the player has a ONE-HANDED primary weapon equipped.
     * Two-handed weapons are represented by primaryHand == offHand (same object reference).
     */
 boolean hasOneHandEquipped() {
        if (player == null || player.equipment == null) return false;
        if (player.equipment.primaryHand == null) return false;
        // If offHand is the same reference as primaryHand, it's a two-hand weapon -> not eligible
        if (player.equipment.offHand != null && player.equipment.offHand == player.equipment.primaryHand) return false;
        return true;
    }

    /**
     * Check if player has both primary and off-hand equipped with different items (two different one-handed weapons).
     * Returns true only when both slots are non-null, not the same object (not a two-handed weapon), and names differ.
     */
 boolean hasTwoDifferentWeaponsEquipped() {
        if (player == null || player.equipment == null) return false;
        if (player.equipment.primaryHand == null || player.equipment.offHand == null) return false;
        // If they reference the same object it's a two-handed weapon
        if (player.equipment.primaryHand == player.equipment.offHand) return false;
        String pName = player.equipment.primaryHand.name != null ? player.equipment.primaryHand.name : "";
        String oName = player.equipment.offHand.name != null ? player.equipment.offHand.name : "";
        return !pName.isEmpty() && !oName.isEmpty() && !pName.equals(oName);
    }

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Dice Rolling & Player Turn
    // ════════════════════════════════════════════════════
    void rollDice(int diceCount, Runnable onComplete, int[] result, boolean playerRolling) {
        playerTurnHelper.rollDice(diceCount, onComplete, result, playerRolling);
    }

    void acceptDiceResult() {
        playerTurnHelper.acceptDiceResult();
    }

    void performShadowStrike(Runnable onComplete) {
        playerTurnHelper.performShadowStrike(onComplete);
    }

    void showParryDialog(int bonusDamage, Runnable onProceedNormally) {
        playerTurnHelper.showParryDialog(bonusDamage, onProceedNormally);
    }

    // ====================================================================
    // PHẦN 4: LOGIC ĐỔ XÚC XẮC 3D - PROCESSDICERESULT (delegated to CombatPlayerTurnHelper)
    // ====================================================================
    // Note: processDiceResult() is fully implemented in CombatPlayerTurnHelper.processDiceResult()
    // and is called via rollDice() callback. Do NOT add duplicate logic here.

    /**
     * Hiện nút Accept / Reroll sau khi có kết quả xúc xắc
     */
 void showDiceButtons(int baseDamage) {
        if (layoutDiceButtons != null) {
            layoutDiceButtons.setVisibility(View.VISIBLE);
        }

        // Cập nhật text nút Reroll với Energy hiện tại
        if (btnRerollDice != null) {
            btnRerollDice.setText("🎲 Reroll (1 Energy)");
            boolean showReroll = canRerollCurrentTurn && player.getEnergy() >= 1;
            btnRerollDice.setEnabled(showReroll);
            btnRerollDice.setAlpha(showReroll ? 1.0f : 0.4f);
            btnRerollDice.setVisibility(showReroll ? View.VISIBLE : View.GONE);
        }

        // Nút Accept: Chấp nhận kết quả
        if (btnAcceptDice != null) {
            btnAcceptDice.setOnClickListener(v -> {
                hideDiceButtons();
                acceptDiceResult();
            });
        }

        // Nút Reroll: Tốn 1 XP, đổ lại
        if (btnRerollDice != null) {
            btnRerollDice.setOnClickListener(v -> {
                if (canRerollCurrentTurn && player.getEnergy() >= 1) {
                    player.modifyEnergy(-1);
                    appendLog("🔄 Reroll! Spend 1 Energy (Remaining " + player.getEnergy() + " Energy)");

                    // ════════════════════════════════════════════════════
                    // Malicia (boss_09): Player takes 1 damage and 1 poison when rerolling.
                    // ════════════════════════════════════════════════════
                    if ("boss_09".equals(currentMonster.id)) {
                        player.modifyHp(-1);
                        player.modifyPoison(1);
                        playTakeDamageAnim(imgPlayer);
                        showFloatingDamage(imgPlayer, 1);
                        appendLog("😈 Malicia punishes your hesitation! You take 1 damage and 1 poison for rerolling.");
                    }
                    // ════════════════════════════════════════════════════
                    // Umruss (mon_35): Player takes 1 poison when rerolling 2 dice
                    // ════════════════════════════════════════════════════
                    if ("mon_35".equals(currentMonster.id) && currentDiceCount == 2) {
                        player.modifyPoison(1);
                        appendLog("😈 Umruss punishes your hesitation! You take 1 poison for rerolling.");
                    }

                    updatePlayerUI();
                    hideDiceButtons();
                    // Use currentDiceCount so skill_20 (Tactics) reroll with 1 die shows 1 die on screen
                    int rerollCount = currentDiceCount;
                    MainActivity ma = (MainActivity) getActivity();
                    if (ma != null) {
                        playSound("sfx_btn_click");
                        playSound("sfx_dice_roll");
                        ma.triggerGlobalDiceRoll(rerollCount, results -> {
                            try { ma.hideGlobalDice(); } catch (Exception ignored) {}
                            playerTurnHelper.processDiceResult(results);
                        });
                    } else {
                        // fallback
                        if (rerollCount == 1) {
                            int rd1 = random.nextInt(6) + 1;
                            playerTurnHelper.processDiceResult(new int[]{rd1});
                        } else {
                            int rd1 = random.nextInt(6) + 1;
                            int rd2 = random.nextInt(6) + 1;
                            playerTurnHelper.processDiceResult(new int[]{rd1, rd2});
                        }
                    }
                }
            });
        }
    }

    /**
     * Ẩn nút Accept / Reroll
     */
 void hideDiceButtons() {
        if (layoutDiceButtons != null) {
            layoutDiceButtons.setVisibility(View.GONE);
        }
    }

    // ====================================================================
    // PHẦN 4B: ANIMATION TẤN CÔNG
    // ====================================================================

    /**
     * Animation tấn công nâng cao:
     *  - Phase 1 (150ms): Lao tới mục tiêu nhanh, phóng to nhẹ + lunge xuống → AccelerateInterpolator
     *  - Impact: gọi onHit (xử lý damage + hiệu ứng trúng đòn)
     *  - Phase 2 (300ms): Bật trở lại vị trí gốc với OvershootInterpolator (rung lắc, tạo cảm giác đàn hồi)
     */
    void attackAnimation(View attacker, View defender, boolean isPlayerAttacking, Runnable onHit) {
        // Khoảng cách lao tới (xa hơn để trông mạnh mẽ hơn)
        float dashX = isPlayerAttacking ? 145f : -145f;
        float lungeY = 12f; // nhún xuống nhẹ lúc lao ra

        // Phase 1: Lao nhanh về phía defender — AccelerateInterpolator cho cảm giác phóng tốc
        attacker.animate()
                .translationX(dashX)
                .translationY(lungeY)
                .scaleX(1.15f)
                .scaleY(1.15f)
                .setDuration(150)
                .setInterpolator(new AccelerateInterpolator(2f))
                .withEndAction(() -> {
                    // Impact — áp dụng damage & hiệu ứng trúng đòn
                    if (onHit != null) onHit.run();

                    // Phase 2: Bật trở về — OvershootInterpolator cho cảm giác đàn hồi
                    attacker.animate()
                            .translationX(0f)
                            .translationY(0f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(320)
                            .setInterpolator(new OvershootInterpolator(2f))
                            .start();
                })
                .start();
    }

    // ════════════════════════════════════════════════════
    // DELEGATE TO HELPER: Monster Turn
    // ════════════════════════════════════════════════════
    void monsterTurn(int bonusDamage) {
        monsterTurnHelper.monsterTurn(bonusDamage);
    }

    void proceedMonsterAttack(int totalDmg) {
        monsterTurnHelper.proceedMonsterAttack(totalDmg);
    }

    void performExplodingDiceRoll3D(int diceToRoll, int accumulatedDamage, Runnable onComplete, int[] finalResult) {
        monsterTurnHelper.performExplodingDiceRoll3D(diceToRoll, accumulatedDamage, onComplete, finalResult);
    }

    void checkReaction_ShieldOfDraining(int totalDmg, Runnable next) {
        monsterTurnHelper.checkReaction_ShieldOfDraining(totalDmg, next);
    }

    void checkReaction_Shuriken(Runnable next) {
        monsterTurnHelper.checkReaction_Shuriken(next);
    }

    void checkReaction_Garlic(int totalDmg, Runnable next) {
        monsterTurnHelper.checkReaction_Garlic(totalDmg, next);
    }

    // ====================================================================
    // PHẦN 6: LOGIC LƯỢT NGƯỜI CHƠI (Player Turn)
    // ====================================================================

    /**
     * Bắt đầu lượt của người chơi
     */
    void startPlayerTurn() {
        playerTurnHelper.startPlayerTurn();
    }

    // ════════════════════════════════════════════════════════
    // DELEGATE TO HELPER: handleVictory & handleGameOver
    // ════════════════════════════════════════════════════════
    void handleVictory() {
        monsterTurnHelper.handleVictory();
    }

    void handleGameOver() {
        monsterTurnHelper.handleGameOver();
    }

    // ====================================================================
    // HELPER METHODS (UI utilities — logic is in helpers)
    // ====================================================================

    void hideActionButtons() {
        if (btnEnergy0 != null) btnEnergy0.setVisibility(View.INVISIBLE);
        if (btnEnergy1 != null) btnEnergy1.setVisibility(View.INVISIBLE);
        if (btnPotion != null) btnPotion.setVisibility(View.INVISIBLE);
        if (btnBerserk != null) btnBerserk.setVisibility(View.GONE);
        if (btnLifeDrain != null) btnLifeDrain.setVisibility(View.GONE);
        if (btnGreedy != null) btnGreedy.setVisibility(View.GONE);
        if (btnPoisonDart != null) btnPoisonDart.setVisibility(View.GONE);
        if (btnHolyGrenade != null) btnHolyGrenade.setVisibility(View.GONE);
        if (btnAxeThrow != null) btnAxeThrow.setVisibility(View.GONE);
        if (btnSpetum != null) btnSpetum.setVisibility(View.GONE);
        if (btnUndeathPotion != null) btnUndeathPotion.setVisibility(View.GONE);
        if (btnMagicAcorn != null) btnMagicAcorn.setVisibility(View.GONE);
    }

    void showActionButtons() {
        // Staggered pop-in: Energy0 → Energy1 → Potion (80ms apart)
        popInViewDelayed(btnEnergy0, 0);
        popInViewDelayed(btnEnergy1, 80);
        popInViewDelayed(btnPotion,  160);
        // Skill buttons shown (and animated) conditionally in setupSkillButtons()
    }
 void updateButtonAppearance(Button btn, boolean enabled) {
        if (enabled) {
            btn.setAlpha(1.0f);
        } else {
            btn.setAlpha(0.4f); // Mờ đi khi disable
        }
    }

    /**
     * Centralized helper to play short SFX via MainActivity.soundManager
     */
    void playSound(String sfxName) {
        try {
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                ma.soundManager.playSFX(sfxName);
            }
        } catch (Exception e) {
            Log.w(TAG, "playSound failed: " + sfxName, e);
        }
    }

    /**
     * Wrapper to request SoundManager to play combat BGM (pause env etc.)
     */
    void playCombatBGM(int[] bgmArray) {
        try {
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                ma.soundManager.playCombatBGM(bgmArray);
            }
        } catch (Exception e) {
            Log.w(TAG, "playCombatBGM failed", e);
        }
    }

    /**
     * Wrapper to stop combat BGM (SoundManager will resume env BGM if applicable)
     */
    void stopCombatBGM() {
        try {
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                ma.soundManager.stopCombatBGM();
            }
        } catch (Exception e) {
            Log.w(TAG, "stopCombatBGM failed", e);
        }
    }

    /**
     * Wrapper to stop all BGM (both env and combat)
     */
    void stopGlobalBGM() {
        try {
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                ma.soundManager.stopBGM();
            }
        } catch (Exception e) {
            Log.w(TAG, "stopGlobalBGM failed", e);
        }
    }

    /**
     * Schedule a turn transition: shows announcement then runs next action after TURN_ANNOUNCE_DELAY
     */
    void scheduleNextTurn(long initialDelay, String announcement, Runnable nextTurnAction) {
        handler.postDelayed(() -> {
            if (isCombatEnded || !isAdded()) return;
            showTurnAnnouncement(announcement);
            handler.postDelayed(() -> {
                if (isCombatEnded || !isAdded()) return;
                if (nextTurnAction != null) nextTurnAction.run();
            }, TURN_ANNOUNCE_DELAY);
        }, initialDelay);
    }

    /**
     * Centralized helper to set combat images (prefer "br_" prefixed assets) and attach tag for preview
     */
    void setCombatImage(ImageView imgView, String originalImageName) {
        if (imgView == null || originalImageName == null || !isAdded()) return;
        String pref = "br_";
        String candidate = originalImageName.startsWith(pref) ? originalImageName : pref + originalImageName;
        int resId = 0;
        try {
            resId = getResources().getIdentifier(candidate, "drawable", requireContext().getPackageName());
        } catch (Exception ignored) {
            resId = 0;
        }
        if (resId == 0) {
            try {
                resId = getResources().getIdentifier(originalImageName, "drawable", requireContext().getPackageName());
            } catch (Exception ignored) { resId = 0; }
        }
        if (resId != 0) {
            imgView.setImageResource(resId);
            imgView.setTag(resId);
        } else {
            imgView.setTag(0);
        }
    }

    /**
     * Ghi log chiến đấu (chỉ Logcat, không hiển thị trên UI)
     */
    void appendLog(String message) {
        Log.d(TAG, "[LOG] " + message);
    }

    // ====================================================================
    // VÙNG HIỆU ỨNG ANIMATION CHIẾN ĐẤU (FRUIT NINJA STYLE)
    // ====================================================================

    /**
     * Hiệu ứng bị đánh: SlashView (vết chém) + Shake (rung lắc)
     * Player bị đánh → ClawSlashView (3 vết cào đỏ, quái vật tấn công)
     * Monster bị đánh → SlashView (vết chém xanh, player tấn công)
     */
    void playTakeDamageAnim(ImageView defender) {
        if (defender.getId() == R.id.imgPlayer) {
            // Quái vật tấn công player → dùng ClawSlashView (3 vết cào đỏ)
            if (clawSlashPlayer != null) {
                clawSlashPlayer.setRotation(random.nextInt(40) - 20); // Xoay nhẹ ±20°
                clawSlashPlayer.setScaleX(random.nextBoolean() ? 1f : -1f);
                clawSlashPlayer.playSlash();

                handler.postDelayed(() -> {
                    if (isAdded() && clawSlashPlayer != null) {
                        clawSlashPlayer.setVisibility(View.GONE);
                    }
                }, 400);
            }
        } else if (defender.getId() == R.id.imgMonster) {
            // Player tấn công monster → dùng SlashView (vết chém xanh)
            if (slashMonster != null) {
                slashMonster.setRotation(random.nextInt(360));
                slashMonster.setScaleX(random.nextBoolean() ? 1f : -1f);
                slashMonster.setScaleY(random.nextBoolean() ? 1f : -1f);
                slashMonster.playSlash();

                handler.postDelayed(() -> {
                    if (isAdded() && slashMonster != null) {
                        slashMonster.setVisibility(View.GONE);
                    }
                }, 400);
            }
        }

        // Rung lắc nhân vật bị đánh
        ObjectAnimator shake = ObjectAnimator.ofFloat(
                defender, "translationX",
                0f, 25f, -25f, 25f, -25f, 15f, -15f, 6f, -6f, 0f
        );
        shake.setDuration(400);
        shake.start();
    }

    /**
     * Hiển thị số sát thương bay lên từ đối tượng bị đánh
     * Giai đoạn 1: Bật nảy lên rõ nét (800ms)
     * Giai đoạn 2: Bay lên + mờ dần (600ms) rồi tự xóa
     */
    void showFloatingDamage(View target, int damage) {
        if (getContext() == null || getView() == null) return;

        TextView tvDamage = new TextView(getContext());
        tvDamage.setText("-" + damage);
        tvDamage.setTextColor(Color.parseColor("#FF0000"));
        tvDamage.setTextSize(24f);
        tvDamage.setTypeface(null, Typeface.BOLD);
        tvDamage.setShadowLayer(8f, 0f, 0f, Color.WHITE);

        ViewGroup root = (ViewGroup) getView();
        root.addView(tvDamage);

        int[] location = new int[2];
        target.getLocationInWindow(location);
        int[] rootLocation = new int[2];
        root.getLocationInWindow(rootLocation);

        boolean isPlayer = (target.getId() == R.id.imgPlayer);

        float targetLeft    = location[0] - rootLocation[0];
        float targetRight   = location[0] - rootLocation[0] + target.getWidth();
        float targetCenterX = (targetLeft + targetRight) / 2f;
        float targetCenterY = location[1] - rootLocation[1] + target.getHeight() / 2f;

        // P0 — xuất phát từ GIỮA nhân vật
        float startX = targetCenterX;
        float startY = targetCenterY;

        // P1 — Bezier control: nhảy ra ngoài và lên trên
        // Player: nhảy sang phải | Monster: nhảy sang trái
        float ctrlX = isPlayer ? startX + 600f : startX - 600f;
        float ctrlY = startY - 1000f;

        // P2 — kết thúc: rơi xuống đáy gần trung tâm
        float endX  = isPlayer ? startX + 400f : startX - 400f;
        float endY  = startY + 1000f;

        tvDamage.setX(startX);
        tvDamage.setY(startY);
        tvDamage.setAlpha(1f);

        // 1 animator duy nhất 1400ms — Quadratic Bezier arc
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1400);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.addUpdateListener(anim -> {
            float t  = anim.getAnimatedFraction();
            float mt = 1f - t;

            // Quadratic Bezier: B(t) = (1-t)²·P0 + 2(1-t)t·P1 + t²·P2
            float curX = mt * mt * startX + 2f * mt * t * ctrlX + t * t * endX;
            float curY = mt * mt * startY + 2f * mt * t * ctrlY + t * t * endY;
            tvDamage.setX(curX);
            tvDamage.setY(curY);

            // Chữ: lớn đến đỉnh (t=0.35) rồi nhỏ dần
            float textSize;
            if (t < 0.35f) {
                textSize = 24f + 24f * (t / 0.35f);          // 24sp → 48sp
            } else {
                textSize = 48f * (1f - (t - 0.35f) / 0.65f); // 48sp → 0
            }
            tvDamage.setTextSize(Math.max(textSize, 1f));

            // Alpha: mờ dần từ 60% trở đi
            tvDamage.setAlpha(t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                try { root.removeView(tvDamage); } catch (Exception ignored) {}
            }
        });
        animator.start();
    }

    // ====================================================================
    // HP BAR ANIMATION & COLOUR HELPERS
    // ====================================================================

    /**
     * HP bar "damage drain" animation:
     *
     * ┌─ HP giảm ──────────────────────────────────────────────────────┐
     * │ 1. Colored fill tụt NGAY về HP mới (tức thì)                  │
     * │ 2. White ghost bar giữ nguyên ở HP cũ (thấy thanh trắng dôi)  │
     * │ 3. Sau 180ms ghost bar tụt từ từ (550ms) về HP mới → biến mất │
     * └────────────────────────────────────────────────────────────────┘
     * ┌─ HP tăng ──────────────────────────────────────────────────────┐
     * │ Colored fill chạy lên mượt 350ms, ghost giữ sync              │
     * └────────────────────────────────────────────────────────────────┘
     */
    private void animateHpBar(ProgressBar bar, int toProgress) {
        if (bar == null) return;
        int fromProgress = bar.getProgress();

        if (toProgress < fromProgress) {
            // ── HP decreased ──────────────────────────────────────────
            // Step 1: instantly drop colored fill to new HP
            bar.setProgress(toProgress);
            // Step 2: ghost bar stays at old HP value
            bar.setSecondaryProgress(fromProgress);

            // Step 3: after brief pause, slowly drain the ghost bar
            handler.postDelayed(() -> {
                if (!isAdded()) return;
                ObjectAnimator ghostAnim = ObjectAnimator.ofInt(
                        bar, "secondaryProgress", fromProgress, toProgress);
                ghostAnim.setDuration(550);
                ghostAnim.setInterpolator(new DecelerateInterpolator(1.2f));
                ghostAnim.start();
            }, 180);

        } else {
            // ── HP increased (heal) or no change ─────────────────────
            // Smooth fill-up animation, ghost kept in sync behind
            ObjectAnimator anim = ObjectAnimator.ofInt(bar, "progress", fromProgress, toProgress);
            anim.setDuration(350);
            anim.setInterpolator(new DecelerateInterpolator(1.5f));
            anim.start();
            bar.setSecondaryProgress(toProgress); // ghost in sync, invisible behind colored fill
        }
    }

    /**
     * Tint the progress fill based on HP percentage:
     *   > 55 % → green  (#4CAF50)
     *   > 28 % → orange (#FF9800)
     *   ≤ 28 % → red    (#F44336)
     * Uses setProgressTintList (API 21+) so it works without changing the drawable.
     */
    private void tintHpBar(ProgressBar bar, int current, int max) {
        if (bar == null) return;
        float pct = max > 0 ? (float) current / max : 0f;
        int color;
        if      (pct > 0.55f) color = 0xFF4CAF50; // Green
        else if (pct > 0.28f) color = 0xFFFF9800; // Orange
        else                  color = 0xFFF44336; // Red
        bar.setProgressTintList(ColorStateList.valueOf(color));
        // Giữ ghost bar (secondaryProgress) luôn trắng, không bị tint đổi màu
        bar.setSecondaryProgressTintList(ColorStateList.valueOf(0xDDFFFFFF));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Stop combat BGM when leaving (covers all exit paths: option quit, avoid, victory, game over)
        stopCombatBGM();
        // Xóa tất cả callback pending để tránh memory leak
        handler.removeCallbacksAndMessages(null);
        isCombatEnded = true;
    }

    // ====================================================================
    // DICE RESULT DISPLAY & INTERACTION BLOCKING
    // ====================================================================

    /**
     * Show dice result display for PLAYER rolls.
     * @param isPlayerTurn true for player, shows "Dice Result:" label and individual dice values
     * @param results raw dice array
     * @param baseDamage calculated damage
     */
    void showDiceResultDisplay(boolean isPlayerTurn, int[] results, int baseDamage) {
        if (tvDiceResultLabel == null || layoutDiceResultValues == null) return;

        tvDiceResultLabel.setText("🎲 Dice Result:");
        tvDiceResultLabel.setTextColor(Color.parseColor("#FFD700"));
        tvDiceResultLabel.setVisibility(View.VISIBLE);
        layoutDiceResultValues.setVisibility(View.VISIBLE);

        if (results.length >= 1 && tvDiceValue1 != null) {
            tvDiceValue1.setText(String.valueOf(results[0]));
            tvDiceValue1.setVisibility(View.VISIBLE);
            popInView(tvDiceValue1);
        }
        if (results.length >= 2 && tvDiceValue2 != null) {
            tvDiceValue2.setText(String.valueOf(results[1]));
            tvDiceValue2.setVisibility(View.VISIBLE);
            popInView(tvDiceValue2);
        } else if (tvDiceValue2 != null) {
            tvDiceValue2.setVisibility(View.GONE);
        }
    }

    /**
     * Pop-in scale animation: scale 0 → 1.0 with OvershootInterpolator.
     * Also sets visibility to VISIBLE.
     * Package-accessible so CombatPlayerTurnHelper can call it.
     */
    void popInView(View v) {
        if (v == null) return;
        v.setVisibility(View.VISIBLE);
        v.setScaleX(0f);
        v.setScaleY(0f);
        v.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(250)
                .setInterpolator(new OvershootInterpolator(2.5f))
                .start();
    }

    /**
     * Delayed pop-in: sets visibility immediately (scale 0 so button is invisible),
     * then plays the pop-in animation after [delayMs] ms.
     * Use this for staggered button appearances.
     */
    void popInViewDelayed(View v, long delayMs) {
        if (v == null) return;
        v.setVisibility(View.VISIBLE);
        v.setScaleX(0f);
        v.setScaleY(0f);
        if (delayMs <= 0) {
            v.animate()
                    .scaleX(1f).scaleY(1f)
                    .setDuration(250)
                    .setInterpolator(new OvershootInterpolator(2.5f))
                    .start();
        } else {
            handler.postDelayed(() -> {
                if (!isAdded() || v.getVisibility() != View.VISIBLE) return;
                v.animate()
                        .scaleX(1f).scaleY(1f)
                        .setDuration(250)
                        .setInterpolator(new OvershootInterpolator(2.5f))
                        .start();
            }, delayMs);
        }
    }

    /**
     * Show dice result display for MONSTER (exploding dice).
     * Shows "Damage:" label and total hit count (number of 5s and 6s).
     */
    void showMonsterDiceResultDisplay(int totalHits) {
        if (tvDiceResultLabel == null || layoutDiceResultValues == null) return;

        tvDiceResultLabel.setText("💀 Damage:");
        tvDiceResultLabel.setTextColor(Color.parseColor("#FF5555"));
        tvDiceResultLabel.setVisibility(View.VISIBLE);
        layoutDiceResultValues.setVisibility(View.VISIBLE);

        if (tvDiceValue1 != null) {
            tvDiceValue1.setText(String.valueOf(totalHits));
            tvDiceValue1.setVisibility(View.VISIBLE);
            popInView(tvDiceValue1);
        }
        if (tvDiceValue2 != null) {
            tvDiceValue2.setVisibility(View.GONE);
        }
    }

    /**
     * Hide the dice result display.
     */
    void hideDiceResultDisplay() {
        if (tvDiceResultLabel != null) tvDiceResultLabel.setVisibility(View.GONE);
        if (layoutDiceResultValues != null) layoutDiceResultValues.setVisibility(View.GONE);
    }

    /**
     * Block/unblock all user interaction during dice animation.
     */
    void setInteractionBlocked(boolean blocked) {
        if (interactionBlocker != null) {
            interactionBlocker.setVisibility(blocked ? View.VISIBLE : View.GONE);
        }
    }

}
