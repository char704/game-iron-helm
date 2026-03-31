package com.example.ironhelmmobile;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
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

    // 1. Biến lưu trữ Toàn bộ dữ liệu gốc (Master Data)
    public GameDataModels.GameData masterData;

    // 2. Biến lưu thông tin người chơi hiện tại (được khởi tạo sau khi chọn nhân vật)
    public Player currentPlayer;

    // ============ 3. BỘNG BÀI (Draw Deck & Discard Deck) ============
    // Door Decks
    public List<GameDataModels.DoorData> doorDrawDeck = new ArrayList<>();
    public List<GameDataModels.DoorData> doorDiscardDeck = new ArrayList<>();

    // Monster Decks
    public List<GameDataModels.MonsterData> monsterDrawDeck = new ArrayList<>();
    public List<GameDataModels.MonsterData> monsterDiscardDeck = new ArrayList<>();

    // Trapping Decks
    public List<GameDataModels.TrappingData> trappingDrawDeck = new ArrayList<>();
    public List<GameDataModels.TrappingData> trappingDiscardDeck = new ArrayList<>();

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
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

        // ============ TRAPPING DECKS ============
        trappingDrawDeck.clear();
        trappingDiscardDeck.clear();
        if (masterData.trappings != null) {
            trappingDrawDeck.addAll(masterData.trappings);
            Collections.shuffle(trappingDrawDeck);
        }
        Log.d(TAG, "✓ Trapping Deck: " + trappingDrawDeck.size() + " lá");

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

        Log.d(TAG, "--- KHỞI TẠO BỘ BÀI HOÀN THÀNH ---");
    }

    // --- HÀM 3: Lưu game vào SharedPreferences ---
    public void saveGame() {
        Log.d(TAG, "--- ĐANG LƯU GAME ---");

        // Bước 1: Tạo GameState và đóng gói toàn bộ dữ liệu
        GameState gameState = new GameState();
        gameState.currentPlayer = currentPlayer;

        // Đóng gói tất cả Deck
        gameState.doorDrawDeck = doorDrawDeck;
        gameState.doorDiscardDeck = doorDiscardDeck;
        gameState.monsterDrawDeck = monsterDrawDeck;
        gameState.monsterDiscardDeck = monsterDiscardDeck;
        gameState.trappingDrawDeck = trappingDrawDeck;
        gameState.trappingDiscardDeck = trappingDiscardDeck;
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

        // Bước 2: Serialize thành JSON bằng Gson đã cấu hình (xử lý polymorphic Card)
        String json = GsonHelper.getGson().toJson(gameState);
        Log.d(TAG, "GameState JSON length: " + json.length());

        // Bước 3: Lưu vào SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(SAVE_KEY, json).apply();

        Toast.makeText(this, "Đã lưu game thành công!", Toast.LENGTH_SHORT).show();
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
            trappingDrawDeck = gameState.trappingDrawDeck != null ? gameState.trappingDrawDeck : new ArrayList<>();
            trappingDiscardDeck = gameState.trappingDiscardDeck != null ? gameState.trappingDiscardDeck : new ArrayList<>();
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

            Log.d(TAG, "✓ Đã tải Player: " + currentPlayer.getName());
            Log.d(TAG, "✓ Door Draw: " + doorDrawDeck.size() + " | Discard: " + doorDiscardDeck.size());
            Log.d(TAG, "--- TẢI GAME HOÀN THÀNH ---");

            Toast.makeText(this, "Đã tải game thành công!", Toast.LENGTH_SHORT).show();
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
    public void saveHistoryRecord(boolean isWin) {
        Log.d(TAG, "--- ĐANG LƯU KỶ LỤC ---");

        // Bước 1: Xóa save hiện tại (game over thì mất save)
        clearSaveGame();

        // Bước 2: Tạo record từ Player hiện tại
        if (currentPlayer == null) {
            Log.e(TAG, "Lỗi: currentPlayer null, không thể lưu kỷ lục");
            return;
        }
        HistoryRecord newRecord = new HistoryRecord(currentPlayer, isWin);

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
                + " | Level " + newRecord.dungeonLevel);
        Log.d(TAG, "--- LƯU KỶ LỤC HOÀN THÀNH (Tổng: " + historyList.size() + " records) ---");
    }
}