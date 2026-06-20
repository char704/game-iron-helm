package com.example.ironhelmmobile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * AchievementManager — Singleton quản lý hệ thống 26 Achievement.
 * Lưu trữ bằng SharedPreferences, hiển thị custom overlay toast khi unlock.
 */
public class AchievementManager {

    private static final String TAG = "ACHIEVEMENT";
    private static final String PREFS_NAME = "IronHelmAchievements";
    private static final String KEY_MONSTER_KILLS  = "TOTAL_MONSTER_KILLS";
    private static final String KEY_UNIQUE_BOSSES  = "UNIQUE_BOSS_KILLS";
    private static final String KEY_UNIQUE_CHAR_WINS = "UNIQUE_CHAR_WINS"; // NEW

    // ════════════════════════════════════════════
    //  26 ACHIEVEMENT IDs
    // ════════════════════════════════════════════
    public static final String ACH_FIRST_DESCENT     = "ach_first_descent";
    public static final String ACH_UNTOUCHED_VICTORY  = "ach_untouched_victory";
    public static final String ACH_LAST_BREATH        = "ach_last_breath";
    public static final String ACH_MINIMALIST         = "ach_minimalist";
    public static final String ACH_DEEP_EXPLORER      = "ach_deep_explorer";
    public static final String ACH_SLAYER_INITIATE    = "ach_slayer_initiate";
    public static final String ACH_OVERKILL           = "ach_overkill";
    public static final String ACH_BOSS_BREAKER       = "ach_boss_breaker";
    public static final String ACH_HUNTER_OF_LEGENDS  = "ach_hunter_of_legends";
    public static final String ACH_HEAVY_STRIKE       = "ach_heavy_strike";
    public static final String ACH_BRUTAL_IMPACT      = "ach_brutal_impact";
    public static final String ACH_TOXIC_BODY         = "ach_toxic_body";
    public static final String ACH_DIVINE_FAVOR       = "ach_divine_favor";
    public static final String ACH_SAINT_PATH         = "ach_saint_path";
    public static final String ACH_DARK_PATH          = "ach_dark_path";
    public static final String ACH_VITALITY_OVERFLOW  = "ach_vitality_overflow";
    public static final String ACH_ENERGY_SURGE       = "ach_energy_surge";
    public static final String ACH_TREASURE_HOARDER   = "ach_treasure_hoarder";
    public static final String ACH_FULLY_EQUIPPED     = "ach_fully_equipped";
    public static final String ACH_VALUABLE_FIND      = "ach_valuable_find";
    public static final String ACH_PACK_RAT           = "ach_pack_rat";
    public static final String ACH_SKILL_COLLECTOR    = "ach_skill_collector";
    public static final String ACH_GHOST_WALKER       = "ach_ghost_walker";
    public static final String ACH_LEGENDARY_SCORE    = "ach_legendary_score";
    public static final String ACH_ALL_CLASS_MASTER   = "ach_all_class_master";  // NEW #25
    public static final String ACH_COMPLETIONIST      = "ach_completionist";     // #26

    // Singleton
    private static AchievementManager instance;
    private final Queue<Runnable> toastQueue = new LinkedList<>();
    private boolean isShowingToast = false;

    private AchievementManager() {}

    public static AchievementManager getInstance() {
        if (instance == null) {
            instance = new AchievementManager();
        }
        return instance;
    }

    // ════════════════════════════════════════════
    //  DATA MODEL
    // ════════════════════════════════════════════

    public static class AchievementItem {
        public String id;
        public String title;
        public String description;
        public int iconRes;
        public boolean isUnlocked;

