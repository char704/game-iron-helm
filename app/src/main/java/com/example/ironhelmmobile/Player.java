package com.example.ironhelmmobile;

import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Player - Lớp lưu trạng thái hiện tại của người chơi trong ván đấu
 * Chứa thông tin nhân vật đã chọn và các chỉ số hiện tại (HP, Energy, Gold, Ration, Inventory)
 */
public class Player {

    private static final String TAG = "PLAYER";

    // ============ Thuộc tính ============
    private String characterId;              // ID của nhân vật đã chọn
    private String name;                     // Tên nhân vật
    private int currentHp;                   // HP hiện tại
    private int maxHp;                       // HP tối đa
    private int energy;                      // Năng lượng hiện tại
    private int ration;                      // Lương thực
    private int gold;                        // Vàng
    private int poison;                      // Độc (nếu poison >= currentHp thì chết)

    // ============ Thuộc tính mới ============
    public int blessing;                     // Phước lành (không âm)
    public int doom;                         // Diệt vong (không âm)
    public int morality;                     // Đạo đức (có thể âm)
    public int xp;                           // Điểm kinh nghiệm (không âm)
    public int dungeonLevel;                 // Tầng hầm ngục hiện tại

    private List<GameDataModels.Card> inventory;  // Túi đồ

    /**
     * Constructor rỗng cho Gson deserialization
     * Gson cần no-arg constructor để tạo object khi parse JSON
     */
    private Player() {
        this.inventory = new ArrayList<>();
    }

    /**
     * Constructor khởi tạo Player từ CharacterData
     * 
     * @param characterData Dữ liệu nhân vật từ JSON
     */
    public Player(GameDataModels.CharacterData characterData) {
        this.characterId = characterData.id;
        this.name = characterData.name;
        this.maxHp = characterData.hp;
        this.currentHp = characterData.hp;  // Bắt đầu với HP đầy đủ
        this.energy = characterData.energy;
        this.ration = characterData.ration;
        this.gold = characterData.gold;
        this.poison = 0;  // Khởi tạo độc mặc định là 0

        // Khởi tạo 4 thuộc tính mới mặc định là 0
        this.blessing = 0;
        this.doom = 0;
        this.morality = 0;
        this.xp = 0;
        this.dungeonLevel = 1;  // Bắt đầu từ tầng 1

        this.inventory = new ArrayList<>();  // Túi đồ ban đầu rỗng
    }

    // ============ GETTER & SETTER ============

    public String getCharacterId() {
        return characterId;
    }

