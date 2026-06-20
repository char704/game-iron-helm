package com.example.ironhelmmobile;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FirebaseManager — Singleton quản lý Firebase Auth + Firestore.
 *
 * Hỗ trợ 2 trường hợp đăng nhập:
 *   TH1: Email/Password  → Authenticated user, dữ liệu gắn với email.
 *   TH2: Anonymous       → Guest user, dữ liệu gắn với UID tạm.
 *
 * Cấu trúc Firestore:
 *   users/{uid}/profile   → { displayName, email, totalWins, totalDefeats, ... }
 *   users/{uid}/results   → subcollection chứa từng ván chơi
 *   leaderboard/{docId}   → top-level collection cho bảng xếp hạng toàn cầu
 */
public class FirebaseManager {

    private static final String TAG = "FIREBASE";
    private static FirebaseManager instance;

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore mFirestore;

    // ============ CALLBACK INTERFACES ============

    public interface AuthCallback {
        void onSuccess(FirebaseUser user);
        void onFailure(String errorMessage);
    }

    public interface SaveCallback {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    public interface LeaderboardCallback {
        void onSuccess(List<Map<String, Object>> entries);
        void onFailure(String errorMessage);
    }

    // ============ SINGLETON ============

    private FirebaseManager() {
        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }

    // =====================================================================
    //  AUTHENTICATION — 2 trường hợp đăng nhập
    // =====================================================================