        public AchievementItem(String id, String title, String description, int iconRes, boolean isUnlocked) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.iconRes = iconRes;
            this.isUnlocked = isUnlocked;
        }
    }

    // ════════════════════════════════════════════
    //  RESET ALL ACHIEVEMENTS
    // ════════════════════════════════════════════

    public void resetAll(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        Log.d(TAG, "✓ All achievements and stats reset");
    }

    // ════════════════════════════════════════════
    //  GET ALL 26 ACHIEVEMENTS
    // ════════════════════════════════════════════

    public List<AchievementItem> getAllAchievements(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        List<AchievementItem> list = new ArrayList<>();

        list.add(new AchievementItem(ACH_FIRST_DESCENT,    "First Descent",    "Win a dungeon run for the first time.", R.drawable.icon_achievement_1,  prefs.getBoolean(ACH_FIRST_DESCENT, false)));
        list.add(new AchievementItem(ACH_UNTOUCHED_VICTORY,"Untouched Victory","Win with HP equal to max HP.",          R.drawable.icon_achievement_2,  prefs.getBoolean(ACH_UNTOUCHED_VICTORY, false)));
        list.add(new AchievementItem(ACH_LAST_BREATH,      "Last Breath",      "Win with exactly 1 HP remaining.",     R.drawable.icon_achievement_3,  prefs.getBoolean(ACH_LAST_BREATH, false)));
        list.add(new AchievementItem(ACH_MINIMALIST,       "Minimalist",       "Win with an empty inventory.",         R.drawable.icon_achievement_4,  prefs.getBoolean(ACH_MINIMALIST, false)));
        list.add(new AchievementItem(ACH_DEEP_EXPLORER,    "Deep Explorer",    "Reach dungeon level 6 or higher.",     R.drawable.icon_achievement_5,  prefs.getBoolean(ACH_DEEP_EXPLORER, false)));
        list.add(new AchievementItem(ACH_SLAYER_INITIATE,  "Slayer Initiate",  "Kill 50 enemies across all runs.",     R.drawable.icon_achievement_6,  prefs.getBoolean(ACH_SLAYER_INITIATE, false)));
        list.add(new AchievementItem(ACH_OVERKILL,         "Overkill",         "Kill an enemy in a single blow.",      R.drawable.icon_achievement_7,  prefs.getBoolean(ACH_OVERKILL, false)));
        list.add(new AchievementItem(ACH_BOSS_BREAKER,     "Boss Breaker",     "Defeat your first boss.",              R.drawable.icon_achievement_8,  prefs.getBoolean(ACH_BOSS_BREAKER, false)));
        list.add(new AchievementItem(ACH_HUNTER_OF_LEGENDS,"Hunter of Legends","Defeat 10 unique bosses.",             R.drawable.icon_achievement_9,  prefs.getBoolean(ACH_HUNTER_OF_LEGENDS, false)));
        list.add(new AchievementItem(ACH_HEAVY_STRIKE,     "Heavy Strike",     "Deal 10+ damage in a single hit.",     R.drawable.icon_achievement_10, prefs.getBoolean(ACH_HEAVY_STRIKE, false)));
        list.add(new AchievementItem(ACH_BRUTAL_IMPACT,    "Brutal Impact",    "Take 10+ damage from a single enemy hit.", R.drawable.icon_achievement_11, prefs.getBoolean(ACH_BRUTAL_IMPACT, false)));
        list.add(new AchievementItem(ACH_TOXIC_BODY,       "Toxic Body",       "Have 10+ poison stacks at once.",      R.drawable.icon_achievement_12, prefs.getBoolean(ACH_TOXIC_BODY, false)));
        list.add(new AchievementItem(ACH_DIVINE_FAVOR,     "Divine Favor",     "Have 10+ blessing stacks at once.",    R.drawable.icon_achievement_13, prefs.getBoolean(ACH_DIVINE_FAVOR, false)));
        list.add(new AchievementItem(ACH_SAINT_PATH,       "Saint Path",       "Reach morality +5 in a single run.",   R.drawable.icon_achievement_14, prefs.getBoolean(ACH_SAINT_PATH, false)));
        list.add(new AchievementItem(ACH_DARK_PATH,        "Dark Path",        "Reach morality -5 in a single run.",   R.drawable.icon_achievement_15, prefs.getBoolean(ACH_DARK_PATH, false)));
        list.add(new AchievementItem(ACH_VITALITY_OVERFLOW,"Vitality Overflow", "Reach 40+ max HP in a run.",          R.drawable.icon_achievement_16, prefs.getBoolean(ACH_VITALITY_OVERFLOW, false)));
        list.add(new AchievementItem(ACH_ENERGY_SURGE,     "Energy Surge",     "Have 30+ energy at once.",             R.drawable.icon_achievement_17, prefs.getBoolean(ACH_ENERGY_SURGE, false)));
        list.add(new AchievementItem(ACH_TREASURE_HOARDER, "Treasure Hoarder", "Have 50+ gold at once.",               R.drawable.icon_achievement_18, prefs.getBoolean(ACH_TREASURE_HOARDER, false)));
        list.add(new AchievementItem(ACH_FULLY_EQUIPPED,   "Fully Equipped",   "Equip all slots: head, body, primary, off-hand.", R.drawable.icon_achievement_19, prefs.getBoolean(ACH_FULLY_EQUIPPED, false)));
        list.add(new AchievementItem(ACH_VALUABLE_FIND,    "Valuable Find",    "Obtain an item worth 10+ gold.",       R.drawable.icon_achievement_20, prefs.getBoolean(ACH_VALUABLE_FIND, false)));
        list.add(new AchievementItem(ACH_PACK_RAT,         "Pack Rat",         "Have 10+ items in inventory at once.", R.drawable.icon_achievement_21, prefs.getBoolean(ACH_PACK_RAT, false)));
        list.add(new AchievementItem(ACH_SKILL_COLLECTOR,  "Skill Collector",  "Have 8+ skills at the same time.",     R.drawable.icon_achievement_22, prefs.getBoolean(ACH_SKILL_COLLECTOR, false)));
        list.add(new AchievementItem(ACH_GHOST_WALKER,     "Ghost Walker",     "Avoid combat 10+ times in a single run.", R.drawable.icon_achievement_23, prefs.getBoolean(ACH_GHOST_WALKER, false)));
        list.add(new AchievementItem(ACH_LEGENDARY_SCORE,  "Legendary Score",  "Achieve a total score of 200 or more.",   R.drawable.icon_achievement_24, prefs.getBoolean(ACH_LEGENDARY_SCORE, false)));
        list.add(new AchievementItem(ACH_ALL_CLASS_MASTER,  "All-Class Master", "Win a run with each of the 18 characters.", R.drawable.icon_achievement_25, prefs.getBoolean(ACH_ALL_CLASS_MASTER, false)));
        list.add(new AchievementItem(ACH_COMPLETIONIST,    "Completionist",    "Unlock all other 25 achievements.",    R.drawable.icon_achievement_26, prefs.getBoolean(ACH_COMPLETIONIST, false)));

        return list;
    }

    // ════════════════════════════════════════════
    //  CORE: UNLOCK ACHIEVEMENT
    // ════════════════════════════════════════════

    public void unlockAchievement(Context context, String achievementId) {
        if (context == null || achievementId == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Đã unlock rồi → skip
        if (prefs.getBoolean(achievementId, false)) return;

        // Lưu
        prefs.edit().putBoolean(achievementId, true).apply();
        Log.d(TAG, "🏆 UNLOCKED: " + achievementId);

        // Tìm title + icon để hiển thị toast
        String title = achievementId;
        int iconRes = R.drawable.icon_achievement_1;
        for (AchievementItem item : getAllAchievements(context)) {
            if (item.id.equals(achievementId)) {
                title = item.title;
                iconRes = item.iconRes;
                break;
            }
        }

        // Hiển thị toast
        showAchievementToast(context, title, iconRes);

        // Play SFX
        try {
            if (context instanceof MainActivity) {
                MainActivity ma = (MainActivity) context;
                if (ma.soundManager != null) {
                    ma.soundManager.playSFX("sfx_complete_achievement");
                }
            }
        } catch (Exception ignored) {}

        // Auto-check Completionist (nếu chưa unlock)
        if (!ACH_COMPLETIONIST.equals(achievementId)) {
            checkCompletionist(context);
        }
    }

    /**
     * Kiểm tra nếu đã unlock 25 cái kia → tự unlock Completionist.
     */
    private void checkCompletionist(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(ACH_COMPLETIONIST, false)) return;

        String[] allIds = {
                ACH_FIRST_DESCENT, ACH_UNTOUCHED_VICTORY, ACH_LAST_BREATH, ACH_MINIMALIST,
                ACH_DEEP_EXPLORER, ACH_SLAYER_INITIATE, ACH_OVERKILL, ACH_BOSS_BREAKER,
                ACH_HUNTER_OF_LEGENDS, ACH_HEAVY_STRIKE, ACH_BRUTAL_IMPACT, ACH_TOXIC_BODY,
                ACH_DIVINE_FAVOR, ACH_SAINT_PATH, ACH_DARK_PATH, ACH_VITALITY_OVERFLOW,
                ACH_ENERGY_SURGE, ACH_TREASURE_HOARDER, ACH_FULLY_EQUIPPED, ACH_VALUABLE_FIND,
                ACH_PACK_RAT, ACH_SKILL_COLLECTOR, ACH_GHOST_WALKER, ACH_LEGENDARY_SCORE,
                ACH_ALL_CLASS_MASTER
        };

        for (String id : allIds) {
            if (!prefs.getBoolean(id, false)) return; // Chưa đủ
        }

        // Đủ 25 → unlock #26
        unlockAchievement(context, ACH_COMPLETIONIST);
    }

    // ════════════════════════════════════════════
    //  TRACKING: MONSTER KILLS (cộng dồn)
    // ════════════════════════════════════════════

    public void addMonsterKill(Context context, int amount) {
        if (context == null || amount <= 0) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int total = prefs.getInt(KEY_MONSTER_KILLS, 0) + amount;
        prefs.edit().putInt(KEY_MONSTER_KILLS, total).apply();
        Log.d(TAG, "Monster kills total: " + total);

        if (total >= 50) {
            unlockAchievement(context, ACH_SLAYER_INITIATE);
        }
    }

    // ════════════════════════════════════════════
    //  TRACKING: UNIQUE BOSS KILLS (Set<String>)
    // ════════════════════════════════════════════

    public void addUniqueBossKill(Context context, String bossId) {
        if (context == null || bossId == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> bosses = new HashSet<>(prefs.getStringSet(KEY_UNIQUE_BOSSES, new HashSet<>()));
        bosses.add(bossId);
        prefs.edit().putStringSet(KEY_UNIQUE_BOSSES, bosses).apply();
        Log.d(TAG, "Unique bosses killed: " + bosses.size() + " → " + bosses);

        // Boss Breaker — đánh bại boss đầu tiên
        unlockAchievement(context, ACH_BOSS_BREAKER);

        // Hunter of Legends — 10 unique bosses
        if (bosses.size() >= 10) {
            unlockAchievement(context, ACH_HUNTER_OF_LEGENDS);
        }
    }

    // ════════════════════════════════════════════
    //  TRACKING: UNIQUE CHARACTER WINS (Set<String>)
    // ════════════════════════════════════════════

    public void addUniqueCharacterWin(Context context, String characterId) {
        if (context == null || characterId == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> chars = new HashSet<>(prefs.getStringSet(KEY_UNIQUE_CHAR_WINS, new HashSet<>()));
        chars.add(characterId);
        prefs.edit().putStringSet(KEY_UNIQUE_CHAR_WINS, chars).apply();
        Log.d(TAG, "Unique character wins: " + chars.size() + " → " + chars);

        // All-Class Master — win with all 18 characters
        if (chars.size() >= 18) {
            unlockAchievement(context, ACH_ALL_CLASS_MASTER);
        }
    }

    // ════════════════════════════════════════════
    //  HELPER: Lấy số unlocked / tổng
    // ════════════════════════════════════════════

    public int getUnlockedCount(Context context) {
        int count = 0;
        for (AchievementItem item : getAllAchievements(context)) {
            if (item.isUnlocked) count++;
        }
        return count;
    }

    // ════════════════════════════════════════════
    //  CHECK: Win-related achievements (gọi từ GameOverFragment)
    // ════════════════════════════════════════════

    public void checkWinAchievements(Context context, Player player, boolean isWin) {
        if (context == null || player == null) return;

        if (isWin) {
            // #1 First Descent
            unlockAchievement(context, ACH_FIRST_DESCENT);

            // #2 Untouched Victory
            if (player.getCurrentHp() == player.getMaxHp()) {
                unlockAchievement(context, ACH_UNTOUCHED_VICTORY);
            }

            // #3 Last Breath
            if (player.getCurrentHp() == 1) {
                unlockAchievement(context, ACH_LAST_BREATH);
            }

            // #4 Minimalist
            if (player.getInventory().isEmpty()
                    && player.equipment.head == null && player.equipment.body == null
                    && player.equipment.primaryHand == null && player.equipment.offHand == null) {
                unlockAchievement(context, ACH_MINIMALIST);
            }

            // #25 All-Class Master — track character win
            if (player.getCharacterId() != null) {
                addUniqueCharacterWin(context, player.getCharacterId());
            }
        }
    }

    // ════════════════════════════════════════════
    //  CHECK: Stat-based achievements (gọi sau mỗi thay đổi stat)
    // ════════════════════════════════════════════

    public void checkStatAchievements(Context context, Player player) {
        if (context == null || player == null) return;

        // #5 Deep Explorer
        if (player.dungeonLevel >= 6) {
            unlockAchievement(context, ACH_DEEP_EXPLORER);
        }

        // #12 Toxic Body
        if (player.getPoison() >= 10) {
            unlockAchievement(context, ACH_TOXIC_BODY);
        }

        // #13 Divine Favor
        if (player.getBlessing() >= 10) {
            unlockAchievement(context, ACH_DIVINE_FAVOR);
        }

        // #14 Saint Path
        if (player.getMorality() >= 5) {
            unlockAchievement(context, ACH_SAINT_PATH);
        }

        // #15 Dark Path
        if (player.getMorality() <= -5) {
            unlockAchievement(context, ACH_DARK_PATH);
        }

        // #16 Vitality Overflow
        if (player.getMaxHp() >= 40) {
            unlockAchievement(context, ACH_VITALITY_OVERFLOW);
        }

        // #17 Energy Surge
        if (player.getEnergy() >= 30) {
            unlockAchievement(context, ACH_ENERGY_SURGE);
        }

        // #18 Treasure Hoarder
        if (player.getGold() >= 50) {
            unlockAchievement(context, ACH_TREASURE_HOARDER);
        }

        // #19 Fully Equipped
        if (player.equipment.head != null && player.equipment.body != null
                && player.equipment.primaryHand != null && player.equipment.offHand != null) {
            unlockAchievement(context, ACH_FULLY_EQUIPPED);
        }

        // #21 Pack Rat (inventory + equipped slots, excluding skills)
        int totalItems = 0;
        for (GameDataModels.Card c : player.getInventory()) {
            if (!(c instanceof GameDataModels.SkillData)) totalItems++;
        }
        if (player.equipment.head != null) totalItems++;
        if (player.equipment.body != null) totalItems++;
        if (player.equipment.primaryHand != null) totalItems++;
        if (player.equipment.offHand != null) totalItems++;
        if (totalItems >= 10) {
            unlockAchievement(context, ACH_PACK_RAT);
        }

        // #22 Skill Collector
        int skillCount = 0;
        for (GameDataModels.Card c : player.getInventory()) {
            if (c instanceof GameDataModels.SkillData) skillCount++;
        }
        if (skillCount >= 8) {
            unlockAchievement(context, ACH_SKILL_COLLECTOR);
        }
    }

    // ════════════════════════════════════════════
    //  CHECK: Combat damage achievements
    // ════════════════════════════════════════════

    /** Gọi khi player gây sát thương */
    public void checkPlayerDamage(Context context, int damage, int monsterHpBefore, int monsterMaxHp) {
        if (context == null) return;

        // #10 Heavy Strike
        if (damage >= 10) {
            unlockAchievement(context, ACH_HEAVY_STRIKE);
        }

        // #7 Overkill — giết trong một đòn: damage >= maxHP & quái còn đầy máu
        if (damage >= monsterMaxHp && monsterHpBefore == monsterMaxHp && monsterMaxHp > 0) {
            unlockAchievement(context, ACH_OVERKILL);
        }
    }

    /** Gọi khi player nhận sát thương từ quái */
    public void checkMonsterDamage(Context context, int damage) {
        if (context == null) return;

        // #11 Brutal Impact
        if (damage >= 10) {
            unlockAchievement(context, ACH_BRUTAL_IMPACT);
        }
    }

    /** Gọi khi player nhận item có giá trị cao */
    public void checkValuableItem(Context context, int itemPrice) {
        if (context == null) return;

        // #20 Valuable Find
        if (itemPrice >= 10) {
            unlockAchievement(context, ACH_VALUABLE_FIND);
        }
    }

    /** Gọi khi tính xong totalScore ở GameOver */
    public void checkScoreAchievement(Context context, int totalScore) {
        if (context == null) return;
        // #24 Legendary Score
        if (totalScore >= 200) {
            unlockAchievement(context, ACH_LEGENDARY_SCORE);
        }
    }

    // ════════════════════════════════════════════
    //  TRACKING: GHOST WALKER (avoid combat in a run)
    // ════════════════════════════════════════════

    private static final String KEY_AVOID_COUNT = "RUN_AVOID_COUNT";

    public void resetRunTracking(Context context) {
        if (context == null) return;
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putInt(KEY_AVOID_COUNT, 0).apply();
    }

    public void addCombatAvoid(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt(KEY_AVOID_COUNT, 0) + 1;
        prefs.edit().putInt(KEY_AVOID_COUNT, count).apply();
        Log.d(TAG, "Combat avoided count this run: " + count);

        // #23 Ghost Walker
        if (count >= 10) {
            unlockAchievement(context, ACH_GHOST_WALKER);
        }
    }

    // ════════════════════════════════════════════
    //  CUSTOM TOAST (Overlay View, Gravity TOP)
    // ════════════════════════════════════════════

    private void showAchievementToast(Context context, String title, int iconRes) {
        if (!(context instanceof Activity)) return;
        Activity activity = (Activity) context;

        // Enqueue: nếu đang hiện toast khác → đợi
        toastQueue.add(() -> displayToastOverlay(activity, title, iconRes));

        if (!isShowingToast) {
            processNextToast();
        }
    }

    private void processNextToast() {
        Runnable next = toastQueue.poll();
        if (next != null) {
            isShowingToast = true;
            next.run();
        } else {
            isShowingToast = false;
        }
    }

    private void displayToastOverlay(Activity activity, String title, int iconRes) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            isShowingToast = false;
            processNextToast();
            return;
        }

        View toastView = LayoutInflater.from(activity)
                .inflate(R.layout.layout_toast_achievement, null);

        ImageView ivIcon = toastView.findViewById(R.id.ivAchievementIcon);
        TextView tvTitle = toastView.findViewById(R.id.tvAchievementTitle);

        ivIcon.setImageResource(iconRes);
        tvTitle.setText(title);

        // Thêm vào window decor (luôn nằm trên mọi fragment/dialog)
        ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.topMargin = 48;
        toastView.setLayoutParams(params);

        // Khởi tạo ẩn
        toastView.setAlpha(0f);
        toastView.setTranslationY(-80f);
        decorView.addView(toastView);

        // Animate vào
        toastView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        // Giữ 2 giây rồi fade out
                        toastView.postDelayed(() -> {
                            toastView.animate()
                                    .alpha(0f)
                                    .translationY(-60f)
                                    .setDuration(400)
                                    .setListener(new AnimatorListenerAdapter() {
                                        @Override
                                        public void onAnimationEnd(Animator animation) {
                                            try { decorView.removeView(toastView); } catch (Exception ignored) {}
                                            processNextToast();
                                        }
                                    })
                                    .start();
                        }, 2000);
                    }
                })
                .start();
    }
}
