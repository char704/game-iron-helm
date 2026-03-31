package com.example.ironhelmmobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * DoorDiscardAdapter - Adapter hiển thị danh sách bài Cửa đã lật
 * Mỗi item là 1 ImageView hiển thị ảnh lá bài
 */
public class DoorDiscardAdapter extends RecyclerView.Adapter<DoorDiscardAdapter.DoorViewHolder> {

    private final List<GameDataModels.DoorData> discardList;

    public DoorDiscardAdapter(List<GameDataModels.DoorData> discardList) {
        this.discardList = discardList;
    }

    @NonNull
    @Override
    public DoorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_door_discard, parent, false);
        return new DoorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DoorViewHolder holder, int position) {
        GameDataModels.DoorData door = discardList.get(position);

        // Lấy resource ID từ imageName bằng getIdentifier
        int resId = holder.itemView.getContext().getResources().getIdentifier(
                door.imageName, "drawable",
                holder.itemView.getContext().getPackageName());

        if (resId != 0) {
            holder.imgDoorCard.setImageResource(resId);
        } else {
            // Fallback nếu không tìm thấy ảnh
            holder.imgDoorCard.setImageResource(android.R.drawable.ic_menu_help);
        }
    }

    @Override
    public int getItemCount() {
        return discardList != null ? discardList.size() : 0;
    }

    /**
     * ViewHolder cho mỗi lá bài Cửa
     */
    static class DoorViewHolder extends RecyclerView.ViewHolder {
        ImageView imgDoorCard;

        DoorViewHolder(@NonNull View itemView) {
            super(itemView);
            imgDoorCard = itemView.findViewById(R.id.imgDoorCard);
        }
    }
}

