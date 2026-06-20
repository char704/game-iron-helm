package com.example.ironhelmmobile;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HistoryFragment - Hiển thị lịch sử ván đấu local + Firebase Leaderboard
 * Tab 0: HISTORY  — bảng scoreboard local từ SharedPreferences
 * Tab 1: LEADERBOARD — bảng xếp hạng Firebase (giống GameOverFragment)
 */
public class HistoryFragment extends Fragment {

    private static final String TAG = "HISTORY";
    private static final String PREFS_NAME = "IronHelmSave";
    private static final String HISTORY_KEY = "HISTORY_DATA";

    // UI
    private Button btnCloseHistory, btnClearHistory;
    private TextView tvHistorySubtitle;
    private TabLayout tabLayoutHistory;
    private LinearLayout layoutHistory;
    private LinearLayout layoutLeaderboard;
    private RecyclerView rvAchievements;

    public HistoryFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnCloseHistory   = view.findViewById(R.id.btnCloseHistory);
        btnClearHistory   = view.findViewById(R.id.btnClearHistory);
        tvHistorySubtitle = view.findViewById(R.id.tvHistorySubtitle);
        tabLayoutHistory  = view.findViewById(R.id.tabLayoutHistory);
        layoutHistory     = view.findViewById(R.id.layoutHistory);
        layoutLeaderboard = view.findViewById(R.id.layoutLeaderboard);
        rvAchievements    = view.findViewById(R.id.rvAchievements);

        // Load local history ngay khi mở
        loadAndDisplayHistory();

        // Tab listener
        tabLayoutHistory.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                layoutHistory.setVisibility(View.GONE);
                layoutLeaderboard.setVisibility(View.GONE);
                rvAchievements.setVisibility(View.GONE);

                switch (tab.getPosition()) {
                    case 0:
                        layoutHistory.setVisibility(View.VISIBLE);
                        break;
                    case 1:
                        layoutLeaderboard.setVisibility(View.VISIBLE);
                        loadLeaderboard();
                        break;
                    case 2:
                        rvAchievements.setVisibility(View.VISIBLE);
                        loadAchievements();
                        break;
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Simple game button effects and SFX like MenuFragment
        try { if (btnCloseHistory != null) UIUtils.addGameButtonEffect(btnCloseHistory); } catch (Exception ignored) {}
        try { if (btnClearHistory != null) UIUtils.addGameButtonEffect(btnClearHistory); } catch (Exception ignored) {}

        final MainActivity mainActivity = (MainActivity) getActivity();

        // Nút Close — play sfx then pop
        btnCloseHistory.setOnClickListener(v -> {
            try { if (mainActivity != null && mainActivity.soundManager != null) mainActivity.soundManager.playSFX("sfx_btn_click"); } catch (Exception ignored) {}
            getParentFragmentManager().popBackStack();
        });

        // Nút Clear History — play sfx then show confirm dialog
        btnClearHistory.setOnClickListener(v -> {
            try { if (mainActivity != null && mainActivity.soundManager != null) mainActivity.soundManager.playSFX("sfx_btn_click"); } catch (Exception ignored) {}
            GameDialogHelper.showConfirmDialog(requireContext(), "Clear All Data",
                    "Delete all local match records AND reset all achievements?",
                    "DELETE ALL", "CANCEL",
                    () -> {
                        SharedPreferences prefs = requireActivity()
                                .getSharedPreferences(PREFS_NAME, 0);
                        prefs.edit().remove(HISTORY_KEY).apply();
                        AchievementManager.getInstance().resetAll(requireContext());
                        Toast.makeText(requireContext(),
                                "History & Achievements cleared", Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "✓ Local history & achievements cleared");
                        loadAndDisplayHistory();
                        loadAchievements();
                    },
                    () -> {
                        // Cancelled — no-op
                    }
            );
        });
    }

    // =====================================================================
    //  TAB 0 — LOCAL HISTORY
    // =====================================================================

