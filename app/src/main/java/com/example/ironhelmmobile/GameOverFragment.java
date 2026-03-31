package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * GameOverFragment - Màn hình kết thúc game (Thắng hoặc Thua)
 * Hiển thị kết quả, chỉ số cuối cùng của người chơi
 * Lưu kỷ lục vào lịch sử và cho phép quay về menu
 */
public class GameOverFragment extends Fragment {

    private static final String TAG = "GAME_OVER";
    private static final String ARG_IS_WIN = "arg_is_win";

    private boolean isWin;

    // UI Elements
    private TextView tvGameOverTitle;
    private TextView tvGameOverSubtitle;
    private TextView tvStats;
    private Button btnBackToMenu;

    public GameOverFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    /**
     * Factory method tạo GameOverFragment với tham số isWin
     * Dùng Bundle/Arguments theo chuẩn Android (an toàn khi recreate)
     *
     * @param isWin true nếu thắng, false nếu thua
     * @return Instance mới của GameOverFragment
     */
    public static GameOverFragment newInstance(boolean isWin) {
        GameOverFragment fragment = new GameOverFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_WIN, isWin);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            isWin = getArguments().getBoolean(ARG_IS_WIN, false);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_game_over, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ UI
        tvGameOverTitle = view.findViewById(R.id.tvGameOverTitle);
        tvGameOverSubtitle = view.findViewById(R.id.tvGameOverSubtitle);
        tvStats = view.findViewById(R.id.tvStats);
        btnBackToMenu = view.findViewById(R.id.btnBackToMenu);

        // Lưu kỷ lục vào lịch sử
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null) {
            mainActivity.saveHistoryRecord(isWin);
            Log.d(TAG, "✓ Đã lưu kỷ lục: " + (isWin ? "THẮNG" : "THUA"));
        }

        // Hiển thị tiêu đề và subtitle
        setupTitle();

        // Hiển thị chi tiết chỉ số
        setupStats(mainActivity);

        // Nút Về Menu Chính
        btnBackToMenu.setOnClickListener(v -> {
            // Clear toàn bộ backstack rồi về MenuFragment
            getParentFragmentManager().popBackStack(null,
                    androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MenuFragment())
                    .commit();
        });
    }

    /**
     * Hiển thị tiêu đề và subtitle dựa vào kết quả Thắng/Thua
     */
    private void setupTitle() {
        if (isWin) {
            tvGameOverTitle.setText("CHIẾN THẮNG!");
            tvGameOverTitle.setTextColor(android.graphics.Color.parseColor("#FFD700")); // Vàng gold
            tvGameOverSubtitle.setText("Bạn đã chinh phục hầm ngục thành công!");
        } else {
            tvGameOverTitle.setText("THẤT BẠI");
            tvGameOverTitle.setTextColor(android.graphics.Color.parseColor("#FF5555")); // Đỏ
            tvGameOverSubtitle.setText("Hành trình của bạn kết thúc tại đây...");
        }
    }

    /**
     * Hiển thị chi tiết chỉ số cuối cùng của Player
     */
    private void setupStats(MainActivity mainActivity) {
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            tvStats.setText("Không có dữ liệu người chơi.");
            return;
        }

        Player player = mainActivity.currentPlayer;

        StringBuilder sb = new StringBuilder();
        sb.append("══════════════════════\n");
        sb.append("  KẾT QUẢ HÀNH TRÌNH\n");
        sb.append("══════════════════════\n\n");

        sb.append("👤  Nhân vật: ").append(player.getName()).append("\n");
        sb.append("🏰  Dungeon Level: ").append(player.dungeonLevel).append("\n\n");

        sb.append("───── CHỈ SỐ ─────\n");
        sb.append("❤️  HP: ").append(player.getCurrentHp()).append(" / ").append(player.getMaxHp()).append("\n");
        sb.append("⚡  Energy: ").append(player.getEnergy()).append("\n");
        sb.append("☠️  Poison: ").append(player.getPoison()).append("\n");
        sb.append("💰  Gold: ").append(player.getGold()).append("\n");
        sb.append("🍞  Ration: ").append(player.getRation()).append("\n\n");

        sb.append("───── TIẾN TRÌNH ─────\n");
        sb.append("⭐  XP: ").append(player.getXp()).append("\n");
        sb.append("✨  Blessing: ").append(player.getBlessing()).append("\n");
        sb.append("💀  Doom: ").append(player.getDoom()).append("\n");
        sb.append("⚖️  Morality: ").append(player.getMorality()).append("\n\n");

        sb.append("🎒  Vật phẩm trong túi: ").append(player.getInventorySize()).append("\n");

        tvStats.setText(sb.toString());
    }
}

