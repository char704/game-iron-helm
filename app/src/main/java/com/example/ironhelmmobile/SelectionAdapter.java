package com.example.ironhelmmobile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Random;

/**
 * SelectionAdapter - Adapter dùng chung cho cả 2 RecyclerView (chọn Boss & chọn Nhân vật).
 * Nhận vào List<GameDataModels.Card> (BaseCard), hiển thị dạng ngang.
 * Cho phép chọn DUY NHẤT 1 item — item được chọn sẽ có viền vàng (bg_item_selected).
 */
public class SelectionAdapter extends RecyclerView.Adapter<SelectionAdapter.CardViewHolder> {

    // ============ Biến thành viên ============
    private final Context context;
    private final List<GameDataModels.Card> items;
    private int selectedPosition = -1;  // -1 = chưa chọn gì
    // Optional listener for selection changes
    public interface OnSelectionChangedListener {
        void onSelectionChanged(GameDataModels.Card selected);
    }

    private OnSelectionChangedListener selectionChangedListener;

    /**
     * Constructor
     *
     * @param context Context của ứng dụng
     * @param items   Danh sách card cần hiển thị (Boss hoặc Character, đều kế thừa Card)
     */
    public SelectionAdapter(Context context, List<GameDataModels.Card> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_selection_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        GameDataModels.Card item = items.get(position);

        // ---- Load hình ảnh lá bài vào imgCard ----
        loadCardImage(holder.imgCard, item.imageName);

        // ---- Logic Viền Vàng ----
        if (selectedPosition == position) {
            // Item đang được chọn → viền vàng
            holder.cardContainer.setBackgroundResource(R.drawable.bg_item_selected);
        } else {
            // Item chưa được chọn → viền thường
            holder.cardContainer.setBackgroundResource(R.drawable.bg_item_unselected);
        }

        // ---- Sự kiện Click: chọn item này ----
        holder.cardContainer.setOnClickListener(v -> {
            int clickedPos = holder.getBindingAdapterPosition();
            if (clickedPos == RecyclerView.NO_POSITION) return;

            int oldPos = selectedPosition;
            selectedPosition = clickedPos;

            // Chỉ refresh 2 item thay đổi (cũ & mới) thay vì toàn bộ list
            if (oldPos != -1) notifyItemChanged(oldPos);
            notifyItemChanged(selectedPosition);
            // Notify listener if present
            if (selectionChangedListener != null) {
                selectionChangedListener.onSelectionChanged(items.get(selectedPosition));
            }
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    // ============ HÀM PHỤ TRỢ ============

    /**
     * Lấy item đang được chọn
     *
     * @return Card đang được chọn, hoặc null nếu chưa chọn (selectedPosition == -1)
     */
    public GameDataModels.Card getSelectedItem() {
        if (selectedPosition >= 0 && selectedPosition < items.size()) {
            return items.get(selectedPosition);
        }
        return null;
    }

    /**
     * Lấy vị trí đang được chọn
     *
     * @return Vị trí đang chọn (-1 nếu chưa chọn)
     */
    public int getSelectedPosition() {
        return selectedPosition;
    }

    /**
     * Random chọn 1 item trong danh sách.
     * Gán selectedPosition ngẫu nhiên từ 0 đến items.size()-1, rồi refresh viền.
     */
    public void setRandomSelection() {
        if (items == null || items.isEmpty()) return;

        int oldPos = selectedPosition;
        Random random = new Random();
        selectedPosition = random.nextInt(items.size());

        // Refresh viền cũ và mới
        if (oldPos != -1) notifyItemChanged(oldPos);
        notifyItemChanged(selectedPosition);
    }

    /**
     * Optional: set a listener to be notified when selection changes.
     */
    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionChangedListener = listener;
    }

    /**
     * Load hình ảnh card từ drawable dựa trên imageName
     *
     * @param imageView ImageView cần gán ảnh
     * @param imageName Tên ảnh (không có đuôi .png, khớp với tên file trong drawable)
     */
    private void loadCardImage(ImageView imageView, String imageName) {
        try {
            int drawableId = context.getResources()
                    .getIdentifier(imageName, "drawable", context.getPackageName());
            if (drawableId != 0) {
                imageView.setImageResource(drawableId);
            } else {
                // Ảnh mặc định nếu không tìm thấy
                imageView.setImageResource(android.R.drawable.ic_menu_help);
            }
        } catch (Exception e) {
            imageView.setImageResource(android.R.drawable.ic_menu_help);
        }
    }

    // ============ VIEW HOLDER ============

    /**
     * CardViewHolder - Ánh xạ 2 view:
     *   cardContainer (FrameLayout): dùng để set viền vàng/thường + bắt click
     *   imgCard (ImageView): hiển thị hình ảnh lá bài
     */
    public static class CardViewHolder extends RecyclerView.ViewHolder {
        FrameLayout cardContainer;
        ImageView imgCard;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            cardContainer = itemView.findViewById(R.id.cardContainer);
            imgCard = itemView.findViewById(R.id.imgCard);
        }
    }
}
