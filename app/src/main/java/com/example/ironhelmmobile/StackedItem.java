package com.example.ironhelmmobile;

/**
 * StackedItem - Đại diện cho một nhóm vật phẩm cùng loại trong túi đồ
 * Dùng để hiển thị dạng Grid: cùng tên thì gom lại thành 1 ô, hiển thị "x2", "x3"...
 */
public class StackedItem {

    // Vật phẩm đại diện (lấy thông tin tên, ảnh, hiệu ứng từ đây)
    public GameDataModels.Card item;

    // Số lượng vật phẩm cùng tên trong túi đồ
    public int count;

    /**
     * Constructor
     * @param item  Vật phẩm đại diện
     * @param count Số lượng
     */
    public StackedItem(GameDataModels.Card item, int count) {
        this.item = item;
        this.count = count;
    }
}

