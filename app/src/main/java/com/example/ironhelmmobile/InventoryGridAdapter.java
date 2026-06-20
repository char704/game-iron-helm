package com.example.ironhelmmobile;

import android.content.ClipData;
import android.content.Context;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * InventoryGridAdapter - Adapter cho RecyclerView dạng lưới trong Túi đồ
 * Hiển thị các StackedItem (vật phẩm gom nhóm theo tên)
 * Hỗ trợ Click để xem chi tiết + Long-click để kéo thả (Drag & Drop)
 */
public class InventoryGridAdapter extends RecyclerView.Adapter<InventoryGridAdapter.GridViewHolder> {

    private final Context context;
    private List<StackedItem> stackedItems;
    private OnItemSelectListener listener;
    private OnItemDragListener dragListener;

    // Vị trí item đang được chọn (highlight)
    private int selectedPosition = -1;

    /**
     * Interface khi click vào 1 ô vật phẩm
     */
    public interface OnItemSelectListener {
        void onItemSelected(StackedItem stackedItem, int position);
    }

    /**
     * Interface khi bắt đầu kéo (Long-click) 1 ô vật phẩm
     */
    public interface OnItemDragListener {
        void onDragStarted(StackedItem item, View view);
    }

    /**
     * Constructor
     */
    public InventoryGridAdapter(Context context, List<StackedItem> stackedItems, OnItemSelectListener listener) {
        this.context = context;
        this.stackedItems = stackedItems;
        this.listener = listener;
    }

    /**
     * Gán listener cho drag
     */
    public void setOnItemDragListener(OnItemDragListener dragListener) {
        this.dragListener = dragListener;
    }

    @NonNull
    @Override
    public GridViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_inventory_grid, parent, false);
        return new GridViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GridViewHolder holder, int position) {
        StackedItem stackedItem = stackedItems.get(position);
        GameDataModels.Card item = stackedItem.item;

        // SquareFrameLayout đảm bảo ô luôn vuông — không cần hack post()

        // ============ Set ảnh vật phẩm từ drawable (ưu tiên br_) ============
        if (item.imageName != null && !item.imageName.isEmpty()) {
            String brImageName = "br_" + item.imageName.toLowerCase();
            int brResId = context.getResources().getIdentifier(
                    brImageName, "drawable", context.getPackageName());
            int originalResId = context.getResources().getIdentifier(
                    item.imageName, "drawable", context.getPackageName());
            int displayResId = brResId != 0 ? brResId : originalResId;
            if (displayResId != 0) {
                holder.imgItemGridIcon.setImageResource(displayResId);
            } else {
                holder.imgItemGridIcon.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.imgItemGridIcon.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        // ============ Luôn hiển thị số lượng (x1, x2, x3...) ============
        holder.tvItemQuantity.setVisibility(View.VISIBLE);
        holder.tvItemQuantity.setText("x" + stackedItem.count);

        // ============ Highlight item đang được chọn ============
        if (position == selectedPosition) {
            holder.itemView.setBackgroundResource(R.drawable.bg_item_selected);
        } else {
            holder.itemView.setBackgroundResource(R.drawable.bg_inventory_cell);
        }

        // ============ Sự kiện click — xem chi tiết ============
        holder.itemView.setOnClickListener(v -> {
            int adapterPos = holder.getAdapterPosition();
            if (adapterPos != RecyclerView.NO_POSITION) {
                selectedPosition = adapterPos;
                notifyDataSetChanged();
                if (listener != null) {
                    listener.onItemSelected(stackedItems.get(adapterPos), adapterPos);
                }
            }
        });

        // ============ Sự kiện long-click — bắt đầu kéo (Drag) ============
        holder.itemView.setOnLongClickListener(v -> {
            int adapterPos = holder.getAdapterPosition();
            if (adapterPos == RecyclerView.NO_POSITION) return false;

            StackedItem dragItem = stackedItems.get(adapterPos);

            // Chỉ cho kéo item có slot trang bị hợp lệ (không kéo Skill, Accessories...)
            String slot = dragItem.item.getEquipSlot();
            if (slot == null || slot.equals("accessories")) return false;

            // Tạo ClipData với nhãn "GRID"
            ClipData clipData = ClipData.newPlainText("GRID", "");
            View.DragShadowBuilder shadow = new View.DragShadowBuilder(v);

            // Bắt đầu kéo
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                v.startDragAndDrop(clipData, shadow, null, 0);
            } else {
                v.startDrag(clipData, shadow, null, 0);
            }

            // Gọi callback về Fragment
            if (dragListener != null) {
                dragListener.onDragStarted(dragItem, v);
            }

            return true;
        });
    }

    @Override
    public int getItemCount() {
        return stackedItems != null ? stackedItems.size() : 0;
    }

    /**
     * Cập nhật danh sách vật phẩm và refresh giao diện
     */
    public void updateData(List<StackedItem> newItems) {
        this.stackedItems = newItems;
        this.selectedPosition = -1;
        notifyDataSetChanged();
    }

    /**
     * Reset trạng thái highlight
     */
    public void clearSelection() {
        this.selectedPosition = -1;
        notifyDataSetChanged();
    }

    // ============ ViewHolder ============
    static class GridViewHolder extends RecyclerView.ViewHolder {
        ImageView imgItemGridIcon;
        TextView tvItemQuantity;

        public GridViewHolder(@NonNull View itemView) {
            super(itemView);
            imgItemGridIcon = itemView.findViewById(R.id.imgItemGridIcon);
            tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
        }
    }
}
