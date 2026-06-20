package com.example.ironhelmmobile;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * BossIntroFragment - simple intro screen shown before a Boss combat.
 *
 * Usage patterns:
 *  - Caller can create with BossIntroFragment.newInstance(bossImageResId, bossId)
 *  - Caller can either set a BossIntroListener or listen to FragmentResult with key "boss_intro_enter"
 */
public class BossIntroFragment extends Fragment {

    private static final String TAG = "BOSS_INTRO";
    private static final String ARG_BOSS_IMAGE_RES_ID = "arg_boss_image_res_id";
    private static final String ARG_BOSS_ID = "arg_boss_id";

    private ImageView ivBossPortrait;
    private Button btnEnterBossRoom;

    private int bossImageResId = 0;
    private String bossId = null;

    public interface BossIntroListener {
        void onEnterBossRoom(String bossId);
    }

    private BossIntroListener listener;

    public BossIntroFragment() {
        // required empty constructor
    }

    public static BossIntroFragment newInstance(int bossImageResId, String bossId) {
        BossIntroFragment f = new BossIntroFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_BOSS_IMAGE_RES_ID, bossImageResId);
        args.putString(ARG_BOSS_ID, bossId);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // Prefer parent fragment as listener, otherwise activity
        Fragment parent = getParentFragment();
        if (parent instanceof BossIntroListener) {
            listener = (BossIntroListener) parent;
        } else if (context instanceof BossIntroListener) {
            listener = (BossIntroListener) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_boss_intro, container, false);
        ivBossPortrait = v.findViewById(R.id.ivBossPortrait);
        btnEnterBossRoom = v.findViewById(R.id.btnEnterBossRoom);

        // Add UI click effect and SFX hook
        try {
            UIUtils.addGameButtonEffect(btnEnterBossRoom);
        } catch (Exception ignored) {}

        if (getArguments() != null) {
            bossImageResId = getArguments().getInt(ARG_BOSS_IMAGE_RES_ID, 0);
            bossId = getArguments().getString(ARG_BOSS_ID, null);
        }
        // If no explicit drawable id was passed, try to resolve the imageName from MainActivity's boss data
        if (bossImageResId == 0 && bossId != null) {
            try {
                MainActivity ma = (MainActivity) requireActivity();
                String bossImageName = null;
                if (ma != null) {
                    // ══════════ SPECIAL CASE: MINI-BOSS ══════════
                    if ("MINIBOSS".equals(bossId)) {
                        // Use first mini-boss from draw deck for image
                        if (!ma.minibossDrawDeck.isEmpty()) {
                            GameDataModels.MonsterData miniBoss = ma.minibossDrawDeck.get(0);
                            bossImageName = miniBoss.imageName;
                            Log.d(TAG, "🎯 Mini-Boss detected: " + miniBoss.name);
                        }
                    } else {
                        // Normal boss lookup
                        // search in active decks
                        for (GameDataModels.BossData b : ma.bossDrawDeck) {
                            if (bossId.equals(b.id)) { bossImageName = b.imageName; break; }
                        }
                        if (bossImageName == null) {
                            for (GameDataModels.BossData b : ma.bossDiscardDeck) {
                                if (bossId.equals(b.id)) { bossImageName = b.imageName; break; }
                            }
                        }
                        if (bossImageName == null && ma.masterData != null && ma.masterData.bosses != null) {
                            for (GameDataModels.BossData b : ma.masterData.bosses) {
                                if (bossId.equals(b.id)) { bossImageName = b.imageName; break; }
                            }
                        }
                    }
                }
                if (bossImageName != null && !bossImageName.isEmpty()) {
                    int resolved = getResources().getIdentifier(bossImageName, "drawable", requireContext().getPackageName());
                    if (resolved != 0) {
                        bossImageResId = resolved;
                        Log.d(TAG, "Resolved boss drawable by imageName: " + bossImageName + " -> resId=" + resolved);
                    } else {
                        Log.w(TAG, "Could not resolve boss drawable by imageName: " + bossImageName);
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Error resolving boss drawable for bossId=" + bossId, e);
            }
        }

        // Set image (resolved or explicit) or fallback
        if (bossImageResId != 0) {
            try {
                ivBossPortrait.setImageResource(bossImageResId);
            } catch (Exception e) {
                Log.w(TAG, "Unable to set boss portrait resource: " + bossImageResId, e);
                ivBossPortrait.setImageResource(android.R.drawable.ic_menu_help);
            }
        } else {
            ivBossPortrait.setImageResource(android.R.drawable.ic_menu_help);
        }

        btnEnterBossRoom.setOnClickListener(v2 -> {
            // Play click SFX (if available)
            try {
                MainActivity ma = (MainActivity) requireActivity();
                if (ma != null && ma.soundManager != null) ma.soundManager.playSFX("sfx_btn_click");
            } catch (Exception ignored) {}

            // If a listener was explicitly attached, call it (host wants control).
            if (listener != null) {
                listener.onEnterBossRoom(bossId);
                return;
            }

            // Default behavior: pop this intro first, then launch CombatFragment
            // via navigateEvent() to avoid flashing the old fragment during door animation.
            try {
                String idToUse = bossId;
                CombatFragment bossFight = CombatFragment.newBossInstance(idToUse);

                // Lưu reference TRƯỚC khi pop (sau pop, getParentFragment() sẽ null)
                Fragment parent = getParentFragment();
                androidx.fragment.app.FragmentManager fm = getParentFragmentManager();

                // Pop BossIntroFragment without animation first
                fm.popBackStack();
                fm.executePendingTransactions();

                // Then navigate with door transition (close → replace → open)
                if (parent instanceof GameMainFragment) {
                    ((GameMainFragment) parent).navigateEvent(bossFight);
                } else {
                    // Fallback: direct replace
                    fm.beginTransaction()
                            .replace(R.id.eventFragmentContainer, bossFight)
                            .addToBackStack(null)
                            .commit();
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to launch CombatFragment from BossIntro", e);
            }
        });

        return v;
    }

    /**
     * Allow programmatic listener attach for hosts that prefer to set it explicitly.
     */
    public void setBossIntroListener(BossIntroListener l) {
        this.listener = l;
    }
}



