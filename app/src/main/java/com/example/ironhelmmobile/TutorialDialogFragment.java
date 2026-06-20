package com.example.ironhelmmobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
// ImageButton removed from layout
import android.widget.TextView;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI
// ViewGroup import not needed here

/**
 * Simple Tutorial dialog with multiple pages.
 */
public class TutorialDialogFragment extends BaseImmersiveDialogFragment {

    private Button btnPrev, btnNext;
    private TextView tvLeftTitle, tvLeftContent, tvRightTitle, tvRightContent;
    private TextView tvLeftPageIndicator, tvRightPageIndicator;
    private View bookContentLayout;
    private ImageButton btnCloseCenter;

    private int currentPage = 0;
    private String[][] bookSpreads;

    public TutorialDialogFragment() {
        // empty
    }

    // Helper to join multiple short lines into a paragraph with newlines
    private String joinLines(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            sb.append(lines[i]);
            if (i < lines.length - 1) sb.append('\n');
        }
        return sb.toString();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_tutorial, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnPrev = view.findViewById(R.id.btnPrev);
        btnNext = view.findViewById(R.id.btnNext);

        // initialize views for two-page book
        bookContentLayout = view.findViewById(R.id.bookContentLayout);
        btnPrev = view.findViewById(R.id.btnPrev);
        btnNext = view.findViewById(R.id.btnNext);
        tvLeftTitle = view.findViewById(R.id.tvLeftTitle);
        tvLeftContent = view.findViewById(R.id.tvLeftContent);
        tvRightTitle = view.findViewById(R.id.tvRightTitle);
        tvRightContent = view.findViewById(R.id.tvRightContent);
        tvLeftPageIndicator = view.findViewById(R.id.tvLeftPageIndicator);
        tvRightPageIndicator = view.findViewById(R.id.tvRightPageIndicator);
        btnCloseCenter = view.findViewById(R.id.btnCloseCenter);

        // Book spreads: {LeftTitle, LeftContent, RightTitle, RightContent}
        // For easier vertical editing, each page content is written as an array of lines and then joined.
        this.bookSpreads = new String[][]{
                {
                        "1. WELCOME TO THE DUNGEON",
                        joinLines(
                                "Iron Helm is a grim, solo dungeon crawler.",
                                "Descend floor by floor, manage scarce resources, and survive the final Boss.",
                                "Each choice matters — death is permanent. Fight, flee, or risk everything for legendary loot."
                        ),

                        "2. VITAL RESOURCES",
                        joinLines(
                                "Keep an eye on your HUD:",
                                "- HP: Your life. Reach 0 and the run ends.",
                                "- ENERGY: Spend to roll dice in combat.",
                                "- RATIONS: Used to heal or avoid some encounters.",
                                "- GOLD: Currency for merchants and services.",
                                "- POISON: Accumulates from traps and foes; some items/skills cure it."
                        )
                },

                {
                        "3. EXPLORATION",
                        joinLines(
                                "The Dungeon Deck drives exploration. Each turn you reveal two cards.",
                                "You may resolve the first card or discard it and resolve the second — a push‑your‑luck choice.",
                                "When the deck runs out, shuffle and descend deeper; danger and rewards increase." 
                        ),

                        "4. ENCOUNTER TYPES",
                        joinLines(
                                "- Combat: AMBUSH and SKIRMISH have different rules.",
                                "- Plots: Story events with choices and possible long‑term effects.",
                                "- Merchant: Spend Gold to buy useful gear.",
                                "- Special: Doors and unique cards with bespoke mechanics."
                        ),
                },

                {
                        "5. ENEMY ATTACKS",
                        joinLines(
                                "When monsters attack they roll a number of dice equal to their base stat + 3.",
                                "Damage = number of 5s + number of 6s rolled. 6s explode (roll an extra die), giving the enemy a chance to deal more damage.",
                                "",
                                "Some monsters have on-hit effects (poison, energy drain, curse). Check the monster tooltip before engaging and plan your resources accordingly."
                        ),

                        "6. YOUR TURN TO STRIKE",
                        joinLines(
                                "Spend Energy to roll dice:",
                                "• 0 Energy = Roll 2 dice. You can reroll by spending 1 Energy per reroll.",
                                "• 1 Energy = Roll 1 die.",
                                "If the two dice are identical (doubles), the attack misses. If not, subtract the lower from the higher, and you deal that much damage to the enemy.",
                                "If you roll one die, the result is your damage.",
                                "Your weapon and skills modify results.",
                                "",
                                "Combat tips: Use single-die attacks when you need precision and two-dice attacks when you want higher variance. Save Energy to reroll very bad results if you have the Tactics skill."
                        )
                },

                {
                        "7. GEAR & LOOT",
                        joinLines(
                                "Slots: Primary, Off-hand, Head, Body. Two‑handed weapons use both hands.",
                                "Potions are single‑use; accessories grant passive effects while carried.",
                                "Choose gear that balances weight and benefit — heavier items are stronger but cost more to carry."
                        ),

                        "8. SKILLS & BLESSINGS",
                        joinLines(
                                "Spend XP to learn permanent Skills. Blessings grant powerful pre‑boss buffs.",
                                "Skills can alter dice, rerolls, and damage — combine them for strong synergies."
                        )
                },

                {
                        "9. THE FINAL BOSS",
                        joinLines(
                                "The Dungeon Boss waits at the bottom of the deck. Beware Morality penalties that can summon it early.",
                                "Bosses have huge HP pools and unique mechanics — prepare accordingly.",
                                "",
                                "Before the boss, make sure you have potions, decent gear, and a plan to mitigate special boss effects (e.g., poison, armor breaks). Blessings and skills can be decisive here."
                        ),

                        "10. SURVIVAL TIPS",
                        joinLines(
                                "• Know when to flee — sometimes spending a Ration or Gold is wise.",
                                "• Manage Energy — conserve it for big fights.",
                                "• Exploit weaknesses — fire vs ice, holy vs undead.",
                                "",
                                "Final tip: Keep track of used one-per-level items and flask charges. These small advantages add up across the dungeon and can turn a desperate run into a victory."
                        )
                }
        };