    public String getName() {
        return name;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public void setCurrentHp(int currentHp) {
        this.currentHp = Math.max(0, Math.min(currentHp, maxHp));  // Giới hạn trong [0, maxHp]
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getEnergy() {
        return energy;
    }

    public void setEnergy(int energy) {
        this.energy = energy;
    }

    public int getRation() {
        return ration;
    }

    public void setRation(int ration) {
        this.ration = ration;
    }

    public int getGold() {
        return gold;
    }

    public void setGold(int gold) {
        this.gold = gold;
    }

    public int getPoison() {
        return poison;
    }

    public void setPoison(int poison) {
        this.poison = poison;
    }

    public int getBlessing() {
        return blessing;
    }

    public int getDoom() {
        return doom;
    }

    public int getMorality() {
        return morality;
    }

    public int getXp() {
        return xp;
    }

    public List<GameDataModels.Card> getInventory() {
        return inventory;
    }

    // ============ HELPER METHODS - Tăng/Giảm chỉ số an toàn ============

    /**
     * Thay đổi HP an toàn (giới hạn trong [0, maxHp])
     * @param amount Số lượng thay đổi (dương = hồi, âm = mất HP)
     */
    public void modifyHp(int amount) {
        int oldHp = this.currentHp;
        this.currentHp = Math.max(0, Math.min(this.currentHp + amount, this.maxHp));
        Log.d(TAG, "HP: " + oldHp + " → " + this.currentHp + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Energy an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyEnergy(int amount) {
        int oldEnergy = this.energy;
        this.energy = Math.max(0, this.energy + amount);
        Log.d(TAG, "Energy: " + oldEnergy + " → " + this.energy + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Gold an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyGold(int amount) {
        int oldGold = this.gold;
        this.gold = Math.max(0, this.gold + amount);
        Log.d(TAG, "Gold: " + oldGold + " → " + this.gold + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Ration an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyRation(int amount) {
        int oldRation = this.ration;
        this.ration = Math.max(0, this.ration + amount);
        Log.d(TAG, "Ration: " + oldRation + " → " + this.ration + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Poison an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyPoison(int amount) {
        int oldPoison = this.poison;
        this.poison = Math.max(0, this.poison + amount);
        Log.d(TAG, "Poison: " + oldPoison + " → " + this.poison + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Blessing an toàn (không cho phép âm, nếu < 0 thì set về 0)
     * @param amount Số lượng thay đổi
     */
    public void modifyBlessing(int amount) {
        int oldBlessing = this.blessing;
        this.blessing = Math.max(0, this.blessing + amount);
        Log.d(TAG, "Blessing: " + oldBlessing + " → " + this.blessing + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Doom an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyDoom(int amount) {
        int oldDoom = this.doom;
        this.doom = Math.max(0, this.doom + amount);
        Log.d(TAG, "Doom: " + oldDoom + " → " + this.doom + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Morality (có thể âm - danh tiếng xấu, không cần chặn số âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyMorality(int amount) {
        int oldMorality = this.morality;
        this.morality += amount;
        Log.d(TAG, "Morality: " + oldMorality + " → " + this.morality + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thêm điểm kinh nghiệm (XP không bao giờ được âm, nếu < 0 thì set về 0)
     * @param amount Số lượng XP thêm vào
     */
    public void addXp(int amount) {
        int oldXp = this.xp;
        this.xp = Math.max(0, this.xp + amount);
        Log.d(TAG, "XP: " + oldXp + " → " + this.xp + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    // ============ INVENTORY METHODS ============

    /**
     * Thêm một vật phẩm vào túi đồ
     * 
     * @param item Vật phẩm cần thêm (có thể là Loot, Trapping, Potion, Skill)
     */
    public void addItemToInventory(GameDataModels.Card item) {
        if (item != null) {
            inventory.add(item);
        }
    }

    /**
     * Xóa một vật phẩm khỏi túi đồ
     * 
     * @param item Vật phẩm cần xóa
     * @return true nếu xóa thành công, false nếu không tìm thấy
     */
    public boolean removeItemFromInventory(GameDataModels.Card item) {
        return inventory.remove(item);
    }

    /**
     * Lấy số lượng vật phẩm trong túi đồ
     * 
     * @return Số lượng vật phẩm
     */
    public int getInventorySize() {
        return inventory.size();
    }

    /**
     * Kiểm tra xem người chơi đã chết hay chưa
     * Trả về true nếu: HP <= 0 HOẶC Poison >= currentHp
     * 
     * @return true nếu người chơi đã chết, false nếu còn sống
     */
    public boolean isGameOver() {
        return currentHp <= 0 || poison >= currentHp;
    }

    /**
     * In ra thông tin người chơi (dùng cho debug)
     */
    @Override
    public String toString() {
        return "Player{" +
                "name='" + name + '\'' +
                ", currentHp=" + currentHp +
                ", maxHp=" + maxHp +
                ", energy=" + energy +
                ", ration=" + ration +
                ", gold=" + gold +
                ", poison=" + poison +
                ", blessing=" + blessing +
                ", doom=" + doom +
                ", morality=" + morality +
                ", xp=" + xp +
                ", dungeonLevel=" + dungeonLevel +
                ", inventorySize=" + inventory.size() +
                '}';
    }
}
