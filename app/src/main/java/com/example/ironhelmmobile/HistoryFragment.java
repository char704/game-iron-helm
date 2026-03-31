package com.example.ironhelmmobile;

import android.content.SharedPreferences;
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

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * HistoryFragment - Màn hình hiển thị Lịch sử / Kỷ lục các ván đấu
 * Đọc dữ liệu từ SharedPreferences và format thành danh sách dễ đọc
 */
public class HistoryFragment extends Fragment {

    private static final String TAG = "HISTORY";
    private static final String PREFS_NAME = "IronHelmSave";
    private static final String HISTORY_KEY = "HISTORY_DATA";

    private TextView tvHistoryLog;
    private Button btnCloseHistory;

    public HistoryFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvHistoryLog = view.findViewById(R.id.tvHistoryLog);
        btnCloseHistory = view.findViewById(R.id.btnCloseHistory);

        // Load và hiển thị lịch sử
        loadAndDisplayHistory();

        // Nút Đóng: quay lại Fragment trước (MenuFragment)
        btnCloseHistory.setOnClickListener(v -> {
            getParentFragmentManager().popBackStack();
        });
    }

    /**
     * Đọc dữ liệu lịch sử từ SharedPreferences và hiển thị
     */
    private void loadAndDisplayHistory() {
        SharedPreferences prefs = requireActivity().getSharedPreferences(PREFS_NAME, 0);
        String historyJson = prefs.getString(HISTORY_KEY, null);

        if (historyJson == null || historyJson.isEmpty()) {
            tvHistoryLog.setText("Chưa có kỷ lục nào!\n\nHãy bắt đầu một cuộc phiêu lưu mới.");
            Log.d(TAG, "Không có dữ liệu lịch sử");
            return;
        }

        // Parse JSON thành List<HistoryRecord>
        Type type = new TypeToken<List<HistoryRecord>>(){}.getType();
        List<HistoryRecord> historyList;
        try {
            historyList = new Gson().fromJson(historyJson, type);
        } catch (Exception e) {
            tvHistoryLog.setText("Lỗi đọc dữ liệu lịch sử.");
            Log.e(TAG, "Lỗi parse history JSON: " + e.getMessage());
            return;
        }

        if (historyList == null || historyList.isEmpty()) {
            tvHistoryLog.setText("Chưa có kỷ lục nào!\n\nHãy bắt đầu một cuộc phiêu lưu mới.");
            return;
        }

        Log.d(TAG, "Đã load " + historyList.size() + " kỷ lục");

        // Format từng record thành chuỗi
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < historyList.size(); i++) {
            HistoryRecord record = historyList.get(i);

            String resultTag = record.isWin ? "🏆 CHIẾN THẮNG" : "💀 THẤT BẠI";
            String dateStr = sdf.format(new Date(record.timestamp));

            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("#").append(i + 1).append("  ").append(resultTag).append("\n");
            sb.append("━━━━━━━━━━━━━━━━━━━━━━\n");
            sb.append("👤 ").append(record.characterName).append("\n");
            sb.append("🏰 Dungeon Level: ").append(record.dungeonLevel).append("\n");
            sb.append("❤️ HP: ").append(record.hp).append("/").append(record.maxHp);
            if (record.poison > 0) {
                sb.append("  |  ☠️ Poison: ").append(record.poison);
            }
            sb.append("\n");
            sb.append("💰 Gold: ").append(record.gold)
              .append("  |  🍞 Ration: ").append(record.ration).append("\n");
            sb.append("⭐ XP: ").append(record.xp)
              .append("  |  ✨ Blessing: ").append(record.blessing).append("\n");
            sb.append("💀 Doom: ").append(record.doom)
              .append("  |  ⚖️ Morality: ").append(record.morality).append("\n");
            sb.append("📅 ").append(dateStr).append("\n\n");
        }

        tvHistoryLog.setText(sb.toString());
    }
}

