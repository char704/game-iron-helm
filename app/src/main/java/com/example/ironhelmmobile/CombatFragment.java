package com.example.ironhelmmobile;

import android.animation.ObjectAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Collections;
import java.util.Random;

/**
 * CombatFragment - Màn hình chiến đấu (Skirmish / Ambush)
 * Đã tích hợp Xúc xắc 3D, SlashView, Damage Text và DeathCrossView
 */
public class CombatFragment extends Fragment {

    private static final String TAG = "COMBAT";
    private static final String ARG_DOOR_TYPE = "arg_door_type";
    private static final String ARG_IS_REVEALED = "arg_is_revealed";

    // ============ Biến lưu trạng thái Xúc xắc ============
    private Runnable currentOnCompleteCallback;
    private int[] currentResultArray;

    // ============ Biến trạng thái Combat ============
    private Player player;
    private GameDataModels.MonsterData currentMonster;
    private int monsterMaxHp;
    private int monsterCurrentHp;
    private String doorType;
    private boolean isRevealed;

    private Random random = new Random();
    private Handler handler = new Handler(Looper.getMainLooper());
    private boolean isCombatEnded = false;
    private boolean is3DReady = false;

    // ============ UI Elements - Player ============
    private ImageView imgPlayer;
    private ProgressBar pbPlayerHp;
    private TextView tvPlayerName;
    private TextView tvPlayerHp;
    private TextView tvPlayerEnergy;
    private TextView tvPlayerPoison;
    private SlashView slashPlayer;
    private DeathCrossView deathCrossPlayer; // Hiệu ứng chữ X

    // ============ UI Elements - Monster ============
    private ImageView imgMonster;
    private ProgressBar pbMonsterHp;
    private TextView tvMonsterName;
    private TextView tvMonsterHp;
    private TextView tvMonsterDamage;
    private TextView tvMonsterWeakness;
    private SlashView slashMonster;
    private DeathCrossView deathCrossMonster; // Hiệu ứng chữ X

    // ============ UI Elements - Center ============
    private TextView tvCombatTitle;
    private TextView tvCombatLog;
    private ScrollView scrollCombatLog;
    private WebView webViewDice;

    // ============ UI Elements - Action Buttons ============
    private Button btnEnergy0;
    private Button btnEnergy1;
    private Button btnEnergy2;
    private Button btnEnergy3;

    // ============ StringBuilder cho Combat Log ============
    private StringBuilder combatLogBuilder = new StringBuilder();