    private void loadAndDisplayHistory() {
        SharedPreferences prefs = requireActivity().getSharedPreferences(PREFS_NAME, 0);
        String historyJson = prefs.getString(HISTORY_KEY, null);

        layoutHistory.removeAllViews();

        if (historyJson == null || historyJson.isEmpty()) {
            tvHistorySubtitle.setText("Win rate: 0% | Total: 0");
            addEmptyMessage(layoutHistory, "No records yet!\nStart a new adventure.");
            return;
        }

        Type type = new TypeToken<List<HistoryRecord>>(){}.getType();
        List<HistoryRecord> historyList;
        try {
            historyList = new Gson().fromJson(historyJson, type);
        } catch (Exception e) {
            tvHistorySubtitle.setText("Win rate: —% | Total: —");
            addEmptyMessage(layoutHistory, "Error reading history data.");
            Log.e(TAG, "Error parsing history JSON: " + e.getMessage());
            return;
        }

        if (historyList == null || historyList.isEmpty()) {
            tvHistorySubtitle.setText("Win rate: 0% | Total: 0");
            addEmptyMessage(layoutHistory, "No records yet!\nStart a new adventure.");
            return;
        }

        // Ensure non-null display fields
        for (HistoryRecord r : historyList) {
            if (r == null) continue;
            if (r.characterName == null || r.characterName.isEmpty()) r.characterName = "Unknown";
            if (r.playerName == null || r.playerName.isEmpty()) r.playerName = "Unknown";
            if (r.bossName == null || r.bossName.isEmpty()) r.bossName = "—";
        }

        // Sort by totalScore (highest first)
        historyList.sort((a, b) -> Integer.compare(b.totalScore, a.totalScore));

        // Win rate
        int totalGames = historyList.size();
        int wins = 0;
        for (HistoryRecord r : historyList) {
            if (r.isWin) wins++;
        }
        int winRate = (totalGames > 0) ? Math.round((float) wins / totalGames * 100) : 0;

        // Achievement count
        AchievementManager am = AchievementManager.getInstance();
        int unlockedAchievements = am.getUnlockedCount(requireContext());
        int totalAchievements = am.getAllAchievements(requireContext()).size();

        String subtitleText = "Win rate: " + winRate + "% | Total: " + totalGames +
                              " | 🏆 " + unlockedAchievements + "/" + totalAchievements + " Achievements";
        tvHistorySubtitle.setText(subtitleText);

        Log.d(TAG, "Loaded " + totalGames + " records (Win rate: " + winRate + "%)");

        // Build table
        TableLayout table = new TableLayout(requireContext());
        table.setStretchAllColumns(true);
        table.setPadding(8, 8, 8, 16);

        // Header — same columns as leaderboard
        TableRow headerRow = new TableRow(requireContext());
        headerRow.setPadding(0, 8, 0, 8);
        int gold = Color.parseColor("#FFD700");
        addCell(headerRow, "#",      gold, true);
        addCell(headerRow, "PLAYER", gold, true);
        addCell(headerRow, "CHAR",   gold, true);
        addCell(headerRow, "BOSS",   gold, true);
        addCell(headerRow, "LVL",    gold, true);
        addCell(headerRow, "RESULT", gold, true);
        addCell(headerRow, "SCORE",  gold, true);
        addCell(headerRow, "DATE",   gold, true);
        table.addView(headerRow);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        for (int i = 0; i < historyList.size(); i++) {
            HistoryRecord r = historyList.get(i);

            String dateStr = sdf.format(new Date(r.timestamp));
            int textColor = (i < 3) ? Color.parseColor("#FFD700") : Color.parseColor("#DDDDDD");

            String rank;
            if (i == 0) rank = "🥇";
            else if (i == 1) rank = "🥈";
            else if (i == 2) rank = "🥉";
            else rank = String.valueOf(i + 1);

            TableRow row = new TableRow(requireContext());
            row.setPadding(0, 4, 0, 4);
            addCell(row, rank, textColor, false);
            addCell(row, r.playerName, textColor, false);
            addCell(row, r.characterName, textColor, false);
            addCell(row, r.bossName, textColor, false);
            addCell(row, String.valueOf(r.dungeonLevel), textColor, false);
            addCell(row, r.isWin ? "⭐ WIN" : "💀 LOSE",
                    r.isWin ? Color.parseColor("#4CAF50") : Color.parseColor("#FF5555"), false);
            addCell(row, String.valueOf(r.totalScore), textColor, true);
            addCell(row, dateStr, Color.parseColor("#AAAAAA"), false);

            table.addView(row);
        }

        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.addView(table);
        layoutHistory.addView(scrollView);
    }


    // =====================================================================
    //  TAB 2 — ACHIEVEMENT
    // =====================================================================

    private void loadAchievements() {
        AchievementManager am = AchievementManager.getInstance();
        List<AchievementManager.AchievementItem> items = am.getAllAchievements(requireContext());


        AchievementAdapter adapter = new AchievementAdapter(items);
        rvAchievements.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvAchievements.setAdapter(adapter);
    }

    // =====================================================================
    //  TAB 1 — FIREBASE LEADERBOARD (tương tự GameOverFragment)
    // =====================================================================

