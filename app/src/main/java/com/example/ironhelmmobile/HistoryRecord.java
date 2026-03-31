package com.example.ironhelmmobile;

/**
 * HistoryRecord - POJO lưu trữ kỷ lục một ván đấu đã kết thúc
 * Dùng để serialize/deserialize qua Gson khi hiển thị Lịch sử
 */
public class HistoryRecord {

    public boolean isWin;
    public String characterName;
    public int dungeonLevel;
    public int hp;
    public int maxHp;
    public int poison;
    public int gold;
    public int ration;
    public int xp;
    public int blessing;
    public int doom;
    public int morality;
    public long timestamp;

    /**
     * Constructor rỗng cho Gson deserialization
     */
    public HistoryRecord() {
    }

    /**
     * Constructor chính - tạo record từ Player khi game over
     *
     * @param player Đối tượng Player tại thời điểm game over
     * @param isWin  true nếu thắng, false nếu thua
     */
    public HistoryRecord(Player player, boolean isWin) {
        this.isWin = isWin;
        this.characterName = player.getName();
        this.dungeonLevel = player.dungeonLevel;
        this.hp = player.getCurrentHp();
        this.maxHp = player.getMaxHp();
        this.poison = player.getPoison();
        this.gold = player.getGold();
        this.ration = player.getRation();
        this.xp = player.getXp();
        this.blessing = player.getBlessing();
        this.doom = player.getDoom();
        this.morality = player.getMorality();
        this.timestamp = System.currentTimeMillis();
    }
}

