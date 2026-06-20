package com.example.ironhelmmobile;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * BossesSelectFragment — World Map style boss selection.
 * Flow: menu -> character_select -> bosses_select -> game_main
 */
public class BossesSelectFragment extends Fragment {

    private static final String TAG = "BOSSES_SELECT";
    private static final String PREFS_NAME = "IronHelmSave";

    // ── Control Bar ──
    private Button btnBack, btnRandom;

    // ── Side Card ──
    private ConstraintLayout layoutBossDetail;
    private ImageView ivDungeonPreview;
    private TextView tvBossName, tvBossDesc, tvDifficultyStars;
    private Button btnEngage;

    // ── Boss icon map  (bossId → ImageView) ──
    private final Map<String, ImageView> bossIconMap = new LinkedHashMap<>();

    // ── State ──
    private GameDataModels.BossData currentSelectedBoss = null;
    private boolean detailOnRight = true; // track current card side for dismiss animation

    // ── Breathing animations (cancel on destroy) ──
    private final List<AnimatorSet> breathingAnimators = new ArrayList<>();

    public BossesSelectFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bosses_select, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ── Bind UI ──
        btnBack          = view.findViewById(R.id.btnBack);
        btnRandom        = view.findViewById(R.id.btnRandom);
        layoutBossDetail = view.findViewById(R.id.layoutBossDetail);
        ivDungeonPreview = view.findViewById(R.id.ivDungeonPreview);
        tvBossName       = view.findViewById(R.id.tvBossName);
        tvBossDesc       = view.findViewById(R.id.tvBossDesc);
        tvDifficultyStars = view.findViewById(R.id.tvDifficultyStars);
        btnEngage        = view.findViewById(R.id.btnEngage);

        // ── Load background_map with BitmapFactory subsampling to avoid
        //    "Canvas: trying to draw too large bitmap" crash.
        //    Using decodeStream + inScaled=false so density scaling is NOT applied
        //    on top of inSampleSize (which would otherwise produce a bitmap still too large). ──
        try {
            ImageView ivWorldMap = view.findViewById(R.id.ivWorldMap);
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            int screenW = dm.widthPixels;
            int screenH = dm.heightPixels;

            // Pass 1: read image dimensions without allocating memory
            BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
            boundsOpts.inJustDecodeBounds = true;
            try (java.io.InputStream is = getResources().openRawResource(R.drawable.background_map)) {
                BitmapFactory.decodeStream(is, null, boundsOpts);
            }

            // Compute the smallest power-of-2 inSampleSize that fits within screen size
            int inSampleSize = 1;
            int imgW = boundsOpts.outWidth;
            int imgH = boundsOpts.outHeight;
            if (imgW > screenW || imgH > screenH) {
                int halfW = imgW / 2, halfH = imgH / 2;
                while ((halfW / inSampleSize) > screenW || (halfH / inSampleSize) > screenH) {
                    inSampleSize *= 2;
                }
            }

            // Pass 2: decode at calculated inSampleSize, no density up-scaling
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = inSampleSize;
            decodeOpts.inScaled = false; // prevent density multiplier on top of inSampleSize
            Bitmap mapBitmap;
            try (java.io.InputStream is = getResources().openRawResource(R.drawable.background_map)) {
                mapBitmap = BitmapFactory.decodeStream(is, null, decodeOpts);
            }
            if (mapBitmap != null) ivWorldMap.setImageBitmap(mapBitmap);
            Log.d(TAG, "background_map loaded: inSampleSize=" + inSampleSize
                    + " size=" + (mapBitmap != null ? mapBitmap.getByteCount() / 1024 + "KB" : "null"));
        } catch (Exception e) {
            Log.w(TAG, "Failed to load background_map: " + e.getMessage());
        }

        // ── Map boss IDs → ImageViews ──
        bossIconMap.put("boss_01", view.findViewById(R.id.ivBoss01));
        bossIconMap.put("boss_02", view.findViewById(R.id.ivBoss02));
        bossIconMap.put("boss_03", view.findViewById(R.id.ivBoss03));
        bossIconMap.put("boss_04", view.findViewById(R.id.ivBoss04));
        bossIconMap.put("boss_05", view.findViewById(R.id.ivBoss05));
        bossIconMap.put("boss_06", view.findViewById(R.id.ivBoss06));
        bossIconMap.put("boss_07", view.findViewById(R.id.ivBoss07));
        bossIconMap.put("boss_08", view.findViewById(R.id.ivBoss08));
        bossIconMap.put("boss_09", view.findViewById(R.id.ivBoss09));
        bossIconMap.put("boss_10", view.findViewById(R.id.ivBoss10));

