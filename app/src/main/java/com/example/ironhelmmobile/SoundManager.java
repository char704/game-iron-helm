package com.example.ironhelmmobile;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * SoundManager — Quản lý toàn bộ BGM và SFX cho Iron Helm.
 *
 * 2 kênh BGM riêng biệt:
 *   - envPlayer   : Nhạc môi trường / menu (persistent, pause/resume khi vào combat)
 *   - combatPlayer: Nhạc combat / boss   (tạm thời, release khi combat kết thúc)
 *
 * Cách dùng:
 *   soundManager.playEnvironmentBGM("environment_01"); // phát env
 *   soundManager.playCombatBGM(MainActivity.BGM_COMBAT_NORMAL); // pause env, phát combat
 *   soundManager.stopCombatBGM();  // stop combat, resume env tự động
 *   soundManager.playSFX("sfx_btn_click");
 *   soundManager.releaseAll();
 */
public class SoundManager {

    private static final String TAG = "SOUND_MANAGER";

    // ============ BGM — 2 kênh riêng biệt ============
    /** Nhạc môi trường / menu — persistent, có thể pause/resume */
    private MediaPlayer envPlayer;
    /** Nhạc combat / boss — tạm thời, tạo khi vào combat, release khi thoát */
    private MediaPlayer combatPlayer;

    private final Random random = new Random();

    // ============ SFX (SoundPool) ============
    private SoundPool soundPool;
    private final Map<String, Integer> sfxMap = new HashMap<>();
    private boolean isSoundPoolReady = false;
    // Persistent preference for global music on/off
    private SharedPreferences prefs;
    private boolean isMusicEnabled = true;

    private final Context context;
    // If music is disabled and a play request is made, remember it so we can start when music is enabled
    private int[] pendingEnvBgm = null;
    private int[] pendingCombatBgm = null;
    // Remember whether envPlayer was playing when we started combat so we can resume correctly
    private boolean envWasPlayingBeforeCombat = false;

    public SoundManager(Context context) {
        this.context = context.getApplicationContext();

        // Read saved preference for music enabled/disabled
        try {
            prefs = this.context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE);
            isMusicEnabled = prefs.getBoolean("PREF_MUSIC_ENABLED", true);
        } catch (Exception e) {
            Log.w(TAG, "Could not read SharedPreferences for SoundManager: " + e.getMessage());
            isMusicEnabled = true;
        }

        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build();

        soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status == 0) {
                isSoundPoolReady = true;
            }
        });
    }

    // =====================================================================
    //  SFX — SoundPool
    // =====================================================================

    /**
     * Load tất cả SFX từ R.raw vào SoundPool.
     * Gọi 1 lần duy nhất trong MainActivity.onCreate().
     */
    public void loadAllSFX() {
        // Nút bấm chung
        load("sfx_btn_click",               R.raw.sfx_btn_click);

        // Chiến đấu
        load("sfx_dice_roll",               R.raw.sfx_dice_roll);
        load("sfx_player_attack",           R.raw.sfx_player_attack);
        load("sfx_monster_attack",          R.raw.sfx_monster_attack);
        load("sfx_throw_potion",            R.raw.sfx_throw_potion);

        // Stat up
        load("sfx_stat_up_health",          R.raw.sfx_stat_up_health);
        load("sfx_stat_up_gold",            R.raw.sfx_stat_up_gold);
        load("sfx_stat_up_blessing",        R.raw.sfx_stat_up_blessing);
        load("sfx_stat_up_poison",          R.raw.sfx_stat_up_poison);
        load("sfx_stat_up_ration",          R.raw.sfx_stat_up_ration);
        load("sfx_stat_up_all",             R.raw.sfx_stat_up_all);
        load("sfx_score_tick",              R.raw.sfx_score_tick);
        // Tiêu thụ
        load("sfx_eat",                     R.raw.sfx_eat);
        load("sfx_drink_potion",            R.raw.sfx_drink_potion);

        // Inventory
        load("sfx_open_and_close_inventory", R.raw.sfx_open_and_close_invetory);

        // Reward dialog
        load("sfx_reward_dialog",           R.raw.sfx_reward_dialog);

        // Achievement
        load("sfx_complete_achievement",    R.raw.sfx_complete_achievement);

        // Âm thanh cửa theo loại
        load("sfx_door_combat",             R.raw.sfx_door_combat);
        load("sfx_door_altar",              R.raw.sfx_door_altar);
        load("sfx_door_archangel",          R.raw.sfx_door_archangel);
        load("sfx_door_arrow_trap",         R.raw.sfx_door_arrow_trap);
        load("sfx_door_campsite",           R.raw.sfx_door_campsite);
        load("sfx_door_clearing",           R.raw.sfx_door_clearing);
        load("sfx_door_falseidol",          R.raw.sfx_door_falseidol);
        load("sfx_door_labyrinth",          R.raw.sfx_door_labyrinth);
        load("sfx_door_merchant",           R.raw.sfx_door_merchant);
        load("sfx_door_mushroomgrove",      R.raw.sfx_door_mushroomgrove);
        load("sfx_door_mystical_fountain",  R.raw.sfx_door_mystical_fountian);
        load("sfx_door_treasure",           R.raw.sfx_door_treasure);
        load("sfx_door_generic",            R.raw.sfx_door_);

        Log.d(TAG, "✓ Đã load " + sfxMap.size() + " SFX vào SoundPool");
    }

    /** Helper: Load 1 SFX vào SoundPool và lưu ID */
    private void load(String name, int rawResId) {
        int id = soundPool.load(context, rawResId, 1);
        sfxMap.put(name, id);
    }

    /**
     * Phát SFX theo tên đã đăng ký trong loadAllSFX().
     * Không làm gì nếu tên không tồn tại hoặc SoundPool chưa sẵn sàng.
     */
    public void playSFX(String soundName) {
        Integer id = sfxMap.get(soundName);
        if (id == null) {
            Log.w(TAG, "⚠ SFX không tìm thấy: " + soundName);
            return;
        }
        soundPool.play(id, 1f, 1f, 1, 0, 1f);
    }

    /**
     * Phát SFX âm thanh mở cửa theo loại cửa (imageName của DoorData).
     * Tự động map loại cửa → sfx_door_xxx tương ứng.
     *
     * @param imageNameLower imageName.toLowerCase() của DoorData
     */
    public void playDoorSFX(String imageNameLower) {
        String sfxKey;
        if (imageNameLower.contains("skirmish") || imageNameLower.contains("ambush")) {
            sfxKey = "sfx_door_combat";
        } else if (imageNameLower.contains("altar")) {
            sfxKey = "sfx_door_altar";
        } else if (imageNameLower.contains("archangel")) {
            sfxKey = "sfx_door_archangel";
        } else if (imageNameLower.contains("arrowtrap")) {
            sfxKey = "sfx_door_arrow_trap";
        } else if (imageNameLower.contains("camp")) {
            sfxKey = "sfx_door_campsite";
        } else if (imageNameLower.contains("clearing")) {
            sfxKey = "sfx_door_clearing";
        } else if (imageNameLower.contains("falseidol")) {
            sfxKey = "sfx_door_falseidol";
        } else if (imageNameLower.contains("labyrinth")) {
            sfxKey = "sfx_door_labyrinth";
        } else if (imageNameLower.contains("merchant")) {
            sfxKey = "sfx_door_merchant";
        } else if (imageNameLower.contains("mushroomgrove") || imageNameLower.contains("musbroomgrove")) {
            sfxKey = "sfx_door_mushroomgrove";
        } else if (imageNameLower.contains("mysticalfountain")) {
            sfxKey = "sfx_door_mystical_fountain";
        } else if (imageNameLower.contains("treasure")) {
            sfxKey = "sfx_door_treasure";
        } else {
            sfxKey = "sfx_door_generic";
        }
        playSFX(sfxKey);
    }

    // =====================================================================
    //  BGM ENVIRONMENT / MENU — Kênh chính (persistent, pause/resume)
    // =====================================================================

    /**
     * Phát nhạc nền chung (menu, environment).
     * Stop bài cũ trên kênh env, phát bài mới, loop vô tận.
     */
    public void playRandomBGM(int[] rawResIds) {
        if (rawResIds == null || rawResIds.length == 0) return;
        Log.d(TAG, "playRandomBGM() called. isMusicEnabled=" + isMusicEnabled
                + ", pendingEnv=" + (pendingEnvBgm != null) + ", pendingCombat=" + (pendingCombatBgm != null));
        // Respect user preference: don't start BGM if disabled
        if (!isMusicEnabled) {
            Log.d(TAG, "Music disabled - skipping playRandomBGM (storing pending env BGM)");
            // store pending env request so that when music is enabled we can start it
            pendingEnvBgm = rawResIds;
            return;
        }
        // Clear any pending env request since we're starting it now
        pendingEnvBgm = null;
        int resId = rawResIds[random.nextInt(rawResIds.length)];

        // Release bài env cũ
        stopEnvBGM();

        try {
            envPlayer = MediaPlayer.create(context, resId);
            if (envPlayer != null) {
                envPlayer.setLooping(true);
                envPlayer.setVolume(0.7f, 0.7f);
                envPlayer.start();
                Log.d(TAG, "🎵 Phát Env BGM resId=" + resId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi phát Env BGM: " + e.getMessage());
        }
    }

    /**
     * Phát BGM environment theo ID.
     */
    public void playEnvironmentBGM(String environmentId) {
        int[] bgmArray;
        switch (environmentId) {
            case "environment_01": bgmArray = new int[]{ R.raw.bgm_envi_thesanctum };      break;
            case "environment_02": bgmArray = new int[]{ R.raw.bgm_envi_theshadow };       break;
            case "environment_03": bgmArray = new int[]{ R.raw.bgm_envi_thedeathgrotto };  break;
            case "environment_04": bgmArray = new int[]{ R.raw.bgm_envi_thefrostglen };    break;
            case "environment_05": bgmArray = new int[]{ R.raw.bgm_envi_theplateaus };     break;
            case "environment_06": bgmArray = new int[]{ R.raw.bgm_envi_theparched };      break;
            case "environment_07": bgmArray = new int[]{ R.raw.bgm_envi_theabandoned };    break;
            case "environment_08": bgmArray = new int[]{ R.raw.bgm_envi_thebogland };      break;
            case "environment_09": bgmArray = new int[]{ R.raw.bgm_envi_thewatch };        break;
            default:
                Log.w(TAG, "⚠ Không có BGM cho environment: " + environmentId);
                return;
        }
        playRandomBGM(bgmArray);
    }

    /** Toggle global music on/off and persist the choice */
    public void toggleMusic() {
        isMusicEnabled = !isMusicEnabled;
        if (prefs != null) {
            prefs.edit().putBoolean("PREF_MUSIC_ENABLED", isMusicEnabled).apply();
        }
        Log.d(TAG, "toggleMusic() -> isMusicEnabled=" + isMusicEnabled
                + ", pendingEnv=" + (pendingEnvBgm != null) + ", pendingCombat=" + (pendingCombatBgm != null));

        if (!isMusicEnabled) {
            // Pause any playing BGM (both env and combat)
            if (combatPlayer != null && combatPlayer.isPlaying()) {
                try { combatPlayer.pause(); } catch (Exception ignored) {}
            }
            if (envPlayer != null && envPlayer.isPlaying()) {
                try { envPlayer.pause(); } catch (Exception ignored) {}
            }
            Log.d(TAG, "Music toggled OFF");
        } else {
            // When enabling music, resume/start the most appropriate player:
            // 1. If combatPlayer exists -> resume it
            // 2. Else, if there is a pendingCombatBgm (we attempted to start combat while muted) -> start it
            // 3. Else, if envPlayer exists -> resume it
            // 4. Else, if there is a pendingEnvBgm -> start it
            if (combatPlayer != null) {
                try { combatPlayer.start(); } catch (Exception ignored) {}
                Log.d(TAG, "Music toggled ON - resumed combat BGM");
            } else if (pendingCombatBgm != null) {
                // start the previously requested combat BGM
                Log.d(TAG, "Music toggled ON - starting pending combat BGM");
                // playCombatBGM will clear pendingCombatBgm
                int[] toStart = pendingCombatBgm;
                pendingCombatBgm = null;
                playCombatBGM(toStart);
            } else if (envPlayer != null) {
                try { envPlayer.start(); } catch (Exception ignored) {}
                Log.d(TAG, "Music toggled ON - resumed env BGM");
            } else if (pendingEnvBgm != null) {
                Log.d(TAG, "Music toggled ON - starting pending env BGM");
                int[] toStart = pendingEnvBgm;
                pendingEnvBgm = null;
                playRandomBGM(toStart);
                // playRandomBGM will clear pendingEnvBgm
            } else {
                Log.d(TAG, "Music toggled ON - no player to resume or start");
            }
        }
    }

    public boolean isMusicEnabled() {
        return isMusicEnabled;
    }

    /** Dừng và release kênh env BGM */
    private void stopEnvBGM() {
        if (envPlayer != null) {
            try {
                if (envPlayer.isPlaying()) envPlayer.stop();
                envPlayer.release();
            } catch (Exception e) {
                Log.w(TAG, "Lỗi stop Env BGM: " + e.getMessage());
            }
            envPlayer = null;
        }
    }

    // =====================================================================
    //  BGM COMBAT — Kênh tạm thời (pause env, phát combat, resume env)
    // =====================================================================

    /**
     * Phát nhạc combat. Tự động PAUSE nhạc env đang chơi.
     * Khi gọi stopCombatBGM() nhạc env sẽ RESUME tiếp tục.
     *
     * @param rawResIds Mảng R.raw.bgm_combat_xxx
     */
    public void playCombatBGM(int[] rawResIds) {
        if (rawResIds == null || rawResIds.length == 0) return;
        Log.d(TAG, "playCombatBGM() called. isMusicEnabled=" + isMusicEnabled
                + ", pendingEnv=" + (pendingEnvBgm != null) + ", pendingCombat=" + (pendingCombatBgm != null));
        // Respect user preference: don't start combat BGM if disabled
        if (!isMusicEnabled) {
            Log.d(TAG, "Music disabled - skipping playCombatBGM (storing pending combat BGM)");
            // store pending combat request so that when music is enabled we can start it
            pendingCombatBgm = rawResIds;
            return;
        }
        // Clear any pending combat request since we're starting it now
        pendingCombatBgm = null;
        int resId = rawResIds[random.nextInt(rawResIds.length)];

        // 1. Pause nhạc env (không release, giữ vị trí phát)
        if (envPlayer != null) {
            envWasPlayingBeforeCombat = envPlayer.isPlaying();
            if (envWasPlayingBeforeCombat) {
                try { envPlayer.pause(); } catch (Exception ignored) {}
                Log.d(TAG, "⏸ Pause Env BGM để phát Combat BGM (wasPlaying=true)");
            } else {
                Log.d(TAG, "⏸ Env BGM not playing when starting combat (wasPlaying=false)");
            }
        } else {
            envWasPlayingBeforeCombat = false;
        }

        // 2. Release combat cũ nếu có
        releaseCombatPlayer();

        // 3. Phát nhạc combat mới
        try {
            combatPlayer = MediaPlayer.create(context, resId);
            if (combatPlayer != null) {
                combatPlayer.setLooping(true);
                combatPlayer.setVolume(0.8f, 0.8f);
                combatPlayer.start();
                Log.d(TAG, "⚔ Phát Combat BGM resId=" + resId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi phát Combat BGM: " + e.getMessage());
        }
    }

    /**
     * Dừng nhạc combat và TỰ ĐỘNG RESUME nhạc env từ vị trí cũ.
     */
    public void stopCombatBGM() {
        // 1. Stop & release combat player
        releaseCombatPlayer();
        // Clear any pending combat request because combat has ended
        pendingCombatBgm = null;
        // Resume envPlayer only if it was playing before combat AND music is enabled.
        if (envPlayer != null && envWasPlayingBeforeCombat) {
            if (isMusicEnabled) {
                try {
                    envPlayer.start();
                    Log.d(TAG, "▶ Resume Env BGM (was playing before combat)");
                } catch (Exception e) {
                    Log.w(TAG, "Lỗi resume Env BGM: " + e.getMessage());
                }
            } else {
                Log.d(TAG, "Env BGM resume skipped because music is muted (was playing before combat)");
            }
        } else {
            Log.d(TAG, "Combat ended - envPlayer left paused (wasPlayingBeforeCombat=" + envWasPlayingBeforeCombat + ")");
        }
        envWasPlayingBeforeCombat = false;
    }

    /** Release combat player mà KHÔNG resume env */
    private void releaseCombatPlayer() {
        if (combatPlayer != null) {
            try {
                if (combatPlayer.isPlaying()) combatPlayer.stop();
                combatPlayer.release();
            } catch (Exception e) {
                Log.w(TAG, "Lỗi release Combat BGM: " + e.getMessage());
            }
            combatPlayer = null;
        }
    }

    // =====================================================================
    //  STOP ALL BGM (dùng cho menu, game over, v.v.)
    // =====================================================================

    /**
     * Dừng TẤT CẢ nhạc nền (cả env lẫn combat). Dùng khi về menu hoặc game over.
     */
    public void stopBGM() {
        releaseCombatPlayer();
        stopEnvBGM();
        // Clear pending requests when all BGM stopped
        pendingCombatBgm = null;
        pendingEnvBgm = null;
    }

    // =====================================================================
    //  BGM GAME OVER — Dừng hết, phát nhạc kết thúc
    // =====================================================================

    /**
     * Phát nhạc Game Over (dùng chung cho cả Thắng và Thua).
     * Tắt toàn bộ BGM khác (env + combat) trước khi phát.
     */
    public void playGameOverBGM() {
        // 1. Tắt hết BGM đang chạy
        stopBGM();

        // 2. Phát bgm_gameover trên kênh env (loop)
        if (!isMusicEnabled) {
            // Remember game over BGM as pending if user has music muted
            pendingEnvBgm = new int[]{ R.raw.bgm_gameover };
            Log.d(TAG, "Music is muted - storing Game Over BGM as pending");
            return;
        }
        try {
            envPlayer = MediaPlayer.create(context, R.raw.bgm_gameover);
            if (envPlayer != null) {
                envPlayer.setLooping(true);
                envPlayer.setVolume(0.7f, 0.7f);
                envPlayer.start();
                Log.d(TAG, "🏁 Phát Game Over BGM");
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi phát Game Over BGM: " + e.getMessage());
        }
    }

    // =====================================================================
    //  LIFECYCLE — Pause/Resume khi app vào background
    // =====================================================================

    /** Tạm dừng tất cả BGM (dùng trong onPause) */
    public void pauseBGM() {
        if (combatPlayer != null && combatPlayer.isPlaying()) {
            combatPlayer.pause();
        }
        if (envPlayer != null && envPlayer.isPlaying()) {
            envPlayer.pause();
        }
    }

    /** Tiếp tục BGM (dùng trong onResume). Ưu tiên combat nếu đang có. */
    public void resumeBGM() {
        // Do not resume if user has globally disabled music
        if (!isMusicEnabled) return;

        if (combatPlayer != null) {
            // Đang trong combat → chỉ resume combat, env giữ pause
            try { combatPlayer.start(); } catch (Exception ignored) {}
        } else if (envPlayer != null) {
            // Không có combat → resume env
            try { envPlayer.start(); } catch (Exception ignored) {}
        }
    }

    // =====================================================================
    //  CLEANUP
    // =====================================================================

    /**
     * Giải phóng toàn bộ tài nguyên âm thanh.
     * GỌI trong Activity.onDestroy().
     */
    public void releaseAll() {
        stopBGM();
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        sfxMap.clear();
        Log.d(TAG, "✓ Đã release SoundManager");
    }
}
