package com.example.ironhelmmobile;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

import com.google.android.material.tabs.TabLayout;

/**
 * GameOverFragment - Màn hình kết thúc game (Thắng hoặc Thua)
 * Hiển thị bảng tính điểm Retirement Fund, xếp hạng nghỉ hưu,
 * và tab Bảng Xếp Hạng (placeholder cho Database tương lai).
 */
public class GameOverFragment extends Fragment {

    private static final String TAG = "GAME_OVER";
    private static final String ARG_IS_WIN = "arg_is_win";

    private boolean isWin;

    // UI Elements
    private TextView tvGameOverTitle;
    private TabLayout tabLayoutGameOver;
    private ScrollView layoutResult;
    private LinearLayout layoutScoreboard;
    private TableLayout tableScore;
    private TextView tvTotalScore;
    private Button btnBackToMenu;

    public GameOverFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    /**
     * Factory method tạo GameOverFragment với tham số isWin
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

        // ============ 1. Ánh xạ UI ============
        tvGameOverTitle = view.findViewById(R.id.tvGameOverTitle);
        tabLayoutGameOver = view.findViewById(R.id.tabLayoutGameOver);
        layoutResult = view.findViewById(R.id.layoutResult);
        layoutScoreboard = view.findViewById(R.id.layoutScoreboard);
        tableScore = view.findViewById(R.id.tableScore);
        tvTotalScore = view.findViewById(R.id.tvTotalScore);
        btnBackToMenu = view.findViewById(R.id.btnBackToMenu);

        // ============ 2. Tính điểm trước khi lưu ============
        MainActivity mainActivity = (MainActivity) getActivity();
        int totalScore = 0;
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            totalScore = calculateTotalScore(mainActivity, mainActivity.currentPlayer);
        }

        // ============ 3. Lưu kỷ lục + Phát BGM ============
        if (mainActivity != null) {
            mainActivity.saveHistoryRecord(isWin, totalScore);
            Log.d(TAG, "✓ Đã lưu kỷ lục: " + (isWin ? "THẮNG" : "THUA"));

            // ── Check Win Achievements ──
            if (mainActivity.currentPlayer != null) {
                AchievementManager.getInstance().checkWinAchievements(
                        mainActivity, mainActivity.currentPlayer, isWin);
                AchievementManager.getInstance().checkScoreAchievement(
                        mainActivity, totalScore);
            }

            // ── Lưu kết quả lên Firebase (nếu đã đăng nhập) ──
            saveResultToFirebase(mainActivity);

            // Tắt hết BGM cũ (env + combat) rồi phát nhạc Game Over
            if (mainActivity.soundManager != null) {
                mainActivity.soundManager.playGameOverBGM();
            }
        }

        // ============ 4. Tiêu đề ============
        setupTitle();

        // ============ 5. Hiển thị bảng điểm ============
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            calculateAndDisplayScore(mainActivity, mainActivity.currentPlayer);
        } else {
            tvTotalScore.setText("TOTAL SCORE: N/A");
        }

        // ============ 6. TabLayout Listener ============
        setupTabListener();

        // ============ 7. Nút Về Menu ============
        btnBackToMenu.setOnClickListener(v -> {
            // Tắt BGM game over trước khi về menu
            MainActivity ma = (MainActivity) getActivity();
            if (ma != null && ma.soundManager != null) {
                ma.soundManager.stopBGM();
            }

            // Clear toàn bộ backstack rồi về MenuFragment
            getParentFragmentManager().popBackStack(null,
                    androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MenuFragment())
                    .commit();
        });
    }

    // =====================================================================
    //  TIÊU ĐỀ
    // =====================================================================

    private void setupTitle() {
        if (isWin) {
            tvGameOverTitle.setText("VICTORY!");
            tvGameOverTitle.setTextColor(Color.parseColor("#FFD700"));
        } else {
            tvGameOverTitle.setText("DEFEAT");
            tvGameOverTitle.setTextColor(Color.parseColor("#FF5555"));
        }
    }

    // =====================================================================
    //  TAB LAYOUT
    // =====================================================================

    private void setupTabListener() {
        tabLayoutGameOver.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    layoutResult.setVisibility(View.VISIBLE);
                    layoutScoreboard.setVisibility(View.GONE);
                } else {
                    layoutResult.setVisibility(View.GONE);
                    layoutScoreboard.setVisibility(View.VISIBLE);
                    // Tải bảng xếp hạng từ Firebase khi chuyển sang tab Leaderboard
                    loadLeaderboard();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    // =====================================================================
    //  TÍNH ĐIỂM & HIỂN THỊ (Retirement Fund)
    // =====================================================================

    private void calculateAndDisplayScore(MainActivity mainActivity, Player player) {
        // ── Tính từng chỉ số ──
        int hp = player.getCurrentHp();
        int hpScore = hp * 1;                          // 1 điểm / HP

        int energy = player.getEnergy();
        int energyScore = energy * 1;                  // 1 điểm / Energy

        int poison = player.getPoison();
        int poisonScore = poison * -2;                 // -2 điểm / Poison

        int gold = player.getGold();
        int goldScore = gold * 1;                      // 1 điểm / Gold

        int skillCount = countSkills(player);
        int skillScore = skillCount * 5;               // 5 điểm / skill

        int itemValue = calculateInventoryValue(player);
        int itemScore = itemValue;                     // 1 điểm / giá trị

        int dungeonLevel = player.dungeonLevel;
        int dungeonScore = dungeonLevel * 5;           // 5 điểm / level

        int morality = player.getMorality();
        int moralityScore = morality * 3;              // 3 điểm / morality (có thể âm)

        // 15 điểm nếu dùng environment system
        boolean usedEnvironment = mainActivity.useEnvironmentSystem;
        int environmentScore = usedEnvironment ? 15 : 0;

        // 15 điểm nếu thắng
        int winScore = isWin ? 15 : 0;

        // 10 điểm / độ khó boss (rewardType)
        int bossRewardType = getBossRewardType(mainActivity);
        int bossScore = bossRewardType * 10;

        int totalScore = hpScore + energyScore + poisonScore + goldScore + skillScore
                + itemScore + dungeonScore + moralityScore + environmentScore + winScore + bossScore;

        // ── Xây dựng bảng TableLayout ──
        tableScore.removeAllViews();

        // Header row (visible immediately)
        addTableRow("STAT", "AMOUNT", "SCORE", true);

        // Separator
        addSeparatorRow();

        // Data rows — tạo ra nhưng ẩn (alpha = 0)
        java.util.List<TableRow> dataRows = new java.util.ArrayList<>();
        dataRows.add(addTableRowHidden("❤️ HP", hp + " × 1", String.valueOf(hpScore)));
        dataRows.add(addTableRowHidden("⚡ Energy", energy + " × 1", String.valueOf(energyScore)));
        dataRows.add(addTableRowHidden("☠️ Poison", poison + " × -2", String.valueOf(poisonScore)));
        dataRows.add(addTableRowHidden("💰 Gold", gold + " × 1", String.valueOf(goldScore)));
        dataRows.add(addTableRowHidden("🎯 Skills", skillCount + " × 5", String.valueOf(skillScore)));
        dataRows.add(addTableRowHidden("🎒 Item Value", String.valueOf(itemValue), String.valueOf(itemScore)));
        dataRows.add(addTableRowHidden("🏰 Dungeon Level", dungeonLevel + " × 5", String.valueOf(dungeonScore)));
        dataRows.add(addTableRowHidden("⚖️ Morality", morality + " × 3",
                (moralityScore >= 0 ? "+" : "") + moralityScore));
        dataRows.add(addTableRowHidden("🌿 Environment", usedEnvironment ? "Yes" : "No", String.valueOf(environmentScore)));
        dataRows.add(addTableRowHidden("🏆 Victory", isWin ? "Win" : "Lose", String.valueOf(winScore)));
        dataRows.add(addTableRowHidden("👹 Boss Difficulty", bossRewardType + " × 10", String.valueOf(bossScore)));

        // ── Total Score — ẩn trước ──
        tvTotalScore.setAlpha(0f);
        tvTotalScore.setText("TOTAL SCORE: 0");

        // ── Animate: Fade-in từng row, sau đó đếm điểm ──
        animateScoreReveal(dataRows, totalScore);

        Log.d(TAG, "📊 Retirement Fund: " + totalScore);
    }

    /**
     * Thêm 1 hàng dữ liệu ẩn (alpha=0) vào tableScore, trả về TableRow để animate sau.
     */
    private TableRow addTableRowHidden(String col1, String col2, String col3) {
        TableRow row = new TableRow(requireContext());
        row.setPadding(0, 3, 0, 3);
        row.setAlpha(0f); // Ẩn mặc định

        int textColor = Color.parseColor("#DDDDDD");
        int textSize = 12;

        TextView tv1 = new TextView(requireContext());
        tv1.setText(col1);
        tv1.setTextColor(textColor);
        tv1.setTextSize(textSize);
        tv1.setPadding(0, 0, 16, 0);
        row.addView(tv1);

        TextView tv2 = new TextView(requireContext());
        tv2.setText(col2);
        tv2.setTextColor(textColor);
        tv2.setTextSize(textSize);
        tv2.setGravity(Gravity.CENTER);
        tv2.setPadding(16, 0, 16, 0);
        row.addView(tv2);

        TextView tv3 = new TextView(requireContext());
        tv3.setText(col3);
        tv3.setTextColor(Color.parseColor("#FFD700"));
        tv3.setTextSize(textSize);
        tv3.setTypeface(null, Typeface.BOLD);
        tv3.setGravity(Gravity.END);
        row.addView(tv3);

        tableScore.addView(row);
        return row;
    }