    private void loadLeaderboard() {
        FirebaseManager fm = FirebaseManager.getInstance();
        fm.getLeaderboard(20, new FirebaseManager.LeaderboardCallback() {
            @Override
            public void onSuccess(List<Map<String, Object>> entries) {
                if (!isAdded()) return;
                displayLeaderboard(entries);
            }

            @Override
            public void onFailure(String errorMessage) {
                if (!isAdded()) return;
                Log.e(TAG, "Leaderboard load failed: " + errorMessage);
                layoutLeaderboard.removeAllViews();
                addEmptyMessage(layoutLeaderboard, "Không thể tải bảng xếp hạng.\n" + errorMessage);
            }
        });
    }

    private void displayLeaderboard(List<Map<String, Object>> entries) {
        layoutLeaderboard.removeAllViews();

        if (entries.isEmpty()) {
            addEmptyMessage(layoutLeaderboard,
                    "Chưa có dữ liệu bảng xếp hạng.\nHãy chơi và hoàn thành một trò chơi để xuất hiện ở đây!");
            return;
        }

        TableLayout table = new TableLayout(requireContext());
        table.setStretchAllColumns(true);
        table.setPadding(8, 8, 8, 16);

        // Header
        TableRow headerRow = new TableRow(requireContext());
        headerRow.setPadding(0, 8, 0, 8);
        int gold = Color.parseColor("#FFD700");
        addCell(headerRow, "#",      gold, true);
        addCell(headerRow, "PLAYER", gold, true);
        // New column: Character name (shown immediately after PLAYER)
        addCell(headerRow, "CHAR",   gold, true);
        addCell(headerRow, "BOSS",   gold, true);
        addCell(headerRow, "LVL",    gold, true);
        addCell(headerRow, "RESULT", gold, true);
        addCell(headerRow, "SCORE",  gold, true);
        addCell(headerRow, "DATE",   gold, true);
        table.addView(headerRow);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        for (int i = 0; i < entries.size(); i++) {
            Map<String, Object> entry = entries.get(i);

            String displayName = entry.containsKey("displayName")
                    ? String.valueOf(entry.get("displayName")) : "???";
            String characterName = entry.containsKey("characterName") && entry.get("characterName") != null
                    ? String.valueOf(entry.get("characterName")) : "—";
            String bossName = entry.containsKey("bossName") && entry.get("bossName") != null
                    ? String.valueOf(entry.get("bossName")) : "—";
            int level = entry.containsKey("dungeonLevel")
                    ? ((Number) entry.get("dungeonLevel")).intValue() : 0;
            int score = entry.containsKey("totalScore")
                    ? ((Number) entry.get("totalScore")).intValue() : 0;
            boolean win = entry.containsKey("isWin")
                    && Boolean.TRUE.equals(entry.get("isWin"));

            String dateStr = "—";
            if (entry.containsKey("timestamp") && entry.get("timestamp") != null) {
                Object ts = entry.get("timestamp");
                if (ts instanceof com.google.firebase.Timestamp) {
                    dateStr = sdf.format(((com.google.firebase.Timestamp) ts).toDate());
                } else if (ts instanceof Number) {
                    dateStr = sdf.format(new Date(((Number) ts).longValue()));
                }
            }

            int textColor = (i < 3) ? Color.parseColor("#FFD700") : Color.parseColor("#DDDDDD");

            String rank;
            if (i == 0) rank = "🥇";
            else if (i == 1) rank = "🥈";
            else if (i == 2) rank = "🥉";
            else rank = String.valueOf(i + 1);

            TableRow row = new TableRow(requireContext());
            row.setPadding(0, 4, 0, 4);
            addCell(row, rank, textColor, false);
            addCell(row, displayName, textColor, false);
            addCell(row, characterName, textColor, false);
            addCell(row, bossName, textColor, false);
            addCell(row, String.valueOf(level), textColor, false);
            addCell(row, win ? "⭐ WIN" : "💀 LOSE",
                    win ? Color.parseColor("#4CAF50") : Color.parseColor("#FF5555"), false);
            addCell(row, String.valueOf(score), textColor, true);
            addCell(row, dateStr, Color.parseColor("#AAAAAA"), false);
            table.addView(row);
        }

        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.addView(table);
        layoutLeaderboard.addView(scrollView);
    }

    // =====================================================================
    //  HELPER
    // =====================================================================

    private void addCell(TableRow row, String text, int color, boolean bold) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(10);
        tv.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setPadding(2, 2, 2, 2);
        tv.setGravity(Gravity.CENTER);
        row.addView(tv);
    }

    private void addEmptyMessage(LinearLayout container, String message) {
        TextView tv = new TextView(requireContext());
        tv.setText(message);
        tv.setTextColor(Color.parseColor("#BBBBBB"));
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(16, 64, 16, 16);
        container.addView(tv);
    }
}