    /**
     * TH1: Đăng nhập bằng Email / Password
     */
    public void loginWithEmail(String email, String password, AuthCallback callback) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        Log.d(TAG, "✓ Email login OK: " + user.getEmail());
                        callback.onSuccess(user);
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Unknown error";
                        Log.e(TAG, "✗ Email login FAIL: " + msg);
                        callback.onFailure(msg);
                    }
                });
    }

    /**
     * TH1b: Đăng ký tài khoản mới bằng Email / Password
     */
    public void registerWithEmail(String email, String password, AuthCallback callback) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        Log.d(TAG, "✓ Register OK: " + user.getEmail());

                        // Tạo profile mặc định trên Firestore
                        createDefaultProfile(user, email);
                        callback.onSuccess(user);
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Unknown error";
                        Log.e(TAG, "✗ Register FAIL: " + msg);
                        callback.onFailure(msg);
                    }
                });
    }

    /**
     * TH2: Đăng nhập ẩn danh (Guest)
     */
    public void loginAnonymously(AuthCallback callback) {
        mAuth.signInAnonymously()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        Log.d(TAG, "✓ Anonymous login OK: " + user.getUid());

                        // Tạo profile Guest
                        createDefaultProfile(user, null);
                        callback.onSuccess(user);
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Unknown error";
                        Log.e(TAG, "✗ Anonymous login FAIL: " + msg);
                        callback.onFailure(msg);
                    }
                });
    }

    /**
     * Đăng xuất (cả 2 trường hợp)
     */
    public void logout() {
        mAuth.signOut();
        Log.d(TAG, "✓ Logged out");
    }

    // =====================================================================
    //  PROFILE — Tạo / Cập nhật profile người chơi
    // =====================================================================

    /**
     * Tạo profile mặc định khi đăng ký / lần đầu anonymous login.
     * Dùng set(data, SetOptions.merge()) để không ghi đè nếu đã tồn tại.
     */
    private void createDefaultProfile(FirebaseUser user, @Nullable String email) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("displayName", email != null ? email.split("@")[0] : "Guest_" + user.getUid().substring(0, 6));
        profile.put("email", email != null ? email : "anonymous");
        profile.put("isAnonymous", user.isAnonymous());
        profile.put("totalWins", 0);
        profile.put("totalDefeats", 0);
        profile.put("highScore", 0);
        profile.put("createdAt", System.currentTimeMillis());

        mFirestore.collection("users")
                .document(user.getUid())
                .set(profile, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(v -> Log.d(TAG, "✓ Default profile created"))
                .addOnFailureListener(e -> Log.e(TAG, "✗ Profile creation failed: " + e.getMessage()));
    }

    /**
     * Cập nhật displayName trên Firestore profile (gọi sau khi đăng nhập/đăng ký).
     */
    public void updateDisplayName(String uid, String displayName) {
        Map<String, Object> update = new HashMap<>();
        update.put("displayName", displayName);
        mFirestore.collection("users").document(uid)
                .set(update, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(v -> Log.d(TAG, "✓ Display name updated: " + displayName))
                .addOnFailureListener(e -> Log.e(TAG, "✗ Display name update failed: " + e.getMessage()));
    }

    // =====================================================================
    //  GAME RESULT — Lưu kết quả ván chơi
    // =====================================================================

    /**
     * Lưu kết quả ván chơi vào Firestore.
     * Path: users/{uid}/results/{auto-id}
     * Đồng thời cập nhật stats (totalWins/totalDefeats, highScore) trên profile.
     * Đồng thời push lên collection "leaderboard" nếu điểm cao hơn.
     *
     * @param player        Player object chứa toàn bộ chỉ số
     * @param isWin         thắng hay thua
     * @param totalScore    điểm tổng
     * @param enemyDefeated số quái đã hạ
     * @param playerName    tên hiển thị (từ SharedPreferences)
     * @param bossName      tên boss (nullable)
     * @param callback      callback kết quả
     */
    public void saveGameResult(Player player, boolean isWin, int totalScore,
                               int enemyDefeated, String playerName,
                               @Nullable String bossName, SaveCallback callback) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Log.w(TAG, "⚠ Not authenticated — skipping Firebase save");
            callback.onFailure("Not authenticated");
            return;
        }

        String uid = user.getUid();

        // ── 1. Build result document ──
        Map<String, Object> result = new HashMap<>();
        result.put("userId", uid);
        result.put("playerName", playerName != null ? playerName : "Unknown");
        result.put("characterName", player.getName());
        result.put("characterId", player.getCharacterId());
        result.put("bossName", bossName);
        result.put("isWin", isWin);
        result.put("dungeonLevel", player.dungeonLevel);
        result.put("totalScore", totalScore);
        result.put("hp", player.getCurrentHp());
        result.put("maxHp", player.getMaxHp());
        result.put("energy", player.getEnergy());
        result.put("gold", player.getGold());
        result.put("poison", player.getPoison());
        result.put("morality", player.getMorality());
        result.put("xp", player.getXp());
        result.put("blessing", player.getBlessing());
        result.put("curse", player.getCurse());
        result.put("enemyDefeated", enemyDefeated);
        result.put("timestamp", FieldValue.serverTimestamp());

        // ── 2. Save to subcollection users/{uid}/results ──
        mFirestore.collection("users").document(uid)
                .collection("results")
                .add(result)
                .addOnSuccessListener(docRef -> {
                    Log.d(TAG, "✓ Game result saved: " + docRef.getId());

                    // ── 3. Update profile stats ──
                    updateProfileStats(uid, isWin, totalScore);

                    // ── 4. Push to global leaderboard ──
                    pushToLeaderboard(uid, player, isWin, totalScore, playerName, bossName);

                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "✗ Save game result failed: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Cập nhật thống kê trên profile (wins/defeats + highScore).
     */
    private void updateProfileStats(String uid, boolean isWin, int totalScore) {
        mFirestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    long wins = doc.contains("totalWins") ? doc.getLong("totalWins") : 0;
                    long defeats = doc.contains("totalDefeats") ? doc.getLong("totalDefeats") : 0;
                    long highScore = doc.contains("highScore") ? doc.getLong("highScore") : 0;

                    Map<String, Object> updates = new HashMap<>();
                    if (isWin) {
                        updates.put("totalWins", wins + 1);
                    } else {
                        updates.put("totalDefeats", defeats + 1);
                    }
                    if (totalScore > highScore) {
                        updates.put("highScore", totalScore);
                    }
                    updates.put("lastPlayedAt", System.currentTimeMillis());

                    mFirestore.collection("users").document(uid).update(updates)
                            .addOnSuccessListener(v -> Log.d(TAG, "✓ Profile stats updated"))
                            .addOnFailureListener(e -> Log.e(TAG, "✗ Stats update failed: " + e.getMessage()));
                });
    }

    /**
     * Push entry lên bảng xếp hạng toàn cầu.
     * Chỉ giữ lại điểm cao nhất của mỗi user.
     */
    private void pushToLeaderboard(String uid, Player player, boolean isWin,
                                   int totalScore, String playerName,
                                   @Nullable String bossName) {
        // Lấy displayName từ profile
        mFirestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String displayName = doc.contains("displayName")
                            ? doc.getString("displayName") : playerName;

                    Map<String, Object> entry = new HashMap<>();
                    entry.put("uid", uid);
                    entry.put("displayName", displayName != null ? displayName : "Unknown");
                    entry.put("playerName", playerName != null ? playerName : "Unknown");
                    entry.put("characterName", player.getName());
                    entry.put("characterId", player.getCharacterId());
                    entry.put("bossName", bossName);
                    entry.put("totalScore", totalScore);
                    entry.put("dungeonLevel", player.dungeonLevel);
                    entry.put("isWin", isWin);
                    entry.put("timestamp", FieldValue.serverTimestamp());

                    // Dùng UID làm document ID → mỗi user chỉ 1 entry (ghi đè)
                    mFirestore.collection("leaderboard").document(uid)
                            .get()
                            .addOnSuccessListener(existing -> {
                                long currentBest = existing.contains("totalScore")
                                        ? existing.getLong("totalScore") : 0;
                                // Chỉ ghi đè nếu điểm mới cao hơn
                                if (totalScore > currentBest) {
                                    mFirestore.collection("leaderboard").document(uid)
                                            .set(entry)
                                            .addOnSuccessListener(v -> Log.d(TAG, "✓ Leaderboard updated"))
                                            .addOnFailureListener(e -> Log.e(TAG, "✗ Leaderboard push failed"));
                                }
                            });
                });
    }

    // =====================================================================
    //  LEADERBOARD — Đọc bảng xếp hạng
    // =====================================================================

    /**
     * Lấy Top N người chơi từ bảng xếp hạng toàn cầu.
     * Sắp xếp theo totalScore giảm dần.
     */
    public void getLeaderboard(int limit, LeaderboardCallback callback) {
        mFirestore.collection("leaderboard")
                .orderBy("totalScore", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Map<String, Object>> entries = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) {
                            entries.add(data);
                        }
                    }
                    Log.d(TAG, "✓ Leaderboard loaded: " + entries.size() + " entries");
                    callback.onSuccess(entries);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "✗ Leaderboard load failed: " + e.getMessage());
                    callback.onFailure(e.getMessage());
                });
    }

    // =====================================================================
    //  UTILITY — Kiểm tra trạng thái
    // =====================================================================

    /** Kiểm tra đã đăng nhập chưa (cả email lẫn anonymous) */
    public boolean isLoggedIn() {
        return mAuth.getCurrentUser() != null;
    }

    /** Kiểm tra có phải Anonymous không */
    public boolean isAnonymous() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null && user.isAnonymous();
    }

    /** Lấy UID hiện tại */
    @Nullable
    public String getCurrentUid() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    /** Lấy email hiện tại (hoặc "Guest" nếu anonymous) */
    public String getCurrentDisplayInfo() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return "Not logged in";
        if (user.isAnonymous()) return "Guest";
        return user.getEmail() != null ? user.getEmail() : "Unknown";
    }

    /** Lấy FirebaseUser hiện tại */
    @Nullable
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }
}