    public CombatFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    public static CombatFragment newInstance(String doorType, boolean isRevealed) {
        CombatFragment fragment = new CombatFragment();
        Bundle args = new Bundle();
        args.putString(ARG_DOOR_TYPE, doorType);
        args.putBoolean(ARG_IS_REVEALED, isRevealed);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            doorType = getArguments().getString(ARG_DOOR_TYPE, "skirmish");
            isRevealed = getArguments().getBoolean(ARG_IS_REVEALED, false);
        } else {
            doorType = "skirmish";
            isRevealed = false;
        }
        Log.d(TAG, "CombatFragment - doorType: " + doorType + ", isRevealed: " + isRevealed);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_combat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initializeUI(view);

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc Player null!");
            return;
        }
        player = mainActivity.currentPlayer;

        drawMonsterFromDeck(mainActivity);

        if (currentMonster == null) {
            Log.e(TAG, "Lỗi: Không thể bốc quái vật!");
            appendLog("❌ Lỗi: Không có quái vật để chiến đấu!");
            return;
        }

        displayPlayerInfo(mainActivity);
        displayMonsterInfo();
        initCombatStats();
    }

    private void initializeUI(View view) {
        // Player
        tvPlayerName = view.findViewById(R.id.tvPlayerName);
        imgPlayer = view.findViewById(R.id.imgPlayer);
        pbPlayerHp = view.findViewById(R.id.pbPlayerHp);
        tvPlayerHp = view.findViewById(R.id.tvPlayerHp);
        tvPlayerEnergy = view.findViewById(R.id.tvPlayerEnergy);
        tvPlayerPoison = view.findViewById(R.id.tvPlayerPoison);
        slashPlayer = view.findViewById(R.id.slashPlayer);
        deathCrossPlayer = view.findViewById(R.id.deathCrossPlayer); // Ánh xạ chữ X Player

        // Monster
        tvMonsterName = view.findViewById(R.id.tvMonsterName);
        imgMonster = view.findViewById(R.id.imgMonster);
        pbMonsterHp = view.findViewById(R.id.pbMonsterHp);
        tvMonsterHp = view.findViewById(R.id.tvMonsterHp);
        tvMonsterDamage = view.findViewById(R.id.tvMonsterDamage);
        tvMonsterWeakness = view.findViewById(R.id.tvMonsterWeakness);
        slashMonster = view.findViewById(R.id.slashMonster);
        deathCrossMonster = view.findViewById(R.id.deathCrossMonster); // Ánh xạ chữ X Monster

        // Center Logs
        tvCombatTitle = view.findViewById(R.id.tvCombatTitle);
        tvCombatLog = view.findViewById(R.id.tvCombatLog);
        scrollCombatLog = view.findViewById(R.id.scrollCombatLog);

        // Center WebView Xúc Xắc
        webViewDice = view.findViewById(R.id.webViewDice);
        if (webViewDice != null) {
            WebSettings settings = webViewDice.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setAllowFileAccess(true);
            settings.setAllowContentAccess(true);
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
            settings.setDomStorageEnabled(true);

            webViewDice.setBackgroundColor(0x00000000); // Nền trong suốt
            webViewDice.setLayerType(View.LAYER_TYPE_HARDWARE, null); // Chạy GPU cho 3D mượt

            // Gắn cầu nối Javascript
            webViewDice.addJavascriptInterface(new WebAppInterface(), "AndroidBridge");

            // Tải file HTML đồ họa 3D từ thư mục assets
            webViewDice.loadUrl("file:///android_asset/dice_3d.html");
        } else {
            Log.e(TAG, "LỖI CRITICAL: Không tìm thấy webViewDice trong layout. Hãy kiểm tra lại fragment_combat.xml!");
        }

        // Actions
        btnEnergy0 = view.findViewById(R.id.btnEnergy0);
        btnEnergy1 = view.findViewById(R.id.btnEnergy1);
        btnEnergy2 = view.findViewById(R.id.btnEnergy2);
        btnEnergy3 = view.findViewById(R.id.btnEnergy3);
    }

    // ====================================================================
    // CẦU NỐI JAVA - JAVASCRIPT
    // ====================================================================
    public class WebAppInterface {
        @JavascriptInterface
        public void onDiceRolled(int d1, int d2) {
            handler.post(() -> {
                processDiceResult(d1, d2);
            });
        }

        @JavascriptInterface
        public void onWebviewReady() {
            handler.post(() -> {
                is3DReady = true;
                Log.d(TAG, "Môi trường 3D đã sẵn sàng!");
            });
        }
    }

    // ====================================================================
    // LOGIC ĐỔ XÚC XẮC 3D
    // ====================================================================
    private void rollDice(Runnable onComplete, int[] result) {
        this.currentOnCompleteCallback = onComplete;
        this.currentResultArray = result;

        if (webViewDice != null && is3DReady) {
            webViewDice.evaluateJavascript("javascript:roll3DDice();", null);
            webViewDice.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        } else {
            appendLog("⏳ Đang tải mô phỏng xúc xắc...");
            handler.postDelayed(() -> {
                if (webViewDice != null && is3DReady) {
                    webViewDice.evaluateJavascript("javascript:roll3DDice();", null);
                    webViewDice.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                } else {
                    int d1 = random.nextInt(6) + 1;
                    int d2 = random.nextInt(6) + 1;
                    processDiceResult(d1, d2);
                }
            }, 500);
        }
    }

    private void processDiceResult(int d1, int d2) {
        if (isCombatEnded || !isAdded()) return;

        int baseDamage;
        if (d1 == d2) {
            baseDamage = 0; // MISS!
            appendLog("🎲 Xúc xắc: [" + d1 + "] [" + d2 + "] → TRƯỢT!");
        } else {
            baseDamage = Math.abs(d1 - d2);
            appendLog("🎲 Xúc xắc: [" + d1 + "] [" + d2 + "] → Base DMG: " + baseDamage);
        }

        if (currentResultArray != null) {
            currentResultArray[0] = baseDamage;
        }

        if (currentOnCompleteCallback != null) {
            currentOnCompleteCallback.run();
            currentOnCompleteCallback = null;
            currentResultArray = null;
        }
    }

    // ====================================================================
    // CÁC HÀM LOGIC GAME
    // ====================================================================

    private void drawMonsterFromDeck(MainActivity mainActivity) {
        if (mainActivity.monsterDrawDeck.size() < 1) {
            mainActivity.monsterDrawDeck.addAll(mainActivity.monsterDiscardDeck);
            mainActivity.monsterDiscardDeck.clear();
            Collections.shuffle(mainActivity.monsterDrawDeck);
        }

        if (!mainActivity.monsterDrawDeck.isEmpty()) {
            currentMonster = mainActivity.monsterDrawDeck.remove(0);
        } else {
            currentMonster = null;
        }
    }

    private void displayPlayerInfo(MainActivity mainActivity) {
        tvPlayerName.setText(player.getName());
        String playerImageName = null;
        if (mainActivity.masterData != null && mainActivity.masterData.characters != null) {
            for (GameDataModels.CharacterData c : mainActivity.masterData.characters) {
                if (c.id.equals(player.getCharacterId())) {
                    playerImageName = c.imageName;
                    break;
                }
            }
        }
        if (playerImageName != null) {
            // Logic tìm ảnh tự động cực chuẩn của bạn
            int resId = getResources().getIdentifier(playerImageName, "drawable", requireContext().getPackageName());
            if (resId != 0) imgPlayer.setImageResource(resId);
        }

        // ================================================================
        // THÊM VÀO ĐÂY: Hiệu ứng nhấp nhô hít thở cho nhân vật 2D
        // ================================================================
        android.animation.ObjectAnimator breatheY = android.animation.ObjectAnimator.ofFloat(imgPlayer, "scaleY", 1.0f, 1.03f, 1.0f);
        breatheY.setDuration(1500); // 1.5 giây cho 1 nhịp thở
        breatheY.setRepeatCount(android.animation.ObjectAnimator.INFINITE); // Lặp lại mãi mãi
        breatheY.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        breatheY.start();

        updatePlayerUI();
    }

    private void displayMonsterInfo() {
        tvMonsterName.setText(currentMonster.name);
        if (currentMonster.imageName != null) {
            int resId = getResources().getIdentifier(currentMonster.imageName, "drawable", requireContext().getPackageName());
            if (resId != 0) imgMonster.setImageResource(resId);
        }
        // THÊM ICON CHO CHỈ SỐ QUÁI
        tvMonsterDamage.setText("⚔️ DMG: " + currentMonster.baseDamage);
        tvMonsterWeakness.setText("🛡️ Weak: " + (currentMonster.weakness != null ? currentMonster.weakness : "None"));
    }

    private void updatePlayerUI() {
        pbPlayerHp.setMax(player.getMaxHp());
        pbPlayerHp.setProgress(player.getCurrentHp());
        // THÊM ICON CHO PLAYER
        tvPlayerHp.setText("❤️ " + player.getCurrentHp() + "/" + player.getMaxHp());
        tvPlayerEnergy.setText("⚡ " + player.getEnergy());
        tvPlayerPoison.setText("☠️ " + player.getPoison());
    }

    private void updateMonsterUI() {
        pbMonsterHp.setMax(monsterMaxHp);
        pbMonsterHp.setProgress(Math.max(0, monsterCurrentHp));
        // THÊM ICON MÁU CHO MONSTER
        tvMonsterHp.setText("❤️ " + Math.max(0, monsterCurrentHp) + "/" + monsterMaxHp);
    }

    private void initCombatStats() {
        monsterMaxHp = currentMonster.hp;
        boolean isPlayerTurnFirst = false;
        int initialBonusDamage = 0;
        int dungeonLevel = player.dungeonLevel;

        if ("ambush".equalsIgnoreCase(doorType)) {
            if (isRevealed) {
                monsterMaxHp += dungeonLevel;
                isPlayerTurnFirst = true;
                appendLog("🛡️ PHỤC KÍCH! Bạn phát hiện trước kẻ thù.");
            } else {
                monsterMaxHp += dungeonLevel + 4;
                isPlayerTurnFirst = false;
                initialBonusDamage = dungeonLevel;
                appendLog("💀 PHỤC KÍCH BẤT NGỜ! Bạn bị tấn công bất ngờ!");
            }
        } else {
            if (isRevealed) {
                monsterMaxHp += dungeonLevel + 2;
                isPlayerTurnFirst = false;
                appendLog("⚔️ CHẠM TRÁN! Bạn và kẻ thù đối mặt.");
            } else {
                monsterMaxHp += dungeonLevel + 4;
                isPlayerTurnFirst = false;
                appendLog("⚔️ CHẠM TRÁN BẤT NGỜ! Kẻ thù mạnh hơn bình thường.");
            }
        }

        monsterCurrentHp = monsterMaxHp;
        appendLog("──────────────────");
        appendLog("🐉 " + currentMonster.name + " xuất hiện! (HP:" + monsterCurrentHp + ")");
        appendLog("──────────────────");

        updateMonsterUI();
        final int finalBonusDamage = initialBonusDamage;

        if (isPlayerTurnFirst) {
            startPlayerTurn();
        } else {
            hideActionButtons();
            handler.postDelayed(() -> monsterTurn(finalBonusDamage), 1000);
        }
    }

    private void attackAnimation(View attacker, View defender, boolean isPlayerAttacking, Runnable onHit) {
        float translationDistance = isPlayerAttacking ? 100f : -100f;
        attacker.animate().translationX(translationDistance).setDuration(200)
                .withEndAction(() -> {
                    if (onHit != null) onHit.run();
                    attacker.animate().translationX(0f).setDuration(200).start();
                }).start();
    }

    private void monsterTurn(int bonusDamage) {
        if (isCombatEnded) return;
        hideActionButtons();
        appendLog("──────────────────");
        appendLog("👹 Lượt của " + currentMonster.name + "!");

        int[] result = new int[1];
        handler.postDelayed(() -> {
            if (isCombatEnded || !isAdded()) return;
            appendLog("🎲 " + currentMonster.name + " đang tấn công...");

            rollDice(() -> {
                if (isCombatEnded || !isAdded()) return;
                if (result[0] == 0) {
                    appendLog("✅ Quái đánh TRƯỢT!");
                    handler.postDelayed(() -> { if (!isCombatEnded && isAdded()) startPlayerTurn(); }, 800);
                } else {
                    int totalDmg = result[0] + currentMonster.baseDamage + bonusDamage;
                    attackAnimation(imgMonster, imgPlayer, false, () -> {
                        if (isCombatEnded || !isAdded()) return;

                        player.modifyHp(-totalDmg);

                        // ANIMATION NHÂN VẬT BỊ THƯƠNG
                        playTakeDamageAnim(imgPlayer);
                        showFloatingDamage(imgPlayer, totalDmg);

                        appendLog("💥 Quái gây " + totalDmg + " DMG!");
                        updatePlayerUI();

                        if (player.isGameOver()) {
                            handleGameOver();
                        } else {
                            handler.postDelayed(() -> { if (!isCombatEnded && isAdded()) startPlayerTurn(); }, 800);
                        }
                    });
                }
            }, result);
        }, 500);
    }

    private void startPlayerTurn() {
        if (isCombatEnded || !isAdded()) return;
        appendLog("──────────────────");
        appendLog("🗡️ Đến lượt BẠN chọn năng lượng:");
        showActionButtons();

        btnEnergy0.setEnabled(true);
        btnEnergy1.setEnabled(player.getEnergy() >= 1);
        btnEnergy2.setEnabled(player.getEnergy() >= 2);
        btnEnergy3.setEnabled(player.getEnergy() >= 3);

        updateButtonAppearance(btnEnergy0, true);
        updateButtonAppearance(btnEnergy1, player.getEnergy() >= 1);
        updateButtonAppearance(btnEnergy2, player.getEnergy() >= 2);
        updateButtonAppearance(btnEnergy3, player.getEnergy() >= 3);

        btnEnergy0.setOnClickListener(v -> executePlayerAttack(0, 0));
        btnEnergy1.setOnClickListener(v -> executePlayerAttack(1, 3));
        btnEnergy2.setOnClickListener(v -> executePlayerAttack(2, 5));
        btnEnergy3.setOnClickListener(v -> executePlayerAttack(3, 9));
    }

    private void executePlayerAttack(int energyCost, int bonus) {
        if (isCombatEnded) return;
        if (energyCost > 0) player.modifyEnergy(-energyCost);
        hideActionButtons();
        updatePlayerUI();

        int[] result = new int[1];
        rollDice(() -> {
            if (isCombatEnded || !isAdded()) return;
            if (result[0] == 0) {
                appendLog("❌ Bạn đánh TRƯỢT!");
                handler.postDelayed(() -> { if (!isCombatEnded && isAdded()) monsterTurn(0); }, 800);
            } else {
                int totalDmg = result[0] + bonus;
                attackAnimation(imgPlayer, imgMonster, true, () -> {
                    if (isCombatEnded || !isAdded()) return;

                    monsterCurrentHp -= totalDmg;

                    // ANIMATION QUÁI VẬT BỊ THƯƠNG
                    playTakeDamageAnim(imgMonster);
                    showFloatingDamage(imgMonster, totalDmg);

                    appendLog("💥 Bạn gây " + totalDmg + " DMG!");
                    updateMonsterUI();

                    if (monsterCurrentHp <= 0) {
                        handleVictory();
                    } else {
                        handler.postDelayed(() -> { if (!isCombatEnded && isAdded()) monsterTurn(0); }, 800);
                    }
                });
            }
        }, result);
    }

    // ====================================================================
    // HÀM XỬ LÝ THẮNG / BẠI (CHẠY ANIMATION CHẾT TẠI ĐÂY)
    // ====================================================================

    private void handleVictory() {
        isCombatEnded = true;
        appendLog("══════════════════");
        appendLog("🎉 THẮNG! Quái bị tiêu diệt!");

        // Bật animation gạch chéo máu lên thẻ của Quái vật
        if (deathCrossMonster != null) {
            deathCrossMonster.playDeathAnimation();
        }

        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null) mainActivity.monsterDiscardDeck.add(currentMonster);

        player.modifyGold(currentMonster.lootGold);
        player.addXp(currentMonster.exp);
        updatePlayerUI();

        // Chờ 2 giây để người chơi nhìn rõ dấu gạch chéo rồi mới thoát Fragment
        handler.postDelayed(() -> {
            if (isAdded()) {
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                getParentFragmentManager().popBackStack();
            }
        }, 2000);
    }

    private void handleGameOver() {
        isCombatEnded = true;
        appendLog("💀 BẠN ĐÃ BỊ HẠ GỤC!");

        // Bật animation gạch chéo máu lên thẻ của Người chơi
        if (deathCrossPlayer != null) {
            deathCrossPlayer.playDeathAnimation();
        }

        // Chờ 2 giây rồi mới chuyển sang màn hình GameOver
        handler.postDelayed(() -> {
            if (isAdded()) {
                GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
                getParentFragmentManager().beginTransaction().replace(R.id.fragment_container, gameOverFragment).commit();
            }
        }, 2000);
    }

    // ====================================================================
    // CÁC HÀM TIỆN ÍCH UI
    // ====================================================================

    private void hideActionButtons() {
        btnEnergy0.setVisibility(View.INVISIBLE);
        btnEnergy1.setVisibility(View.INVISIBLE);
        btnEnergy2.setVisibility(View.INVISIBLE);
        btnEnergy3.setVisibility(View.INVISIBLE);
    }

    private void showActionButtons() {
        btnEnergy0.setVisibility(View.VISIBLE);
        btnEnergy1.setVisibility(View.VISIBLE);
        btnEnergy2.setVisibility(View.VISIBLE);
        btnEnergy3.setVisibility(View.VISIBLE);
    }

    private void updateButtonAppearance(Button btn, boolean enabled) {
        btn.setAlpha(enabled ? 1.0f : 0.4f);
    }

    private void appendLog(String message) {
        combatLogBuilder.append(message).append("\n");
        if (tvCombatLog != null) tvCombatLog.setText(combatLogBuilder.toString());
        if (scrollCombatLog != null) scrollCombatLog.post(() -> scrollCombatLog.fullScroll(View.FOCUS_DOWN));
        Log.d(TAG, "[LOG] " + message);
    }

    // ====================================================================
    // VÙNG HIỆU ỨNG ANIMATION CHIẾN ĐẤU (FRUIT NINJA STYLE)
    // ====================================================================

    private void playTakeDamageAnim(ImageView defender) {
        SlashView slashView = null;

        if (defender.getId() == R.id.imgPlayer) {
            slashView = slashPlayer;
        } else if (defender.getId() == R.id.imgMonster) {
            slashView = slashMonster;
        }

        if (slashView != null) {
            slashView.setRotation(random.nextInt(360));
            slashView.setScaleX(random.nextBoolean() ? 1f : -1f);
            slashView.setScaleY(random.nextBoolean() ? 1f : -1f);

            slashView.playSlash();

            handler.postDelayed(() -> {
                if (isAdded() && slashPlayer != null && slashMonster != null) {
                    slashPlayer.setVisibility(View.GONE);
                    slashMonster.setVisibility(View.GONE);
                }
            }, 300); // Lưu ý: Nếu bạn đổi duration bên SlashView.java thì nhớ đổi số này theo nhé!
        }

        ObjectAnimator shake = ObjectAnimator.ofFloat(
                defender, "translationX",
                0f, 25f, -25f, 25f, -25f, 15f, -15f, 6f, -6f, 0f
        );
        shake.setDuration(400);
        shake.start();
    }

    private void showFloatingDamage(View target, int damage) {
        if (getContext() == null || getView() == null) return;

        TextView tvDamage = new TextView(getContext());
        tvDamage.setText("-" + damage);

        // 1. Chữ màu đỏ tươi
        tvDamage.setTextColor(Color.parseColor("#FF0000"));
        tvDamage.setTextSize(36f); // Chữ to hơn một chút cho uy lực
        tvDamage.setTypeface(null, Typeface.BOLD);

        // 2. Viền màu trắng (Dùng thủ thuật đổ bóng màu trắng mạnh để tạo viền)
        tvDamage.setShadowLayer(8f, 0f, 0f, Color.WHITE);

        ViewGroup root = (ViewGroup) getView();
        root.addView(tvDamage);

        int[] location = new int[2];
        target.getLocationInWindow(location);
        int[] rootLocation = new int[2];
        root.getLocationInWindow(rootLocation);

        float startX = location[0] - rootLocation[0] + (target.getWidth() / 4f);
        float startY = location[1] - rootLocation[1] + (target.getHeight() / 3f);
        tvDamage.setX(startX);
        tvDamage.setY(startY);

        // 3. HIỆU ỨNG 2 GIAI ĐOẠN (Giúp số dame lưu lại lâu hơn)

        // Giai đoạn 1: Bật nảy lên rõ nét và giữ nguyên độ đậm trong 0.8 giây
        tvDamage.animate()
                .translationYBy(-100f)
                .setDuration(800) // Hiện rõ trong 800ms
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // Giai đoạn 2: Bay lên thêm 50 pixel nữa và từ từ mờ đi trong 0.6 giây
                    tvDamage.animate()
                            .translationYBy(-50f)
                            .alpha(0f)
                            .setDuration(600) // Mờ đi trong 600ms
                            .withEndAction(() -> root.removeView(tvDamage)) // Xong thì tự xóa
                            .start();
                })
                .start();

    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        isCombatEnded = true;

        if (webViewDice != null) {
            webViewDice.loadUrl("about:blank");
            webViewDice.destroy();
            webViewDice = null;
        }
    }
}