    /**
     * Hiệu ứng tính điểm Game Over:
     * 1. Fade-in từng hàng lần lượt (400ms delay giữa các hàng)
     * 2. Sau hàng cuối → fade-in tvTotalScore + đếm số từ 0 → finalScore (1500ms)
     */
    private void animateScoreReveal(java.util.List<TableRow> rows, int finalScore) {
        Handler handler = new Handler(Looper.getMainLooper());
        int delayPerRow = 400;

        for (int i = 0; i < rows.size(); i++) {
            final TableRow row = rows.get(i);
            final boolean isLast = (i == rows.size() - 1);
            handler.postDelayed(() -> {
                if (!isAdded()) return;
                row.animate()
                        .alpha(1f)
                        .setDuration(300)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();

                // SFX score tick phát ở hàng cuối
                if (isLast) {
                    try {
                        MainActivity ma = (MainActivity) getActivity();
                        if (ma != null && ma.soundManager != null) {
                            ma.soundManager.playSFX("sfx_score_tick");
                        }
                    } catch (Exception ignored) {}
                }

            }, (long) delayPerRow * i);
        }

        // Sau hàng cuối cùng → animate Total Score
        long totalDelay = (long) delayPerRow * rows.size() + 300;
        handler.postDelayed(() -> {
            if (!isAdded()) return;
            // Fade-in Total Score text
            tvTotalScore.animate()
                    .alpha(1f)
                    .setDuration(300)
                    .start();


            // Đếm số từ 0 → finalScore
            ValueAnimator countUp = ValueAnimator.ofInt(0, finalScore);
            countUp.setDuration(1500);
            countUp.setInterpolator(new android.view.animation.DecelerateInterpolator());
            countUp.addUpdateListener(anim -> {
                if (!isAdded()) return;
                int value = (int) anim.getAnimatedValue();
                tvTotalScore.setText("TOTAL SCORE: " + value);
            });
            countUp.start();
        }, totalDelay);
    }

