package com.example.ironhelmmobile;

import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * AchievementAdapter — RecyclerView adapter hiển thị danh sách Achievement.
 * - Unlocked: màu bình thường, icon sáng, ✅
 * - Locked: màu xám nhạt, icon grayscale + mờ, 🔒
 */
public class AchievementAdapter extends RecyclerView.Adapter<AchievementAdapter.ViewHolder> {

    private final List<AchievementManager.AchievementItem> items;

    public AchievementAdapter(List<AchievementManager.AchievementItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_achievement, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AchievementManager.AchievementItem item = items.get(position);

        holder.tvTitle.setText(item.title);
        holder.tvDesc.setText(item.description);
        holder.ivIcon.setImageResource(item.iconRes);

        if (item.isUnlocked) {
            // ═══ UNLOCKED: sáng, màu bình thường ═══
            holder.ivIcon.setColorFilter(null);
            holder.ivIcon.setAlpha(1.0f);
            holder.tvTitle.setTextColor(0xFFFFD700); // Gold
            holder.tvDesc.setTextColor(0xFF000000);
            holder.tvStatus.setText("✅");
        } else {
            // ═══ LOCKED: grayscale + mờ ═══
            ColorMatrix matrix = new ColorMatrix();
            matrix.setSaturation(0); // Grayscale
            ColorMatrixColorFilter filter = new ColorMatrixColorFilter(matrix);
            holder.ivIcon.setColorFilter(filter);
            holder.ivIcon.setAlpha(0.5f);
            holder.tvTitle.setTextColor(0xFF000000); // Black
            holder.tvDesc.setTextColor(0xFF000000);
            holder.tvStatus.setText("🔒");
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle, tvDesc, tvStatus;

        ViewHolder(View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivAchIcon);
            tvTitle = itemView.findViewById(R.id.tvAchTitle);
            tvDesc = itemView.findViewById(R.id.tvAchDesc);
            tvStatus = itemView.findViewById(R.id.tvAchStatus);
        }
    }
}

