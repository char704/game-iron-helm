package com.example.ironhelmmobile;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.Toast;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private final String TAG = "IRON_HELM_LOG";

    // Tên file và key cho SharedPreferences
    private static final String PREFS_NAME = "IronHelmSave";
    private static final String SAVE_KEY = "SAVE_DATA";
    private static final String HISTORY_KEY = "HISTORY_DATA";

    // ============ SOUND MANAGER ============
    public SoundManager soundManager;

    // Mảng BGM tĩnh — dùng chung toàn dự án
    public static final int[] BGM_MAIN_THEME    = { R.raw.bgm_menu_theme1, R.raw.bgm_menu_theme2,R.raw.bgm_menu_theme3 ,R.raw.bgm_menu_theme4 ,R.raw.bgm_menu_theme5,R.raw.bgm_menu_theme6};
    public static final int[] BGM_COMBAT_NORMAL = { R.raw.bgm_combat_1, R.raw.bgm_combat_2,
                                                    R.raw.bgm_combat_3, R.raw.bgm_combat_4,
                                                    R.raw.bgm_combat_5,R.raw.bgm_combat_6};

    public static final int[] BGM_COMBAT_BOSS   = { R.raw.bgm_boss_1, R.raw.bgm_boss_2,
                                                    R.raw.bgm_boss_3, R.raw.bgm_boss_4,
                                                    R.raw.bgm_boss_5, R.raw.bgm_boss_6};

    // 1. Biến lưu trữ Toàn bộ dữ liệu gốc (Master Data)
    public GameDataModels.GameData masterData;

    // 2. Biến lưu thông tin người chơi hiện tại (được khởi tạo sau khi chọn nhân vật)
    public Player currentPlayer;

    // 2b. ID Boss đã chọn (được gán khi chọn Boss ở BossesSelectFragment)
    public String selectedBossId;

    // 2c. Nhân vật đang chờ xác nhận (được gán ở CharacterSelectFragment, dùng ở BossesSelectFragment)
    public GameDataModels.CharacterData pendingSelectedChar;

    // ============ 3. BỘNG BÀI (Draw Deck & Discard Deck) ============
    // Door Decks
    public List<GameDataModels.DoorData> doorDrawDeck = new ArrayList<>();
    public List<GameDataModels.DoorData> doorDiscardDeck = new ArrayList<>();

    // Monster Decks
    public List<GameDataModels.MonsterData> monsterDrawDeck = new ArrayList<>();
    public List<GameDataModels.MonsterData> monsterDiscardDeck = new ArrayList<>();


    // Loot Decks
    public List<GameDataModels.LootData> lootDrawDeck = new ArrayList<>();
    public List<GameDataModels.LootData> lootDiscardDeck = new ArrayList<>();

    // Skill Decks
    public List<GameDataModels.SkillData> skillDrawDeck = new ArrayList<>();
    public List<GameDataModels.SkillData> skillDiscardDeck = new ArrayList<>();

    // Potion Decks
    public List<GameDataModels.PotionData> potionDrawDeck = new ArrayList<>();
    public List<GameDataModels.PotionData> potionDiscardDeck = new ArrayList<>();

    // Plot Decks
    public List<GameDataModels.PlotData> plotDrawDeck = new ArrayList<>();
    public List<GameDataModels.PlotData> plotDiscardDeck = new ArrayList<>();

    // Boss Decks
    public List<GameDataModels.BossData> bossDrawDeck = new ArrayList<>();
    public List<GameDataModels.BossData> bossDiscardDeck = new ArrayList<>();

    // Mini-Boss Decks (treat as MonsterData for gameplay compatibility)
    public List<GameDataModels.MonsterData> minibossDrawDeck = new ArrayList<>();
    public List<GameDataModels.MonsterData> minibossDiscardDeck = new ArrayList<>();

    // Track current mini-boss being fought (used by CombatFragment)
    public GameDataModels.MonsterData currentMiniBoss = null;

    // Environment Decks & Current Environment
    public List<GameDataModels.EnvironmentData> environmentDrawDeck = new ArrayList<>();
    public List<GameDataModels.EnvironmentData> environmentDiscardDeck = new ArrayList<>();
    public GameDataModels.EnvironmentData currentEnvironment;

    // Cờ bật/tắt hệ thống Môi trường (được set từ CheckBox ở CharacterSelectFragment)
    public boolean useEnvironmentSystem = true;

    // ============ GLOBAL 3D DICE (WebView) ============
    public WebView globalDiceWebView;
    private boolean isGlobal3DReady = false;
    private DiceResultCallback globalDiceCallback;

    /**
     * Interface callback trả kết quả N viên xúc xắc 3D.
     * Các Fragment gọi triggerGlobalDiceRoll(count, callback) và nhận kết quả qua interface này.
     */
    public interface DiceResultCallback {
        void onDiceResult(int[] results);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // ============ KHỞI TẠO SOUND MANAGER ============
        soundManager = new SoundManager(this);
        soundManager.loadAllSFX();

        // Ẩn thanh hệ thống → chế độ toàn màn hình Immersive Sticky
        hideSystemUI();

        // ============ KHỞI TẠO GLOBAL 3D DICE WEBVIEW ============
        globalDiceWebView = findViewById(R.id.globalDiceWebView);
        if (globalDiceWebView != null) {
            WebSettings ws = globalDiceWebView.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setAllowFileAccess(true);
            ws.setAllowContentAccess(true);
            ws.setAllowFileAccessFromFileURLs(true);
            ws.setAllowUniversalAccessFromFileURLs(true);
            ws.setDomStorageEnabled(true);

            // Không setLayerType — để Android tự chọn, tránh xung đột WebGL+transparency
            globalDiceWebView.setBackgroundColor(Color.TRANSPARENT);

            globalDiceWebView.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onWebviewReady() {
                    runOnUiThread(() -> {
                        isGlobal3DReady = true;
                        Log.d(TAG, "✓ Global 3D Dice WebView sẵn sàng!");
                        // Sau khi init xong → ẩn WebView (GONE)
                        if (globalDiceWebView != null) {
                            globalDiceWebView.setVisibility(View.GONE);
                        }
                    });
                }

                @JavascriptInterface
                public void onDiceRolled(String resultsCsv) {
                    runOnUiThread(() -> {
                        if (globalDiceCallback != null) {
                            // Parse chuỗi CSV "3,5" hoặc "2,4,1,6" thành int[]
                            String[] parts = resultsCsv.split(",");
                            int[] results = new int[parts.length];
                            for (int i = 0; i < parts.length; i++) {
                                try {
                                    results[i] = Integer.parseInt(parts[i].trim());
                                } catch (NumberFormatException e) {
                                    results[i] = 1;
                                }
                            }
                            globalDiceCallback.onDiceResult(results);
                        }
                    });
                }
            }, "AndroidBridge");

            // QUAN TRỌNG: Load với INVISIBLE (không phải GONE) để WebView có kích thước thực
            // → Three.js init với đúng window.innerWidth/Height
            // → Sau khi init xong, onWebviewReady() sẽ chuyển sang GONE
            globalDiceWebView.setVisibility(View.INVISIBLE);
            globalDiceWebView.loadUrl("file:///android_asset/dice_3d.html");
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Bước 1: Đọc và map dữ liệu từ JSON vào Master Data
        masterData = loadMasterDataFromJson("game_data.json");

        if (masterData != null) {
            Log.d(TAG, "Đã tải thành công Master Data! Số lượng nhân vật: " + masterData.characters.size());
            // ❌ KHÔNG gọi initDecks() ở đây nữa
            // Deck sẽ được khởi tạo khi: Bắt đầu game mới (CharacterSelectFragment) hoặc Load game (loadGame)
        } else {
            Log.e(TAG, "LỖI: Không thể đọc dữ liệu JSON.");
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (soundManager != null) soundManager.pauseBGM();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (soundManager != null) soundManager.resumeBGM();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) soundManager.releaseAll();
    }

    /**
     * Ẩn hoàn toàn Status Bar và Navigation Bar.
     * Sử dụng Immersive Sticky Mode: vuốt từ mép màn hình → thanh hiện tạm rồi tự ẩn.
     */
    public void hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    // --- HÀM 1: Đọc file JSON từ thư mục assets và Parse bằng Gson ---
    private GameDataModels.GameData loadMasterDataFromJson(String fileName) {
        String jsonString;
        try (InputStream is = getAssets().open(fileName)) {
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            jsonString = new String(buffer, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            ex.printStackTrace();
            return null;
        }

        // Dùng Gson chuyển chuỗi Text thành Object Java
        Gson gson = new Gson();
        return gson.fromJson(jsonString, GameDataModels.GameData.class);
    }

    // --- HÀM 2: Khởi tạo tất cả Bộ bài ---
    public void initDecks() {
        Log.d(TAG, "--- ĐANG KHỞI TẠO TẤT CẢ BỘ BÀI ---");

        // ============ DOOR DECKS ============
        doorDrawDeck.clear();
        doorDiscardDeck.clear();
        if (masterData.doors != null) {
            doorDrawDeck.addAll(masterData.doors);
            Collections.shuffle(doorDrawDeck);
        }
        Log.d(TAG, "✓ Door Deck: " + doorDrawDeck.size() + " lá");

        // ============ MONSTER DECKS ============
        monsterDrawDeck.clear();
        monsterDiscardDeck.clear();
        if (masterData.monsters != null) {
            monsterDrawDeck.addAll(masterData.monsters);
            Collections.shuffle(monsterDrawDeck);
        }
        Log.d(TAG, "✓ Monster Deck: " + monsterDrawDeck.size() + " lá");


        // ============ LOOT DECKS ============
        lootDrawDeck.clear();
        lootDiscardDeck.clear();
        if (masterData.loots != null) {
            lootDrawDeck.addAll(masterData.loots);
            Collections.shuffle(lootDrawDeck);
        }
        Log.d(TAG, "✓ Loot Deck: " + lootDrawDeck.size() + " lá");

        // ============ SKILL DECKS ============
        skillDrawDeck.clear();
        skillDiscardDeck.clear();
        if (masterData.skills != null) {
            skillDrawDeck.addAll(masterData.skills);
            Collections.shuffle(skillDrawDeck);
        }
        Log.d(TAG, "✓ Skill Deck: " + skillDrawDeck.size() + " lá");

        // ============ POTION DECKS ============
        potionDrawDeck.clear();
        potionDiscardDeck.clear();
        if (masterData.potions != null) {
            potionDrawDeck.addAll(masterData.potions);
            Collections.shuffle(potionDrawDeck);
        }
        Log.d(TAG, "✓ Potion Deck: " + potionDrawDeck.size() + " lá");

        // ============ PLOT DECKS ============
        plotDrawDeck.clear();
        plotDiscardDeck.clear();
        if (masterData.plots != null) {
            plotDrawDeck.addAll(masterData.plots);
            Collections.shuffle(plotDrawDeck);
        }
        Log.d(TAG, "✓ Plot Deck: " + plotDrawDeck.size() + " lá");

        // ============ BOSS DECKS ============
        bossDrawDeck.clear();
        bossDiscardDeck.clear();
        if (masterData.bosses != null) {
            bossDrawDeck.addAll(masterData.bosses);
            Collections.shuffle(bossDrawDeck);
        }
        Log.d(TAG, "✓ Boss Deck: " + bossDrawDeck.size() + " lá");

        // ============ MINI-BOSS DECK ============
        minibossDrawDeck.clear();
        minibossDiscardDeck.clear();

        // Use masterData mapping (Gson) to populate these decks if present
        if (masterData != null) {
            if (masterData.mini_bosses != null) {
                minibossDrawDeck.addAll(masterData.mini_bosses);
                Collections.shuffle(minibossDrawDeck);
            }
        }
        Log.d(TAG, "✓ Mini-Boss Deck: " + minibossDrawDeck.size() + " lá");

        // ============ ENVIRONMENT DECKS ============
        environmentDrawDeck.clear();
        environmentDiscardDeck.clear();
        currentEnvironment = null;
        if (masterData.environments != null) {
            environmentDrawDeck.addAll(masterData.environments);
            Collections.shuffle(environmentDrawDeck);
        }
        Log.d(TAG, "✓ Environment Deck: " + environmentDrawDeck.size() + " lá");

        Log.d(TAG, "--- KHỞI TẠO BỘ BÀI HOÀN THÀNH ---");
    }

//     --- HÀM: Xử lý khi hết bài Cửa — Chuyển tầng hoặc Boss Fight ---
    /**
     *
     *
     *
     *
     *
     *
     * Xử lý logic chuyển tầng khi bộ bài cửa (doorDrawDeck) hết bài.
     * Được gọi từ GameMainFragment.drawNewDoors() khi doorDrawDeck < 2 lá.
     *
     * - Tầng 1→4: Tăng level, xáo lại bộ bài cửa, mở ClearingFragment cho sự kiện Plot.
     *             Khi ClearingFragment kết thúc, door_resolved_key sẽ fire → drawNewDoors()
     *             chạy lại → deck đã có bài → bốc bình thường.
     * - Tầng 5 (Cuối): Tiến thẳng vào Boss Fight, bỏ qua kiểm tra Curse.
     * - Tầng 1→4: Tăng level, xáo lại bộ bài cửa, mở ClearingFragment cho sự kiện Plot.
     *             Khi ClearingFragment kết thúc, door_resolved_key sẽ fire → drawNewDoors()
     *             chạy lại → deck đã có bài → bốc bình thường.
     * - Tầng 5 (Cuối): Tiến thẳng vào Boss Fight, bỏ qua kiểm tra Curse.
     */
    public void handleEndOfDungeon() {
        if (currentPlayer == null) return;

        // ══════════ SKILL: Fortitude (skill_15) — reduce 1 Poison at end of level ══════════
        if (currentPlayer.hasSkill("skill_15") && currentPlayer.getPoison() > 0) {
            currentPlayer.modifyPoison(-2);
            Log.d(TAG, "💪 Fortitude: -1 Poison at end of dungeon level");
        }

        // Tăng Dungeon Level
        currentPlayer.dungeonLevel++;
        int newLevel = currentPlayer.dungeonLevel;

        // Achievement: Deep Explorer (level >= 6)
        if (newLevel >= 6) {
            AchievementManager.getInstance().unlockAchievement(this, AchievementManager.ACH_DEEP_EXPLORER);
        }

        // ══════════ CLEAR USED ITEMS (except loot_68) FOR NEW LEVEL ══════════
        // Reset usedItemsThisLevel when advancing to a new level
        // Keep loot_68 (Flask) so it only recharges at Camp, not automatically at level change
        if (currentPlayer.usedItemsThisLevel != null && !currentPlayer.usedItemsThisLevel.isEmpty()) {
            currentPlayer.usedItemsThisLevel.removeIf(itemId -> !"loot_68".equals(itemId));
            Log.d(TAG, "🔄 Cleared usedItemsThisLevel (except loot_68) for new dungeon level");
        }

        // Consume 1 Ration when advancing a level; if none available, lose 3 HP instead
        if (currentPlayer.getRation() > 0) {
            currentPlayer.modifyRation(-1);
            Log.d(TAG, "🍖 Consumed 1 Ration for advancing level. Remaining Ration: " + currentPlayer.getRation());
            Toast.makeText(this, "Consumed 1 Ration for advancing level.", Toast.LENGTH_SHORT).show();
        } else {
            currentPlayer.modifyHp(-3);
            Log.d(TAG, "⚠ No Ration to consume — lost 3 HP instead. HP now: " + currentPlayer.getCurrentHp());
            Toast.makeText(this, "No Ration — lost 3 HP for advancing level!", Toast.LENGTH_LONG).show();
        }

        // ══════════ SKILL: Hawking (skill_16) — +1 Ration and +2 gold at start of new level ══════════
        if (currentPlayer.hasSkill("skill_16")) {
            currentPlayer.modifyRation(1);
            currentPlayer.modifyGold(2);
            Log.d(TAG, "🦅 Hawking: +1 Ration and +2 Gold at start of dungeon level " + newLevel);
        }

        // ══════════ CURSE SYSTEM: Tăng curse để đánh boss ══════════
        // Tầng 6 (final): +10 curse
        if (newLevel == 6) {
            currentPlayer.modifyCurse(10);
            Log.d(TAG, "☠ Final Level! Curse +10 → Total Curse: " + currentPlayer.getCurse());
        }

        Log.d(TAG, "══════════════════════════════════════");
        Log.d(TAG, "⬆️ HẾT BÀI CỬA! Chuyển tầng → Dungeon Level " + newLevel);

        // Đưa Environment cũ vào Discard và bốc thẻ Môi trường mới (chỉ khi bật)
        if (useEnvironmentSystem) {
            discardCurrentEnvironment();
            drawEnvironmentForNewLevel();
        } else {
            currentEnvironment = null;
            Log.d(TAG, "🌍 Environment System OFF — bỏ qua bốc thẻ Môi trường");
        }

        // Tìm GameMainFragment đang hiển thị trong fragment_container
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (!(fragment instanceof GameMainFragment)) {
            Log.e(TAG, "❌ Không tìm thấy GameMainFragment!");
            return;
        }
        GameMainFragment gameMain = (GameMainFragment) fragment;
        // Cập nhật HUD để hiển thị tầng mới
        gameMain.updateHUD();

        // Cập nhật giao diện môi trường cho tầng mới
        gameMain.updateEnvironmentUI();

        Log.d(TAG, "══════════════════════════════════════");

        // ══════════ AUTO-SAVE cuối tầng ══════════
        saveGame();
        Log.d(TAG, "💾 Auto-saved at end of dungeon level " + (newLevel - 1));

        // ══════════ KIỂM TRA CURSE ĐỂ GỌI BOSS HOẶC MINI-BOSS ══════════
        int currentCurse = currentPlayer.getCurse();

        if (currentCurse >= 10) {
            // ============ CURSE >= 10: FINAL BOSS FIGHT ============
            Log.d(TAG, "🔥🔥🔥 CURSE >= 10! Triệu hồi FINAL BOSS: " + selectedBossId);

            // Hiển thị thông báo lớn mờ dần
            gameMain.showBigMessage("⚔ Final BOSS FIGHT ⚔");

            Toast.makeText(this,
                    "⚔ CURSE SUMMONED THE FINAL BOSS!",
                    Toast.LENGTH_LONG).show();

            // Hiển thị BossIntroFragment để giới thiệu boss
            BossIntroFragment intro = BossIntroFragment.newInstance(0, selectedBossId);
            gameMain.getChildFragmentManager()
                    .beginTransaction()
                    .add(R.id.eventFragmentContainer, intro)
                    .addToBackStack(null)
                    .commit();

        } else {
            // ============ CURSE < 10: RESHUFFLE & CONTINUE ============
            // Xáo lại bộ bài cửa cho tầng mới
            doorDrawDeck.addAll(doorDiscardDeck);
            doorDiscardDeck.clear();
            Collections.shuffle(doorDrawDeck);
            Log.d(TAG, "♻ Đã xáo lại bộ bài cửa: " + doorDrawDeck.size() + " lá");

            Toast.makeText(this,
                    "Entering Dungeon Level " + newLevel + "!",
                    Toast.LENGTH_SHORT).show();

            // Hiện thông báo tầng mới
            gameMain.showBigMessage("TẦNG " + newLevel);

            // ══════════ KIỂM TRA MINI-BOSS (CURSE >= 5 && chưa đánh mini-boss) ══════════
            if (currentCurse >= 5 && minibossDiscardDeck.isEmpty()) {
                Log.d(TAG, "⚔️ CURSE >= 5 & no mini-boss defeated yet! Triệu hồi MINI-BOSS!");

                Toast.makeText(this,
                        "⚡ CURSE SUMMONED A MINI-BOSS!",
                        Toast.LENGTH_LONG).show();

                // Hiển thị BossIntroFragment cho mini-boss (sử dụng id đặc biệt để phân biệt)
                BossIntroFragment miniBossIntro = BossIntroFragment.newInstance(0, "MINIBOSS");
                gameMain.getChildFragmentManager()
                        .beginTransaction()
                        .add(R.id.eventFragmentContainer, miniBossIntro)
                        .addToBackStack(null)
                        .commit();
            } else {
                // Không có boss/miniboss → bốc 2 cửa mới cho tầng mới
                gameMain.drawNewDoors();
            }
        }
    }

    // --- HÀM: Chuyển 1 item vào đúng xấp Discard tương ứng ---
    /**
     * Chuyển item đã dùng/vứt vào đúng xấp bài bỏ (Discard Deck).
     * Dùng instanceof để phân loại và add vào đúng List.
     * Tuyệt đối không tạo object mới — giữ nguyên reference gốc.
     *
     * @param item Item cần chuyển vào mộ (Discard)
     */
    public void moveItemToDiscard(GameDataModels.Card item) {
        if (item == null) return;

        if (item instanceof GameDataModels.LootData) {
            lootDiscardDeck.add((GameDataModels.LootData) item);
            Log.d(TAG, "→ Discard Loot: " + item.name);
        } else if (item instanceof GameDataModels.PotionData) {
            potionDiscardDeck.add((GameDataModels.PotionData) item);
            Log.d(TAG, "→ Discard Potion: " + item.name);
        } else if (item instanceof GameDataModels.SkillData) {
            skillDiscardDeck.add((GameDataModels.SkillData) item);
            Log.d(TAG, "→ Discard Skill: " + item.name);
        } else {
            Log.w(TAG, "⚠ moveItemToDiscard: Loại item không xác định — " + item.name);
        }
    }

    // --- HÀM: Bốc đích danh 1 item theo tên từ Draw Deck ---
    /**
      * Tìm và rút (remove) 1 lá bài có tên trùng khớp từ các xấp bốc bài.
      * Quét lần lượt: lootDrawDeck → potionDrawDeck → skillDrawDeck.
      * Item tìm thấy sẽ bị REMOVE khỏi Draw Deck và trả về cho caller.
      *
      * @param itemName Tên item cần bốc (phải khớp chính xác với field .name)
      * @return Card object đã remove, hoặc null nếu không tìm thấy
      */
     public GameDataModels.Card drawSpecificItemFromName(String itemName) {
         if (itemName == null) return null;

         // Quét Loot Draw Deck
         for (int i = 0; i < lootDrawDeck.size(); i++) {
            if (itemName.equals(lootDrawDeck.get(i).name)) {
                GameDataModels.LootData drawn = lootDrawDeck.remove(i);
                Log.d(TAG, "✓ Bốc Loot từ deck: " + drawn.name
                        + " (còn " + lootDrawDeck.size() + " lá)");
                return drawn;
            }
        }

        // Quét Potion Draw Deck
        for (int i = 0; i < potionDrawDeck.size(); i++) {
            if (itemName.equals(potionDrawDeck.get(i).name)) {
                GameDataModels.PotionData drawn = potionDrawDeck.remove(i);
                Log.d(TAG, "✓ Bốc Potion từ deck: " + drawn.name
                        + " (còn " + potionDrawDeck.size() + " lá)");
                return drawn;
            }
        }

        // Quét Skill Draw Deck
        for (int i = 0; i < skillDrawDeck.size(); i++) {
            if (itemName.equals(skillDrawDeck.get(i).name)) {
                GameDataModels.SkillData drawn = skillDrawDeck.remove(i);
                Log.d(TAG, "✓ Bốc Skill từ deck: " + drawn.name
                        + " (còn " + skillDrawDeck.size() + " lá)");
                return drawn;
            }
        }

        Log.w(TAG, "⚠ drawSpecificItemFromName: Không tìm thấy \"" + itemName + "\" trong draw deck!");
        return null;
    }

    // --- HÀM 3: Lưu game vào SharedPreferences ---
    public void saveGame() {
        Log.d(TAG, "--- ĐANG LƯU GAME ---");

        // ── Trả 2 lá cửa đang hiển thị trên bàn chơi về drawDeck (tránh mất bài) ──
        Fragment currentFrag = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (currentFrag instanceof GameMainFragment) {
            GameMainFragment gmf = (GameMainFragment) currentFrag;
            gmf.returnCurrentDoorsToDeck();
        }

        // Bước 1: Tạo GameState và đóng gói toàn bộ dữ liệu
        GameState gameState = new GameState();
        gameState.currentPlayer = currentPlayer;

        // Đóng gói tất cả Deck
        gameState.doorDrawDeck = doorDrawDeck;
        gameState.doorDiscardDeck = doorDiscardDeck;
        gameState.monsterDrawDeck = monsterDrawDeck;
        gameState.monsterDiscardDeck = monsterDiscardDeck;
        gameState.lootDrawDeck = lootDrawDeck;
        gameState.lootDiscardDeck = lootDiscardDeck;
        gameState.skillDrawDeck = skillDrawDeck;
        gameState.skillDiscardDeck = skillDiscardDeck;
        gameState.potionDrawDeck = potionDrawDeck;
        gameState.potionDiscardDeck = potionDiscardDeck;
        gameState.plotDrawDeck = plotDrawDeck;
        gameState.plotDiscardDeck = plotDiscardDeck;
        gameState.bossDrawDeck = bossDrawDeck;
        gameState.bossDiscardDeck = bossDiscardDeck;
        // Persist mini-boss decks
        gameState.minibossDrawDeck = minibossDrawDeck;
        gameState.minibossDiscardDeck = minibossDiscardDeck;
        gameState.environmentDrawDeck = environmentDrawDeck;
        gameState.environmentDiscardDeck = environmentDiscardDeck;
        gameState.useEnvironmentSystem = useEnvironmentSystem;

        // Bước 2: Serialize thành JSON bằng Gson đã cấu hình (xử lý polymorphic Card)
        String json = GsonHelper.getGson().toJson(gameState);
        Log.d(TAG, "GameState JSON length: " + json.length());

        // Bước 3: Lưu vào SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(SAVE_KEY, json).apply();

        Toast.makeText(this, "Game saved successfully!", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "--- LƯU GAME HOÀN THÀNH ---");
    }

    // --- HÀM 4: Load game từ SharedPreferences ---
    public boolean loadGame() {
        Log.d(TAG, "--- ĐANG TẢI GAME ---");

        // Bước 1: Đọc chuỗi JSON từ SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(SAVE_KEY, null);

        if (json == null || json.isEmpty()) {
            Log.e(TAG, "Không tìm thấy file Save!");
            return false;
        }

        // Bước 2: Deserialize JSON thành GameState bằng Gson đã cấu hình
        try {
            GameState gameState = GsonHelper.getGson().fromJson(json, GameState.class);

            if (gameState == null || gameState.currentPlayer == null) {
                Log.e(TAG, "Dữ liệu Save bị hỏng (null)!");
                return false;
            }

            // Bước 3: Gán tất cả dữ liệu từ GameState ngược trở lại MainActivity
            currentPlayer = gameState.currentPlayer;

            doorDrawDeck = gameState.doorDrawDeck != null ? gameState.doorDrawDeck : new ArrayList<>();
            doorDiscardDeck = gameState.doorDiscardDeck != null ? gameState.doorDiscardDeck : new ArrayList<>();
            monsterDrawDeck = gameState.monsterDrawDeck != null ? gameState.monsterDrawDeck : new ArrayList<>();
            monsterDiscardDeck = gameState.monsterDiscardDeck != null ? gameState.monsterDiscardDeck : new ArrayList<>();
            lootDrawDeck = gameState.lootDrawDeck != null ? gameState.lootDrawDeck : new ArrayList<>();
            lootDiscardDeck = gameState.lootDiscardDeck != null ? gameState.lootDiscardDeck : new ArrayList<>();
            skillDrawDeck = gameState.skillDrawDeck != null ? gameState.skillDrawDeck : new ArrayList<>();
            skillDiscardDeck = gameState.skillDiscardDeck != null ? gameState.skillDiscardDeck : new ArrayList<>();
            potionDrawDeck = gameState.potionDrawDeck != null ? gameState.potionDrawDeck : new ArrayList<>();
            potionDiscardDeck = gameState.potionDiscardDeck != null ? gameState.potionDiscardDeck : new ArrayList<>();
            plotDrawDeck = gameState.plotDrawDeck != null ? gameState.plotDrawDeck : new ArrayList<>();
            plotDiscardDeck = gameState.plotDiscardDeck != null ? gameState.plotDiscardDeck : new ArrayList<>();
            bossDrawDeck = gameState.bossDrawDeck != null ? gameState.bossDrawDeck : new ArrayList<>();
            bossDiscardDeck = gameState.bossDiscardDeck != null ? gameState.bossDiscardDeck : new ArrayList<>();
            minibossDrawDeck = gameState.minibossDrawDeck != null ? gameState.minibossDrawDeck : new ArrayList<>();
            minibossDiscardDeck = gameState.minibossDiscardDeck != null ? gameState.minibossDiscardDeck : new ArrayList<>();
            environmentDrawDeck = gameState.environmentDrawDeck != null ? gameState.environmentDrawDeck : new ArrayList<>();
            environmentDiscardDeck = gameState.environmentDiscardDeck != null ? gameState.environmentDiscardDeck : new ArrayList<>();
            useEnvironmentSystem = gameState.useEnvironmentSystem;

            Log.d(TAG, "✓ Đã tải Player: " + currentPlayer.getName());
            Log.d(TAG, "✓ Door Draw: " + doorDrawDeck.size() + " | Discard: " + doorDiscardDeck.size());
            Log.d(TAG, "--- TẢI GAME HOÀN THÀNH ---");

            Toast.makeText(this, "Game loaded successfully!", Toast.LENGTH_SHORT).show();
            return true;

        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi parse Save data: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // --- HÀM 5: Kiểm tra xem có file Save hay không ---
    public boolean hasSaveData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(SAVE_KEY, null);
        return json != null && !json.isEmpty();
    }

    // --- HÀM 6: Xóa Save game hiện tại ---
    public void clearSaveGame() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().remove(SAVE_KEY).apply();
        Log.d(TAG, "✓ Đã xóa Save game");
    }

    // --- HÀM 7: Lưu kỷ lục khi game over (Thắng/Thua) ---
    public void saveHistoryRecord(boolean isWin, int totalScore) {
        Log.d(TAG, "--- ĐANG LƯU KỶ LỤC ---");

        // Bước 1: Xóa save hiện tại (game over thì mất save)
        clearSaveGame();

        // Bước 2: Tạo record từ Player hiện tại
        if (currentPlayer == null) {
            Log.e(TAG, "Lỗi: currentPlayer null, không thể lưu kỷ lục");
            return;
        }

        // Resolve player name
        String playerName = null;
        try {
            playerName = LoginDialogFragment.getPlayerName(this);
        } catch (Exception ignored) {}

        // Resolve boss name from selectedBossId (search discard then draw, fallback to id)
        String bossName = null;
        if (selectedBossId != null) {
            for (GameDataModels.BossData b : bossDiscardDeck) {
                if (selectedBossId.equals(b.id)) { bossName = b.name; break; }
            }
            if (bossName == null) {
                for (GameDataModels.BossData b : bossDrawDeck) {
                    if (selectedBossId.equals(b.id)) { bossName = b.name; break; }
                }
            }
            if (bossName == null) bossName = selectedBossId;
        }

        // Tạo record chỉ với 7 cột leaderboard (score đã được tính từ GameOverFragment)
        HistoryRecord newRecord = new HistoryRecord(playerName, currentPlayer.getName(),
                bossName, currentPlayer.dungeonLevel, isWin, totalScore);

        // Bước 3: Lấy List Lịch sử cũ từ SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String historyJson = prefs.getString(HISTORY_KEY, null);

        Type type = new TypeToken<List<HistoryRecord>>(){}.getType();
        List<HistoryRecord> historyList;

        if (historyJson != null && !historyJson.isEmpty()) {
            historyList = new Gson().fromJson(historyJson, type);
        } else {
            historyList = new ArrayList<>();
        }

        // Bước 4: Thêm record mới vào đầu danh sách
        historyList.add(0, newRecord);

        // Bước 5: Lưu List ngược lại vào SharedPreferences
        String updatedJson = new Gson().toJson(historyList, type);
        prefs.edit().putString(HISTORY_KEY, updatedJson).apply();

        Log.d(TAG, "✓ Đã lưu kỷ lục: " + (isWin ? "THẮNG" : "THUA")
                + " | " + newRecord.characterName
                + " | Level " + newRecord.dungeonLevel
                + " | Score " + totalScore);
        Log.d(TAG, "--- LƯU KỶ LỤC HOÀN THÀNH (Tổng: " + historyList.size() + " records) ---");
    }

    // =====================================================================
    //  GLOBAL 3D DICE — Public API cho tất cả Fragment
    // =====================================================================

    /**
     * Đổ xúc xắc 3D toàn cục. WebView sẽ hiện đè lên Fragment hiện tại.
     * Khi xúc xắc dừng, callback.onDiceResult(int[] results) được gọi trên UI thread.
     * Fragment phải tự gọi hideGlobalDice() khi xử lý xong.
     *
     * @param count    Số viên xúc xắc cần ném (1-10)
     * @param callback Callback nhận mảng kết quả int[]
     */
    public void triggerGlobalDiceRoll(int count, DiceResultCallback callback) {
        triggerGlobalDiceRoll(count, callback, false);
    }

    /**
     * Trigger dice roll with isEnemy flag (red dice for enemies, normal for players).
     */
    public void triggerGlobalDiceRoll(int count, DiceResultCallback callback, boolean isEnemy) {
        this.globalDiceCallback = callback;
        if (globalDiceWebView != null) {
            globalDiceWebView.bringToFront();
            globalDiceWebView.setTranslationZ(200f);
            globalDiceWebView.setVisibility(View.VISIBLE);

            final int n = Math.max(1, Math.min(10, count));
            final boolean isEnemyDice = isEnemy;
            globalDiceWebView.post(() -> {
                if (globalDiceWebView != null) {
                    globalDiceWebView.evaluateJavascript(
                        "javascript:if(typeof resizeRenderer==='function')resizeRenderer(); rollDice(" + n + ", " + isEnemyDice + ");", null);
                }
            });
        }
    }

    /**
     * Ẩn WebView xúc xắc 3D toàn cục. Fragment gọi sau khi xử lý xong kết quả.
     */
    public void hideGlobalDice() {
        if (globalDiceWebView != null) {
            globalDiceWebView.setVisibility(View.GONE);
        }
    }

    // =====================================================================
    //  IMAGE PREVIEW DIALOG (Phóng to ảnh — Dùng chung toàn dự án)
    // =====================================================================

    /**
     * Hiển thị dialog phóng to ảnh giữa màn hình.
     * Nền mờ đen 70%, click bất cứ đâu để đóng.
     *
     * @param imageResId Resource ID của ảnh cần phóng to (R.drawable.xxx)
     */
    public void showImagePreviewDialog(int imageResId) {
        if (imageResId == 0) return;

        final Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_image_preview);

        View bgContainer = dialog.findViewById(R.id.bgContainer);
        ImageView imgExpanded = dialog.findViewById(R.id.imgExpanded);

        imgExpanded.setImageResource(imageResId);

        // Click bất cứ đâu → đóng
        bgContainer.setOnClickListener(v -> dialog.dismiss());
        imgExpanded.setOnClickListener(v -> dialog.dismiss());

        // To avoid causing the system navigation/status bars to re-appear (breaking
        // immersive/fullscreen mode) when this dialog is shown, make the dialog
        // temporarily non-focusable, show it, apply the activity's system UI
        // visibility to the dialog decor view, then clear the non-focusable flag.
        // This is a well-known pattern to keep immersive mode while showing dialogs.
        try {
            android.view.Window dialogWindow = dialog.getWindow();
            if (dialogWindow != null) {
                // Make non-focusable before showing
                dialogWindow.setFlags(
                        android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                );
            }

            // Show the dialog while non-focusable so it doesn't toggle system UI
            dialog.show();

            if (dialogWindow != null) {
                // Copy system UI visibility from activity so nav/status bars stay hidden
                View activityDecor = getWindow().getDecorView();
                View dialogDecor = dialogWindow.getDecorView();
                if (activityDecor != null && dialogDecor != null) {
                    try {
                        dialogDecor.setSystemUiVisibility(activityDecor.getSystemUiVisibility());
                    } catch (Exception ignored) {
                    }
                }

                // Defer restoring focus for a short moment so the system UI flags
                // we applied to the dialog have time to take effect. Clearing the
                // NOT_FOCUSABLE flag too early on some devices can still trigger
                // the navigation bar to show. Use a slightly longer delay for safety.
                final android.view.Window finalDialogWindow = dialogWindow;
                getWindow().getDecorView().postDelayed(() -> {
                    try {
                        finalDialogWindow.clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
                    } catch (Exception ignored) {}
                }, 350);

                // Try to explicitly hide system bars on the dialog's window using WindowInsetsControllerCompat
                try {
                    View dlgDecor2 = dialogWindow.getDecorView();
                    if (dlgDecor2 != null) {
                        WindowInsetsControllerCompat vController = new WindowInsetsControllerCompat(dialogWindow, dlgDecor2);
                        vController.hide(WindowInsetsCompat.Type.systemBars());
                    }
                } catch (Exception ignored) {}

                // Ensure immersive mode is re-applied (delayed calls help on some devices)
                try { hideSystemUI(); } catch (Exception ignored) {}
                getWindow().getDecorView().postDelayed(() -> {
                    try { hideSystemUI(); } catch (Exception ignored) {}
                }, 150);
                getWindow().getDecorView().postDelayed(() -> {
                    try { hideSystemUI(); } catch (Exception ignored) {}
                }, 600);
            }
        } catch (Exception e) {
            // Fallback: if anything goes wrong, just show normally
            try { dialog.show(); } catch (Exception ex) { /* ignore */ }
        }
    }

    /**
     * Show any dialog while preserving immersive/fullscreen system UI.
     * This helper makes the dialog temporarily non-focusable, shows it,
     * copies the activity's system UI flags to the dialog, then restores focus
     * after a short delay. It also re-applies hideSystemUI() a few times to
     * handle device-specific animations.
     */
    public void showDialogPreservingSystemUi(Dialog dialog) {
        if (dialog == null) return;
        try {
            android.view.Window dialogWindow = dialog.getWindow();
                if (dialogWindow != null) {
                    dialogWindow.setFlags(
                            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    );
                }

                dialog.show();

                if (dialogWindow != null) {
                    View activityDecor = getWindow().getDecorView();
                    View dialogDecor = dialogWindow.getDecorView();
                    if (activityDecor != null && dialogDecor != null) {
                        try { dialogDecor.setSystemUiVisibility(activityDecor.getSystemUiVisibility()); } catch (Exception ignored) {}
                    }

                    // Defer restoring focus slightly longer to avoid nav bar flicker on some devices
                    final android.view.Window finalDialogWindow = dialogWindow;
                    getWindow().getDecorView().postDelayed(() -> {
                        try { finalDialogWindow.clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE); } catch (Exception ignored) {}
                    }, 350);

                    // Try to explicitly hide system bars on dialog window
                    try {
                        if (dialogDecor != null) {
                            WindowInsetsControllerCompat vController = new WindowInsetsControllerCompat(dialogWindow, dialogDecor);
                            vController.hide(WindowInsetsCompat.Type.systemBars());
                        }
                    } catch (Exception ignored) {}

                    try { hideSystemUI(); } catch (Exception ignored) {}
                    getWindow().getDecorView().postDelayed(() -> { try { hideSystemUI(); } catch (Exception ignored) {} }, 150);
                    getWindow().getDecorView().postDelayed(() -> { try { hideSystemUI(); } catch (Exception ignored) {} }, 600);
                }
        } catch (Exception e) {
            try { dialog.show(); } catch (Exception ex) { /* ignore */ }
        }
    }

    // --- HÀM: Bốc Thẻ Môi Trường cho Tầng Mới ---
    /**
     * Bốc 1 lá Environment từ environmentDrawDeck.
     * Nếu hết bài, xáo trộn discard deck đưa lại.
     * Áp dụng hiệu ứng tức thời nếu có.
     */
    public void drawEnvironmentForNewLevel() {
        // Nếu environmentDrawDeck trống, xáo trộn discard deck
        if (environmentDrawDeck.isEmpty()) {
            if (!environmentDiscardDeck.isEmpty()) {
                environmentDrawDeck.addAll(environmentDiscardDeck);
                environmentDiscardDeck.clear();
                Collections.shuffle(environmentDrawDeck);
                Log.d(TAG, "♻ Xáo trộn Environment Discard → Draw Deck");
            } else {
                Log.w(TAG, "⚠ Environment Draw & Discard Deck đều trống!");
                return;
            }
        }

        // Bốc lá đầu tiên
        currentEnvironment = environmentDrawDeck.remove(0);
        Log.d(TAG, "🌍 Bốc Environment: " + currentEnvironment.name
                + " (còn " + environmentDrawDeck.size() + " lá)");

        // ========== XỬ LÝ HIỆU ỨNG TỨC THỜI ==========
        if (currentPlayer != null) {
            if ("environment_01".equals(currentEnvironment.id)) {
                // The Sanctum: Cộng ngay 1 Blessing
                currentPlayer.modifyBlessing(1);
                Log.d(TAG, "✨ The Sanctum: +1 Blessing");
                Toast.makeText(this, "✨ The Sanctum: +1 Blessing!", Toast.LENGTH_SHORT).show();
            } else if ("environment_09".equals(currentEnvironment.id)) {
                // The Watch: Cộng ngay 1 Curse
                currentPlayer.modifyCurse(1);
                Log.d(TAG, "☠ The Watch: +1 Curse");
                Toast.makeText(this, "☠ The Watch: +1 Curse!", Toast.LENGTH_SHORT).show();
            }
        }
    }
    // --- HÀM: Đưa Environment cũ vào Discard Deck ---
    /**
     * Gọi TRƯỚC khi bốc environment mới để lưu lá cũ.
     */
    public void discardCurrentEnvironment() {
        if (currentEnvironment != null) {
            environmentDiscardDeck.add(currentEnvironment);
            Log.d(TAG, "→ Discard Environment: " + currentEnvironment.name);
            currentEnvironment = null;
        }
    }
}