    /**
     * Lấy rewardType của boss đã chọn.
     */
    private int getBossRewardType(MainActivity mainActivity) {
        String bossId = mainActivity.selectedBossId;
        if (bossId == null) return 0;
        for (GameDataModels.BossData boss : mainActivity.bossDiscardDeck) {
            if (bossId.equals(boss.id)) return boss.rewardType;
        }
        for (GameDataModels.BossData boss : mainActivity.bossDrawDeck) {
            if (bossId.equals(boss.id)) return boss.rewardType;
        }
        return 0;
    }

    // =====================================================================
    //  HELPER: Tính giá trị Inventory
    // =====================================================================

    /**
     * Tính tổng giá trị vật phẩm trong inventory.
     * Duyệt list: nếu có price thì cộng price, không thì mỗi item = 2 điểm.
     */
    private int calculateInventoryValue(Player player) {
        int total = 0;
        for (GameDataModels.Card card : player.getInventory()) {
            if (card instanceof GameDataModels.LootData) {
                int price = ((GameDataModels.LootData) card).price;
                total += (price > 0) ? price : 2;
            } else if (card instanceof GameDataModels.PotionData) {
                int price = ((GameDataModels.PotionData) card).price;
                total += (price > 0) ? price : 2;
            } else {
                total += 2; // Fallback
            }
        }
        return total;
    }

