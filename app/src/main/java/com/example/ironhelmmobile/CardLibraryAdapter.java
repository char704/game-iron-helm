package com.example.ironhelmmobile;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * CardLibraryAdapter - Hiển thị thẻ bài dạng Grid trong Thư viện Thẻ.
 * - Chạm vào thẻ: Scale 1.1x (animation nhấn)
 * - Click vào thẻ: Phóng to Fullscreen qua showImagePreviewDialog()
 */
public class CardLibraryAdapter extends RecyclerView.Adapter<CardLibraryAdapter.CardViewHolder> {

    private List<String> imageNames;
    private final MainActivity mainActivity;

    public CardLibraryAdapter(List<String> imageNames, MainActivity mainActivity) {
        this.imageNames = imageNames;
        this.mainActivity = mainActivity;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updateData(List<String> newImageNames) {
        this.imageNames = newImageNames;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_library_card, parent, false);
        return new CardViewHolder(view);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        String imageName = imageNames.get(position);

        // Tìm resId từ tên ảnh
        int resId = mainActivity.getResources().getIdentifier(
                imageName, "drawable", mainActivity.getPackageName());

        if (resId != 0) {
            holder.imgCard.setImageResource(resId);
        } else {
            holder.imgCard.setImageResource(R.drawable.ic_launcher_foreground);
        }

        // Lưu resId vào tag để dùng khi click
        holder.imgCard.setTag(resId);

        // ── Touch Animation + Click Fullscreen ──
        holder.itemView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    // Phình to khi chạm
                    v.animate().scaleX(1.1f).scaleY(1.1f).setDuration(100).start();
                    break;

                case MotionEvent.ACTION_UP:
                    // Trả về kích thước gốc
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();

                    // Kiểm tra ngón tay vẫn nằm trong view -> Click
                    if (event.getX() >= 0 && event.getX() <= v.getWidth()
                            && event.getY() >= 0 && event.getY() <= v.getHeight()) {
                        int clickedResId = holder.imgCard.getTag() != null
                                ? (int) holder.imgCard.getTag() : 0;
                        if (clickedResId != 0) {
                            mainActivity.showImagePreviewDialog(clickedResId);
                        }
                    }
                    break;

                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_OUTSIDE:
                    // Trả về kích thước gốc khi hủy
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
                    break;
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return imageNames != null ? imageNames.size() : 0;
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        ImageView imgCard;

        CardViewHolder(@NonNull View itemView) {
            super(itemView);
            imgCard = itemView.findViewById(R.id.imgCard);
        }
    }
}