        // ── Close side card when tapping the map background ──
        view.findViewById(R.id.ivWorldMap).setOnClickListener(v -> hideDetailCard());

        // ── Setup boss icons & buttons ──
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.masterData == null) {
            Log.e(TAG, "MainActivity or masterData is null");
            return;
        }

        setupBossIcons(mainActivity);
        setupButtons(mainActivity);

        // ── Game Feel effects & pop-in ──
        UIUtils.addGameButtonEffect(btnBack);
        UIUtils.addGameButtonEffect(btnRandom);
        UIUtils.addGameButtonEffect(btnEngage);
        UIUtils.popInView(btnBack,   0);
        UIUtils.popInView(btnRandom, 200);
    }

    // ════════════════════════════════════════════════════════
    //  BOSS ICON SETUP
    // ════════════════════════════════════════════════════════

    private void setupBossIcons(MainActivity mainActivity) {
        List<GameDataModels.BossData> bossList = mainActivity.masterData.bosses;
        if (bossList == null) return;

        for (GameDataModels.BossData boss : bossList) {
            ImageView icon = bossIconMap.get(boss.id);
            if (icon == null) continue;

            // Load icon image  (icon_bosses_lich, etc.)
            int resId = getDrawableId("icon_" + boss.imageName);
            if (resId != 0) icon.setImageResource(resId);

            // Victory check → grayscale or breathing animation
            checkBossStatus(boss.id, icon);

            // Click → show side card
            icon.setOnClickListener(v -> showBossDetail(boss, v));
        }
    }

    // ════════════════════════════════════════════════════════
    //  YÊU CẦU 2: LOGIC TRẠNG THÁI (State Filter)
    // ════════════════════════════════════════════════════════

    private void checkBossStatus(String bossId, ImageView bossIcon) {
        SharedPreferences prefs = requireActivity()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean hasWon = prefs.getBoolean("victory_" + bossId, false);

        if (hasWon) {
            // Already defeated → greyscale tint
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(0f);
            bossIcon.setColorFilter(new ColorMatrixColorFilter(cm));
        } else {
            // Not yet defeated → full colour + breathing pulse
            bossIcon.clearColorFilter();
            applyBreathingAnimation(bossIcon);
        }
        // Boss is always clickable regardless of win/loss status
    }

    // ════════════════════════════════════════════════════════
    //  YÊU CẦU 3a: BREATHING ANIMATION
    // ════════════════════════════════════════════════════════

    private void applyBreathingAnimation(View view) {
        ObjectAnimator sx = ObjectAnimator.ofFloat(view, "scaleX", 1.0f, 1.1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(view, "scaleY", 1.0f, 1.1f);
        sx.setDuration(1000);
        sx.setRepeatCount(ObjectAnimator.INFINITE);
        sx.setRepeatMode(ObjectAnimator.REVERSE);
        sy.setDuration(1000);
        sy.setRepeatCount(ObjectAnimator.INFINITE);
        sy.setRepeatMode(ObjectAnimator.REVERSE);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy);
        set.start();
        breathingAnimators.add(set);
    }

    // ════════════════════════════════════════════════════════
    //  YÊU CẦU 3b: SIDE CARD — SMART POSITIONING + SLIDE-IN
    // ════════════════════════════════════════════════════════

    private void showBossDetail(GameDataModels.BossData boss, View bossIconView) {
        currentSelectedBoss = boss;

        // Fill content
        int faceResId = getDrawableId("face_" + boss.imageName);
        if (faceResId != 0) ivDungeonPreview.setImageResource(faceResId);
        tvBossName.setText(boss.name);
        tvBossDesc.setText(getBossDescription(boss.id));
        tvDifficultyStars.setText(buildDifficultyText(boss.rewardType));

        // Determine which side of the screen the boss icon is on
        int[] loc = new int[2];
        bossIconView.getLocationOnScreen(loc);
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        float cardPx = 280f * getResources().getDisplayMetrics().density;
        boolean bossOnLeft = loc[0] < screenWidthPx / 2;
        detailOnRight = bossOnLeft; // card appears on opposite side of the boss

        /*
         * layoutBossDetail is anchored start_toStartOf=parent (x = 0 in layout).
         * We use translationX to:
         *   - Show on RIGHT (boss on left):  layout x=0, translationX target = screenWidth - cardWidth
         *   - Show on LEFT  (boss on right): layout x=0, translationX target = 0
         * Slide-in starts from fully off-screen.
         */
        float targetX = bossOnLeft ? (screenWidthPx - cardPx) : 0f;
        float startX  = bossOnLeft ? screenWidthPx : -cardPx;

        layoutBossDetail.setTranslationX(startX);
        layoutBossDetail.setVisibility(View.VISIBLE);

        ObjectAnimator slideIn = ObjectAnimator.ofFloat(layoutBossDetail, "translationX", targetX);
        slideIn.setDuration(300);
        slideIn.setInterpolator(new DecelerateInterpolator());
        slideIn.start();
    }

    private void hideDetailCard() {
        if (layoutBossDetail.getVisibility() != View.VISIBLE) return;

        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        float cardPx = 280f * getResources().getDisplayMetrics().density;
        // Slide back off-screen in the same direction the card came from
        float exitX = detailOnRight ? screenWidthPx : -cardPx;

        ObjectAnimator slideOut = ObjectAnimator.ofFloat(layoutBossDetail, "translationX", exitX);
        slideOut.setDuration(220);
        slideOut.setInterpolator(new DecelerateInterpolator());
        slideOut.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                layoutBossDetail.setVisibility(View.GONE);
                layoutBossDetail.setTranslationX(0f);
            }
        });
        slideOut.start();
        currentSelectedBoss = null;
    }

    private String buildDifficultyText(int rewardType) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rewardType; i++) sb.append("★");
        switch (rewardType) {
            case 1: sb.append("  Normal");  break;
            case 2: sb.append("  Hard");    break;
            case 3: sb.append("  Legendary"); break;
        }
        return sb.toString();
    }

    // ════════════════════════════════════════════════════════
    //  BUTTONS
    // ════════════════════════════════════════════════════════

    private void setupButtons(MainActivity mainActivity) {
        // Back
        btnBack.setOnClickListener(v -> {
            if (mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            } else {
                requireActivity().finish();
            }
        });

        // Random — pick a random boss and open its side card
        btnRandom.setOnClickListener(v -> {
            if (mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            List<GameDataModels.BossData> bossList = mainActivity.masterData.bosses;
            if (bossList == null || bossList.isEmpty()) return;
            GameDataModels.BossData boss = bossList.get(new Random().nextInt(bossList.size()));
            ImageView icon = bossIconMap.get(boss.id);
            if (icon != null) showBossDetail(boss, icon);
        });

        // Engage (= Start) — inside the side card
        btnEngage.setOnClickListener(v -> {
            if (mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            if (currentSelectedBoss == null) {
                Toast.makeText(requireContext(),
                        "Please select a Dungeon Boss!", Toast.LENGTH_SHORT).show();
                return;
            }
            GameDataModels.CharacterData selectedChar = mainActivity.pendingSelectedChar;
            if (selectedChar == null) {
                Toast.makeText(requireContext(),
                        "No character selected. Please go back!", Toast.LENGTH_SHORT).show();
                return;
            }
            handleConfirmSelection(currentSelectedBoss, selectedChar, mainActivity);
        });
    }

    // ════════════════════════════════════════════════════════
    //  GAME START LOGIC (same as before)
    // ════════════════════════════════════════════════════════

    private void handleConfirmSelection(GameDataModels.BossData selectedBoss,
                                        GameDataModels.CharacterData selectedChar,
                                        MainActivity mainActivity) {
        mainActivity.selectedBossId = selectedBoss.id;
        Log.d(TAG, "Boss: " + selectedBoss.name + "  Char: " + selectedChar.name);

        mainActivity.initDecks();

        if (mainActivity.useEnvironmentSystem) {
            mainActivity.drawEnvironmentForNewLevel();
        } else {
            mainActivity.currentEnvironment = null;
        }

        Player newPlayer = new Player(selectedChar);

        // Starting items
        if (selectedChar.startingItems != null) {
            for (String itemId : selectedChar.startingItems) {
                GameDataModels.LootData ref = findLootById(itemId, mainActivity.masterData);
                if (ref != null) {
                    GameDataModels.Card drawn = mainActivity.drawSpecificItemFromName(ref.name);
                    if (drawn != null) newPlayer.addItemToInventory(drawn);
                }
            }
        }

        // Starting skills
        if (selectedChar.skills != null) {
            for (String skillId : selectedChar.skills) {
                GameDataModels.SkillData ref = findSkillById(skillId, mainActivity.masterData);
                if (ref != null) {
                    GameDataModels.Card drawn = mainActivity.drawSpecificItemFromName(ref.name);
                    if (drawn != null) newPlayer.addItemToInventory(drawn);
                }
            }
        }

        mainActivity.currentPlayer = newPlayer;
        mainActivity.pendingSelectedChar = null;

        AchievementManager.getInstance().resetRunTracking(mainActivity);

        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new GameMainFragment())
                .addToBackStack(null)
                .commit();

        Log.d(TAG, "→ GameMainFragment");
    }

    // ════════════════════════════════════════════════════════
    //  HELPERS
    // ════════════════════════════════════════════════════════

    /** Returns a custom lore description for each boss dungeon. */
    private String getBossDescription(String bossId) {
        if (bossId == null) return "";
        switch (bossId) {
            case "boss_01":
                return "Deep within a crypt of eternal silence, the Lich weaves dark magic between the bones of the fallen. His mastery over death drains the very life force of those who dare oppose him.";
            case "boss_02":
                return "Hidden in the flooded tunnels beneath the dungeon, the Lurker strikes without warning. Its attacks ignore all defence, and it grows deadlier the more it bleeds.";
            case "boss_03":
                return "The Naga coils through the submerged chambers of the lower depths. Her venomous strikes leave lasting wounds — every blow poisons the blood and saps the will to fight.";
            case "boss_04":
                return "The Crystal Drake guards a cavern of gleaming shards. Its body refracts magic and steel alike, punishing careless attackers with razor reflections.";
            case "boss_05":
                return "The Cyclops rules the cavern halls with unstoppable brute force. His single eye sees only destruction, and his crushing blows leave little room for error.";
            case "boss_06":
                return "Born from volcanic fissures deep within the earth, the Fire Elemental is a living inferno. It scorches all who approach and cannot be stopped by ordinary means.";
            case "boss_07":
                return "Galnok was a warlord in life, and death has only sharpened his hunger for battle. His reanimated form rolls double dice when seeking the killing blow.";
            case "boss_08":
                return "The Hive Mother commands a writhing swarm of horrors. Each wound you inflict heals her in turn — she feeds on your aggression and grows stronger with every strike.";
            case "boss_09":
                return "Malicia is a cursed sorceress who bends fate against her enemies. Each time you attempt to recover, she turns your own actions into a weapon against you.";
            case "boss_10":
                return "Zogar is the dungeon's apex predator — immune to all potions and punishing both recklessness and weakness. Only precise, measured strikes between 2 and 7 damage can wound this titan.";
            default:
                return "";
        }
    }

    private int getDrawableId(String name) {
        try {
            return requireContext().getResources()
                    .getIdentifier(name, "drawable", requireContext().getPackageName());
        } catch (Exception e) { return 0; }
    }

    private GameDataModels.LootData findLootById(String id, GameDataModels.GameData data) {
        if (data.loots == null) return null;
        for (GameDataModels.LootData l : data.loots) if (l.id.equals(id)) return l;
        return null;
    }

    private GameDataModels.SkillData findSkillById(String id, GameDataModels.GameData data) {
        if (data.skills == null) return null;
        for (GameDataModels.SkillData s : data.skills) if (s.id.equals(id)) return s;
        return null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        for (AnimatorSet set : breathingAnimators) set.cancel();
        breathingAnimators.clear();
    }
}