    /**
     * Đếm số skill trong inventory.
     */
    private int countSkills(Player player) {
        int count = 0;
        for (GameDataModels.Card card : player.getInventory()) {
            if (card instanceof GameDataModels.SkillData) count++;
        }
        return count;
    }

    // =====================================================================
    //  HELPER: Xếp hạng Retirement Rank
    // =====================================================================



    // =====================================================================
    //  HELPER: Thêm hàng vào TableLayout
    // =====================================================================

    /**
     * Thêm 1 TableRow gồm 3 cột (Chỉ số | Số lượng | Điểm) vào tableScore.
     *
     * @param isHeader true để in đậm + màu vàng (dòng header)
     */
    private void addTableRow(String col1, String col2, String col3, boolean isHeader) {
        TableRow row = new TableRow(requireContext());
        row.setPadding(0, 6, 0, 6);

        int textColor = isHeader ? Color.parseColor("#FFD700") : Color.parseColor("#DDDDDD");
        int textStyle = isHeader ? Typeface.BOLD : Typeface.NORMAL;
        int textSize = isHeader ? 13 : 12;

        // Cột 1 — Tên chỉ số (stretch)
        TextView tv1 = new TextView(requireContext());
        tv1.setText(col1);
        tv1.setTextColor(textColor);
        tv1.setTextSize(textSize);
        tv1.setTypeface(null, textStyle);
        tv1.setPadding(0, 0, 16, 0);
        row.addView(tv1);

        // Cột 2 — Số lượng (căn giữa)
        TextView tv2 = new TextView(requireContext());
        tv2.setText(col2);
        tv2.setTextColor(textColor);
        tv2.setTextSize(textSize);
        tv2.setTypeface(null, textStyle);
        tv2.setGravity(Gravity.CENTER);
        tv2.setPadding(16, 0, 16, 0);
        row.addView(tv2);

        // Cột 3 — Điểm (căn phải)
        TextView tv3 = new TextView(requireContext());
        tv3.setText(col3);
        tv3.setTextColor(textColor);
        tv3.setTextSize(textSize);
        tv3.setTypeface(null, textStyle);
        tv3.setGravity(Gravity.END);
        row.addView(tv3);

        tableScore.addView(row);
    }

    /**
     * Thêm dòng kẻ phân cách mỏng vào tableScore.
     */
    private void addSeparatorRow() {
        TableRow row = new TableRow(requireContext());
        View line = new View(requireContext());
        line.setBackgroundColor(Color.parseColor("#444444"));
        TableRow.LayoutParams params = new TableRow.LayoutParams(
                TableRow.LayoutParams.MATCH_PARENT, 1);
        params.span = 3;
        line.setLayoutParams(params);
        row.addView(line);
        tableScore.addView(row);
    }

