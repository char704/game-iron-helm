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

    // ============ Trạng thái Trang bị (4 slot) ============
    /**
     * EquipmentState - Lưu 4 ô trang bị: Head, Body, Primary Hand, Off Hand.
     * Khi trang bị vũ khí "two_hand", cả primaryHand VÀ offHand cùng trỏ về 1 object.
     */
    public static class EquipmentState {
        public GameDataModels.Card head;
        public GameDataModels.Card body;
        public GameDataModels.Card primaryHand;
        public GameDataModels.Card offHand;
    }

    public EquipmentState equipment = new EquipmentState();

    // ============ Thuộc tính ============
    private String characterId;              // ID của nhân vật đã chọn
    private String name;                     // Tên nhân vật
    private int currentHp;                   // HP hiện tại
    private int maxHp;                       // HP tối đa
    private int energy;                      // Năng lượng hiện tại
    private int ration;                      // Lương thực
    private int gold;                        // Vàng
    private int poison;                      // Độc (nếu poison >= currentHp thì chết)
    private int maxWeight;                   // Giới hạn cân nặng tối đa túi đồ

    // ============ Thuộc tính mới ============
    public int blessing;                     // Phước lành (không âm)
    public int curse;                         // Lời nguyền (không âm)
    public int morality;                     // Đạo đức (có thể âm)
    public int xp;                           // Điểm kinh nghiệm (không âm)
    public int dungeonLevel;                 // Tầng hầm ngục hiện tại

    // ============ Tracking per-level used items (e.g. Flask) ============
    public List<String> usedItemsThisLevel = new ArrayList<>();

    private List<GameDataModels.Card> inventory;  // Túi đồ

    /**
     * Constructor rỗng cho Gson deserialization
     * Gson cần no-arg constructor để tạo object khi parse JSON
     */
    private Player() {
        this.inventory = new ArrayList<>();
        this.maxWeight = 14; // Mặc định cho Gson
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
        this.maxWeight = characterData.weightMax; // Lấy giới hạn cân nặng từ nhân vật

        // Khởi tạo 4 thuộc tính mới mặc định là 0
        this.blessing = 0;
        this.curse = 0;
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

    public int getCurse() {
        return curse;
    }

    public int getMorality() {
        // Keepsake (loot_29): +2 Morality while in inventory
        int bonus = hasItem("loot_29") ? 2 : 0;
        return morality + bonus;
    }

    public int getXp() {
        return xp;
    }

    public List<GameDataModels.Card> getInventory() {
        return inventory;
    }

    public int getMaxWeight() {
        int effectiveMax = maxWeight;
        // Large Backpack (loot_72, Accessory): +2 max weight when in inventory
        if (hasItem("loot_72")) {
            effectiveMax += 2;
        }
        return effectiveMax;
    }

    /**
     * Directly increase the base maxWeight stat (permanent).
     * @param amount Amount to add to base maxWeight
     */
    public void modifyMaxWeight(int amount) {
        int old = this.maxWeight;
        this.maxWeight = Math.max(1, this.maxWeight + amount);
        Log.d(TAG, "MaxWeight: " + old + " → " + this.maxWeight + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Tính tổng cân nặng hiện tại của tất cả vật phẩm trong túi đồ.
     * Áp dụng giảm trọng lượng từ Alchemy Satchel (loot_59) và Fanny Pack (loot_66).
     * Cộng thêm +1 weight cho mỗi slot trang bị không trống.
     * @return Tổng weight (không âm)
     */
    public int getCurrentWeight() {
        int total = 0;
        int countPotion = 0;
        int countAccessories = 0;
        boolean hasAlchemySatchel = false;
        boolean hasFannyPack = false;

        for (GameDataModels.Card card : inventory) {
            total += card.getWeight();

            // Count item types & detect passive items
            if (card instanceof GameDataModels.PotionData) {
                countPotion++;
            }
            if (card instanceof GameDataModels.LootData) {
                GameDataModels.LootData loot = (GameDataModels.LootData) card;
                if (loot.slot != null && loot.slot.trim().toLowerCase().replace(" ", "_").equals("accessories")) {
                    countAccessories++;
                }
                if ("loot_59".equals(card.id)) hasAlchemySatchel = true;
                if ("loot_66".equals(card.id)) hasFannyPack = true;
            }
        }

        // Alchemy Satchel (loot_59): reduce weight by 1 per Potion in inventory
        if (hasAlchemySatchel && countPotion > 0) {
            total -= countPotion;
        }

        // Fanny Pack (loot_66): reduce weight by 1 per Accessory, max 5
        if (hasFannyPack && countAccessories > 0) {
            total -= Math.min(5, countAccessories);
        }

        // ══════════ Add weight for equipped items: +1 per non-empty slot ══════════
        if (equipment.head != null) total += 1;
        if (equipment.body != null) total += 1;
        if (equipment.primaryHand != null) total += 1;
        if (equipment.offHand != null) total += 1;

        return Math.max(0, total);
    }

    /**
     * Kiểm tra túi đồ có bị quá tải không
     * @return true nếu tổng weight > maxWeight
     */
    public boolean isOverweight() {
        return getCurrentWeight() > getMaxWeight();
    }

    // ============ HELPER METHODS - Tăng/Giảm chỉ số an toàn ============

    /**
     * Thay đổi Max HP (không cho phép dưới 1)
     * @param amount Số lượng thay đổi (dương = tăng, âm = giảm)
     */
    public void modifyMaxHp(int amount) {
        int oldMaxHp = this.maxHp;
        this.maxHp = Math.max(1, this.maxHp + amount);
        Log.d(TAG, "MaxHP: " + oldMaxHp + " → " + this.maxHp + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi HP an toàn (giới hạn trong [0, maxHp])
     * @param amount Số lượng thay đổi (dương = hồi, âm = mất HP)
     */
    public void modifyHp(int amount) {
        int oldHp = this.currentHp;
        this.currentHp = Math.max(0, Math.min(this.currentHp + amount, this.maxHp));

        // ══════════ LOOT: Doombearer (loot_89, Off hand) — prevent death if you have energy ══════════
        if (this.currentHp <= 0 && amount < 0 && hasEquipped("loot_89") && this.energy >= 2) {
            this.energy -= 2;
            this.currentHp = 1;
            Log.d(TAG, "🛡️ Doombearer saves you from death! -2 Energy, HP set to 1.");
        }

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

        // Divinity (skill_04): gaining Energy also heals +1 HP (modifyHp does not call modifyEnergy, no recursion risk)
        if (amount > 0 && hasSkill("skill_04")) {
            modifyHp(1);
            Log.d(TAG, "Divinity: +1 HP from Energy gain");
        }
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
        // loot_79 (Poisoned Blade): When gaining poison, lose 1 HP instead
        // Applies if the item is present in inventory (Accessory) OR currently equipped (weapon/slot)
        if (amount > 0 && hasEquipped("loot_79")) {
            modifyHp(-1);
            Log.d(TAG, "⚔️ Poisoned Blade: You lose 1 HP instead of gaining poison!");
            return; // Poison not gained
        }

        // Wool Cloak (loot_84): block poison once per level, gain 2 Energy
        if (amount > 0 && hasItem("loot_84") && !usedItemsThisLevel.contains("loot_84")) {
            usedItemsThisLevel.add("loot_84");
            modifyEnergy(2);
            Log.d(TAG, "🧥 Wool Cloak blocks poison and grants +2 Energy!");
            return; // Poison fully blocked
        }

        int oldPoison = this.poison;
        this.poison = Math.max(0, this.poison + amount);
        Log.d(TAG, "Poison: " + oldPoison + " → " + this.poison + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Blessing an toàn (không cho phép âm, nếu < 0 thì set về 0)
     * @param amount Số lượng thay đổi
     */
    public void modifyBlessing(int amount) {
        // Life Drain (skill_17): player can never gain Blessing
        if (hasSkill("skill_17") && amount > 0) {
            Log.d(TAG, "Blessing blocked by Life Drain (skill_17). Attempted: +" + amount);
            return;
        }
        int oldBlessing = this.blessing;
        this.blessing = Math.max(0, this.blessing + amount);
        Log.d(TAG, "Blessing: " + oldBlessing + " → " + this.blessing + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Thay đổi Curse an toàn (không cho phép âm)
     * @param amount Số lượng thay đổi
     */
    public void modifyCurse(int amount) {
        int oldCurse = this.curse;

        // Torch (loot_20): cap incoming curse to 1 max
        if (amount > 0 && hasItem("loot_20")) {
            amount = 1;
            Log.d(TAG, "Torch limits curse gain to 1");
        }

        // Fate Coin (loot_52): gain 1 Gold whenever receiving curse
        if (amount > 0 && hasItem("loot_52")) {
            modifyGold(1);
            Log.d(TAG, "Fate Coin: +1 Gold from curse");
        }

        this.curse = Math.max(0, this.curse + amount);
        Log.d(TAG, "Curse: " + oldCurse + " → " + this.curse + " (" + (amount >= 0 ? "+" : "") + amount + ")");
    }

    /**
     * Đặt trực tiếp giá trị Curse (dùng khi force curse = 10 ở tầng 6)
     * @param value Giá trị Curse mới (không âm)
     */
    public void setCurse(int value) {
        int oldCurse = this.curse;
        this.curse = Math.max(0, value);
        Log.d(TAG, "Curse set: " + oldCurse + " → " + this.curse);
    }

    /**
     * Thay đổi Morality (giới hạn trong [-5, 5])
     * @param amount Số lượng thay đổi
     */
    public void modifyMorality(int amount) {
        int oldMorality = this.morality;
        this.morality += amount;
        this.morality = Math.max(-5, Math.min(5, this.morality));  // Giới hạn trong [-5, 5]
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

    // ============ SKILL CHECK ============

    /**
     * Kiểm tra nhanh player có sở hữu Skill theo ID không.
     * @param skillId ID của skill (VD: "skill_01", "skill_05")
     * @return true nếu tìm thấy skill trong inventory
     */
    public boolean hasSkill(String skillId) {
        if (inventory == null || skillId == null) return false;
        for (GameDataModels.Card c : inventory) {
            if (c instanceof GameDataModels.SkillData && skillId.equals(c.id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Kiểm tra xem một item đang được trang bị (equipped) trong bất kỳ slot nào không.
     * Dùng cho Weapons, Head, Body — chỉ có hiệu lực khi đang đeo.
     * @param itemId ID of the item (VD: "loot_01", "loot_07")
     * @return true if the item is currently equipped in any slot
     */
    public boolean hasEquipped(String itemId) {
        if (itemId == null || equipment == null) return false;
        if (equipment.primaryHand != null && itemId.equals(equipment.primaryHand.id)) return true;
        if (equipment.offHand != null && itemId.equals(equipment.offHand.id)) return true;
        if (equipment.head != null && itemId.equals(equipment.head.id)) return true;
        if (equipment.body != null && itemId.equals(equipment.body.id)) return true;
        return false;
    }

    /**
     * Kiểm tra nhanh player có sở hữu item theo ID trong inventory không.
     * Dùng cho Accessories (hiệu ứng khi ở trong túi đồ, không cần trang bị).
     * @param itemId ID of the item (VD: "loot_36", "loot_44")
     * @return true nếu tìm thấy item trong inventory
     */
    public boolean hasItem(String itemId) {
        if (inventory == null || itemId == null) return false;
        for (GameDataModels.Card c : inventory) {
            if (itemId.equals(c.id)) return true;
        }
        return false;
    }

    // ============ INVENTORY METHODS ============

    /**
     * Thêm một vật phẩm vào túi đồ
     * 
     * @param item Vật phẩm cần thêm (có thể là Loot, Potion, Skill)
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
                ", curse=" + curse +
                ", morality=" + morality +
                ", xp=" + xp +
                ", dungeonLevel=" + dungeonLevel +
                ", inventorySize=" + inventory.size() +
                '}';
    }
}
