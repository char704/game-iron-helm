package com.example.ironhelmmobile;

/**
 * HistoryRecord - POJO lưu trữ kỷ lục một ván đấu đã kết thúc
 * Chỉ lưu các cột hiển thị trên leaderboard (không lưu trạng thái game chi tiết)
 */
public class HistoryRecord {

    public String playerName;
    public String characterName;
    public String bossName;
    public int dungeonLevel;
    public boolean isWin;
    public int totalScore;
    public long timestamp;

    /** Constructor rỗng cho Gson deserialization */
    public HistoryRecord() {}

    /**
     * Constructor chính - tạo record khi game over với các giá trị đã tính sẵn
     */
    public HistoryRecord(String playerName, String characterName, String bossName,
                         int dungeonLevel, boolean isWin, int totalScore) {
        this.playerName = playerName;
        this.characterName = characterName;
        this.bossName = bossName;
        this.dungeonLevel = dungeonLevel;
        this.isWin = isWin;
        this.totalScore = totalScore;
        this.timestamp = System.currentTimeMillis();
    }
}
