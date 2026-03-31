package com.example.ironhelmmobile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * CharacterAdapter - Adapter cho RecyclerView hiển thị danh sách nhân vật
 * Dùng để hiển thị các nhân vật dưới dạng lưới (Grid)
 */
public class CharacterAdapter extends RecyclerView.Adapter<CharacterAdapter.CharacterViewHolder> {

    // ============ Biến thành viên ============
    private List<GameDataModels.CharacterData> characterList;
    private Context context;
    private OnCharacterSelectedListener onCharacterSelectedListener;

    // ============ Interface callback cho sự kiện chọn nhân vật ============
    public interface OnCharacterSelectedListener {
        /**
         * Được gọi khi người dùng chọn một nhân vật
         *
         * @param character Nhân vật được chọn
         */
        void onCharacterSelected(GameDataModels.CharacterData character);
    }

    /**
     * Constructor khởi tạo Adapter
     *
     * @param context         Context của ứng dụng
     * @param characterList   Danh sách nhân vật cần hiển thị
     */
    public CharacterAdapter(Context context, List<GameDataModels.CharacterData> characterList) {
        this.context = context;
        this.characterList = characterList;
    }

    /**
     * Setter để gán sự kiện click listener
     *
     * @param listener OnCharacterSelectedListener để xử lý sự kiện
     */
    public void setOnCharacterSelectedListener(OnCharacterSelectedListener listener) {
        this.onCharacterSelectedListener = listener;
    }

    @NonNull
    @Override
    public CharacterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate layout item_character.xml
        View view = LayoutInflater.from(context).inflate(R.layout.item_character, parent, false);
        return new CharacterViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CharacterViewHolder holder, int position) {
        // Lấy nhân vật tại vị trí position
        GameDataModels.CharacterData character = characterList.get(position);

        // Gán tên nhân vật
        holder.tvCharName.setText(character.name);

        // Lấy hình ảnh từ drawable dựa trên imageName
        setCharacterPortrait(holder.imgCharPortrait, character.imageName);

        // Cài đặt sự kiện click trên CardView
        holder.itemView.setOnClickListener(v -> {
            if (onCharacterSelectedListener != null) {
                onCharacterSelectedListener.onCharacterSelected(character);
            }
        });
    }

    @Override
    public int getItemCount() {
        return characterList != null ? characterList.size() : 0;
    }

    /**
     * ViewHolder - Ánh xạ các UI Element từ item_character.xml
     */
    public static class CharacterViewHolder extends RecyclerView.ViewHolder {
        ImageView imgCharPortrait;
        TextView tvCharName;

        public CharacterViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ các UI Element
            imgCharPortrait = itemView.findViewById(R.id.imgCharPortrait);
            tvCharName = itemView.findViewById(R.id.tvCharName);
        }
    }

    /**
     * Hàm lấy ảnh nhân vật từ thư mục drawable dựa trên imageName
     * Sử dụng getResources().getIdentifier() để tìm resource ID
     *
     * @param imageView ImageView cần gán ảnh
     * @param imageName Tên ảnh (không có đuôi .png)
     */
    private void setCharacterPortrait(ImageView imageView, String imageName) {
        try {
            // Lấy ID của drawable từ tên
            int drawableId = context.getResources()
                    .getIdentifier(imageName, "drawable", context.getPackageName());

            // Nếu tìm được ID, gán ảnh; nếu không, dùng ảnh mặc định
            if (drawableId != 0) {
                imageView.setImageResource(drawableId);
            } else {
                // Ảnh mặc định nếu không tìm thấy
                imageView.setImageResource(android.R.drawable.ic_menu_help);
            }
        } catch (Exception e) {
            // Nếu lỗi, dùng ảnh mặc định
            imageView.setImageResource(android.R.drawable.ic_menu_help);
        }
    }
}