    // =====================================================================
    //  FIREBASE — Lưu kết quả lên Cloud
    // =====================================================================

    /**
     * Lưu kết quả ván chơi lên Firebase Firestore.
     * Chỉ gọi nếu người chơi đã đăng nhập (email hoặc anonymous).
     */
    private void saveResultToFirebase(MainActivity mainActivity) {
        FirebaseManager fm = FirebaseManager.getInstance();
        if (!fm.isLoggedIn()) {
            Log.d(TAG, "⚠ Not logged in — skipping Firebase save");
            return;
        }

        Player player = mainActivity.currentPlayer;
        if (player == null) return;

        int totalScore = calculateTotalScore(mainActivity, player);
        int enemyDefeated = mainActivity.monsterDiscardDeck.size();

        // Get player display name from SharedPreferences
        String playerName = LoginDialogFragment.getPlayerName(requireContext());

        // Get boss name from boss decks (use actual name, not ID)
        String bossName = null;
        String bossId = mainActivity.selectedBossId;
        if (bossId != null) {
            // Search in discard deck first (boss was defeated), then draw deck
            for (GameDataModels.BossData boss : mainActivity.bossDiscardDeck) {
                if (bossId.equals(boss.id)) { bossName = boss.name; break; }
            }
            if (bossName == null) {
                for (GameDataModels.BossData boss : mainActivity.bossDrawDeck) {
                    if (bossId.equals(boss.id)) { bossName = boss.name; break; }
                }
            }
            if (bossName == null) bossName = bossId; // Fallback to ID
        }

        fm.saveGameResult(player, isWin, totalScore, enemyDefeated,
                playerName, bossName,
                new FirebaseManager.SaveCallback() {
                    @Override
                    public void onSuccess() {
                        if (!isAdded()) return;
                        Log.d(TAG, "✓ Game result saved to Firebase (Score: " + totalScore + ")");

                        // Tải lại leaderboard nếu tab đang mở
                        loadLeaderboard();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        if (!isAdded()) return;
                        Log.e(TAG, "✗ Firebase save failed: " + errorMessage);
                        Toast.makeText(getContext(),
                                "Cloud save failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Tính tổng điểm (tái sử dụng công thức tính điểm).
     */
    private int calculateTotalScore(MainActivity mainActivity, Player player) {
        int hpScore = player.getCurrentHp() * 1;
        int energyScore = player.getEnergy() * 1;
        int poisonScore = player.getPoison() * -2;
        int goldScore = player.getGold() * 1;
        int skillScore = countSkills(player) * 5;
        int itemScore = calculateInventoryValue(player);
        int dungeonScore = player.dungeonLevel * 5;
        int moralityScore = player.getMorality() * 3;
        int environmentScore = mainActivity.useEnvironmentSystem ? 15 : 0;
        int winScore = isWin ? 15 : 0;
        int bossScore = getBossRewardType(mainActivity) * 10;

        return hpScore + energyScore + poisonScore + goldScore + skillScore
                + itemScore + dungeonScore + moralityScore + environmentScore + winScore + bossScore;
    }

    // =====================================================================
    //  LEADERBOARD — Tải & hiển thị bảng xếp hạng từ Firebase
    // =====================================================================

    /**
     * Tải Top 20 người chơi từ Firestore leaderboard collection.
     * Hiển thị vào layoutScoreboard dưới dạng bảng.
     */
    private void loadLeaderboard() {
        FirebaseManager fm = FirebaseManager.getInstance();
        fm.getLeaderboard(20, new FirebaseManager.LeaderboardCallback() {
            @Override
            public void onSuccess(java.util.List<java.util.Map<String, Object>> entries) {
                if (!isAdded()) return;
                displayLeaderboard(entries);
            }

            @Override
            public void onFailure(String errorMessage) {
                if (!isAdded()) return;
                Log.e(TAG, "Leaderboard load failed: " + errorMessage);
            }
        });
    }

    /**
     * Render bảng xếp hạng vào layoutScoreboard.
     */
    private void displayLeaderboard(java.util.List<java.util.Map<String, Object>> entries) {
        layoutScoreboard.removeAllViews();

        if (entries.isEmpty()) {
            TextView tvEmpty = new TextView(requireContext());
            tvEmpty.setText("No leaderboard data yet.\nPlay and finish a game to appear here!");
            tvEmpty.setTextColor(Color.parseColor("#666666"));
            tvEmpty.setTextSize(14);
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(16, 32, 16, 16);
            layoutScoreboard.addView(tvEmpty);
            return;
        }

        // Header
        TableLayout leaderTable = new TableLayout(requireContext());
        leaderTable.setStretchAllColumns(true);
        leaderTable.setPadding(8, 8, 8, 16);

        // Header row
        TableRow headerRow = new TableRow(requireContext());
        headerRow.setPadding(0, 8, 0, 8);
        addLeaderCell(headerRow, "#", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "PLAYER", Color.parseColor("#FFD700"), true);
        // New column: Character name (hiển thị ngay sau PLAYER)
        addLeaderCell(headerRow, "CHAR", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "BOSS", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "LVL", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "RESULT", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "SCORE", Color.parseColor("#FFD700"), true);
        addLeaderCell(headerRow, "DATE", Color.parseColor("#FFD700"), true);
        leaderTable.addView(headerRow);

        // Date formatter
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault());

        // Data rows
        for (int i = 0; i < entries.size(); i++) {
            java.util.Map<String, Object> entry = entries.get(i);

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

            // Parse timestamp → dd/MM/yyyy
            String dateStr = "—";
            if (entry.containsKey("timestamp") && entry.get("timestamp") != null) {
                Object ts = entry.get("timestamp");
                if (ts instanceof com.google.firebase.Timestamp) {
                    dateStr = sdf.format(((com.google.firebase.Timestamp) ts).toDate());
                } else if (ts instanceof Number) {
                    dateStr = sdf.format(new java.util.Date(((Number) ts).longValue()));
                }
            }

            int textColor = (i < 3) ? Color.parseColor("#FFD700") : Color.parseColor("#CCCCCC");

            String rankEmoji;
            if (i == 0) rankEmoji = "🥇";
            else if (i == 1) rankEmoji = "🥈";
            else if (i == 2) rankEmoji = "🥉";
            else rankEmoji = String.valueOf(i + 1);

            TableRow dataRow = new TableRow(requireContext());
            dataRow.setPadding(0, 4, 0, 4);
            addLeaderCell(dataRow, rankEmoji, textColor, false);
            addLeaderCell(dataRow, displayName, textColor, false);
            // Character name shown immediately after player
            addLeaderCell(dataRow, characterName, textColor, false);
            addLeaderCell(dataRow, bossName, textColor, false);
            addLeaderCell(dataRow, String.valueOf(level), textColor, false);
            addLeaderCell(dataRow, win ? "⭐ WIN" : "💀 LOSE",
                    win ? Color.parseColor("#4CAF50") : Color.parseColor("#FF5555"), false);
            addLeaderCell(dataRow, String.valueOf(score), textColor, true);
            addLeaderCell(dataRow, dateStr, Color.parseColor("#999999"), false);
            leaderTable.addView(dataRow);
        }

        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.addView(leaderTable);
        layoutScoreboard.addView(scrollView);
    }

    private void addLeaderCell(TableRow row, String text, int color, boolean bold) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(10);
        tv.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setPadding(2, 2, 2, 2);
        tv.setGravity(Gravity.CENTER);
        row.addView(tv);
    }
}