        // attach click handlers using animation

        btnPrev.setOnClickListener(v -> {
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null && mainActivity.soundManager != null) mainActivity.soundManager.playSFX("sfx_btn_click");
            if (currentPage > 0) {
                animatePageFlip(false);
            }
        });

        btnNext.setOnClickListener(v -> {
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null && mainActivity.soundManager != null) mainActivity.soundManager.playSFX("sfx_btn_click");
            if (currentPage < bookSpreads.length - 1) {
                animatePageFlip(true);
            } else {
                dismiss();
            }
        });

        if (btnCloseCenter != null) {
            UIUtils.addGameButtonEffect(btnCloseCenter);
            btnCloseCenter.setOnClickListener(v -> {
                MainActivity mainActivity = (MainActivity) getActivity();
                if (mainActivity != null && mainActivity.soundManager != null) mainActivity.soundManager.playSFX("sfx_btn_click");
                dismiss();
            });
        }

        // add visual effects to buttons
        UIUtils.addGameButtonEffect(btnPrev);
        UIUtils.addGameButtonEffect(btnNext);
        // page indicator not interactive

        // prepare initial visual state
        bookContentLayout.setAlpha(1f);
        bookContentLayout.setTranslationX(0f);

        setCancelable(true);
        // set initial content
        updatePageContent();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            // Make dialog width match parent minus margins so content isn't cramped on narrow devices
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int marginDp = 24; // same as layout margin
            float density = getResources().getDisplayMetrics().density;
            int marginPx = (int) (marginDp * density + 0.5f);
            int desiredWidth = screenWidth - (marginPx * 2);
            getDialog().getWindow().setLayout(desiredWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void updatePage() {
        // deprecated: kept for compatibility but replaced by updatePageContent
    }

    private void updatePageContent() {
        int total = (bookSpreads != null) ? bookSpreads.length : 0;
        if (total == 0) return;
        // guard
        if (currentPage < 0) currentPage = 0;
        if (currentPage >= total) currentPage = total - 1;

        String[] spread = bookSpreads[currentPage];
        // spread: {LeftTitle, LeftContent, RightTitle, RightContent}
        tvLeftTitle.setText(spread[0]);
        tvLeftContent.setText(spread[1]);
        tvRightTitle.setText(spread[2]);
        tvRightContent.setText(spread[3]);

        // total pages = spreads * 2
        int totalPages = total * 2;
        int leftPageNum = currentPage * 2 + 1;
        int rightPageNum = currentPage * 2 + 2;

        tvLeftPageIndicator.setText(leftPageNum + " / " + totalPages);
        tvRightPageIndicator.setText(rightPageNum + " / " + totalPages);

        btnPrev.setEnabled(currentPage > 0);
        if (currentPage < total - 1) {
            btnNext.setText("NEXT");
        } else {
            btnNext.setText("EXIT");
        }
    }

    private void animatePageFlip(boolean isNext) {
        // disable buttons during animation
        btnPrev.setEnabled(false);
        btnNext.setEnabled(false);

        float density = getResources().getDisplayMetrics().density;
        float slideOffset = isNext ? -50f : 50f;
        float offsetPx = slideOffset * density;

        // fade out and slide
        bookContentLayout.animate()
                .alpha(0f)
                .translationX(offsetPx)
                .setDuration(150)
                .withEndAction(() -> {
                    // change page index while hidden
                    if (isNext) currentPage = Math.min(bookSpreads.length - 1, currentPage + 1);
                    else currentPage = Math.max(0, currentPage - 1);

                    updatePageContent();

                    // set start position off-screen opposite direction
                    bookContentLayout.setTranslationX(-offsetPx);
                    bookContentLayout.setAlpha(0f);

                    // fade in and slide to 0
                    bookContentLayout.animate()
                            .alpha(1f)
                            .translationX(0f)
                            .setDuration(150)
                            .withEndAction(() -> {
                                btnPrev.setEnabled(currentPage > 0);
                                btnNext.setEnabled(true);
                            }).start();
                }).start();
    }
}

